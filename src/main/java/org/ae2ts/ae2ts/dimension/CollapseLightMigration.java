package org.ae2ts.ae2ts.dimension;
import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
@EventBusSubscriber(modid="ae2ts")
public final class CollapseLightMigration {
 private static final Map<ServerLevel,Queue<net.minecraft.world.level.ChunkPos>> PENDING=new WeakHashMap<>();
 @SubscribeEvent public static void load(ChunkEvent.Load e){if(e.getLevel() instanceof ServerLevel l&&CollapseRules.inside(l))PENDING.computeIfAbsent(l,k->new ArrayDeque<>()).add(e.getChunk().getPos());}
 @SubscribeEvent public static void tick(LevelTickEvent.Post e){if(!(e.getLevel() instanceof ServerLevel l))return;var queue=PENDING.get(l);if(queue==null)return;
  for(int count=0;count<2&&!queue.isEmpty();count++){var p=queue.remove();if(!l.hasChunk(p.x,p.z))continue;var chunk=l.getChunkSource().getChunkNow(p.x,p.z);if(chunk==null)continue;
   chunk.findBlockLightSources((pos,state)->l.getChunkSource().getLightEngine().checkBlock(pos));
  }
 }
 private CollapseLightMigration(){}
}
