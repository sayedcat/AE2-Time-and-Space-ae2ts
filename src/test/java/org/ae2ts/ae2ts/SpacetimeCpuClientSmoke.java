package org.ae2ts.ae2ts;

import appeng.block.crafting.AbstractCraftingUnitBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration;
import java.nio.file.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpacetimeCpuClientSmoke {
    private static boolean done;
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event){
        if(!Boolean.getBoolean("ae2ts.spacetimeSmoke")||done)return;
        var mc=Minecraft.getInstance();if(mc.getOverlay()!=null||mc.screen==null)return;done=true;
        try{
            var block=SpacetimeCraftingRegistration.BLOCK.get();
            var offline=block.defaultBlockState().setValue(AbstractCraftingUnitBlock.FORMED,false);
            var online=offline.setValue(AbstractCraftingUnitBlock.FORMED,true).setValue(AbstractCraftingUnitBlock.POWERED,true);
            var model=mc.getBlockRenderer().getBlockModel(offline);
            var formed=mc.getBlockRenderer().getBlockModel(online);
            if(!(formed instanceof appeng.client.render.crafting.LightBakedModel))throw new AssertionError("Native AE light model missing: "+formed);
            if(model==mc.getModelManager().getMissingModel())throw new AssertionError("Offline model missing");
            var item=mc.getItemRenderer().getModel(SpacetimeCraftingRegistration.ITEM.toStack(),null,null,0);
            if(item==mc.getModelManager().getMissingModel())throw new AssertionError("Item model missing");
            for(var state:new net.minecraft.world.level.block.state.BlockState[]{offline,online,online.setValue(AbstractCraftingUnitBlock.POWERED,false)}){
                var baked=mc.getBlockRenderer().getBlockModel(state);
                for(var face:Direction.values()){
                    var quads=baked.getQuads(state,face,RandomSource.create(),ModelData.EMPTY,RenderType.cutout());
                    if(quads.isEmpty())throw new AssertionError("No quads for "+state+" "+face);
                    for(var quad:quads)if(quad.getSprite().contents().name().equals(ResourceLocation.withDefaultNamespace("missingno")))throw new AssertionError("Missing texture");
                }
            }
            var connected=appeng.blockentity.crafting.CraftingCubeModelData.create(java.util.EnumSet.of(Direction.EAST));
            if(formed.getQuads(online,Direction.NORTH,RandomSource.create(),connected,RenderType.cutout()).isEmpty())throw new AssertionError("Connected model missing");
            Files.writeString(Path.of("spacetime-cpu-client-result.txt"),"PASSED: offline, item, formed powered/unpowered, connected AE frame models and sprites");
            System.out.println("AE2TS_SPACETIME_CPU_CLIENT_PASSED");
        }catch(Throwable error){error.printStackTrace();try{Files.writeString(Path.of("spacetime-cpu-client-result.txt"),"FAILED: "+error);}catch(Exception ignored){}}
        mc.stop();
    }
}
