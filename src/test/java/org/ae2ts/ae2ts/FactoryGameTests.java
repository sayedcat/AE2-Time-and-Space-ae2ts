package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.provider.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FactoryGameTests {
    private static FactoryBlockEntity build(GameTestHelper h,Direction direction){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(7,3,7));
        for(var cell:FactoryStructure.cells())level.setBlock(cell.at(pos,direction),cell.block().defaultBlockState(),3);
        level.setBlock(pos,SpacetimeFactoryNucleusRegistration.BLOCK.get().defaultBlockState().setValue(SpacetimeFactoryNucleusBlock.FACING,direction),3);
        var be=(FactoryBlockEntity)level.getBlockEntity(pos);be.invalidate();return be;
    }
    @GameTest(template="empty",batch="factory_blueprint",timeoutTicks=60)
    public static void blueprintAllOrientationsAndEveryCellRequired(GameTestHelper h){
        var counts=FactoryStructure.materials();
        h.assertTrue(FactoryStructure.cells().size()==343,"Complete7 cubed blueprint");
        h.assertTrue(counts.get(ConstraintCubeRegistration.TIME.get())==82&&counts.get(PolishedCrystalRegistration.GLASS_BLOCK.get())==52
                &&counts.values().stream().mapToInt(Integer::intValue).sum()==235
                &&counts.get(Ae2ts.TIME_CRYSTAL_BLOCK.get())==25&&counts.get(LuxCrystalBlockRegistration.BLOCK.get())==20,"Exact materials and alternating pillars");
        for(var direction:Direction.Plane.HORIZONTAL){
            var factory=build(h,direction);var level=h.getLevel();var pos=factory.getBlockPos();
            h.assertTrue(factory.formed(),"Complete facing "+direction);
            h.assertTrue(factory.provider().getBlockPos().equals(pos.relative(direction.getCounterClockWise())),"Provider on viewer right");
            h.assertTrue(FactoryStructure.owner(factory.provider())==factory,"Ordinary provider resolves unique controller");
            for(var cell:FactoryStructure.cells()){
                var at=cell.at(pos,direction);if(at.equals(pos))continue;var state=level.getBlockState(at);
                level.setBlock(at,Blocks.BEDROCK.defaultBlockState(),3);
                h.assertFalse(factory.formed(),"Every solid and air cell matters: "+cell);
                level.setBlock(at,state,3);factory.invalidate();
                h.assertTrue(factory.formed(),"Restored cell reforms structure");
            }
            for(var cell:FactoryStructure.cells())level.setBlock(cell.at(pos,direction),Blocks.AIR.defaultBlockState(),3);
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="factory_provider",timeoutTicks=160)
    public static void providerSuspendsWithoutLosingPatternsBuffersAndRestores(GameTestHelper h){
        var factory=build(h,Direction.NORTH);var provider=factory.provider();var logic=(ConjugatePatternProviderLogic)provider.getLogic();
        var patternItem=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT),1)),List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT),1)));
        logic.getPatternInv().setItemDirect(35,patternItem);logic.getReturnInv().setStack(0,new GenericStack(AEItemKey.of(Items.DIAMOND),7));logic.setNetworkBridge(true);
        logic.getMachineMarker().setItemDirect(0,AEBlocks.INSCRIBER.stack());logic.updatePatterns();
        h.assertTrue(logic.refreshFactoryMode()&&logic.getAvailablePatterns().size()==1&&!logic.usesRemoteRoutes(),"Factory keeps patterns advertised while suppressing remote routes");
        h.assertTrue(provider.isVisibleInTerminal(),"Factory inlet is available for terminal uploads");
        var inputs=new KeyCounter();inputs.add(AEItemKey.of(Items.IRON_INGOT),1);
        h.assertFalse(logic.pushPattern(PatternDetailsHelper.decodePattern(patternItem,h.getLevel()),new KeyCounter[]{inputs}),"Original dispatch rejected");
        h.assertTrue(inputs.get(AEItemKey.of(Items.IRON_INGOT))==1,"Rejected push retains input");
        var corner=new FactoryStructure.Cell(-2,0,0,Blocks.AIR).at(factory.getBlockPos(),factory.facing());
        h.getLevel().setBlock(corner,Blocks.AIR.defaultBlockState(),3);
        h.assertFalse(logic.refreshFactoryMode(),"Same-tick break restores provider");
        h.assertTrue(logic.getAvailablePatterns().size()==1&&logic.isNetworkBridge()&&logic.hasMachineMarker()&&logic.getReturnInv().getAmount(0)==7,"Patterns, routing configuration, marker and buffer preserved");
        h.getLevel().setBlock(corner,ConstraintCubeRegistration.TIME.get().defaultBlockState(),3);
        h.assertTrue(logic.refreshFactoryMode(),"Reformation suppresses services again");
        var providerPos=provider.getBlockPos();h.getLevel().setBlock(providerPos,ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState(),3);
        h.assertTrue(factory.formed(),"Extended conjugate provider forms factory");
        var extended=(ExtendedConjugatePatternProviderBlockEntity)h.getLevel().getBlockEntity(providerPos);
        h.assertTrue(((ConjugatePatternProviderLogic)extended.getLogic()).refreshFactoryMode(),"Extended inlet suspends services while formed");
        h.succeed();
    }
    @GameTest(template="empty",batch="factory_scheduler",timeoutTicks=80)
    public static void schedulerObstructionsAirGapsMaterialsAndOldSaveMigration(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(7,3,7));
        for(var cell:FactoryStructure.cells())level.setBlock(cell.at(origin,Direction.NORTH),Blocks.AIR.defaultBlockState(),2);
        level.setBlock(origin,SpacetimeFactoryNucleusRegistration.BLOCK.get().defaultBlockState(),3);
        var factory=(FactoryBlockEntity)level.getBlockEntity(origin);var player=GameTestPlayers.create(h);
        try{
            player.getInventory().clearContent();
            player.setPos(origin.getX()+.5,origin.getY()+.5,origin.getZ()-2);
            var obstacle=new FactoryStructure.Cell(1,1,2,Blocks.STONE).at(origin,Direction.NORTH);level.setBlock(obstacle,Blocks.STONE.defaultBlockState(),3);
            player.getAbilities().instabuild=true;
            h.assertFalse(FactoryScheduler.build(player,factory),"Air cavity obstacle stops build in preflight");
            h.assertTrue(level.getBlockState(obstacle).is(Blocks.STONE),"Obstacle never deleted");
            var channel=(io.netty.channel.embedded.EmbeddedChannel)player.connection.getConnection().channel();
            channel.runPendingTasks();boolean marked=false;Object packet;
            while((packet=channel.readOutbound())!=null)if(packet instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket custom
                    &&custom.payload() instanceof BuildObstructionNetwork.Update update&&update.expectedState()>=0){
                marked=true;h.assertTrue(update.pos().equals(obstacle)&&Block.stateById(update.expectedState()).isAir(),"First obstacle in required air is highlighted with expected-air state");
            }
            h.assertTrue(marked,"Factory obstruction sends real highlight payload");
            level.setBlock(obstacle,Blocks.AIR.defaultBlockState(),3);
            player.getAbilities().instabuild=false;
            h.assertFalse(FactoryScheduler.build(player,factory),"Survival needs all missing materials");
            for(var entry:FactoryStructure.materials().entrySet())if(entry.getKey()!=SpacetimeFactoryNucleusRegistration.BLOCK.get()){
                int n=entry.getValue();while(n>0){int take=Math.min(n,64);h.assertTrue(player.getInventory().add(new ItemStack(entry.getKey(),take)),"Test material inventory fits");n-=take;}
            }
            h.assertTrue(FactoryScheduler.build(player,factory)&&factory.formed(),"Survival builds complete real factory");
            h.assertTrue(player.getInventory().items.stream().allMatch(ItemStack::isEmpty),"Only exact required materials consumed "+player.getInventory().items);
            h.assertTrue(FactoryScheduler.build(player,factory),"Repeated build costs no additional materials");
            var chunk=level.getChunkAt(origin);chunk.removeBlockEntity(origin);
            int recovered=FactoryInvalidation.recover(chunk);
            h.assertTrue(recovered>=1&&chunk.getBlockEntity(origin) instanceof FactoryBlockEntity,"Old exterior-only nucleus gains missing entity; recovered="+recovered);
            h.assertTrue(FactoryInvalidation.recover(chunk)==0,"Migration is idempotent");
            h.succeed();
        }finally{level.getServer().getPlayerList().remove(player);}
    }
}
