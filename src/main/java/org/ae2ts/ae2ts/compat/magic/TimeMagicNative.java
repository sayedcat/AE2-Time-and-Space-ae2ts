package org.ae2ts.ae2ts.compat.magic;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import java.util.*;
import java.util.function.*;

public final class TimeMagicNative {
    public record Slot(BlockPos pos, Supplier<ItemStack> get, Consumer<ItemStack> set, Predicate<ItemStack> fits) {}
    public record Need(Ingredient ingredient,int count) {}
    public record Plan(String recipe,List<Slot> slots,List<ItemStack> stacks) {}
    public interface Adapter {
        Plan plan(TimeMagicHost h,IPatternDetails p,LinkedHashMap<AEItemKey,Long> pool);
        boolean start(TimeMagicHost h,Plan p);
        List<Slot> slots(TimeMagicHost h);
        boolean prepare(TimeMagicHost h);
        boolean finished(TimeMagicHost h);
    }
    private static Adapter adapter(TimeMagicHost h){return switch(h.getBlockEntity().getBlockState().getBlock().builtInRegistryHolder().key().location().getNamespace()){
        case "powah"->PowahTimeAdapter.INSTANCE;case "ars_nouveau"->ArsTimeAdapter.INSTANCE;case "malum"->MalumTimeAdapter.INSTANCE;case "occultism"->OccultTimeAdapter.INSTANCE;case "naturesaura"->NatureTimeAdapter.INSTANCE;case "roots"->RootsTimeAdapter.INSTANCE;default->throw new IllegalStateException();};}
    public static boolean loaded(Level level,BlockPos p,int x,int y,int z){
        for(int cx=(p.getX()-x)>>4;cx<=(p.getX()+x)>>4;cx++)for(int cz=(p.getZ()-z)>>4;cz<=(p.getZ()+z)>>4;cz++)if(!level.hasChunk(cx,cz))return false;return true;
    }
    public static boolean output(IPatternDetails p,ItemStack out){return p.getOutputs().size()==1&&!out.isEmpty()&&p.getOutputs().getFirst().amount()==out.getCount()&&Objects.equals(p.getOutputs().getFirst().what(),AEItemKey.of(out));}
    public static List<ItemStack> assign(List<Need> needs,LinkedHashMap<AEItemKey,Long> pool){
        var result=new ArrayList<ItemStack>(Collections.nCopies(needs.size(),ItemStack.EMPTY));return assign(0,needs,new LinkedHashMap<>(pool),result,new int[]{0})?result:null;
    }
    private static boolean assign(int i,List<Need> needs,LinkedHashMap<AEItemKey,Long> pool,List<ItemStack> out,int[] budget){
        if(++budget[0]>10000)return false;if(i==needs.size())return pool.values().stream().allMatch(n->n==0);
        var n=needs.get(i);for(var k:pool.keySet())if(pool.get(k)>=n.count&&n.ingredient.test(k.toStack(n.count))){
            pool.put(k,pool.get(k)-n.count);out.set(i,k.toStack(n.count));if(assign(i+1,needs,pool,out,budget))return true;pool.put(k,pool.get(k)+n.count);
        }return false;
    }
    public static boolean empty(List<Slot> slots){return slots!=null&&slots.stream().allMatch(s->s.get.get().isEmpty());}
    public static boolean fits(List<Slot> slots,List<ItemStack> stacks){if(slots==null||slots.size()<stacks.size())return false;for(int i=0;i<stacks.size();i++)if(!slots.get(i).fits.test(stacks.get(i)))return false;return true;}
    public static void put(Plan p){for(int i=0;i<p.stacks.size();i++)p.slots.get(i).set.accept(p.stacks.get(i).copy());}
    public static void rollback(Plan p){for(int i=0;i<p.stacks.size();i++)p.slots.get(i).set.accept(ItemStack.EMPTY);}
    public static boolean dispatch(TimeMagicHost h,IPatternDetails pattern,KeyCounter[] inputs){
        var s=h.ae2ts$timeMagic();s.status="recipe";if(s.task||!s.pending.isEmpty())return false;
        var pool=new LinkedHashMap<AEItemKey,Long>();for(var c:inputs)for(var e:c){if(e.getLongValue()<=0)continue;if(!(e.getKey() instanceof AEItemKey k)||e.getLongValue()>4096)return false;pool.merge(k,e.getLongValue(),Long::sum);}
        var a=adapter(h);var p=a.plan(h,pattern,pool);if(p==null)return false;
        put(p);if(!a.start(h,p)){rollback(p);return false;}
        s.task=true;s.completed=false;s.recipe=p.recipe;s.held.clear();s.members.clear();
        for(var slot:p.slots){s.members.add(slot.pos);s.held.add(slot.get.get().copy());}
        for(var c:inputs)c.clear();s.status="";s.changed();return true;
    }
    public static boolean beforeTick(TimeMagicHost h){
        var be=h.getBlockEntity();if(be.getLevel()==null||be.getLevel().isClientSide)return true;
        var s=h.ae2ts$timeMagic();s.tick();if(!s.task)return true;if(s.completed){afterTick(h);return false;}
        if(s.node()==null||!s.node().isActive()){s.status="offline";return false;}
        var a=adapter(h);var slots=a.slots(h);if(slots==null||slots.size()!=s.held.size()){s.status="structure";return false;}
        for(int i=0;i<slots.size();i++)if(!slots.get(i).pos.equals(s.members.get(i))||!ItemStack.matches(slots.get(i).get.get(),s.held.get(i))){s.status="materials";return false;}
        if(!a.prepare(h)){if(s.status.isEmpty())s.status="recipe";return false;}s.status="";return true;
    }
    public static void capture(TimeMagicHost h,ItemStack result){if(!result.isEmpty())h.ae2ts$timeMagic().pending.add(result.copy());h.saveChanges();}
    public static void afterTick(TimeMagicHost h){
        var be=h.getBlockEntity();if(be.getLevel()==null||be.getLevel().isClientSide)return;var s=h.ae2ts$timeMagic();s.tick();if(!s.task)return;
        var a=adapter(h);if(!s.completed&&a.finished(h))s.completed=true;
        if(!s.completed){
            // Native rituals consume peripherals over several ticks. Accept only changes
            // made during the native tick that passed our pre-tick material validation.
            var current=a.slots(h);
            if(current!=null&&current.size()==s.members.size()){
                for(int i=0;i<current.size();i++)if(!current.get(i).pos.equals(s.members.get(i)))return;
                boolean changed=false;
                for(int i=0;i<current.size();i++)if(!ItemStack.matches(current.get(i).get.get(),s.held.get(i))){s.held.set(i,current.get(i).get.get().copy());changed=true;}
                if(changed)h.saveChanges();
            }
            return;
        }
        if(s.node()==null||!s.node().isActive())return;
        var slots=a.slots(h);if(slots==null||slots.size()!=s.members.size()){s.status="structure";return;}
        for(int i=0;i<slots.size();i++)if(!slots.get(i).pos.equals(s.members.get(i))){s.status="structure";return;}
        boolean done=true;for(var slot:slots){var old=slot.get.get();if(old.isEmpty())continue;var left=insert(h,old);if(left.getCount()!=old.getCount())slot.set.accept(left);if(!left.isEmpty())done=false;}
        for(int i=0;i<s.pending.size();i++)s.pending.set(i,insert(h,s.pending.get(i)));s.pending.removeIf(ItemStack::isEmpty);done&=s.pending.isEmpty();
        if(done){s.task=false;s.completed=false;s.recipe="";s.held.clear();s.members.clear();s.status="";}else s.status="return_full";h.saveChanges();
    }
    private static ItemStack insert(TimeMagicHost h,ItemStack old){var left=old.copy();var inv=h.getLogic().getReturnInv();for(int i=0;i<inv.size()&&!left.isEmpty();i++)left.shrink((int)inv.insert(i,AEItemKey.of(left),left.getCount(),Actionable.MODULATE));return left;}
}
