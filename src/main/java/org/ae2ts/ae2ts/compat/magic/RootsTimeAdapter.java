package org.ae2ts.ae2ts.compat.magic;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEItemKey;
import com.mojang.authlib.GameProfile;
import com.mojang.datafixers.util.Pair;
import mysticmods.roots.api.RootsTags;
import mysticmods.roots.api.recipe.IRootsRecipe;
import mysticmods.roots.block.GroveCrafterBlock;
import mysticmods.roots.block.PyreBlock;
import mysticmods.roots.blockentity.*;
import mysticmods.roots.init.*;
import mysticmods.roots.recipe.PedestalInventoryWrapper;
import mysticmods.roots.recipe.grove.*;
import mysticmods.roots.recipe.pyre.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.ae2ts.ae2ts.mixin.*;
import java.util.*;
import static org.ae2ts.ae2ts.compat.magic.TimeMagicNative.*;

public final class RootsTimeAdapter implements Adapter {
    public static final RootsTimeAdapter INSTANCE=new RootsTimeAdapter();
    private static final ThreadLocal<TimeMagicHost> STARTING=new ThreadLocal<>();
    public static boolean routing(TimeMagicHost h){return h.ae2ts$timeMagic().task||STARTING.get()==h;}
    private static boolean grove(TimeMagicHost h){return h instanceof GroveCrafterBlockEntity;}
    private static ServerPlayer player(TimeMagicHost h){
        var node=h.ae2ts$timeMagic().node();if(node==null)return null;
        var uuid=node.getOwningPlayerProfileId();if(uuid==null)return null;
        var level=(ServerLevel)h.getBlockEntity().getLevel();var online=level.getServer().getPlayerList().getPlayer(uuid);
        return online!=null?online:FakePlayerFactory.get(level,new GameProfile(uuid,"[Roots Automation]"));
    }
    private static boolean loadedBounds(TimeMagicHost h){
        var b=PyreBlockEntity.getPyreBoundingBox();int x=Math.max(Math.abs(b.minX()),Math.abs(b.maxX()));int z=Math.max(Math.abs(b.minZ()),Math.abs(b.maxZ()));
        return loaded(h.getBlockEntity().getLevel(),h.getBlockEntity().getBlockPos(),Math.max(x,3),Math.max(Math.abs(b.minY()),Math.abs(b.maxY())),Math.max(z,3));
    }
    @Override public List<Slot> slots(TimeMagicHost h){
        if(!loadedBounds(h))return null;var result=new ArrayList<Slot>();
        if(h instanceof GroveCrafterBlockEntity c){
            for(var pair:c.pedestals(RootsTags.Blocks.GROVE_PEDESTALS,RootsTags.Blocks.DISPLAY_PEDESTALS,true)){
                var p=pair.getSecond();var inv=p.getInventory();result.add(new Slot(pair.getFirst(),()->inv.getStackInSlot(0),s->inv.setStackInSlot(0,s),s->s.getCount()<=inv.getSlotLimit(0)&&inv.isItemValid(0,s)));
            }
        }else{
            var c=(PyreBlockEntity)h;var inv=c.getInventory();
            for(int i=0;i<inv.getSlots();i++){int index=i;result.add(new Slot(c.getBlockPos(),()->inv.getStackInSlot(index),s->inv.setStackInSlot(index,s),s->s.getCount()<=1&&inv.isItemValid(index,s)));}
        }
        return result;
    }
    private static boolean conditions(TimeMagicHost h,IRootsRecipe<?> r,ServerPlayer p){
        if(p==null){h.ae2ts$timeMagic().status="owner";return false;}
        var level=h.getBlockEntity().getLevel();var pos=h.getBlockEntity().getBlockPos();
        if(grove(h)&&GroveCrafterBlockEntity.ANY_VALID_GROVE_STONE.test(level,p,PyreBlockEntity.getPyreBoundingBox(),pos,Set.of()).isEmpty()){
            h.ae2ts$timeMagic().status="structure";return false;
        }
        if(r.checkConditions(level,p,PyreBlockEntity.getPyreBoundingBox(),pos).anyFailed()){
            h.ae2ts$timeMagic().status="conditions";return false;
        }
        return true;
    }
    private static boolean itemRecipe(TimeMagicHost h,IPatternDetails p,IRootsRecipe<?> r){
        if(r.isDynamic()||!output(p,r.getResultItem(h.getBlockEntity().getLevel().registryAccess())))return false;
        return !(r instanceof PyreRecipe pyre)||pyre.getRitual()==null||pyre.getRitual()==ModRituals.CRAFTING.get();
    }
    private static GroveCrafting simulated(GroveCrafterBlockEntity c,List<ItemStack> stacks,ServerPlayer p){
        var pedestals=new ArrayList<Pair<BlockPos,PedestalBlockEntity>>();
        for(int i=0;i<stacks.size();i++){
            var pedestal=new PedestalBlockEntity(c.getBlockPos().offset(i,0,0),ModBlocks.GROVE_PEDESTAL.get().defaultBlockState());
            pedestal.getInventory().setStackInSlot(0,stacks.get(i).copy());pedestals.add(Pair.of(pedestal.getBlockPos(),pedestal));
        }
        var inv=new PedestalInventoryWrapper(pedestals);
        return new GroveCrafting(c,p,true){@Override public PedestalInventoryWrapper getHandler(){return inv;}};
    }
    private static PyreCrafting simulated(PyreBlockEntity c,List<ItemStack> stacks,ServerPlayer p){
        var inv=new PyreInventory();for(int i=0;i<stacks.size();i++)inv.setStackInSlot(i,stacks.get(i).copy());return new PyreCrafting(inv,c,p);
    }
    @Override public Plan plan(TimeMagicHost h,IPatternDetails pattern,LinkedHashMap<AEItemKey,Long> pool){
        var s=h.ae2ts$timeMagic();var slots=slots(h);if(slots==null){s.status="structure";return null;}
        if(!empty(slots)){s.status="busy";return null;}
        if(h instanceof GroveCrafterBlockEntity c){if(c.isCrafting()||!((RootsGroveTimeAccess)c).ae2ts$stored().isEmpty()){s.status="busy";return null;}}
        else {var c=(PyreBlockEntity)h;if(c.getCurrentRitual()!=null||!((RootsPyreTimeAccess)c).ae2ts$stored().isEmpty()||c.getBlockState().getValue(PyreBlock.WATERLOGGED)){s.status="busy";return null;}}
        var p=player(h);
        var recipes=grove(h)?ResolvedRecipes.GROVE.getRecipes(h.getBlockEntity().getLevel()):ResolvedRecipes.PYRE.getRecipes(h.getBlockEntity().getLevel());
        for(var holder:recipes){
            var r=(IRootsRecipe<?>)holder.value();if(!itemRecipe(h,pattern,r)||r.getIngredients().size()>slots.size())continue;
            var needs=new ArrayList<Need>();for(var ing:r.getIngredients())needs.add(new Need(ing,1));var stacks=assign(needs,pool);
            if(stacks==null||!fits(slots,stacks)||!conditions(h,r,p))continue;
            var selected=grove(h)?ResolvedRecipes.GROVE.findRecipe(simulated((GroveCrafterBlockEntity)h,stacks,p),h.getBlockEntity().getLevel()):ResolvedRecipes.PYRE.findRecipe(simulated((PyreBlockEntity)h,stacks,p),h.getBlockEntity().getLevel());
            if(selected==null||!selected.id().equals(holder.id()))continue;
            return new Plan(holder.id().toString(),slots,stacks);
        }
        return null;
    }
    @Override public boolean start(TimeMagicHost h,Plan plan){
        var p=player(h);if(p==null)return false;STARTING.set(h);
        try{
            if(h instanceof GroveCrafterBlockEntity c){
                ((RootsGroveTimeAccess)c).ae2ts$revalidate();var r=c.getRecipe();if(r==null||!r.id().toString().equals(plan.recipe())||!conditions(h,r.value(),p))return false;
                c.use(c.getBlockState(),c.getLevel(),c.getBlockPos(),p,new BlockHitResult(Vec3.atCenterOf(c.getBlockPos()),Direction.UP,c.getBlockPos(),false),InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                return c.isCrafting();
            }
            var c=(PyreBlockEntity)h;((RootsPyreTimeAccess)c).ae2ts$revalidate();var r=c.getCachedRecipe();
            if(r==null||!r.id().toString().equals(plan.recipe())||!conditions(h,r.value(),p))return false;
            c.light(p);return c.getCurrentRitual()==ModRituals.CRAFTING.get()&&c.getLifetime()>0;
        }finally{STARTING.remove();}
    }
    @Override public boolean prepare(TimeMagicHost h){
        var holder=h.getBlockEntity().getLevel().getRecipeManager().byKey(ResourceLocation.parse(h.ae2ts$timeMagic().recipe)).orElse(null);
        if(holder==null||!(holder.value() instanceof IRootsRecipe<?> r)||!conditions(h,r,player(h)))return false;
        if(h instanceof GroveCrafterBlockEntity c)return c.isCrafting();
        var c=(PyreBlockEntity)h;return c.getCurrentRitual()==ModRituals.CRAFTING.get()&&c.getLifetime()>0&&!c.getBlockState().getValue(PyreBlock.WATERLOGGED);
    }
    @Override public boolean finished(TimeMagicHost h){
        return h instanceof GroveCrafterBlockEntity c?!c.isCrafting()&&((RootsGroveTimeAccess)c).ae2ts$stored().isEmpty():((PyreBlockEntity)h).getCurrentRitual()==null&&((RootsPyreTimeAccess)h).ae2ts$stored().isEmpty();
    }
}
