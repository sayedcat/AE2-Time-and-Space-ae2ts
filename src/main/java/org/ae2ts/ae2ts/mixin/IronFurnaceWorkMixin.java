package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.vector.work.WorkTimeCollection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="ironfurnaces.tileentity.furnaces.BlockIronFurnaceTileBase",remap=false)
public abstract class IronFurnaceWorkMixin {
 @WrapOperation(method="tick",at=@At(value="FIELD",target="Lironfurnaces/tileentity/furnaces/BlockIronFurnaceTileBase;cookTime:I",opcode=181))
 private static void progress(@Coerce Object furnace,int value,Operation<Void> original){
  int old=org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.number(furnace,"cookTime",-1);
  original.call(furnace,value);
  if(old>=0&&value==old+1)WorkTimeCollection.progressed((BlockEntity)furnace,1);
 }
 @Redirect(method="tick",at=@At(value="FIELD",target="Lironfurnaces/tileentity/furnaces/BlockIronFurnaceTileBase;factoryCookTime:[I",opcode=180,args="array=set"))
 private static void factoryProgress(int[] progress,int slot,int value,Level level,BlockPos pos,BlockState state,@Coerce Object furnace){
  int old=progress[slot];progress[slot]=value;
  if(old>=0&&value==old+1)WorkTimeCollection.progressed((BlockEntity)furnace,1);
 }
}
