package org.ae2ts.ae2ts.compat.faa;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class TimeForgeAccess {
    private static final Map<String,Method> METHODS=new ConcurrentHashMap<>();
    public static Object call(Object target,String name,Object...args){
        String id=target.getClass().getName()+"#"+name+Arrays.toString(Arrays.stream(args).map(a->a==null?null:a.getClass()).toArray());
        Method m=METHODS.computeIfAbsent(id,k->Arrays.stream(target.getClass().getMethods()).filter(x->x.getName().equals(name)&&x.getParameterCount()==args.length)
                .filter(x->{var t=x.getParameterTypes();for(int i=0;i<t.length;i++)if(args[i]!=null&&!boxed(t[i]).isInstance(args[i]))return false;return true;}).findFirst().orElseThrow());
        try{return m.invoke(target,args);}catch(ReflectiveOperationException e){throw new IllegalStateException("FAA forge API: "+name,e);}
    }
    private static Class<?> boxed(Class<?> c){return c==int.class?Integer.class:c==boolean.class?Boolean.class:c;}
    public static Object field(Object target,String name){try{var f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    private static final class Api {
        static final Class<?> PEDESTAL=type("common.block.entity.PedestalBlockEntity"),TYPE=type("common.block.entity.forge.essence.EssenceType");
        static final Object PLACE=constant(type("common.block.pedestal.effect.PedestalEffectTrigger"),"PLAYER_PLACE_ITEM");
        static final ResourceKey<net.minecraft.core.Registry<Object>> REGISTRY=registry();
        static final Method ENHANCER=enhancerMethod();
        static Method enhancerMethod(){try{return type("common.item.enhancer.EnhancerHelper").getMethod("getEnhancer",HolderLookup.Provider.class,ItemStack.class);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
        static Class<?> type(String s){try{return Class.forName("com.stal111.forbidden_arcanus."+s);}catch(ClassNotFoundException e){throw new IllegalStateException(e);}}
        @SuppressWarnings({"unchecked","rawtypes"}) static Object constant(Class<?> type,String name){return Enum.valueOf((Class)type,name);}
        @SuppressWarnings("unchecked") static ResourceKey<net.minecraft.core.Registry<Object>> registry(){try{return (ResourceKey<net.minecraft.core.Registry<Object>>)type("core.registry.FARegistries").getField("RITUAL").get(null);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    }
    public static boolean forge(net.minecraft.world.level.block.state.BlockState s){return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString().matches("forbidden_arcanus:hephaestus_forge_tier_[1-5]");}
    public static int tier(TimeForgeHost host){return (int)call(field(host,"forgeLevel"),"getAsInt");}
    public static int upgradeTier(Object ritual){var result=call(ritual,"result");return result.getClass().getSimpleName().equals("UpgradeTierResult")?(int)call(result,"resultTier"):0;}
    public static int forgeItemTier(AEKey key){if(!(key instanceof AEItemKey item))return 0;var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString();return id.matches("forbidden_arcanus:hephaestus_forge_tier_[1-5]")?id.charAt(id.length()-1)-'0':0;}
    public static GenericStack result(Object ritual,ItemStack main){int t=upgradeTier(ritual);if(t>0)return new GenericStack(ForgeUpgradeKey.of(t),1);var stack=(ItemStack)call(call(ritual,"result"),"getResultItem",main);return stack.isEmpty()?null:new GenericStack(AEItemKey.of(stack),stack.getCount());}
    public static ItemStack main(TimeForgeHost host){return (ItemStack)call(host,"getStack",4);}
    public static void main(TimeForgeHost host,ItemStack stack){call(host,"setStack",4,stack);}
    public static Object manager(TimeForgeHost host){return call(host,"getRitualManager");}
    public static boolean active(TimeForgeHost host){return (boolean)call(manager(host),"isRitualActive");}
    public static int essence(Object definition,EssenceKey key){return (int)call(definition,"get",Api.constant(Api.TYPE,key.name().toUpperCase(Locale.ROOT)));}
    @SuppressWarnings({"rawtypes","unchecked"})
    public static List<Object> rituals(net.minecraft.world.level.Level level){
        // FAA JS replaces the manager's registry iteration with RecipeManager recipes.
        // Use that same live source, including script removals/replacements and reloads.
        if(net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus_js")){
            var type=net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.getOptional(net.minecraft.resources.ResourceLocation.parse("forbidden_arcanus:ritual"));
            if(type.isEmpty())return List.of();
            return ((List<net.minecraft.world.item.crafting.RecipeHolder<?>>)(List)level.getRecipeManager().getAllRecipesFor((net.minecraft.world.item.crafting.RecipeType)type.get())).stream().map(h->(Object)h.value()).toList();
        }
        return level.registryAccess().registryOrThrow(Api.REGISTRY).stream().toList();
    }
    public static Map<EssenceKey,Integer> essences(Object ritual){
        var def=call(call(ritual,"requirements"),"essences");var result=new LinkedHashMap<EssenceKey,Integer>();
        for(var key:EssenceKey.VALUES)result.put(key,essence(def,key));return result;
    }
    public static List<Ingredient> ingredients(Object ritual){
        var out=new ArrayList<Ingredient>();out.add((Ingredient)call(ritual,"mainIngredient"));
        for(var input:(List<?>)call(ritual,"inputs"))for(int i=0;i<(int)call(input,"amount");i++)out.add((Ingredient)call(input,"ingredient"));return out;
    }
    public static ItemStack completePattern(net.minecraft.world.level.Level level,ItemStack encoded){
        if(encoded==null||!net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus"))return encoded;
        var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(encoded,level);if(pattern==null||pattern.getOutputs().size()!=1)return encoded;
        var pool=new LinkedHashMap<AEItemKey,Long>();var existing=new LinkedHashMap<EssenceKey,Long>();
        var counters=org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern);var inputs=new ArrayList<GenericStack>();long total=0;
        for(var c:counters)for(var e:c){
            if(e.getLongValue()<=0)continue;inputs.add(new GenericStack(e.getKey(),e.getLongValue()));
            if(e.getKey() instanceof AEItemKey key){if(e.getLongValue()>9)return encoded;pool.merge(key,e.getLongValue(),Long::sum);total+=e.getLongValue();}
            else if(e.getKey() instanceof EssenceKey key)existing.merge(key,e.getLongValue(),Long::sum);else return encoded;
        }
        var outputs=pattern.getOutputs();var originalOutput=outputs.getFirst();
        int upgrade=originalOutput.what() instanceof ForgeUpgradeKey k?k.tier():forgeItemTier(originalOutput.what());
        boolean changed=false;
        if(upgrade>1){
            for(var key:new ArrayList<>(pool.keySet()))if(forgeItemTier(key)==upgrade-1&&pool.get(key)==1){pool.remove(key);total--;inputs.removeIf(v->v.what().equals(key));changed=true;}
        }
        if(total<1||total>9)return encoded;
        Map<EssenceKey,Integer> found=null;GenericStack target=null;
        for(var ritual:rituals(level)){
            var in=ingredients(ritual);if(in.size()!=total)continue;var items=assign(in,new LinkedHashMap<>(pool));if(items==null)continue;
            var output=result(ritual,items.getFirst());if(output==null)continue;
            boolean matches=Objects.equals(output,originalOutput)||upgrade>1&&upgradeTier(ritual)==upgrade&&originalOutput.amount()==1;
            if(!matches)continue;
            var needed=essences(ritual);if(found!=null&&(!found.equals(needed)||!target.equals(output)))return encoded;found=needed;target=output;
        }
        if(found==null)return encoded;
        for(var e:existing.entrySet())if(e.getValue()!=found.getOrDefault(e.getKey(),0).longValue())return encoded;
        for(var e:found.entrySet())if(e.getValue()>0&&!existing.containsKey(e.getKey())){inputs.add(new GenericStack(e.getKey(),e.getValue()));changed=true;}
        changed|=!target.equals(originalOutput);
        return changed?appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(target)):encoded;
    }
    public static void completeSlots(appeng.menu.me.items.PatternEncodingTermMenu menu){
        if(menu.getMode()!=appeng.parts.encoding.EncodingMode.PROCESSING||!net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus"))return;
        var inputs=new ArrayList<GenericStack>();var outputs=new ArrayList<GenericStack>();
        for(var slot:menu.getProcessingInputSlots()){var stack=GenericStack.fromItemStack(slot.getItem());if(stack!=null)inputs.add(stack);}
        for(var slot:menu.getProcessingOutputSlots()){var stack=GenericStack.fromItemStack(slot.getItem());if(stack!=null)outputs.add(stack);}
        if(inputs.isEmpty()||outputs.size()!=1)return;
        var encoded=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(inputs,outputs);var completed=completePattern(menu.getPlayer().level(),encoded);
        if(ItemStack.matches(encoded,completed))return;
        var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(completed,menu.getPlayer().level());var normalized=new ArrayList<GenericStack>();
        for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern))for(var e:c)normalized.add(new GenericStack(e.getKey(),e.getLongValue()));
        if(normalized.size()>menu.getProcessingInputSlots().length)return;
        var inputInv=((appeng.util.ConfigMenuInventory)menu.getProcessingInputSlots()[0].getInventory()).getDelegate();
        var outputInv=((appeng.util.ConfigMenuInventory)menu.getProcessingOutputSlots()[0].getInventory()).getDelegate();
        inputInv.beginBatch();outputInv.beginBatch();
        try{
            for(int i=0;i<inputInv.size();i++)inputInv.setStack(i,i<normalized.size()?normalized.get(i):null);
            outputInv.setStack(0,pattern.getPrimaryOutput());
        }finally{inputInv.endBatch();outputInv.endBatch();}
    }
    public static List<ItemStack> assign(List<Ingredient> ingredients,LinkedHashMap<AEItemKey,Long> pool){
        var result=new ArrayList<ItemStack>();return assignAt(ingredients,pool,0,result)?result:null;
    }
    private static boolean assignAt(List<Ingredient> in,Map<AEItemKey,Long> pool,int index,List<ItemStack> out){
        if(index==in.size())return pool.values().stream().allMatch(n->n==0);
        for(var key:pool.keySet())if(pool.get(key)>0&&in.get(index).test(key.toStack())){
            pool.put(key,pool.get(key)-1);out.add(key.toStack());if(assignAt(in,pool,index+1,out))return true;
            out.removeLast();pool.put(key,pool.get(key)+1);
        }return false;
    }
    // Native nine-wide altar footprint; blank corner cells are outside the altar.
    private static final String[] ALTAR={"   PPP   "," PPPPPPP "," PPPPPPP ","PPPPPPPPP","PPPPPPPPP","PPPPPPPPP"," PPPPPPP "," PPPPPPP ","   PPP   "};
    public static List<BlockEntity> pedestals(TimeForgeHost host){
        var be=host.getBlockEntity();var out=new ArrayList<BlockEntity>();
        for(int z=0;z<9;z++)for(int x=0;x<9;x++){
            if(ALTAR[z].charAt(x)==' '||(x==4&&z==4))continue;
            var pos=be.getBlockPos().offset(x-4,0,z-4);
            if(!be.getLevel().hasChunkAt(pos))continue;
            var p=be.getLevel().getBlockEntity(pos);if(Api.PEDESTAL.isInstance(p))out.add(p);
        }
        return out;
    }
    public record Plan(String status,Object ritual,List<ItemStack> items,List<BlockEntity> pedestals,Map<EssenceKey,Integer> supplied){public boolean ready(){return status.isEmpty()&&ritual!=null;}}
    private static Plan fail(String status){return new Plan(status,null,List.of(),List.of(),Map.of());}
    public static Plan plan(TimeForgeHost host,IPatternDetails pattern,KeyCounter[] inputs){
        var be=host.getBlockEntity();var pool=new LinkedHashMap<AEItemKey,Long>();var supplied=new LinkedHashMap<EssenceKey,Integer>();long total=0;
        for(var counter:inputs)for(var e:counter){long n=e.getLongValue();if(n<=0)continue;
            if(e.getKey() instanceof AEItemKey key){if(n>9)return fail("recipe");pool.merge(key,n,Long::sum);total+=n;}
            else if(e.getKey() instanceof EssenceKey key){if(n>Integer.MAX_VALUE)return fail("recipe");long next=(long)supplied.getOrDefault(key,0)+n;if(next>Integer.MAX_VALUE)return fail("recipe");supplied.put(key,(int)next);}
            else return fail("recipe");
        }
        if(total<1||total>9||pattern.getOutputs().size()!=1)return fail("recipe");
        for(var ritual:rituals(be.getLevel())){
            var in=ingredients(ritual);if(in.size()!=total)continue;
            var items=assign(in,new LinkedHashMap<>(pool));if(items==null)continue;
            var output=result(ritual,items.getFirst());var expected=pattern.getOutputs().getFirst();
            if(output==null||!output.equals(expected))continue;
            int upgrade=upgradeTier(ritual);if(upgrade>0&&tier(host)!=upgrade-1)return fail("tier");
            var needed=essences(ritual);boolean exact=true;for(var e:supplied.entrySet())if(!Objects.equals(needed.get(e.getKey()),e.getValue()))exact=false;if(!exact)continue;
            var cache=field(host,"dataCache");int tier=(int)call(field(host,"forgeLevel"),"getAsInt");
            var requirements=call(ritual,"requirements");
            if(!(boolean)call(call(requirements,"tier"),"test",tier))return fail("tier");
            if(!(boolean)call(requirements,"checkRequirements",tier,call(cache,"getEnhancers")))return fail("enhancer");
            var pedestals=pedestals(host);if(pedestals.size()<items.size()-1)return fail("missing");
            if(active(host)||!main(host).isEmpty()||host.ae2ts$timeForge().task)return fail("busy");
            for(var p:pedestals)if((boolean)call(p,"hasStack"))return fail("busy");
            var manager=call(host,"getEssenceManager");var current=call(manager,"getCurrentEssences");
            for(var e:needed.entrySet()){
                long available=(long)essence(current,e.getKey())+supplied.getOrDefault(e.getKey(),0);
                if(available<e.getValue()||available>Integer.MAX_VALUE)return fail("essence");
            }
            // Respect the native altar validation, including the complete base layer.
            boolean activated=be.getBlockState().getProperties().stream().filter(p->p.getName().equals("activated")).anyMatch(p->Boolean.TRUE.equals(be.getBlockState().getValue(p)));
            if(!activated)return fail("altar");
            return new Plan("",ritual,items,List.copyOf(pedestals.subList(0,items.size()-1)),supplied);
        }return fail("recipe");
    }
    private static void pedestal(TimeForgeHost host,BlockEntity p,ItemStack stack){
        call(p,"setStack",stack,null,Api.PLACE);call(host,"updatePedestalStack",p.getBlockPos(),stack);
    }
    /** Only idle altar resources are moved. Native enhancer/relic slots are never visited. */
    public static String returnToNetwork(TimeForgeHost host){
        var be=host.getBlockEntity();
        if(be.getLevel()==null||be.getLevel().isClientSide||!host.ae2ts$timeForge().installed())return "offline";
        if(active(host)||host.getLogic().isBusy())return "busy";
        var node=host.getActionableNode();if(node==null||!node.isActive())return "offline";
        boolean remaining=false;
        var center=main(host);
        if(!center.isEmpty()&&!enhancer(host,center)){
            long accepted=buffer(host,AEItemKey.of(center),center.getCount());
            if(accepted>0)main(host,center.copyWithCount(center.getCount()-(int)accepted));
            remaining|=accepted<center.getCount();
        }
        for(var p:pedestals(host)){
            var stack=(ItemStack)call(p,"getStack");if(stack.isEmpty()||enhancer(host,stack))continue;
            long accepted=buffer(host,AEItemKey.of(stack),stack.getCount());
            if(accepted>0)pedestal(host,p,stack.copyWithCount(stack.getCount()-(int)accepted));
            remaining|=accepted<stack.getCount();
        }
        var manager=call(host,"getEssenceManager");
        for(var key:EssenceKey.VALUES){
            int amount=essence(call(manager,"getCurrentEssences"),key);if(amount<=0)continue;
            long accepted=buffer(host,key,amount);
            if(accepted>0)call(manager,"setEssence",Api.constant(Api.TYPE,key.name().toUpperCase(Locale.ROOT)),amount-(int)accepted);
            remaining|=accepted<amount;
        }
        host.ae2ts$timeForge().changed();
        return remaining?"return_full":"returned";
    }
    private static boolean enhancer(TimeForgeHost host,ItemStack stack){
        try{return ((Optional<?>)Api.ENHANCER.invoke(null,host.getBlockEntity().getLevel().registryAccess(),stack)).isPresent();}
        catch(ReflectiveOperationException e){throw new IllegalStateException("FAA enhancer lookup",e);}
    }
    private static long buffer(TimeForgeHost host,AEKey key,long amount){
        var inv=host.getLogic().getReturnInv();long left=amount;
        for(int i=0;i<inv.size()&&left>0;i++)left-=inv.insert(i,key,left,appeng.api.config.Actionable.MODULATE);
        return amount-left;
    }
    public static boolean dispatch(TimeForgeHost host,Plan plan,KeyCounter[] inputs){
        var manager=call(host,"getEssenceManager");var before=call(manager,"getCurrentEssences");
        boolean started=false;
        try{
            for(var e:plan.supplied.entrySet())call(manager,"setEssence",Api.constant(Api.TYPE,e.getKey().name().toUpperCase(Locale.ROOT)),Math.addExact(essence(before,e.getKey()),e.getValue()));
            main(host,plan.items.getFirst().copy());
            // Automatic transfer is not a player pedestal interaction. Stage quietly;
            // only commit client updates after the native manager accepts the ritual.
            for(int i=0;i<plan.pedestals.size();i++)stagePedestal(host,plan.pedestals.get(i),plan.items.get(i+1).copy());
            var valid=(Optional<?>)call(manager(host),"getValidRitual");
            if(valid.isEmpty()||((Holder<?>)valid.get()).value()!=plan.ritual)return false;
            var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft((ServerLevel)host.getBlockEntity().getLevel());
            started=(boolean)call(manager(host),"startRitual",player,call(manager,"getStorage"));
            if(started){
                for(var p:plan.pedestals)((TimeForgePedestal)p).ae2ts$commitStack();
                for(var c:inputs)c.clear();host.ae2ts$timeForge().task=true;host.ae2ts$timeForge().upgradeTarget=upgradeTier(plan.ritual);host.ae2ts$timeForge().changed();
            }return started;
        }finally{
            if(!started){main(host,ItemStack.EMPTY);for(var p:plan.pedestals)stagePedestal(host,p,ItemStack.EMPTY);call(host,"setEssences",before);}
        }
    }
    private static void stagePedestal(TimeForgeHost host,BlockEntity pedestal,ItemStack stack){
        ((TimeForgePedestal)pedestal).ae2ts$stageStack(stack);
        call(host,"updatePedestalStack",pedestal.getBlockPos(),stack);
    }
}

