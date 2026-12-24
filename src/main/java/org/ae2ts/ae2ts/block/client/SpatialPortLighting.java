package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Only the formed structure's retained center: hidden solid neighbors must not blacken its model. */
public final class SpatialPortLighting {
    public static void render(BakedModel model,BlockState state,PoseStack.Pose pose,VertexConsumer consumer,
            RandomSource random,ModelData data,RenderType type){
        for(var direction:Direction.values()){
            float shade=direction==Direction.UP?1:direction==Direction.DOWN?.78f:
                    direction.getAxis()==Direction.Axis.Z?.94f:.88f;
            random.setSeed(42);
            for(var quad:model.getQuads(state,direction,random,data,type))
                consumer.putBulkData(pose,quad,shade,shade,shade,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
        }
        random.setSeed(42);
        for(var quad:model.getQuads(state,null,random,data,type))
            consumer.putBulkData(pose,quad,1,1,1,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
    }
    private SpatialPortLighting(){}
}
