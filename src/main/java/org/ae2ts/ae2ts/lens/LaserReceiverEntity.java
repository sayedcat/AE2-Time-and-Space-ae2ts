package org.ae2ts.ae2ts.lens;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Transient incoming light and the active conveyor exposure. */
public final class LaserReceiverEntity extends PrismBlockEntity {
 private SpectrumNetwork.Combined received;
 public int processingStep,processingColor,processingProgress,processingDuration;
 public long processingUntil;
 public void waitForLight(int step,int duration){
  if(processingStep==step&&processingDuration==duration&&processingProgress==0)return;
  processingStep=step;processingDuration=duration;processingProgress=0;processingUntil=0;
  if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
 }
 public void processing(int step,int color,int progress,int duration){processingStep=step;processingColor=color;processingProgress=progress;processingDuration=duration;processingUntil=level.getGameTime()+2;if(progress==1||progress%5==0)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}
 public LaserReceiverEntity(BlockPos p,BlockState s){super(LensRegistration.LASER_ENTITY.get(),p,s);}
 public SpectrumNetwork.Combined received(){return received;}
 public void received(SpectrumNetwork.Combined value){
  if(java.util.Objects.equals(received,value))return;
  received=value;
  if(value==null){processingProgress=0;processingUntil=0;}
  if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
 }
 @Override public CompoundTag getUpdateTag(HolderLookup.Provider r){var tag=super.getUpdateTag(r);tag.putInt("ProcessingStep",processingStep);tag.putInt("ProcessingColor",processingColor);tag.putInt("ProcessingProgress",processingProgress);tag.putInt("ProcessingDuration",processingDuration);tag.putLong("ProcessingUntil",processingUntil+5);if(received!=null){tag.putInt("ReceivedColor",received.color());tag.putInt("ReceivedStrength",received.strength());}return tag;}
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider r){super.loadAdditional(tag,r);processingStep=tag.getInt("ProcessingStep");processingColor=tag.getInt("ProcessingColor");processingProgress=tag.getInt("ProcessingProgress");processingDuration=tag.getInt("ProcessingDuration");processingUntil=tag.getLong("ProcessingUntil");received=tag.contains("ReceivedColor")?new SpectrumNetwork.Combined(tag.getInt("ReceivedColor"),tag.getInt("ReceivedStrength")):null;}
}
