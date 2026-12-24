package org.ae2ts.ae2ts.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid="ae2ts")
public final class EdenSanctuary {
 /** Only actual saved Eden pieces count; never force-load a chunk or bless an ungenerated prediction. */
 public static boolean contains(Level level,BlockPos pos,int margin){
  if(!(level instanceof ServerLevel server)||!level.dimension().equals(Level.OVERWORLD))return false;
  int radius=(margin+15)/16;
  for(int dx=-radius;dx<=radius;dx++)for(int dz=-radius;dz<=radius;dz++){
   var chunk=server.getChunkSource().getChunkNow((pos.getX()>>4)+dx,(pos.getZ()>>4)+dz);
   if(chunk==null)continue;
   for(var start:chunk.getAllStarts().values())if(start.isValid()&&start.getStructure() instanceof EdenStructure){
    var b=start.getBoundingBox();
    if(pos.getX()>=b.minX()-margin&&pos.getX()<=b.maxX()+margin&&pos.getZ()>=b.minZ()-margin&&pos.getZ()<=b.maxZ()+margin
     &&pos.getY()>=b.minY()-margin&&pos.getY()<=b.maxY()+margin)return true;
   }
  }return false;
 }
 @SubscribeEvent public static void player(PlayerTickEvent.Post e){
  if(e.getEntity() instanceof ServerPlayer p&&p.tickCount%20==0&&contains(p.level(),p.blockPosition(),0)){
   p.addEffect(new MobEffectInstance(MobEffects.SATURATION,12000,0,true,false,true));
   p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,12000,2,true,false,true));
   p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,12000,0,true,false,true));
  }
 }
 private EdenSanctuary(){}
}
