package org.ae2ts.ae2ts.mixin;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemEntity.class)
public abstract class LargeDropMixin implements LargeDrop {
    @Unique private static final EntityDataAccessor<Long> AE2TS_COUNT=SynchedEntityData.defineId(ItemEntity.class,EntityDataSerializers.LONG);
    @Shadow private int age;
    @Shadow private int pickupDelay;
    @Shadow private UUID target;
    @Unique private long ae2ts$reserve;
    @Unique private ItemStack ae2ts$template=ItemStack.EMPTY;
    @Unique private boolean ae2ts$internal;
    @Unique private ItemEntity ae2ts$self(){return (ItemEntity)(Object)this;}
    @Override public int ae2ts$pickupDelay(){return pickupDelay;}
    @Inject(method="defineSynchedData",at=@At("TAIL"))
    private void define(SynchedEntityData.Builder builder,CallbackInfo ci){builder.define(AE2TS_COUNT,0L);}
    @Override public long ae2ts$count(){
        var self=ae2ts$self();
        return self.level().isClientSide?self.getEntityData().get(AE2TS_COUNT):ae2ts$reserve+self.getItem().getCount();
    }
    @Override public void ae2ts$count(long count){
        var self=ae2ts$self();var stack=self.getItem();
        count=Math.max(0,count);
        if(!stack.isEmpty())ae2ts$template=stack.copyWithCount(1);
        if(stack.isEmpty())stack=ae2ts$template;
        int window=(int)Math.min(count,Math.max(1,stack.getMaxStackSize()));
        ae2ts$reserve=count-window;
        ae2ts$internal=true;
        try{self.setItem(window==0?ItemStack.EMPTY:stack.copyWithCount(window));}finally{ae2ts$internal=false;}
        self.getEntityData().set(AE2TS_COUNT,count);
    }
    @Override public boolean ae2ts$consumedWindow(){
        if(ae2ts$reserve>0&&ae2ts$self().getItem().isEmpty()){
            ae2ts$count(ae2ts$reserve);return true;
        }
        return false;
    }
    @Unique private void ae2ts$refresh(){
        if(ae2ts$self().level().isClientSide)return;
        // In-place shrink calls from consumers are reflected by the visible count.
        long count=ae2ts$count();
        if(count==ae2ts$self().getEntityData().get(AE2TS_COUNT)&&!ae2ts$self().getItem().isEmpty())return;
        if(count>0)ae2ts$count(count);
    }
    @Inject(method="setItem",at=@At("HEAD"),cancellable=true)
    private void replace(ItemStack incoming,CallbackInfo ci){
        if(ae2ts$internal||ae2ts$self().level().isClientSide)return;
        var old=ae2ts$self().getItem();
        // Pickup consumers may retain this exact reference across the Pre event.
        // Preserve it for in-place edits and unchanged writebacks, including ordinary piles.
        if(incoming==old&&!incoming.isEmpty()){
            ae2ts$template=incoming.copyWithCount(1);
            ae2ts$self().getEntityData().set(AE2TS_COUNT,ae2ts$count());
            ci.cancel();return;
        }
        if(ae2ts$reserve>0&&(incoming.isEmpty()||ItemStack.isSameItemSameComponents(old,incoming))){
            int left=incoming.getCount();
            // setItem replaces the visible window, leaving the stored reserve intact.
            ae2ts$count(ae2ts$reserve+Math.min((long)left,Long.MAX_VALUE-ae2ts$reserve));ci.cancel();
        }else{ae2ts$reserve=0;if(!incoming.isEmpty())ae2ts$template=incoming.copyWithCount(1);}
    }
    @Inject(method="setItem",at=@At("TAIL"))
    private void sync(ItemStack stack,CallbackInfo ci){if(!ae2ts$internal&&!ae2ts$self().level().isClientSide)ae2ts$count(ae2ts$count());}
    @Inject(method="tick",at=@At("HEAD"))
    private void tick(CallbackInfo ci){ae2ts$refresh();}
    @Inject(method="playerTouch",at=@At("TAIL"))
    private void pickup(net.minecraft.world.entity.player.Player player,CallbackInfo ci){ae2ts$refresh();}
    @Inject(method="isMergable",at=@At("HEAD"),cancellable=true)
    private void mergeable(CallbackInfoReturnable<Boolean> cir){cir.setReturnValue(ae2ts$self().isAlive()&&pickupDelay!=32767&&age!=-32768&&age<6000&&ae2ts$count()<Long.MAX_VALUE);}
    @Inject(method="tryToMerge",at=@At("HEAD"),cancellable=true)
    private void merge(ItemEntity other,CallbackInfo ci){
        ci.cancel();var self=ae2ts$self();
        if(org.ae2ts.ae2ts.block.ConveyorTransport.protectedFromMerge(self)||org.ae2ts.ae2ts.block.ConveyorTransport.protectedFromMerge(other))return;
        if(self==other||!self.isAlive()||!other.isAlive()||!Objects.equals(target,other.getTarget())
                ||!ItemStack.isSameItemSameComponents(self.getItem(),other.getItem()))return;
        var source=(LargeDrop)other;long moved=Math.min(Long.MAX_VALUE-ae2ts$count(),source.ae2ts$count());
        if(moved<=0)return;
        ae2ts$count(ae2ts$count()+moved);source.ae2ts$count(source.ae2ts$count()-moved);
        age=Math.min(age,other.getAge());
        pickupDelay=Math.max(pickupDelay,source.ae2ts$pickupDelay());
        if(source.ae2ts$count()==0)other.discard();
    }
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void save(CompoundTag tag,CallbackInfo ci){tag.putLong("Ae2tsGroundCount",ae2ts$count());}
    @Inject(method="addAdditionalSaveData",at=@At("HEAD"))
    private void prepareSave(CompoundTag tag,CallbackInfo ci){ae2ts$refresh();}
    @Inject(method="copy",at=@At("RETURN"))
    private void copy(CallbackInfoReturnable<ItemEntity> cir){((LargeDrop)cir.getReturnValue()).ae2ts$count(ae2ts$count());}
    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void load(CompoundTag tag,CallbackInfo ci){if(tag.contains("Ae2tsGroundCount")&&!ae2ts$self().getItem().isEmpty())ae2ts$count(tag.getLong("Ae2tsGroundCount"));}
    @Inject(method="readAdditionalSaveData",at=@At("HEAD"))
    private void reset(CompoundTag tag,CallbackInfo ci){ae2ts$reserve=0;}
}
