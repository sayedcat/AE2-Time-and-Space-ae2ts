package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.world.level.Level;
import java.util.*;

public final class ExactSchedule {
    public record Part(IPatternDetails pattern, ExactCount count, List<Part> body) {
        public Part { body=List.copyOf(body); if(count.signum()<=0)throw new IllegalArgumentException("Invalid schedule count"); }
    }
    public static Part step(IPatternDetails pattern,ExactCount count){return new Part(Objects.requireNonNull(pattern),count,List.of());}
    public static Part repeat(List<Part> body,ExactCount count){return new Part(null,count,body);}
    private static final class Frame {
        final List<Part> parts; int index; ExactCount rounds,left;
        Frame(List<Part> parts,ExactCount rounds){this.parts=parts;this.rounds=rounds;}
    }
    public static final class Cursor {
        private final ArrayDeque<Frame> frames=new ArrayDeque<>();
        private final ArrayList<Part> pending=new ArrayList<>();
        public List<Part> window(int maximum){
            maximum=Math.clamp(maximum,1,64);
            while(pending.size()<maximum){
                var f=current();if(f==null)break;
                pending.add(step(f.parts.get(f.index).pattern(),f.left));f.left=null;f.index++;
            }
            return List.copyOf(pending.subList(0,Math.min(maximum,pending.size())));
        }
        public Cursor(List<Part> parts){frames.push(new Frame(List.copyOf(parts),ExactCount.ONE));}
        private Frame current(){
            while(!frames.isEmpty()){
                var f=frames.peek();
                if(f.index==f.parts.size()){
                    f.rounds=f.rounds.subtract(1);
                    if(f.rounds.isZero())frames.pop();else {f.index=0;f.left=null;}
                    continue;
                }
                var p=f.parts.get(f.index);
                if(p.pattern()==null){f.index++;frames.push(new Frame(p.body(),p.count()));continue;}
                if(f.left==null)f.left=p.count();
                return f;
            }
            return null;
        }
        public IPatternDetails pattern(){var w=window(1);return w.isEmpty()?null:w.getFirst().pattern();}
        public ExactCount count(){var w=window(1);return w.isEmpty()?ExactCount.ZERO:w.getFirst().count();}
        public void dispatched(){dispatched(ExactCount.ONE);}
        public void dispatched(ExactCount count){dispatched(0,count);}
        public void dispatched(int index,ExactCount count){
            window(index+1);var p=pending.get(index);
            if(count.signum()<=0||count.compareTo(p.count())>0)throw new IllegalArgumentException("Invalid dispatched count");
            var left=p.count().subtract(count);
            if(left.isZero())pending.remove(index);else pending.set(index,step(p.pattern(),left));
        }
        public CompoundTag save(HolderLookup.Provider registries){
            var tag=new CompoundTag();tag.put("pending",write(pending,registries));var list=new ListTag();
            for(var f:frames){var t=new CompoundTag();t.put("parts",write(f.parts,registries));t.putInt("index",f.index);t.putString("rounds",f.rounds.encode());if(f.left!=null)t.putString("left",f.left.encode());list.add(t);}tag.put("frames",list);return tag;
        }
        public static Cursor load(CompoundTag tag,HolderLookup.Provider registries,Level level){
            var c=new Cursor(List.of());c.frames.clear();
            var pending=read(tag.getList("pending",Tag.TAG_COMPOUND),registries,level);
            if(pending.size()>64||pending.stream().anyMatch(p->p.pattern()==null))throw new IllegalArgumentException("Invalid schedule window");
            c.pending.addAll(pending);
            for(var raw:tag.getList("frames",Tag.TAG_COMPOUND)){
                var t=(CompoundTag)raw;var f=new Frame(read(t.getList("parts",Tag.TAG_COMPOUND),registries,level),ExactCount.decode(t.getString("rounds")));
                f.index=t.getInt("index");if(f.index<0||f.index>f.parts.size())throw new IllegalArgumentException("Invalid schedule position");
                if(t.contains("left"))f.left=ExactCount.decode(t.getString("left"));c.frames.addLast(f);
            }return c;
        }
    }
    private static ListTag write(List<Part> parts,HolderLookup.Provider registries){
        var list=new ListTag();for(var p:parts){var t=new CompoundTag();t.putString("count",p.count().encode());if(p.pattern()!=null)t.put("pattern",p.pattern().getDefinition().toTag(registries));else t.put("body",write(p.body(),registries));list.add(t);}return list;
    }
    private static List<Part> read(ListTag list,HolderLookup.Provider registries,Level level){
        var parts=new ArrayList<Part>();for(var raw:list){var t=(CompoundTag)raw;var n=ExactCount.decode(t.getString("count"));
            if(t.contains("pattern")){var key=AEItemKey.fromTag(registries,t.getCompound("pattern"));var p=PatternDetailsHelper.decodePattern(key,level);if(p==null)throw new IllegalArgumentException("Scheduled pattern unavailable");parts.add(step(p,n));}
            else parts.add(repeat(read(t.getList("body",Tag.TAG_COMPOUND),registries,level),n));
        }return List.copyOf(parts);
    }
    private ExactSchedule(){}
}
