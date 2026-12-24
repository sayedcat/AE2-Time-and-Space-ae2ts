from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/block')
(p/'SpacetimeControllerBlock.java').write_text('''package org.ae2ts.ae2ts.block;
public final class SpacetimeControllerBlock extends appeng.block.networking.ControllerBlock {}
''')
(p/'SpacetimeControllerEntity.java').write_text('''package org.ae2ts.ae2ts.block;
import appeng.api.config.*;
import appeng.api.networking.GridFlags;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
public final class SpacetimeControllerEntity extends appeng.blockentity.networking.ControllerBlockEntity {
 public static final int FE_CAPACITY=16_000_000;
 private int fe;private boolean fallback;
 public SpacetimeControllerEntity(BlockPos p,BlockState s){super(SpacetimeControllerRegistration.ENTITY.get(),p,s);setInternalMaxPower(32_000_000);}
 public boolean fallback(){return fallback;}
 public void fallback(boolean value){if(fallback==value)return;fallback=value;getMainNode().setFlags(value?new GridFlags[]{GridFlags.DENSE_CAPACITY}:new GridFlags[]{GridFlags.CANNOT_CARRY,GridFlags.DENSE_CAPACITY});}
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
  if(count>0){double offered=count*per;double rejected=injectAEPower(offered,Actionable.MODULATE);if(rejected==0){fe-=count;setChanged();}else if(rejected>0){throw new IllegalStateException("Unexpected partial local energy insertion");}}
 }
 @Override public void saveAdditional(CompoundTag tag,HolderLookup.Provider r){super.saveAdditional(tag,r);tag.putInt("SpacetimeFE",fe);}
 @Override public void loadTag(CompoundTag tag,HolderLookup.Provider r){super.loadTag(tag,r);fe=Math.clamp(tag.getInt("SpacetimeFE"),0,FE_CAPACITY);}
}
''')
(p/'SpacetimeControllerRegistration.java').write_text('''package org.ae2ts.ae2ts.block;
import org.ae2ts.ae2ts.Ae2ts;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.*;
public final class SpacetimeControllerRegistration {
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
 public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<appeng.blockentity.networking.ControllerBlockEntity>> ENTITY=TYPES.register("spacetime_controller",()->{
  var type=BlockEntityType.Builder.<appeng.blockentity.networking.ControllerBlockEntity>of(SpacetimeControllerEntity::new,Ae2ts.SPACETIME_CONTROLLER.get()).build(null);
  Ae2ts.SPACETIME_CONTROLLER.get().setBlockEntity(appeng.blockentity.networking.ControllerBlockEntity.class,type,null,(l,p,s,be)->((SpacetimeControllerEntity)be).tick());
  appeng.blockentity.AEBaseBlockEntity.registerBlockEntityItem(type,Ae2ts.SPACETIME_CONTROLLER_ITEM.get());return type;
 });
 public static void register(net.neoforged.bus.api.IEventBus bus){TYPES.register(bus);bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->{
  e.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be);
  e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,ENTITY.get(),(be,side)->be.getEnergyStorage(side));
 });}
}
''')
p=Path('src/main/java/org/ae2ts/ae2ts/Ae2ts.java');s=p.read_text();a=s.index('    public static final DeferredBlock<Block> SPACETIME_CONTROLLER');b=s.index('    public static final DeferredItem<BlockItem> SPACETIME_CONTROLLER_ITEM',a);s=s[:a]+'''    public static final DeferredBlock<org.ae2ts.ae2ts.block.SpacetimeControllerBlock> SPACETIME_CONTROLLER = BLOCKS.register("spacetime_controller",org.ae2ts.ae2ts.block.SpacetimeControllerBlock::new);
'''+s[b:];s=s.replace('org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.register(modEventBus);','org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.register(modEventBus);\n        org.ae2ts.ae2ts.block.SpacetimeControllerRegistration.register(modEventBus);');p.write_text(s)
