package org.ae2ts.ae2ts.spatial;

import appeng.api.config.*;
import appeng.api.crafting.*;
import appeng.api.networking.*;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.*;
import appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern;
import appeng.crafting.CraftingEvent;
import appeng.me.helpers.MachineSource;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;

/** Integrated matrix provider. Accepted materials become paid, persistent work; returns never vanish on refusal. */
public class SpatialCraftingEngine implements ICraftingProvider {
    private final AccessPortBlockEntity host;
    private boolean dirty=true,shell;
    private long nextCheck;
    private SpatialCapacity capacity=SpatialCapacity.EMPTY;
    private List<IPatternDetails> patterns=List.of();
    private final Map<SpatialModuleBlockEntity,Long> modules=new HashMap<>();
    private final Map<SpatialModuleBlockEntity,IGridConnection> links=new IdentityHashMap<>();
    private final Map<appeng.blockentity.crafting.MolecularAssemblerBlockEntity,IGridConnection> assemblerLinks=new IdentityHashMap<>();
    private final KeyCounter returns=new KeyCounter();
    private final Map<AEKey,org.ae2ts.ae2ts.crafting.amount.ExactCount> equivalentReturns=new LinkedHashMap<>();
    private final List<Work> work=new ArrayList<>();
    private long activeCrafts;
    private boolean registered;
    private boolean patternsDirty=true;
    private long animationStart=-1;
    private static final int MAX_OUTPUT_KINDS=256;
    private static final class Work {
        final KeyCounter products;long copies;int ticks;
        Work(KeyCounter products,long copies,int ticks){this.products=products;this.copies=copies;this.ticks=ticks;}
    }
    public static SpatialCraftingEngine create(AccessPortBlockEntity host){
        return net.neoforged.fml.ModList.get().isLoaded("thunderbolt")
                ?ThunderboltSupport.create(host):new SpatialCraftingEngine(host);
    }
    private static final class ThunderboltSupport {
        static SpatialCraftingEngine create(AccessPortBlockEntity host){return new ThunderboltSpatialEngine(host);}
    }
    public SpatialCraftingEngine(AccessPortBlockEntity host){this.host=host;attachNode();}
    public void attachNode(){host.mainNode().addService(ICraftingProvider.class,this);dirty=true;patternsDirty=true;}
    public AccessPortBlockEntity host(){return host;}
    public SpatialCapacity capacity(){return capacity;}
    public boolean formed(){return shell&&capacity.complete()&&!dirty;}
    public boolean online(){return formed()&&host.mainNode().isActive()&&AccessPortBlockEntity.hasExternalNetwork(host.mainNode().getGrid());}
    public boolean shell(){return shell&&!dirty;}
    public long activeCrafts(){return activeCrafts;}
    public long animationStart(){return animationStart;}
    public void invalidate(){dirty=true;nextCheck=0;}
    /** Permission is tied to this controller and its real published patterns. */
    public boolean equivalentReady(boolean force){
        return conversionReady(force,false);
    }
    public boolean instantReady(boolean force){
        return conversionReady(force,true);
    }
    private boolean conversionReady(boolean force,boolean assembly){
        if(host.isRemoved()||host.getLevel()==null||host.getLevel().isClientSide)return false;
        if(force){dirty=true;nextCheck=0;}
        refresh();
        return online()&&(capacity.equivalent()||assembly&&capacity.assemblers()>=8);
    }
    public void retainEquivalent(Map<AEKey,org.ae2ts.ae2ts.crafting.amount.ExactCount> products){
        var staged=new LinkedHashMap<>(equivalentReturns);
        products.forEach((key,n)->org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.add(staged,key,n));
        equivalentReturns.clear();equivalentReturns.putAll(staged);host.setChanged();
    }
    public void flushEquivalent(){
        if(!online())return;
        var grid=host.mainNode().getGrid();var source=new MachineSource(host);int probes=0;
        for(var key:new ArrayList<>(equivalentReturns.keySet())){
            if(probes++>=MAX_OUTPUT_KINDS)break;
            long amount=equivalentReturns.get(key).transferAmount(Long.MAX_VALUE);
            long inserted=grid.getStorageService().getInventory().insert(key,amount,Actionable.MODULATE,source);
            if(inserted>0){org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.add(equivalentReturns,key,
                    org.ae2ts.ae2ts.crafting.amount.ExactCount.of(-inserted));host.setChanged();}
        }
    }
    public Map<AEKey,org.ae2ts.ae2ts.crafting.amount.ExactCount> equivalentReturns(){return Map.copyOf(equivalentReturns);}
    public void refresh(){
        var level=host.getLevel();if(level==null||level.isClientSide)return;
        if(!SpatialStructure.loaded(level,host.getBlockPos())){shell=false;capacity=SpatialCapacity.EMPTY;dirty=true;updatePatterns();unlink();return;}
        var found=SpatialStructure.inspect(level,host.getBlockPos());
        if(!found.equals(capacity)){capacity=found;dirty=true;}
        long now=level.getGameTime();
        if(dirty||now>=nextCheck){shell=SpatialStructure.shell(level,host.getBlockPos());dirty=false;nextCheck=now+20;}
        if(!formed()){unlink();updatePatterns();return;}
        var current=new HashMap<SpatialModuleBlockEntity,Long>();
        for(var offset:SpatialStructure.patternOffsets()) {

            if(level.getBlockEntity(host.getBlockPos().offset(offset)) instanceof SpatialModuleBlockEntity be&&be.isPattern())current.put(be,be.revision());
        }
        var main=host.mainNode().getNode();
        links.entrySet().removeIf(entry->{if(main!=null&&main.getConnections().contains(entry.getValue())&&current.containsKey(entry.getKey())&&!entry.getKey().isRemoved()&&entry.getKey().node.getNode()==entry.getValue().getOtherSide(main))return false;destroyLink(entry.getValue());return true;});
        for(var be:current.keySet()) {
            var other=be.node.getNode();
            if(main==null||other==null||links.containsKey(be))continue;
            // A direct multiblock connection carries real AE channels, across the separated central frames.
            boolean connected=main.getConnections().stream().anyMatch(c->c.getOtherSide(main)==other);
            if(!connected)links.put(be,GridHelper.createConnection(main,other));
        }
        var assemblers=Collections.newSetFromMap(new IdentityHashMap<appeng.blockentity.crafting.MolecularAssemblerBlockEntity,Boolean>());
        for(var cell:SpatialStructure.optionalCells()) {
            if(!level.hasChunkAt(host.getBlockPos().offset(cell.offset())))continue;
            if(level.getBlockEntity(host.getBlockPos().offset(cell.offset())) instanceof appeng.blockentity.crafting.MolecularAssemblerBlockEntity assembler)
                assemblers.add(assembler);
        }
        assemblerLinks.entrySet().removeIf(entry->{
            var assembler=entry.getKey();var link=entry.getValue();var other=assembler.getMainNode().getNode();
            if(main!=null&&main.getConnections().contains(link)&&assemblers.contains(assembler)&&!assembler.isRemoved()&&other!=null
                    &&other==link.getOtherSide(main))return false;
            destroyLink(link);return true;
        });
        for(var assembler:assemblers) {
            var other=assembler.getMainNode().getNode();
            if(main==null||other==null||assemblerLinks.containsKey(assembler))continue;
            boolean connected=main.getConnections().stream().anyMatch(connection->connection.getOtherSide(main)==other);
            if(!connected)try{assemblerLinks.put(assembler,GridHelper.createConnection(main,other));}
            catch(IllegalStateException alreadyLinked){
                // Another physical route may have linked the node between the snapshot and connect.
            }
        }
        if(!current.equals(modules)){modules.clear();modules.putAll(current);patternsDirty=true;}
        if(patternsDirty)updatePatterns();
    }
    private static void destroyLink(IGridConnection link){if(link.a().getConnections().contains(link))link.destroy();}
    private void unlink(){for(var link:links.values())destroyLink(link);links.clear();for(var link:assemblerLinks.values())destroyLink(link);assemblerLinks.clear();}
    private void updatePatterns(){
        if(!formed()){patternsDirty=true;if(!patterns.isEmpty()){patterns=List.of();ICraftingProvider.requestUpdate(host.mainNode());}return;}
        var next=new LinkedHashSet<IPatternDetails>();
        if(formed()&&host.getLevel()!=null)for(var be:modules.keySet())for(var stack:be.patterns) {
            // Legacy processing patterns remain removable, but are never decoded or published.
            if(!SpatialPatternRules.accepts(stack))continue;
            var pattern=PatternDetailsHelper.decodePattern(stack,host.getLevel());
            if(SpatialPatternRules.supports(pattern))next.add(pattern);
        }
        var list=List.copyOf(next);
        if(!patterns.equals(list)){patterns=list;ICraftingProvider.requestUpdate(host.mainNode());}
        patternsDirty=false;
    }
    @Override public List<IPatternDetails> getAvailablePatterns(){return formed()?patterns:List.of();}
    @Override public boolean isBusy(){return !online()||capacity.equivalent()||capacity.parallel()==0||activeCrafts>=capacity.parallel()||returns.size()>=MAX_OUTPUT_KINDS||work.size()>=256;}
    public long room(){return isBusy()?0:capacity.parallel()-activeCrafts;}
    public record Prepared(KeyCounter inputs,KeyCounter products,ItemStack result,SimpleContainer grid){}
    /** Validate using a private copy. A refused pattern never mutates AE's supplied materials. */
    public Prepared prepare(IPatternDetails details,KeyCounter[] inputHolder){
        if(!(details instanceof IMolecularAssemblerSupportedPattern pattern)||!patterns.contains(details))return null;
        if(inputHolder==null||inputHolder.length!=details.getInputs().length)return null;
        var slots=new KeyCounter[inputHolder.length];var consumed=new KeyCounter();
        for(int i=0;i<slots.length;i++){if(inputHolder[i]==null)return null;slots[i]=new KeyCounter();slots[i].addAll(inputHolder[i]);consumed.addAll(slots[i]);}
        var items=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));
        try {
            pattern.fillCraftingGrid(slots,(slot,stack)->items.set(slot,stack.copy()));
            for(var counter:slots){counter.removeZeros();if(!counter.isEmpty())return null;}
            var input=CraftingInput.ofPositioned(3,3,items).input();
            var output=pattern.assemble(input,host.getLevel());
            var key=AEItemKey.of(output);
            if(key==null||!key.equals(details.getPrimaryOutput().what())||output.getCount()!=details.getPrimaryOutput().amount())return null;
            var products=new KeyCounter();products.add(key,output.getCount());
            for(var remainder:pattern.getRemainingItems(input))if(!remainder.isEmpty())products.add(AEItemKey.of(remainder),remainder.getCount());
            return new Prepared(consumed,products,output,new SimpleContainer(items.toArray(ItemStack[]::new)));
        }catch(IllegalArgumentException|IndexOutOfBoundsException malformed){return null;}
    }
    @Override public boolean pushPattern(IPatternDetails details,KeyCounter[] inputs){
        if(isBusy())return false;
        if(patterns.contains(details))return pushCopies(details,inputs,1)==1;
        var batch=org.ae2ts.ae2ts.crafting.ScaledPatternInputs.resolve(patterns,details,inputs);
        if(batch==null||!pushFullBatch(batch.base(),batch.unit(),batch.copies()))return false;
        for(var slot:inputs)slot.clear();
        return true;
    }
    public long pushCopies(IPatternDetails details,KeyCounter[] oneCopy,long requested){
        return pushCopies(details,oneCopy,requested,false);
    }
    public long batchCapacity(IPatternDetails details,KeyCounter[] oneCopy){
        if(!SpatialBatchDispatch.eligible(details,host.getLevel())||prepare(details,oneCopy)==null)return 0;
        return room();
    }
    public boolean pushFullBatch(IPatternDetails details,KeyCounter[] oneCopy,long requested){return pushCopies(details,oneCopy,requested,true)==requested;}
    private long pushCopies(IPatternDetails details,KeyCounter[] oneCopy,long requested,boolean full){
        if(requested>1&&!SpatialBatchDispatch.eligible(details,host.getLevel()))return 0;
        if(requested<=0||isBusy())return 0;
        var prepared=prepare(details,oneCopy);if(prepared==null)return 0;
        long copies=Math.min(requested,room());
        for(var product:prepared.products()) {
            if(product.getLongValue()<=0)return 0;
            copies=Math.min(copies,Long.MAX_VALUE/product.getLongValue());
        }
        for(var in:prepared.inputs()){
            if(in.getLongValue()<=0)return 0;
            copies=Math.min(copies,Long.MAX_VALUE/in.getLongValue());
        }
        var energy=host.mainNode().getGrid().getEnergyService();
        // Exactly MolecularAssemblerBlockEntity.userPower with no acceleration: 100 progress = 100 AE.
        double available=energy.extractAEPower(Math.max(0,(double)copies*100-powerCredit),Actionable.SIMULATE,PowerMultiplier.CONFIG);
        copies=Math.min(copies,(long)Math.floor((available+powerCredit)/100));
        if(full&&copies!=requested)return 0;
        if(copies<=0)return 0;
        double cost=(double)copies*100;
        double paid=energy.extractAEPower(Math.max(0,cost-powerCredit),Actionable.MODULATE,PowerMultiplier.CONFIG);
        powerCredit+=paid;
        // Partial power is retained as progress credit; never lose power on a failed acceptance.
        if(powerCredit+0.00001<cost){host.setChanged();return 0;}
        powerCredit=Math.max(0,powerCredit-cost);
        var products=new KeyCounter();for(var p:prepared.products())products.add(p.getKey(),p.getLongValue()*copies);
        // Only combine newly paid work. Never reset or shorten a running timer.
        Work target=null;
        for(int i=work.size()-1;i>=0;i--){
            var candidate=work.get(i);
            if(candidate.ticks==10&&candidate.products.keySet().equals(products.keySet())
                    &&canMerge(candidate.products,products)){target=candidate;break;}
        }
        if(target==null)work.add(new Work(products,copies,10));
        else {target.products.addAll(products);target.copies+=copies;}
        activeCrafts+=copies;
        // Keep normal crafting callbacks for the ordinary one-copy API. Bulk eligibility is restricted separately.
        if(copies==1){prepared.result().onCraftedBySystem(host.getLevel());CraftingEvent.fireAutoCraftingEvent(host.getLevel(),details,prepared.result(),prepared.grid());}
        for(var counter:oneCopy)counter.clear();
        host.setChanged();return copies;
    }
    private double powerCredit;
    public void tick(){
        if(!registered){SpatialInvalidation.register(this);registered=true;}
        refresh();
        if(formed()&&animationStart<0){animationStart=host.getLevel().getGameTime();host.setChanged();}
        if(!formed()&&animationStart>=0){animationStart=-1;host.setChanged();}
        host.syncSpatialVisuals(formed(),animationStart);
        if(!online())return;
        flushEquivalent();
        for(var it=work.iterator();it.hasNext();) {
            var job=it.next();if(capacity.assemblers()>=8)job.ticks=0;else if(job.ticks>0)job.ticks--;
            if(job.ticks==0&&canMerge(returns,job.products)) {
                returns.addAll(job.products);activeCrafts-=job.copies;it.remove();host.setChanged();
            }
        }
        var grid=host.mainNode().getGrid();var source=new MachineSource(host);
        int attempts=0;
        for(var entry:returns) {
            if(attempts++>=MAX_OUTPUT_KINDS)break;
            long inserted=grid.getStorageService().getInventory().insert(entry.getKey(),entry.getLongValue(),Actionable.MODULATE,source);
            if(inserted>0){returns.remove(entry.getKey(),inserted);host.setChanged();}
        }
        returns.removeZeros();
    }
    public static boolean canMerge(KeyCounter target,KeyCounter addition){
        int kinds=target.size();
        for(var e:addition)if(target.get(e.getKey())==0&&e.getLongValue()>0&&++kinds>MAX_OUTPUT_KINDS)return false;
        for(var e:addition)if(e.getLongValue()>Long.MAX_VALUE-target.get(e.getKey()))return false;
        return true;
    }
    public void stop(){SpatialInvalidation.remove(this);registered=false;unlink();}
    public void dropContents(){
        if(host.getLevel()==null||host.getLevel().isClientSide)return;
        // Pack long-valued paid work instead of spawning billions of individual entities.
        var tag=host.saveWithoutMetadata(host.getLevel().registryAccess());
        if(!hasContents())return;
        var stack=new ItemStack(host.getBlockState().getBlock());
        stack.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA,net.minecraft.world.item.component.CustomData.of(tagWithId(tag)));
        work.clear();returns.clear();equivalentReturns.clear();activeCrafts=0;powerCredit=0;
        net.minecraft.world.Containers.dropItemStack(host.getLevel(),host.getBlockPos().getX()+.5,host.getBlockPos().getY()+.5,host.getBlockPos().getZ()+.5,stack);
    }
    private CompoundTag tagWithId(CompoundTag tag){tag.putString("id","ae2ts:access_port");return tag;}
    public boolean hasContents(){return !work.isEmpty()||!returns.isEmpty()||!equivalentReturns.isEmpty()||powerCredit>0;}
    private static ListTag write(KeyCounter counter,HolderLookup.Provider registries){
        var list=new ListTag();for(var e:counter)if(e.getLongValue()>0)list.add(GenericStack.writeTag(registries,new GenericStack(e.getKey(),e.getLongValue())));return list;
    }
    private static KeyCounter read(ListTag list,HolderLookup.Provider registries){
        var counter=new KeyCounter();for(var tag:list){var stack=GenericStack.readTag(registries,(CompoundTag)tag);if(stack!=null&&stack.amount()>0)counter.add(stack.what(),stack.amount());}return counter;
    }
    public void save(CompoundTag tag,HolderLookup.Provider registries){
        var exact=new ListTag();equivalentReturns.forEach((key,n)->{var row=key.toTagGeneric(registries);row.putString("Count",n.encode());exact.add(row);});tag.put("SpatialEquivalentReturns",exact);
        tag.put("SpatialReturns",write(returns,registries));var list=new ListTag();
        for(var job:work){var data=new CompoundTag();data.put("Products",write(job.products,registries));data.putLong("Copies",job.copies);data.putInt("Ticks",job.ticks);list.add(data);}tag.put("SpatialWork",list);tag.putDouble("SpatialPowerCredit",powerCredit);tag.putLong("SpatialAnimationStart",animationStart);
    }
    public void load(CompoundTag tag,HolderLookup.Provider registries){
        equivalentReturns.clear();for(var row:tag.getList("SpatialEquivalentReturns",Tag.TAG_COMPOUND)){
            var data=(CompoundTag)row;var key=AEKey.fromTagGeneric(registries,data);
            if(key!=null){var n=org.ae2ts.ae2ts.crafting.amount.ExactCount.decode(data.getString("Count"));if(n.signum()>0)equivalentReturns.put(key,n);}
        }
        returns.clear();returns.addAll(read(tag.getList("SpatialReturns",Tag.TAG_COMPOUND),registries));work.clear();activeCrafts=0;
        for(var entry:tag.getList("SpatialWork",Tag.TAG_COMPOUND)) {
            var data=(CompoundTag)entry;long copies=data.getLong("Copies");
            if(copies>0&&copies<=Long.MAX_VALUE-activeCrafts){work.add(new Work(read(data.getList("Products",Tag.TAG_COMPOUND),registries),copies,Math.clamp(data.getInt("Ticks"),0,10)));activeCrafts+=copies;}
        }
        double credit=tag.getDouble("SpatialPowerCredit");powerCredit=Double.isFinite(credit)?Math.max(0,credit):0;animationStart=tag.contains("SpatialAnimationStart")?tag.getLong("SpatialAnimationStart"):-1;dirty=true;
    }
}



