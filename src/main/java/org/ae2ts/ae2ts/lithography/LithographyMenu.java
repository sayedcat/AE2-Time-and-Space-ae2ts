package org.ae2ts.ae2ts.lithography;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.*;

public final class LithographyMenu extends AbstractContainerMenu {
 private final LithographyInputEntity input;private final BlockPos clicked;
 private final DataSlot siliconPresent;
 private static final int FIELD_COUNT=25;
 private final ContainerData cutting;
 public LithographyMenu(int id,Inventory inv,RegistryFriendlyByteBuf buf){this(id,inv,inv.player.level().getBlockEntity(buf.readBlockPos()) instanceof LithographyInputEntity be?be:null,buf.readBlockPos());}
 public LithographyMenu(int id,Inventory inv,LithographyInputEntity input,BlockPos clicked){
  super(LithographyRegistration.MENU.get(),id);this.input=input;this.clicked=clicked.immutable();
  siliconPresent=inv.player.level().isClientSide?DataSlot.standalone():new DataSlot(){
   @Override public int get(){return input!=null&&!input.displayed().isEmpty()?1:0;}
   @Override public void set(int value){}
  };
  addDataSlot(siliconPresent);
  cutting=inv.player.level().isClientSide?new SimpleContainerData(FIELD_COUNT):new ContainerData(){
   public int getCount(){return FIELD_COUNT;}
   public int get(int i){if(input==null)return 0;if(i<16)return input.cutRow(i);return switch(i){case 16->input.row();case 17->input.column();case 18->input.progress();case 19->input.running()?1:0;case 20->input.hasCutPower()?1:0;
    case 21->input.rotors();case 22->input.automatic()?1:0;
    case 23->input.rotorStep()+1;case 24->input.pendingExport().isEmpty()?0:1;default->0;};}
   public void set(int i,int v){}
  };addDataSlots(cutting);
 }
 public boolean cut(int x,int y){return (cutting.get(y)&(1<<x))!=0;}
 public int row(){return cutting.get(16);}public int column(){return cutting.get(17);}public int progress(){return cutting.get(18);}public boolean running(){return cutting.get(19)!=0;}
 public int rotors(){return cutting.get(21);}
 public boolean automatic(){return cutting.get(22)!=0;}
 public int rotorStep(){return cutting.get(23)-1;}
 public boolean blocked(){return cutting.get(24)!=0;}
 public boolean powered(){return cutting.get(20)!=0;}
 @Override public boolean clickMenuButton(Player p,int id){if(input==null||p.level().isClientSide||!stillValid(p))return false;boolean changed=input.control(id);broadcastChanges();return changed;}
 public boolean hasSilicon(){return siliconPresent.get()!=0;}
 @Override public boolean stillValid(Player p){
  if(input==null||input.isRemoved()||!p.mayBuild()||p.isSpectator()||p.level()!=input.getLevel()||p.distanceToSqr(clicked.getCenter())>64)return false;
  var formed=LithographyStructure.find(p.level(),input.getBlockPos());return formed!=null&&formed.contains(clicked);
 }
 @Override public ItemStack quickMoveStack(Player p,int index){return ItemStack.EMPTY;}
}
