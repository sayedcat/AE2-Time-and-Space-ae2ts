package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.CellState;
import appeng.core.definitions.AEBlocks;
import appeng.blockentity.storage.DriveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.storage.cosmic.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import java.math.BigInteger;
import java.util.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CosmicCellGameTests {
    static final IActionSource SOURCE=IActionSource.empty();
    static CosmicCellInventory cell(ItemStack stack){return (CosmicCellInventory)StorageCells.getCellInventory(stack,null);}
    static ItemStack disk(){return CosmicCellRegistration.ITEM.toStack();}
    static void check(GameTestHelper h,boolean value,String message){h.assertTrue(value,message);}

    @GameTest(template="empty",timeoutTicks=180)
    public static void cosmicRealPoweredNetworkAndAuthorizedTime(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,AEBlocks.DRIVE.block());
        h.setBlock(3,1,1,org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_BLOCK.get());
        h.runAfterDelay(70,()->{
            var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            drive.getInternalInventory().setItemDirect(0,disk());
            h.runAfterDelay(10,()->{
                var host=(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
                var network=drive.getMainNode().getGrid().getStorageService().getInventory();var authorized=host.timeLogic().source();
                for(var key:List.of(AEItemKey.of(Items.IRON_INGOT),AEFluidKey.of(Fluids.WATER),TimeKey.INSTANCE)){
                    check(h,network.insert(key,54321,Actionable.MODULATE,authorized)==54321,"Real powered network inserts "+key);
                    check(h,network.extract(key,54322,Actionable.MODULATE,authorized)==54321,"Real powered network exact extraction "+key);
                }
                check(h,network.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,SOURCE)==0,"Existing time source permission kept");h.succeed();
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicHugeExactBalanceSaveReload(GameTestHelper h){
        var s=disk();var c=cell(s);var key=AEItemKey.of(Items.DIAMOND);
        var amount=BigInteger.TEN.pow(10000).add(BigInteger.valueOf(456));
        check(h,c.insertExact(key,amount,Actionable.MODULATE,SOURCE).equals(amount),"10001-digit exact insert");
        var name="ae2ts_cosmic_"+CosmicCellInventory.metadata(s).getUUID("Id").toString().replace("-","");
        var storage=h.getLevel().getServer().overworld().getDataStorage();
        var saved=storage.get(CosmicLedger.FACTORY,name).save(new CompoundTag(),h.getLevel().registryAccess());
        storage.set(name,CosmicLedger.FACTORY.deserializer().apply(saved,h.getLevel().registryAccess()));
        check(h,c.exactSnapshot().get(key).equals(amount)&&CosmicCellItem.exactTooltip(s).equals(amount.toString()),"Huge saved balance and exact tooltip");
        check(h,c.extractExact(key,amount,Actionable.MODULATE,SOURCE).equals(amount)&&c.exactTotal().signum()==0,"Huge exact extraction conserved");h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicSimulateNoWritesAndEmptySupply(GameTestHelper h){
        var s=disk();var before=s.copy();var c=cell(s);var key=AEItemKey.of(Items.DIAMOND);
        check(h,s.getMaxStackSize()==1&&c.getStatus()==CellState.EMPTY,"Registered empty disk");
        for(int i=0;i<100;i++)check(h,c.insert(key,Long.MAX_VALUE,Actionable.SIMULATE,SOURCE)==Long.MAX_VALUE,"Simulation accepts offer");
        check(h,ItemStack.matches(before,s)&&c.extract(key,1,Actionable.MODULATE,SOURCE)==0,"Simulation never creates data or stock");
        check(h,c.insert(key,-1,Actionable.MODULATE,SOURCE)==0&&c.insert(key,0,Actionable.MODULATE,SOURCE)==0,"Nonpositive rejected");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicBeyondLongBalancesAndHandles(GameTestHelper h){
        var s=disk();var a=cell(s);var b=cell(s);var key=AEItemKey.of(Items.IRON_INGOT);
        for(int i=0;i<4;i++)check(h,(i%2==0?a:b).insert(key,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==Long.MAX_VALUE,"Huge insertion");
        check(h,a.exactAmount(key).equals(BigInteger.valueOf(Long.MAX_VALUE).multiply(BigInteger.valueOf(4))),"Exact beyond long");
        var contents=new KeyCounter();contents.add(key,100);a.getAvailableStacks(contents);
        check(h,contents.get(key)==Long.MAX_VALUE,"AE view positive saturated");
        for(int i=0;i<4;i++)check(h,b.extract(key,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==Long.MAX_VALUE,"Extract actual stored amount");
        check(h,a.exactTotal().signum()==0&&a.types()==0&&a.extract(key,1,Actionable.MODULATE,SOURCE)==0,"No virtual stock");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicAllNativeKeysAndNbtIdentity(GameTestHelper h){
        var s=disk();var c=cell(s);
        var named=new ItemStack(Items.DIAMOND);named.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("variant"));
        var keys=List.of(AEItemKey.of(Items.DIAMOND),AEItemKey.of(named),AEFluidKey.of(Fluids.WATER),AEFluidKey.of(Fluids.LAVA),TimeKey.INSTANCE,
            org.ae2ts.ae2ts.compat.faa.EssenceKey.SOULS,org.ae2ts.ae2ts.compat.faa.EssenceKey.BLOOD);
        for(var k:keys)check(h,c.insert(k,12345,Actionable.MODULATE,SOURCE)==12345,"Accept real registered key "+k);
        check(h,c.types()==keys.size()&&c.exactTotal().equals(BigInteger.valueOf(12345L*keys.size())),"Mixed exact total/types");
        check(h,org.ae2ts.ae2ts.storage.TimeNetworkAccess.timeCell(c)&&org.ae2ts.ae2ts.storage.TimeNetworkAccess.timeCell(new appeng.me.storage.DriveWatcher(c,()->{})),"Cosmic time storage recognized by existing authorized route");
        for(var k:keys)check(h,c.extract(k,12346,Actionable.MODULATE,SOURCE)==12345,"Exact identity conserved");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicStackRoundtripAndDiskReinsert(GameTestHelper h){
        var s=disk();var k=AEItemKey.of(Items.OAK_LOG);cell(s).insert(k,777,Actionable.MODULATE,SOURCE);
        var restored=ItemStack.parseOptional(h.getLevel().registryAccess(),(CompoundTag)s.save(h.getLevel().registryAccess()));
        check(h,cell(restored).exactAmount(k).intValueExact()==777,"Item NBT reopens ledger");
        var pos=new BlockPos(2,1,2);h.setBlock(pos,AEBlocks.DRIVE.block());var drive=(DriveBlockEntity)h.getBlockEntity(pos);
        drive.getInternalInventory().setItemDirect(0,restored);
        h.runAfterDelay(10,()->{
        check(h,drive.getCellInventory(0)!=null,"Native drive mounts custom cell");
        var mounted=drive.getCellInventory(0);check(h,mounted.extract(k,700,Actionable.MODULATE,SOURCE)==700,"Native mount extracts actual stock");
        var out=drive.getInternalInventory().getStackInSlot(0).copy();drive.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);
        check(h,cell(out).extract(k,100,Actionable.MODULATE,SOURCE)==77,"Removing drive disk preserves remainder");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicNoNestedOccupiedCells(GameTestHelper h){
        var s=disk();var c=cell(s);var nested=disk();
        check(h,c.insert(AEItemKey.of(nested),1,Actionable.MODULATE,SOURCE)==0,"Cannot recursively nest cosmic disks");
        var finite=appeng.core.definitions.AEItems.ITEM_CELL_1K.stack();var f=StorageCells.getCellInventory(finite,null);
        f.insert(AEItemKey.of(Items.STONE),1,Actionable.MODULATE,SOURCE);f.persist();
        check(h,c.insert(AEItemKey.of(finite),1,Actionable.MODULATE,SOURCE)==0,"Occupied native cell rejected");
        check(h,c.exactTotal().signum()==0,"Reject changes nothing");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicMissingLedgerFailsClosed(GameTestHelper h){
        var s=disk();var t=new CompoundTag();t.putUUID("Id",UUID.randomUUID());t.putInt("Version",1);
        CustomData.update(DataComponents.CUSTOM_DATA,s,root->root.put(CosmicCellInventory.DATA,t));
        var before=s.copy();var c=cell(s);var key=AEItemKey.of(Items.GOLD_INGOT);
        check(h,c.insert(key,10,Actionable.MODULATE,SOURCE)==0&&c.extract(key,10,Actionable.MODULATE,SOURCE)==0,"Missing world ledger cannot be overwritten");
        check(h,ItemStack.matches(before,s)&&c.getStatus()==CellState.FULL,"Missing data stays sealed");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicLedgerSaveReloadUnknownKeys(GameTestHelper h){
        var s=disk();var c=cell(s);var key=AEItemKey.of(Items.GOLD_INGOT);c.insert(key,98765,Actionable.MODULATE,SOURCE);
        var id=CosmicCellInventory.metadata(s).getUUID("Id");var storage=h.getLevel().getServer().overworld().getDataStorage();
        var name="ae2ts_cosmic_"+id.toString().replace("-","");var ledger=storage.get(CosmicLedger.FACTORY,name);
        var saved=ledger.save(new CompoundTag(),h.getLevel().registryAccess());
        var loaded=CosmicLedger.FACTORY.deserializer().apply(saved,h.getLevel().registryAccess());
        check(h,loaded.total().intValueExact()==98765&&loaded.amount(key).intValueExact()==98765,"World ledger reload exact");
        storage.set(name,loaded);check(h,c.extract(key,100000,Actionable.MODULATE,SOURCE)==98765,"Live handle uses reloaded ledger");
        var unknown=saved.copy();var row=unknown.getList("Entries",Tag.TAG_COMPOUND).getCompound(0);
        row.getCompound("Key").putString("#t","missing_mod:unavailable_resource");
        var unloaded=CosmicLedger.FACTORY.deserializer().apply(unknown,h.getLevel().registryAccess());
        check(h,unloaded.total().intValueExact()==98765&&unloaded.types()==1,"Missing mod balance counted");
        var next=unloaded.save(new CompoundTag(),h.getLevel().registryAccess());
        check(h,next.equals(unknown),"Original unknown key data preserved verbatim");
        var missingItem=saved.copy();missingItem.getList("Entries",Tag.TAG_COMPOUND).getCompound(0).getCompound("Key").putString("id","missing_mod:deleted_item");
        var missing=CosmicLedger.FACTORY.deserializer().apply(missingItem,h.getLevel().registryAccess());
        check(h,missing.total().intValueExact()==98765&&missing.save(new CompoundTag(),h.getLevel().registryAccess()).equals(missingItem),"Missing item identity not replaced by surrogate");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicFormattingBoundaryAndCapacity(GameTestHelper h){
        check(h,CosmicAmounts.CAPACITY_BITS==2147483647&&CosmicAmounts.CAPACITY.equals("2^2147483647−1"),"Symbolic capacity exact");
        check(h,CosmicAmounts.format(BigInteger.valueOf(1234)).equals("1.2K"),"K formatting");
        var q=BigInteger.TEN.pow(30);var threshold=q.multiply(BigInteger.valueOf(9999)).divide(BigInteger.TEN);
        check(h,CosmicAmounts.format(threshold).equals("999.9Q"),"999.9Q exact boundary");
        check(h,CosmicAmounts.format(threshold.add(BigInteger.ONE)).contains("e")&&CosmicAmounts.format(threshold.add(BigInteger.ONE)).endsWith(" Q"),"Above Q scientific");
        check(h,CosmicAmounts.format(BigInteger.TEN.pow(100)).equals("1e70 Q"),"Q exponent scale");
        var s=disk();cell(s).insert(AEItemKey.of(Items.STONE),1234,Actionable.MODULATE,SOURCE);
        var lines=new ArrayList<net.minecraft.network.chat.Component>();s.getItem().appendHoverText(s,Item.TooltipContext.EMPTY,lines,TooltipFlag.NORMAL);
        check(h,lines.size()==3&&lines.stream().anyMatch(v->v.getString().contains("1.2K")),"Tooltip cached summary");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=300)
    public static void cosmicRandomConservationAndHotPath(GameTestHelper h){
        var s=disk();var c=cell(s);var key=AEItemKey.of(Items.COBBLESTONE);var random=new Random(421);
        BigInteger expected=BigInteger.ZERO;long start=System.nanoTime();
        for(int i=0;i<10000;i++){
            long amount=random.nextInt(100000)+1;
            if(random.nextBoolean()){check(h,c.insert(key,amount,Actionable.MODULATE,SOURCE)==amount,"Random insert");expected=expected.add(BigInteger.valueOf(amount));}
            else {long take=expected.min(BigInteger.valueOf(amount)).longValueExact();check(h,c.extract(key,amount,Actionable.MODULATE,SOURCE)==take,"Random extract");expected=expected.subtract(BigInteger.valueOf(take));}
        }
        check(h,c.exactTotal().equals(expected)&&c.exactAmount(key).equals(expected),"10000 real transactions conserved");
        System.out.println("COSMIC_PERF 10000 mixed transactions ns="+(System.nanoTime()-start));h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicMixedNetworksNeverOverflow(GameTestHelper h){
        var key=AEItemKey.of(Items.REDSTONE);var disk=disk();var cosmic=cell(disk);
        cosmic.insert(key,Long.MAX_VALUE,Actionable.MODULATE,SOURCE);
        var nativeCell=StorageCells.getCellInventory(appeng.core.definitions.AEItems.ITEM_CELL_1K.stack(),null);
        nativeCell.insert(key,123,Actionable.MODULATE,SOURCE);
        for(boolean first:new boolean[]{false,true}){
            var network=new appeng.me.storage.NetworkStorage();
            var a=new appeng.me.storage.DriveWatcher(cosmic,()->{});var b=new appeng.me.storage.DriveWatcher(nativeCell,()->{});
            network.mount(0,first?a:b);network.mount(0,first?b:a);
            check(h,network.getAvailableStacks().get(key)==Long.MAX_VALUE,"Mixed count saturates in either order");
            check(h,network.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,SOURCE)==Long.MAX_VALUE,"Network simulate exact");
            var parent=new appeng.me.storage.NetworkStorage();
            parent.mount(0,network);parent.mount(0,new appeng.me.storage.DriveWatcher(nativeCell,()->{}));
            check(h,parent.getAvailableStacks().get(key)==Long.MAX_VALUE,"Nested subnet cosmic listing cannot overflow parent");
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicMalformedDataPreservedAndSealed(GameTestHelper h){
        var root=new CompoundTag();root.putInt("Version",98);root.putString("UnknownPayload","keep me");
        var ledger=CosmicLedger.FACTORY.deserializer().apply(root,h.getLevel().registryAccess());
        check(h,ledger.save(new CompoundTag(),h.getLevel().registryAccess()).equals(root),"Unknown schema preserved");
        var s=disk();var id=UUID.randomUUID();var data=new CompoundTag();data.putUUID("Id",id);
        CustomData.update(DataComponents.CUSTOM_DATA,s,tag->tag.put(CosmicCellInventory.DATA,data));
        h.getLevel().getServer().overworld().getDataStorage().set("ae2ts_cosmic_"+id.toString().replace("-",""),ledger);
        check(h,cell(s).insert(AEItemKey.of(Items.DIAMOND),3,Actionable.MODULATE,SOURCE)==0,"Unknown schema cannot swallow input");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void cosmicCopiedReferencesCannotDuplicateActualStock(GameTestHelper h){
        var s=disk();var key=AEItemKey.of(Items.EMERALD);cell(s).insert(key,300,Actionable.MODULATE,SOURCE);
        var copy=s.copy();var network=new appeng.me.storage.NetworkStorage();
        network.mount(0,new appeng.me.storage.DriveWatcher(cell(s),()->{}));
        network.mount(0,new appeng.me.storage.DriveWatcher(cell(copy),()->{}));
        check(h,network.getAvailableStacks().get(key)==300,"Copied UUID is one ledger, listing deduplicated");
        check(h,network.extract(key,600,Actionable.MODULATE,SOURCE)==300,"Copied references cannot duplicate material");
        cell(copy).refreshSummary();check(h,CosmicCellItem.exactTooltip(copy).equals("0"),"Stale item summary refreshes");
        var normal=new KeyCounter();normal.add(key,Long.MAX_VALUE);normal.add(key,1);
        check(h,normal.get(key)==Long.MIN_VALUE,"Scope cleared; unrelated counters keep original semantics");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=300)
    public static void cosmicManyTypesAndDiskFilePersistence(GameTestHelper h){
        var s=disk();var c=cell(s);var expected=new HashMap<AEKey,Long>();
        int index=0;long before=System.nanoTime();
        for(var item:net.minecraft.core.registries.BuiltInRegistries.ITEM){
            if(item==Items.AIR||item instanceof CosmicCellItem||index>=1500)continue;
            var key=AEItemKey.of(item);if(appeng.api.storage.StorageCells.isCellHandled(key.getReadOnlyStack()))continue;
            long count=++index;
            check(h,c.insert(key,count,Actionable.MODULATE,SOURCE)==count,"Distinct item storage "+index);
            expected.put(key,count);
        }
        check(h,c.types()==expected.size()&&expected.size()>=1000,"At least 1000 distinct resource types");
        long stored=System.nanoTime();
        var id=CosmicCellInventory.metadata(s).getUUID("Id");String name="ae2ts_cosmic_"+id.toString().replace("-","");
        var storage=h.getLevel().getServer().overworld().getDataStorage();
        var ledger=storage.get(CosmicLedger.FACTORY,name);
        var saved=ledger.save(new CompoundTag(),h.getLevel().registryAccess());
        try {
            var bytes=new java.io.ByteArrayOutputStream();
            try(var out=new java.io.DataOutputStream(bytes)){net.minecraft.nbt.NbtIo.write(saved,out);}
            CompoundTag disk;
            try(var in=new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray()))){disk=net.minecraft.nbt.NbtIo.read(in,net.minecraft.nbt.NbtAccounter.unlimitedHeap());}
            storage.set(name,CosmicLedger.FACTORY.deserializer().apply(disk,h.getLevel().registryAccess()));
            check(h,c.types()==expected.size(),"Serialized NBT reload all types");
        }catch(java.io.IOException ex){throw new RuntimeException(ex);}
        var available=new KeyCounter();c.getAvailableStacks(available);
        for(var e:expected.entrySet()){
            check(h,available.get(e.getKey())==e.getValue(),"Full listing exact "+e.getKey()+" expected="+e.getValue()+" actual="+available.get(e.getKey()));
            check(h,c.extract(e.getKey(),Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==e.getValue(),"All distinct types recovered");
        }
        check(h,c.exactTotal().signum()==0&&c.types()==0,"Many types empty without loss");
        System.out.println("COSMIC_TYPES "+expected.size()+" insertNs="+(stored-before)+" roundtripExtractNs="+(System.nanoTime()-stored));h.succeed();
    }
}
