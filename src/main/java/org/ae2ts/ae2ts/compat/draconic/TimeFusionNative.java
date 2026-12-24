package org.ae2ts.ae2ts.compat.draconic;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.me.helpers.MachineSource;
import appeng.api.stacks.*;
import com.brandon3055.draconicevolution.api.DraconicAPI;
import com.brandon3055.draconicevolution.api.crafting.*;
import com.brandon3055.draconicevolution.blocks.tileentity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.*;

public final class TimeFusionNative {
    private static int filling;
    public static boolean filling(){return filling>0;}
    private static TileFusionCraftingCore core(TimeFusionHost h){return (TileFusionCraftingCore)h;}
    public static void send(BlockEntity be){((TileFusionCraftingCore)be).updateBlock();}
    public static boolean crafting(TimeFusionHost h){return core(h).isCrafting();}
    private static AEKey flux(){return net.neoforged.fml.ModList.get().isLoaded("appflux")?Flux.KEY:null;}
    private static final class Flux {static final AEKey KEY=com.glodblock.github.appflux.common.me.key.FluxKey.of(com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);}
    private record Assignment(RecipeHolder<IFusionRecipe> recipe,List<ItemStack> stacks,List<IFusionInjector> injectors){}
    private static int count(Ingredient ingredient){return ingredient.getCustomIngredient() instanceof StackIngredient s?s.getCount():1;}
    private static boolean match(int depth,List<Ingredient> ingredients,List<Integer> order,Map<AEItemKey,Long> pool,List<ItemStack> stacks,int[] budget){
        if(++budget[0]>10000)return false;
        if(depth==order.size())return pool.values().stream().allMatch(n->n==0);
        int slot=order.get(depth),n=count(ingredients.get(slot));
        for(var k:pool.keySet())if(pool.get(k)>=n&&ingredients.get(slot).test(k.toStack(n))){
            pool.put(k,pool.get(k)-n);stacks.set(slot,k.toStack(n));
            if(match(depth+1,ingredients,order,pool,stacks,budget))return true;
            pool.put(k,pool.get(k)+n);
        }return false;
    }
    private static Assignment plan(TimeFusionHost host,IPatternDetails pattern,KeyCounter[] inputs){
        var c=core(host);var s=host.ae2ts$timeFusion();
        if(c.isCrafting()||s.task||!c.getCatalystStack().isEmpty()||!c.getOutputStack().isEmpty()){s.status="busy";return null;}
        var pool=new LinkedHashMap<AEItemKey,Long>();
        for(var counter:inputs)for(var e:counter){if(e.getLongValue()<=0)continue;if(!(e.getKey() instanceof AEItemKey k)||e.getLongValue()>4096){s.status="recipe";return null;}pool.merge(k,e.getLongValue(),Long::sum);}
        if(pool.isEmpty()){s.status="recipe";return null;}
        if(!c.updateInjectors()){s.status="injectors";return null;}
        var all=c.getInjectors();
        if(all.stream().anyMatch(i->!i.getInjectorStack().isEmpty())){s.status="busy";return null;}
        var expected=new KeyCounter();for(var o:pattern.getOutputs())expected.add(o.what(),o.amount());
        s.status="recipe";
        for(var holder:c.getLevel().getRecipeManager().getAllRecipesFor(DraconicAPI.FUSION_RECIPE_TYPE.get())){
            var r=holder.value();var result=r.getResultItem(c.getLevel().registryAccess());
            if(expected.size()!=1||expected.get(AEItemKey.of(result))!=result.getCount()||r.fusionIngredients().isEmpty())continue;
            var ingredients=new ArrayList<Ingredient>();ingredients.add(r.getCatalyst());r.fusionIngredients().forEach(i->ingredients.add(i.get()));
            var order=new ArrayList<Integer>();for(int i=0;i<ingredients.size();i++)order.add(i);
            order.sort(Comparator.comparingLong(i->pool.keySet().stream().filter(k->ingredients.get(i).test(k.toStack(count(ingredients.get(i))))).count()));
            var stacks=new ArrayList<ItemStack>(Collections.nCopies(ingredients.size(),ItemStack.EMPTY));
            if(!match(0,ingredients,order,new LinkedHashMap<>(pool),stacks,new int[]{0}))continue;
            var available=all.stream().filter(i->i.getInjectorTier().index>=r.getRecipeTier().index&&i.validate()).sorted(Comparator.comparingInt(i->i.getInjectorTier().index)).toList();
            if(available.size()<r.fusionIngredients().size()){s.status="tier";continue;}
            var selected=new ArrayList<IFusionInjector>();boolean fits=true;
            for(int i=1;i<stacks.size();i++){
                final var stack=stacks.get(i);
                var target=available.stream().filter(in->!selected.contains(in)&&in instanceof TileFusionCraftingInjector t&&t.itemHandler.insertItem(0,stack,true).isEmpty()).findFirst().orElse(null);
                if(target==null){fits=false;break;}selected.add(target);
            }
            if(!fits){s.status="injectors";continue;}
            if(!c.itemHandler.insertItem(0,stacks.getFirst(),true).isEmpty()){s.status="busy";continue;}
            return new Assignment(holder,stacks,selected);
        }return null;
    }
    public static boolean dispatch(TimeFusionHost host,IPatternDetails pattern,KeyCounter[] inputs){
        var a=plan(host,pattern,inputs);if(a==null)return false;
        var c=core(host);var s=host.ae2ts$timeFusion();
        filling++;
        try{
            c.setCatalystStack(a.stacks.getFirst().copy());
            for(int i=0;i<a.injectors.size();i++)a.injectors.get(i).setInjectorStack(a.stacks.get(i+1).copy());
        }finally{filling--;}
        c.inventoryChanged();c.startCraft();
        var active=c.getActiveRecipe();
        // Native recipe resolution and validation must accept the exact advertised operation.
        var result=active==null?ItemStack.EMPTY:active.value().assemble(c,c.getLevel().registryAccess());
        var advertised=a.recipe.value().getResultItem(c.getLevel().registryAccess());
        if(!c.isCrafting()||active==null||!active.id().equals(a.recipe.id())||!InjectorPatternMatching.result(result,advertised)||result.getCount()!=advertised.getCount()){
            filling++;
            try{if(c.isCrafting())c.cancelCraft();c.setCatalystStack(ItemStack.EMPTY);a.injectors.forEach(i->i.setInjectorStack(ItemStack.EMPTY));}finally{filling--;}
            c.inventoryChanged();s.status="recipe";return false;
        }
        s.task=true;s.paid=0;s.members.clear();a.injectors.forEach(i->s.members.add(((BlockEntity)i).getBlockPos()));s.charges=new long[s.members.size()];
        a.injectors.forEach(i->i.setInjectorEnergy(0));
        for(var counter:inputs)counter.clear();s.status="";s.changed();return true;
    }
    public static boolean beforeRecipe(TimeFusionHost host){
        var s=host.ae2ts$timeFusion();if(!s.task)return true;
        var c=core(host);s.tick();
        if(s.node()==null||!s.node().isActive()){s.status="offline";return false;}
        var members=new ArrayList<TileFusionCraftingInjector>();
        for(var pos:s.members){
            if(!c.getLevel().hasChunkAt(pos)){s.status="injectors";return false;}
            if(!(c.getLevel().getBlockEntity(pos) instanceof TileFusionCraftingInjector i)||i.getCore()!=c){s.status="injectors";return false;}
            members.add(i);
        }
        if(members.size()!=s.charges.length){s.status="injectors";return false;}
        for(int i=0;i<members.size();i++)members.get(i).setInjectorEnergy(s.charges[i]);
        // START only prepares native requirements. Include it in the first charging tick.
        if(c.getFusionState()==IFusionStateMachine.FusionState.START){
            var active=c.getActiveRecipe();if(active==null)return false;
            active.value().tickFusionState(c,c,c.getLevel());
            if(!c.isCrafting())return false;
        }
        if(c.getFusionState()!=IFusionStateMachine.FusionState.CHARGING){s.status="";return true;}
        var holder=c.getActiveRecipe();if(holder==null)return true;
        long remaining=Math.max(0,holder.value().getEnergyCost()-s.paid);
        if(remaining==0){s.status="";return true;}
        var increments=new long[members.size()];long request=0;
        for(int i=0;i<members.size()&&request<remaining;i++){
            var injector=members.get(i);
            increments[i]=Math.min(remaining-request,Math.max(0,injector.getEnergyRequirement()-s.charges[i]));request+=increments[i];
        }
        var key=flux();if(key==null||request==0){s.status="energy";return false;}
        var storage=s.node().getGrid().getStorageService().getInventory();var source=new MachineSource(host);
        if(storage.extract(key,request,Actionable.SIMULATE,source)<request){s.status="energy";return false;}
        long extracted=storage.extract(key,request,Actionable.MODULATE,source);
        // Attribute only real withdrawals, including partial acceptance by a changing storage provider.
        for(int i=0;i<increments.length&&extracted>0;i++){
            long n=Math.min(increments[i],extracted);s.charges[i]+=n;s.paid+=n;extracted-=n;members.get(i).setInjectorEnergy(s.charges[i]);members.get(i).setChanged();
        }
        host.saveChanges();boolean charged=s.paid>=holder.value().getEnergyCost();s.status=charged?"":"energy";return charged;
    }
    private static ItemStack buffer(TimeFusionHost host,ItemStack original){
        var stack=original.copy();var inv=host.getLogic().getReturnInv();
        for(int slot=0;slot<inv.size()&&!stack.isEmpty();slot++)stack.shrink((int)inv.insert(slot,AEItemKey.of(stack),stack.getCount(),Actionable.MODULATE));
        return stack;
    }
    public static void afterTick(TimeFusionHost host){
        var c=core(host);var s=host.ae2ts$timeFusion();s.tick();
        if(!s.task||c.isCrafting()||s.node()==null||!s.node().isActive())return;
        boolean empty=true;filling++;
        try{
            for(int slot=0;slot<2;slot++){var old=c.itemHandler.getStackInSlot(slot);if(old.isEmpty())continue;var left=buffer(host,old);if(left.getCount()!=old.getCount())c.itemHandler.setStackInSlot(slot,left);if(!left.isEmpty())empty=false;}
            for(var pos:s.members){
                if(!c.getLevel().hasChunkAt(pos)){empty=false;continue;}
                if(c.getLevel().getBlockEntity(pos) instanceof TileFusionCraftingInjector i&&i.getCore()==c){
                    var old=i.getInjectorStack();if(old.isEmpty())continue;var left=buffer(host,old);if(left.getCount()!=old.getCount())i.setInjectorStack(left);if(!left.isEmpty())empty=false;
                }
            }
        }finally{filling--;}
        if(empty){s.task=false;s.members.clear();s.charges=new long[0];s.status="";c.inventoryChanged();}else s.status="return_full";
        host.saveChanges();
    }
}
