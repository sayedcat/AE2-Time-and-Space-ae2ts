package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class WirelessSchedulerRegressionGameTests {
    @GameTest(template="empty",batch="wireless_old_factory",timeoutTicks=100)
    public static void existingFactoryBackpackAndCreative(GameTestHelper h){FactoryGameTests.schedulerObstructionsAirGapsMaterialsAndOldSaveMigration(h);}
    @GameTest(template="hollow_empty",batch="wireless_old_hollow",timeoutTicks=200)
    public static void existingHollowBackpackAndCreative(GameTestHelper h){HollowGameTests.schedulerHighlightsObstacleAndBuildsWithExactMaterials(h);}
    @GameTest(template="empty",batch="wireless_old_eye",timeoutTicks=240)
    public static void existingEyePartialCreativeAndDismantle(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new net.minecraft.core.BlockPos(512,40,512));
        for(int x=(origin.getX()-31)>>4;x<=(origin.getX()+31)>>4;x++)for(int z=(origin.getZ()-31)>>4;z<=(origin.getZ()+31)>>4;z++)level.getChunk(x,z);
        level.setBlock(origin,org.ae2ts.ae2ts.block.CosmicEyeRegistration.BLOCK.get().defaultBlockState().setValue(org.ae2ts.ae2ts.block.CosmicEyeBlock.FACING,net.minecraft.core.Direction.UP),3);
        var eye=(org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity)level.getBlockEntity(origin);var p=GameTestPlayers.create(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setPos(origin.getCenter());
        try{
            h.assertTrue(!org.ae2ts.ae2ts.cosmiceye.CosmicEyeOperations.build(p,eye),"Unlinked empty backpack refuses eye build");
            var first=org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.cells().getFirst();p.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(first.block(),1));
            h.assertTrue(org.ae2ts.ae2ts.cosmiceye.CosmicEyeOperations.build(p,eye)&&p.getInventory().isEmpty()&&level.getBlockState(first.at(origin)).is(first.block()),"Existing eye partial build spends one real backpack material");
            p.getAbilities().instabuild=true;h.assertTrue(org.ae2ts.ae2ts.cosmiceye.CosmicEyeOperations.build(p,eye)&&org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.matches(level,origin),"Existing creative eye full blueprint builds free");
            h.assertTrue(org.ae2ts.ae2ts.cosmiceye.CosmicEyeOperations.build(p,eye),"Repeated full eye build is idempotent");
            h.assertTrue(org.ae2ts.ae2ts.cosmiceye.CosmicEyeOperations.dismantle(p,eye)&&level.getBlockEntity(origin)==eye,"Existing eye dismantle preserves controller");
            for(var cell:org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.cells())if(!cell.core())h.assertTrue(level.isEmptyBlock(cell.at(origin)),"Every dismantled eye shell member removed");
            h.succeed();
        }finally{level.getServer().getPlayerList().remove(p);}
    }
}
