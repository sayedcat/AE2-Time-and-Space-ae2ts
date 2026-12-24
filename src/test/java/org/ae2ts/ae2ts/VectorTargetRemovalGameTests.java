package org.ae2ts.ae2ts;

import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VectorTargetRemovalGameTests {
    private static final BlockPos HOST=new BlockPos(2,1,1), TARGET=new BlockPos(4,1,1), OTHER=new BlockPos(4,1,3);
    @GameTest(template="empty",timeoutTicks=150) public static void timeRemovesDestroyedTargetLinks(GameTestHelper h){removal(h,0);}
    @GameTest(template="empty",timeoutTicks=150) public static void catchupRemovesDestroyedTargetLinks(GameTestHelper h){removal(h,1);}
    @GameTest(template="empty",timeoutTicks=150) public static void surpassRemovesDestroyedTargetLinks(GameTestHelper h){removal(h,2);}
    private static void removal(GameTestHelper h,int variant){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(HOST,switch(variant){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();});
        h.setBlock(TARGET,Blocks.BARREL);h.setBlock(OTHER,Blocks.STONE);
        h.runAtTickTime(50,()->{
            var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(HOST);var links=host.vectorConnections();
            for(var face:Direction.values())h.assertTrue(links.connect(links.reserve(Direction.EAST),h.absolutePos(TARGET),face),"Every target face connected");
            int kept=links.reserve(Direction.UP);links.connect(kept,h.absolutePos(OTHER),Direction.NORTH);
            int pending=links.reserve(Direction.DOWN);
            var far=new BlockPos(25000000,100,25000000);
            h.assertTrue(!h.getLevel().hasChunkAt(far),"Far chunk starts unloaded");
            int unloaded=links.reserve(Direction.NORTH);links.connect(unloaded,far,Direction.UP);
            h.assertTrue(links.hasVisibleTarget(1)&&links.hasVisibleTarget(kept),"Existing targets visible");
            h.assertTrue(!links.hasVisibleTarget(unloaded),"Unloaded target is not drawn");
            // Offline and rejected links must still be cleaned by the normal block ticker.
            if(variant==1)h.setBlock(1,1,1,Blocks.AIR);
            if(variant==2){for(int i=0;i<4&&links.inputMode()!=VectorResourceMode.REJECT;i++)links.cycleMode(false);}
            h.getLevel().destroyBlock(h.absolutePos(TARGET),false);
            h.assertTrue(!links.hasVisibleTarget(1),"Render guard hides line/arrow/labels as soon as block becomes air");
            h.runAfterDelay(4,()->{
                for(int i=1;i<=6;i++)h.assertTrue(!links.get(i).connected(),"Destroyed target face disconnected: "+i);
                h.assertTrue(links.get(kept).connected()&&!links.get(pending).connected(),"Other target and pending port unchanged");
                h.assertTrue(links.get(unloaded).connected()&&!h.getLevel().hasChunkAt(far),"Unloaded target retained without chunk load");
                h.assertTrue(links.lines().size()==2,"Removed target has no cached line or arrow geometry");
                var saved=new net.minecraft.nbt.CompoundTag();links.save(saved);var copy=new VectorConnections(host);copy.load(saved);
                h.assertTrue(!copy.get(1).connected()&&copy.get(kept).connected()&&copy.get(unloaded).connected(),"Saved links do not resurrect deleted endpoints");
                var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
                try{links.write(wire);copy.read(wire);h.assertTrue(copy.lines().size()==2&&!copy.get(6).connected()&&wire.readableBytes()==0,"Client synchronization clears cached target geometry");}finally{wire.release();}
                h.setBlock(TARGET,Blocks.BARREL);
                h.runAfterDelay(2,()->{
                    h.assertTrue(!links.get(1).connected()&&links.get(kept).number()==kept,"Replacement does not silently reconnect or renumber");
                    h.assertTrue(links.reserve(Direction.WEST)>unloaded,"New port numbering stays monotonic");h.succeed();
                });
            });
        });
    }
}
