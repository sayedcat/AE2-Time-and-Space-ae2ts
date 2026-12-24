package org.ae2ts.ae2ts.compat.create;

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

public final class TimeCrafterState {
    public final TimeCrafterHost host;
    public boolean infiltrated;
    private int tier;
    private IManagedGridNode managed;
    private Logic logic;
    public String status="";
    public final TimeCrafterTask task=new TimeCrafterTask(this);
    public TimeCrafterState(TimeCrafterHost host){this.host=host;}
    public boolean installed(){return tier>0;}
    public int capacity(){return tier==2?72:36;}
    public Item providerItem(){return (tier==2?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).get();}
    public IGridNode node(){return managed==null?null:managed.getNode();}
    public Logic logic(){
        if(logic==null){
            managed=GridHelper.createManagedNode(host,new IGridNodeListener<TimeCrafterHost>(){
                @Override public void onSaveChanges(TimeCrafterHost h,IGridNode n){h.saveChanges();}
                @Override public void onStateChanged(TimeCrafterHost h,IGridNode n,State state){if(logic!=null)logic.onMainNodeStateChanged();}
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
    public void changed(){host.saveChanges();CreateCrafterAccess.send(host.getBlockEntity());}
    public void tick(){
        var be=host.getBlockEntity();if(be.getLevel()==null||be.getLevel().isClientSide||!installed())return;
        logic();if(!managed.isReady()){managed.create(be.getLevel(),be.getBlockPos());logic.updatePatterns();be.getLevel().invalidateCapabilities(be.getBlockPos());}
        if(be.getLevel().getGameTime()%20==0){
            String next="";
            var grid=CreateCrafterAccess.chain(host);
            for(var pattern:logic.getAvailablePatterns()){
                var result=CreateCrafterAccess.plan(host,pattern,CreateCrafterAccess.templateInputs(pattern),grid);
                if(!result.status().isEmpty()){next=result.status();break;}
            }
            if(!next.equals(status)){status=next;changed();}
        }
    }
    public void destroy(){if(managed!=null)managed.destroy();}
    public void drops(){
        var be=host.getBlockEntity();if(be.getLevel()==null||be.getLevel().isClientSide||!installed())return;
        task.finish();
        var drops=new ArrayList<ItemStack>();drops.add(providerItem().getDefaultInstance());logic().addDrops(drops);
        logic.clearContent();tier=0;
        appeng.util.Platform.spawnDrops(be.getLevel(),be.getBlockPos(),drops);
    }
    public void write(CompoundTag tag,HolderLookup.Provider registries,boolean packet){
        var data=new CompoundTag();data.putBoolean("Infiltrated",infiltrated);data.putInt("Tier",tier);data.putString("Status",status);
        task.write(data);
        if(installed()&&!packet){logic().writeToNBT(data,registries);var n=new CompoundTag();managed.saveToNBT(n);data.put("Node",n);}
        tag.put("Ae2tsTimeCrafter",data);
    }
    public void read(CompoundTag tag,HolderLookup.Provider registries,boolean packet){
        var data=tag.getCompound("Ae2tsTimeCrafter");infiltrated=data.getBoolean("Infiltrated");tier=Math.clamp(data.getInt("Tier"),0,2);status=data.getString("Status");
        task.read(data);
        if(installed()&&!packet){logic().readFromNBT(data,registries);managed.loadFromNBT(data.getCompound("Node"));}
    }
    public final class Logic extends PatternProviderLogic {
        Logic(){super(managed,host,capacity());}
        @Override public boolean pushPattern(IPatternDetails pattern,KeyCounter[] inputs){
            if(!installed()||!managed.isActive()||!getAvailablePatterns().contains(pattern)||getCraftingLockedReason()!=LockCraftingMode.NONE)return false;
            var plan=CreateCrafterAccess.plan(host,pattern,inputs);status=plan.status();
            if(!plan.ready())return false;
            if(!CreateCrafterAccess.dispatch(host,plan,inputs))return false;
            ((PatternProviderLogicAccessor)(Object)this).ae2ts$onPushPatternSuccess(pattern);return true;
        }
        @Override public boolean isBusy(){return installed()&&(task.assigned()||!CreateCrafterAccess.idle(host.getBlockEntity()));}
    }
}
