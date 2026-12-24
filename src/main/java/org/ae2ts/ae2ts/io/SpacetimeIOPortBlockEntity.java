package org.ae2ts.ae2ts.io;

import appeng.blockentity.storage.IOPortBlockEntity;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import appeng.api.config.*;
import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.*;
import appeng.api.stacks.*;
import appeng.api.storage.*;
import appeng.core.definitions.AEItems;
import appeng.me.helpers.MachineSource;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class SpacetimeIOPortBlockEntity extends IOPortBlockEntity {
    public static final int FILTER_SLOTS=4;
    private final AppEngInternalInventory filters=new AppEngInternalInventory(this,FILTER_SLOTS,1);
    private boolean blacklist=true;
    private double energyCredit;
    private final KeyCounter recoverable=new KeyCounter();
    private long budgetTick=Long.MIN_VALUE,remaining;
    public AppEngInternalInventory filters(){return filters;}
    public boolean blacklist(){return blacklist;}
    public void setBlacklist(boolean value){blacklist=value;saveChanges();wake();}
    public long transferRate(){int cards=getUpgrades().getInstalledUpgrades(AEItems.SPEED_CARD);return cards==0?1_000_000L:525_000_000L*cards;}
    public boolean allows(AEKey key){
        boolean found=false;
        for(var stack:filters)if(key.equals(AEItemKey.of(stack))){found=true;break;}
        return blacklist?!found:found;
    }
    private void wake(){getMainNode().ifPresent((grid,node)->grid.getTickManager().wakeDevice(node));}
    @Override public void onChangeInventory(AppEngInternalInventory inv,int slot){super.onChangeInventory(inv,slot);if(inv==filters){saveChanges();wake();}}
    @Override public void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);filters.writeToNBT(tag,"ioFilters",registries);tag.putBoolean("ioBlacklist",blacklist);tag.putDouble("ioEnergyCredit",energyCredit);
        var recovery=new net.minecraft.nbt.ListTag();for(var entry:recoverable)recovery.add(GenericStack.writeTag(registries,new GenericStack(entry.getKey(),entry.getLongValue())));tag.put("ioRecovery",recovery);
    }
    @Override public void loadTag(CompoundTag tag,HolderLookup.Provider registries){
        super.loadTag(tag,registries);filters.readFromNBT(tag,"ioFilters",registries);blacklist=!tag.contains("ioBlacklist")||tag.getBoolean("ioBlacklist");
        double credit=tag.getDouble("ioEnergyCredit");energyCredit=Double.isFinite(credit)?Math.clamp(credit,0,2_100_000_000d):0;
        recoverable.reset();for(var entry:tag.getList("ioRecovery",10)){var stack=GenericStack.readTag(registries,(CompoundTag)entry);if(stack!=null&&stack.amount()>0)recoverable.add(stack.what(),stack.amount());}
    }
    @Override public TickingRequest getTickingRequest(IGridNode node){return new TickingRequest(1,1,recoverable.isEmpty()&&getInternalInventory().getSubInventory(0,6).isEmpty());}
    @Override public TickRateModulation tickingRequest(IGridNode node,int elapsed){
        if(level==null||!getMainNode().isActive())return TickRateModulation.IDLE;
        if(getUpgrades().isInstalled(AEItems.REDSTONE_CARD)){
            var mode=getConfigManager().getSetting(Settings.REDSTONE_CONTROLLED);boolean high=level.getBestNeighborSignal(worldPosition)>0;
            if(mode!=RedstoneMode.IGNORE&&(mode==RedstoneMode.HIGH_SIGNAL)!=high)return TickRateModulation.IDLE;
        }
        long tick=level.getGameTime();if(budgetTick!=tick){budgetTick=tick;remaining=transferRate();}
        var grid=getMainNode().getGrid();if(grid==null)return TickRateModulation.IDLE;
        if(!recoverable.isEmpty()){
            var returned=new KeyCounter();for(var entry:recoverable){long n=grid.getStorageService().getInventory().insert(entry.getKey(),entry.getLongValue(),Actionable.MODULATE,new MachineSource(this));if(n>0)returned.add(entry.getKey(),n);}
            for(var entry:returned)recoverable.remove(entry.getKey(),entry.getLongValue());saveChanges();if(!recoverable.isEmpty())return TickRateModulation.IDLE;
        }
        var cells=getInternalInventory();boolean any=false;
        for(int slot=0;slot<6;slot++){
            var cell=StorageCells.getCellInventory(cells.getStackInSlot(slot),null);
            if(cell==null){moveCompleted(slot);continue;}
            boolean empty=getConfigManager().getSetting(Settings.OPERATION_MODE)==OperationMode.EMPTY;
            MEStorage network=grid.getStorageService().getInventory(),source=empty?cell:network,target=empty?network:cell;
            var contents=source.getAvailableStacks();
            var action=new MachineSource(this);
            for(var entry:contents){
                if(remaining<=0)break;
                var key=entry.getKey();if(!allows(key)||entry.getLongValue()<=0)continue;
                long unit=key.getAmountPerOperation();
                long amount=Math.min(entry.getLongValue(),Math.multiplyExact(remaining,unit));
                amount=Math.min(amount,source.extract(key,amount,Actionable.SIMULATE,action));
                amount=Math.min(amount,target.insert(key,amount,Actionable.SIMULATE,action));
                if(amount<=0)continue;
                double need=(double)amount/unit;
                double available=grid.getEnergyService().extractAEPower(Math.max(0,need-energyCredit),Actionable.SIMULATE,PowerMultiplier.ONE)+energyCredit;
                amount=Math.min(amount,(long)Math.floor(available*unit));if(amount<=0)continue;
                need=(double)amount/unit;
                energyCredit+=grid.getEnergyService().extractAEPower(Math.max(0,need-energyCredit),Actionable.MODULATE,PowerMultiplier.ONE);
                amount=Math.min(amount,(long)Math.floor(energyCredit*unit));if(amount<=0){saveChanges();continue;}
                long taken=source.extract(key,amount,Actionable.MODULATE,action);
                long inserted=target.insert(key,taken,Actionable.MODULATE,action);
                if(inserted<taken){
                    // Both stores were simulated first; return any unused extraction to its origin.
                    long returned=source.insert(key,taken-inserted,Actionable.MODULATE,action);
                    if(returned<taken-inserted)recoverable.add(key,taken-inserted-returned);
                }
                energyCredit=Math.max(0,energyCredit-(double)inserted/unit);
                remaining-=Math.min(remaining,(inserted+unit-1)/unit);any|=inserted>0;saveChanges();
            }
            if(remaining>0&&matchesFullnessMode(cell))moveCompleted(slot);
        }
        return any?TickRateModulation.URGENT:TickRateModulation.IDLE;
    }
    private void moveCompleted(int slot){
        var cells=getInternalInventory();var stack=cells.getStackInSlot(slot);
        if(!stack.isEmpty()&&cells.getSubInventory(6,12).addItems(stack).isEmpty())cells.setItemDirect(slot,ItemStack.EMPTY);
    }
    @Override public void addAdditionalDrops(net.minecraft.world.level.Level level,BlockPos pos,java.util.List<ItemStack> drops){
        super.addAdditionalDrops(level,pos,drops);for(var entry:recoverable)entry.getKey().addDrops(entry.getLongValue(),drops,level,pos);
    }
    @Override public void clearContent(){super.clearContent();filters.clear();recoverable.reset();energyCredit=0;}
    public SpacetimeIOPortBlockEntity(BlockPos pos,BlockState state){this(SpacetimeIOPortRegistration.ENTITY.get(),pos,state);}
    public SpacetimeIOPortBlockEntity(BlockEntityType<?> type,BlockPos pos,BlockState state){
        super(type,pos,state);
        getMainNode().setFlags().setExposedOnSides(EnumSet.allOf(Direction.class));
    }
}
