package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.yggdrasil.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class YggdrasilOriginGameTests {
    @GameTest(template="empty",timeoutTicks=100)
    public static void lifecycleAndCompatibility(GameTestHelper h){
        h.setBlock(new BlockPos(2,2,2),YggdrasilRegistration.HEARTCORE.get());
        var be=(YggdrasilHeartcoreBlockEntity)h.getBlockEntity(new BlockPos(2,2,2));
        var registries=h.getLevel().registryAccess();
        var copy=new YggdrasilHeartcoreBlockEntity(be.getBlockPos(),be.getBlockState());copy.setLevel(h.getLevel());
        h.assertTrue(!copy.formed()&&copy.animationSeconds(0)==0,"Unformed has no animation clock");
        var tag=new CompoundTag();tag.putBoolean("Formed",true);copy.handleUpdateTag(tag,registries);
        h.assertTrue(copy.visualScale()==1&&copy.animationSeconds(0)==0,"Legacy status defaults current tree, starts at formation");
        h.runAfterDelay(10,()->{
            double before=copy.animationSeconds(0);
            tag.putBoolean("NetworkConnected",true);copy.handleUpdateTag(tag,registries);
            h.assertTrue(before>=.5&&copy.animationSeconds(0)==before,"Network status never restarts active stars");
            tag.putInt("VisualBlueprint",26);copy.handleUpdateTag(tag,registries);
            h.assertTrue(copy.visualScale()==3,"Old large-tree visual scale");
            tag.putBoolean("Formed",false);tag.putBoolean("Growing",true);copy.handleUpdateTag(tag,registries);
            h.assertTrue(!copy.formed()&&copy.animationSeconds(0)==0,"Repair stops all effects");
            tag.putBoolean("Formed",true);tag.putBoolean("Growing",false);copy.handleUpdateTag(tag,registries);
            h.assertTrue(copy.animationSeconds(0)==0,"Reformed restarts together");
            h.assertTrue(!be.saveWithFullMetadata(registries).contains("VisualBlueprint"),"Visual clock adds no persistent or production state");
            h.succeed();
        });
    }
}
