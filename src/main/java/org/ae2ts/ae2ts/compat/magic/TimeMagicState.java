package org.ae2ts.ae2ts.compat.magic;

import appeng.api.networking.*;
import appeng.api.config.LockCraftingMode;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.patternprovider.PatternProviderLogic;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor;
import java.util.*;

public final class TimeMagicState {
    public final TimeMagicHost host;
    public boolean infiltrated;
    private int tier;
    private IManagedGridNode managed;
    private Logic logic;
    public String status="";
    public boolean task,completed;
    public String recipe="";
    public final ArrayList<ItemStack> pending=new ArrayList<>();
    public final ArrayList<ItemStack> held=new ArrayList<>();
    public final ArrayList<BlockPos> members=new ArrayList<>();
    public TimeMagicState(TimeMagicHost host){this.host=host;}
    public boolean installed(){return tier>0;}
    public int capacity(){return tier==2?72:36;}
    public Item providerItem(){return (tier==2?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).get();}
    public IGridNode node(){return managed==null?null:managed.getNode();}
    public Logic logic(){
        if(logic==null){
            managed=GridHelper.createManagedNode(host,new IGridNodeListener<TimeMagicHost>(){
                @Override public void onSaveChanges(TimeMagicHost h,IGridNode n){h.saveChanges();}
                @Override public void onStateChanged(TimeMagicHost h,IGridNode n,State state){if(logic!=null)logic.onMainNodeStateChanged();}
            }).setInWorldNode(true).setExposedOnSides(EnumSet.allOf(Direction.class)).setIdlePowerUsage(1).setVisualRepresentation(providerItem());
            logic=new Logic();
        }
        return logic;
    }
    public void install(ItemStack stack,net.minecraft.world.entity.player.Player player){
        tier=stack.is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get())?2:1;
        logic();managed.setOwningPlayer(player);
        // AE exported patterns are configuration templates. Restore them using native
        // blank-pattern payment rather than turning saved settings into free items.
        logic.importSettings(stack.getComponents(),player);
        if(!player.isCreative())stack.shrink(1);
        changed();tick();
    }
    public void changed(){host.saveChanges();var be=host.getBlockEntity();if(be.getLevel()!=null)be.getLevel().sendBlockUpdated(be.getBlockPos(),be.getBlockState(),be.getBlockState(),3);}
    public void tick(){
        var be=host.getBlockEntity();if(be.getLevel()==null||be.getLevel().isClientSide||!installed())return;
        logic();if(!managed.isReady()){managed.create(be.getLevel(),be.getBlockPos());logic.updatePatterns();be.getLevel().invalidateCapabilities(be.getBlockPos());}
    }
    public void destroy(){if(managed!=null)managed.destroy();}
    public void drops(){
        var be=host.getBlockEntity();if(be.getLevel()==null||be.getLevel().isClientSide||!installed())return;
        task=false;
        var drops=new ArrayList<ItemStack>();drops.addAll(pending);pending.clear();drops.add(providerItem().getDefaultInstance());logic().addDrops(drops);
        logic.clearContent();tier=0;
        appeng.util.Platform.spawnDrops(be.getLevel(),be.getBlockPos(),drops);
    }
    public void write(CompoundTag tag,HolderLookup.Provider registries,boolean packet){
        var data=new CompoundTag();data.putBoolean("Infiltrated",infiltrated);data.putInt("Tier",tier);data.putString("Status",status);
        var pendingTags=new ListTag();for(var stack:pending)pendingTags.add(stack.saveOptional(registries));data.put("Pending",pendingTags);
        data.putBoolean("Task",task);data.putBoolean("Completed",completed);data.putString("Recipe",recipe);var heldTags=new ListTag();for(var stack:held)heldTags.add(stack.saveOptional(registries));data.put("Held",heldTags);data.putLongArray("Members",members.stream().mapToLong(BlockPos::asLong).toArray());
        if(installed()&&!packet){logic().writeToNBT(data,registries);var n=new CompoundTag();managed.saveToNBT(n);data.put("Node",n);}
        tag.put("Ae2tsTimeMagic",data);
    }
    public void read(CompoundTag tag,HolderLookup.Provider registries,boolean packet){
        if(!tag.contains("Ae2tsTimeMagic"))return;
        var data=tag.getCompound("Ae2tsTimeMagic");infiltrated=data.getBoolean("Infiltrated");int oldTier=tier;tier=Math.clamp(data.getInt("Tier"),0,2);status=data.getString("Status");
        // The client may reuse a native block entity at the same position. Its
        // old 36-slot logic must not survive a new 72-slot provider packet.
        if(packet&&oldTier!=tier&&logic!=null){managed.destroy();managed=null;logic=null;}
        pending.clear();for(var entry:data.getList("Pending",Tag.TAG_COMPOUND))pending.add(ItemStack.parseOptional(registries,(CompoundTag)entry));
        task=data.getBoolean("Task");completed=data.getBoolean("Completed");recipe=data.getString("Recipe");held.clear();for(var entry:data.getList("Held",Tag.TAG_COMPOUND))held.add(ItemStack.parseOptional(registries,(CompoundTag)entry));members.clear();for(long pos:data.getLongArray("Members"))members.add(BlockPos.of(pos));
        if(installed()&&!packet){logic().readFromNBT(data,registries);managed.loadFromNBT(data.getCompound("Node"));}
    }
    public final class Logic extends PatternProviderLogic {
        Logic(){super(managed,host,capacity());}
        @Override public boolean pushPattern(IPatternDetails pattern,KeyCounter[] inputs){
            if(!installed()||!managed.isActive()||!getAvailablePatterns().contains(pattern)||getCraftingLockedReason()!=LockCraftingMode.NONE)return false;
            if(task)return false;
            if(!TimeMagicNative.dispatch(host,pattern,inputs))return false;
            ((PatternProviderLogicAccessor)(Object)this).ae2ts$onPushPatternSuccess(pattern);return true;
        }
        @Override public boolean isBusy(){return installed()&&task;}
    }
}
