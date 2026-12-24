package org.ae2ts.ae2ts.terminal;

import appeng.api.orientation.BlockOrientation;
import appeng.client.render.BlockEntityRenderHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;

public final class TerminalFlowFaceRenderer {
    public static void render(SpacetimeInventoryTerminalPart part,PoseStack poses,MultiBufferSource buffers) {
        var state=part.faceDisplay();
        if(!part.isActive()||state.item()==null)return;
        poses.pushPose();
        poses.translate(.5,.5,.5);
        BlockEntityRenderHelper.rotateToFace(poses,BlockOrientation.get(part.getSide(),part.getSpin()));
        poses.translate(0,0,.501);
        poses.pushPose();poses.translate(0,.17,0);
        BlockEntityRenderHelper.renderItem2d(poses,buffers,state.item(),.25f,LightTexture.FULL_BRIGHT,part.getLevel());
        poses.popPose();
        line(poses,buffers,state.stock()+(state.unit().isEmpty()?"":" "+state.unit()),-.025f,0xffd9e3e9);
        line(poses,buffers,state.netRate()+(state.unit().isEmpty()?"":" "+state.unit())+"/s",-.22f,TerminalFlowDisplay.netColour(state.netRate(),true));
        poses.popPose();
    }

    private static void line(PoseStack poses,MultiBufferSource buffers,String text,float y,int colour) {
        var font=Minecraft.getInstance().font;
        float scale=Math.min(.009f,.62f/Math.max(1,font.width(text)));
        poses.pushPose();
        poses.translate(0,y,.002);
        poses.scale(scale,-scale,scale);
        poses.translate(-font.width(text)*.5f,0,0);
        font.drawInBatch(text,0,0,colour,false,poses.last().pose(),buffers,Font.DisplayMode.NORMAL,0,LightTexture.FULL_BRIGHT);
        poses.popPose();
    }
    private TerminalFlowFaceRenderer() {}
}
