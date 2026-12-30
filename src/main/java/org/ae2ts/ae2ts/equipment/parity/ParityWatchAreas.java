package org.ae2ts.ae2ts.equipment.parity;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent extra updates; vanilla game rules and base ticks are never overwritten. */
public final class ParityWatchAreas extends SavedData {
    public static final int[] RANDOM_RATES={1,32,64,128,256};
    public static final int[] AREA_RATES={1,4,16,32,64,128,256};
    public static final int[] TARGET_RATES={1,4,16,64,256,1024};
    private static final Factory<ParityWatchAreas> FACTORY=new Factory<>(ParityWatchAreas::new,ParityWatchAreas::load);
    public record Area(UUID watch,int id,ResourceLocation dimension,BlockPos min,BlockPos max,int rate,boolean target) {
        public boolean contains(BlockPos p){return p.getX()>=min.getX()&&p.getX()<=max.getX()&&p.getY()>=min.getY()&&p.getY()<=max.getY()&&p.getZ()>=min.getZ()&&p.getZ()<=max.getZ();}
        public CompoundTag tag(){var t=new CompoundTag();t.putUUID("Watch",watch);t.putInt("Id",id);t.putString("Dimension",dimension.toString());t.putLong("Min",min.asLong());t.putLong("Max",max.asLong());t.putInt("Rate",rate);t.putBoolean("Target",target);return t;}
        public static Area read(CompoundTag t){return new Area(t.getUUID("Watch"),t.getInt("Id"),ResourceLocation.parse(t.getString("Dimension")),BlockPos.of(t.getLong("Min")),BlockPos.of(t.getLong("Max")),Math.clamp(t.getInt("Rate"),1,t.getBoolean("Target")?1024:256),t.getBoolean("Target"));}
    }
    private final List<Area> areas=new ArrayList<>();
    private int randomPreset;
    private record TargetKey(ResourceLocation dimension,BlockPos pos){}
    private final Map<TargetKey,Integer> targetIndex=new HashMap<>();
    private final Map<ResourceLocation,Map<net.minecraft.world.level.ChunkPos,Map<BlockPos,Integer>>> targetChunks=new HashMap<>();
    private final Map<ResourceLocation,List<Area>> dimensionIndex=new HashMap<>();
    private boolean indexed;
    private void invalidate(){indexed=false;}
    private void index(){if(indexed)return;targetIndex.clear();targetChunks.clear();dimensionIndex.clear();for(var a:areas){if(a.target){targetIndex.merge(new TargetKey(a.dimension,a.min),a.rate,Math::max);targetChunks.computeIfAbsent(a.dimension,k->new HashMap<>()).computeIfAbsent(new net.minecraft.world.level.ChunkPos(a.min),k->new HashMap<>()).merge(a.min,a.rate,Math::max);}else dimensionIndex.computeIfAbsent(a.dimension,k->new ArrayList<>()).add(a);}indexed=true;}
    public List<Area> areas(ResourceLocation dimension){index();return dimensionIndex.getOrDefault(dimension,List.of());}
    public static ParityWatchAreas get(ServerLevel level){return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY,"ae2ts_parity_areas");}
    public List<Area> areas(){return List.copyOf(areas);}
    public Map<BlockPos,Integer> targets(ResourceLocation dimension,net.minecraft.world.level.ChunkPos chunk){index();return java.util.Collections.unmodifiableMap(targetChunks.getOrDefault(dimension,Map.of()).getOrDefault(chunk,Map.of()));}
    public int randomPreset(){return randomPreset;}
    public void randomPreset(int value){if(value>=0&&value<RANDOM_RATES.length){randomPreset=value;setDirty();}}
    public static CompoundTag data(ItemStack stack){return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();}
    public static void data(ItemStack stack,CompoundTag tag){stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));}
    public static UUID identity(ItemStack stack){var t=data(stack);if(!t.hasUUID("ParityWatchId")){t.putUUID("ParityWatchId",UUID.randomUUID());data(stack,t);}return t.getUUID("ParityWatchId");}
    public CompoundTag snapshot(ItemStack stack){UUID id=identity(stack);var t=data(stack);var list=new ListTag();for(var a:areas)if(a.watch.equals(id))list.add(a.tag());t.put("Areas",list);t.putInt("RandomPreset",randomPreset);return t;}
    private void mirror(ItemStack stack){var t=snapshot(stack);t.remove("RandomPreset");data(stack,t);invalidate();setDirty();}
    public void control(ItemStack stack,int control,int value){
        UUID id=identity(stack);
        if(control==4){randomPreset(value);return;}
        if(control==5&&value>=0&&value<=1){var t=data(stack);t.putInt("Mode",value);t.remove("First");t.remove("FirstDimension");data(stack,t);return;}
        if(control==6||control==7){for(int i=0;i<areas.size();i++){var a=areas.get(i);if(a.watch.equals(id)&&a.id==value){if(control==7)areas.remove(i);else {int[] rates=a.target?TARGET_RATES:AREA_RATES;int rate=rates[0];for(int j=0;j<rates.length;j++)if(rates[j]==a.rate)rate=rates[(j+1)%rates.length];areas.set(i,new Area(id,a.id,a.dimension,a.min,a.max,rate,a.target));}mirror(stack);return;}}}
    }
    public String select(ServerPlayer player,ItemStack stack,BlockPos pos){
        UUID id=identity(stack);var t=data(stack);var dim=player.level().dimension().location();
        if(t.getInt("Mode")==0){
            for(int i=0;i<areas.size();i++){var a=areas.get(i);if(a.watch.equals(id)&&a.target&&a.dimension.equals(dim)&&a.min.equals(pos)){
                int next=a.rate>=1024?1:a.rate*4;if(next==1)areas.remove(i);else areas.set(i,new Area(id,a.id,dim,pos,pos,next,true));mirror(stack);return "定向加速："+next+"×";
            }}
            if(areas.stream().filter(a->a.watch.equals(id)).count()>=64)return "每个怀表最多保存64个目标或区域";
            areas.add(new Area(id,nextId(id),dim,pos.immutable(),pos.immutable(),4,true));mirror(stack);return "定向加速：4×";
        }
        if(!t.contains("First")||!t.getString("FirstDimension").equals(dim.toString())){t.putLong("First",pos.asLong());t.putString("FirstDimension",dim.toString());data(stack,t);return "已选择第一个角点";}
        if(areas.stream().filter(a->a.watch.equals(id)).count()>=64)return "每个怀表最多保存64个目标或区域";
        var first=BlockPos.of(t.getLong("First"));var min=new BlockPos(Math.min(first.getX(),pos.getX()),Math.min(first.getY(),pos.getY()),Math.min(first.getZ(),pos.getZ()));
        var max=new BlockPos(Math.max(first.getX(),pos.getX()),Math.max(first.getY(),pos.getY()),Math.max(first.getZ(),pos.getZ()));
        int n=nextId(id);areas.add(new Area(id,n,dim,min,max,1,false));t.remove("First");t.remove("FirstDimension");data(stack,t);mirror(stack);return "已保存区域"+n;
    }
    private int nextId(UUID id){return areas.stream().filter(a->a.watch.equals(id)).mapToInt(Area::id).max().orElse(0)+1;}
    public int targetRate(ServerLevel level,BlockPos pos){index();var dimension=level.dimension().location();int rate=targetIndex.getOrDefault(new TargetKey(dimension,pos),1);for(var area:areas(dimension))if(area.contains(pos))rate=Math.max(rate,area.rate);return rate;}
    public int randomRate(ServerLevel level,BlockPos pos){int result=RANDOM_RATES[randomPreset];var dim=level.dimension().location();for(var a:areas(dim))if(a.contains(pos))result=Math.max(result,a.rate);return result;}
    public static ParityWatchAreas load(CompoundTag tag,HolderLookup.Provider registries){var s=new ParityWatchAreas();s.randomPreset=Math.clamp(tag.getInt("RandomPreset"),0,4);var list=tag.getList("Areas",Tag.TAG_COMPOUND);for(int i=0;i<list.size();i++)try{s.areas.add(Area.read(list.getCompound(i)));}catch(RuntimeException ignored){}return s;}
    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries){tag.putInt("RandomPreset",randomPreset);var list=new ListTag();for(var a:areas)list.add(a.tag());tag.put("Areas",list);return tag;}
}
