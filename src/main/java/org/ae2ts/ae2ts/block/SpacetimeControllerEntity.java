package org.ae2ts.ae2ts.block;
import appeng.api.config.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
public final class SpacetimeControllerEntity extends appeng.blockentity.networking.ControllerBlockEntity {
 public static final int FE_CAPACITY=16_000_000;
 private int fe;private boolean fallback;
 public SpacetimeControllerEntity(BlockPos p,BlockState s){super(SpacetimeControllerRegistration.ENTITY.get(),p,s);setInternalMaxPower(32_000_000);}
 public boolean fallback(){return fallback;}
 public void fallback(boolean value){fallback=value;}
 private final IEnergyStorage input=new IEnergyStorage(){
  public int receiveEnergy(int amount,boolean simulate){if(fallback||amount<=0)return 0;int accepted=Math.min(amount,FE_CAPACITY-fe);if(!simulate&&accepted>0){fe+=accepted;setChanged();}return accepted;}
  public int extractEnergy(int amount,boolean simulate){return 0;}
  public int getEnergyStored(){return fe;}public int getMaxEnergyStored(){return FE_CAPACITY;}
  public boolean canExtract(){return false;}public boolean canReceive(){return !fallback;}
 };
 @Override public IEnergyStorage getEnergyStorage(Direction side){return input;}
 public void tick(){
  if(fallback||fe<=0)return;
  double per=PowerUnit.FE.convertTo(PowerUnit.AE,1);
  if(!Double.isFinite(per)||per<=0)return;
  int count=(int)Math.min(fe,Math.floor(Math.max(0,getInternalMaxPower()-getInternalCurrentPower())/per));
  if(count>0){double offered=count*per;setInternalCurrentPower(getInternalCurrentPower()+offered);fe-=count;setChanged();}
 }
 @Override public void saveAdditional(CompoundTag tag,HolderLookup.Provider r){super.saveAdditional(tag,r);tag.putInt("SpacetimeFE",fe);}
 @Override public void loadTag(CompoundTag tag,HolderLookup.Provider r){super.loadTag(tag,r);fe=Math.clamp(tag.getInt("SpacetimeFE"),0,FE_CAPACITY);}
}
