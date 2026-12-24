package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.yggdrasil.*;
import org.ae2ts.ae2ts.yggdrasil.client.HeartcoreRenderer;
import org.ae2ts.ae2ts.yggdrasil.client.HeartcoreStatus;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class YggdrasilClientSmoke {
    static boolean started,done;static int frames,stage;static long deadline;static Gallery gallery;
    static List<ItemStack> STACKS;
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static final class Gallery extends Screen {
        Gallery(){super(Component.literal("Yggdrasil validation"));}
        @Override public void render(GuiGraphics g,int mx,int my,float dt){
            super.render(g,mx,my,dt);g.fill(0,0,width,height,0xff14222d);
            float scale=Math.min(width/480F,height/310F);g.pose().pushPose();g.pose().scale(scale,scale,1);
            g.drawString(font,"尤克特拉希尔 · 树苗与世界树方块",18,16,0xffedf5eb);
            for(int i=0;i<STACKS.size();i++){
                int x=18+i*88;
                g.pose().pushPose();g.pose().translate(x,48,0);g.pose().scale(4,4,1);g.renderItem(STACKS.get(i),0,0);g.pose().popPose();
                g.drawWordWrap(font,STACKS.get(i).getHoverName(),x,124,80,0xffbad7ce);
            }
            g.drawString(font,"放置后的心核：静息 / 强搏 / 弱搏",18,173,0xffd2eadb);
            g.drawString(font,Component.translatable("gui.ae2ts.yggdrasil.growing"),18,291,0xffffff55);
            g.drawString(font,org.ae2ts.ae2ts.integration.jade.YggdrasilJadePlugin.status(false,true),240,291,0xffffffff);
            g.drawString(font,org.ae2ts.ae2ts.integration.jade.YggdrasilJadePlugin.networkStatus(false),18,274,0xffffffff);
            g.drawString(font,org.ae2ts.ae2ts.integration.jade.YggdrasilJadePlugin.networkStatus(true),240,274,0xffffffff);
            for(int i=0;i<3;i++){
                int x=48+i*133;double phase=new double[]{.8,.2,.36}[i];
                var poses=g.pose();poses.pushPose();poses.translate(x,243,150);poses.scale(46,-46,46);
                poses.mulPose(com.mojang.math.Axis.XP.rotationDegrees(25));poses.mulPose(com.mojang.math.Axis.YP.rotationDegrees(45));
                poses.translate(-.5,-.5,-.5);
                HeartcoreRenderer.draw(poses,g.bufferSource(),15728880,OverlayTexture.NO_OVERLAY,phase);poses.popPose();
            }
            g.flush();
            g.pose().popPose();
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.yggSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Client timeout stage="+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(++frames<25)return;frames=0;
            if(stage==0){
                STACKS=YggdrasilRegistration.ITEMS.stream().map(x->x.toStack()).toList();
                var atlas=mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
                for(var texture:List.of("yggdrasil_sapling","yggdrasil_log_side","yggdrasil_leaves","yggdrasil_spirit_root_side","yggdrasil_spirit_root_top","yggdrasil_heartcore_side","yggdrasil_heartcore_top")){
                    var sprite=atlas.apply(ResourceLocation.parse("ae2ts:block/"+texture));
                    check(sprite.contents().width()==16&&sprite.contents().height()==16,"Real sprite "+texture);
                    if(texture.startsWith("yggdrasil_heartcore"))check(sprite.contents().getUniqueFrames().count()==40,"40-frame heart animation");
                }
                for(var stack:STACKS){
                    var block=((BlockItem)stack.getItem()).getBlock();
                    for(var state:block.getStateDefinition().getPossibleStates())check(state.getLightEmission()==13,"All states emit level 13: "+stack);
                    var model=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);
                    check(model!=mc.getModelManager().getMissingModel(),"Baked item "+stack);
                    check(stack.getHoverName().getString().startsWith("尤克特拉希尔"),"Chinese name "+stack);
                }
                var heartModel=mc.getItemRenderer().getModel(STACKS.getLast(),mc.level,mc.player,0);
                for(var state:YggdrasilRegistration.LOG.get().getStateDefinition().getPossibleStates()){
                    var model=mc.getBlockRenderer().getBlockModel(state);
                    for(var direction:Direction.values()){
                        var quads=model.getQuads(state,direction,net.minecraft.util.RandomSource.create());
                        check(!quads.isEmpty(),"Log has every face");
                        for(var quad:quads)check(quad.getSprite().contents().name().equals(ResourceLocation.parse("ae2ts:block/yggdrasil_log_side")),"Every log face uses bark for all axes");
                    }
                }
                check(heartModel.isCustomRenderer(),"Heart inventory uses animated model");
                var pose=new PoseStack();var a=new org.joml.Matrix4f(pose.last().pose());HeartcoreRenderer.transform(pose,.2);
                check(!a.equals(pose.last().pose()),"Actual render transforms heartbeat geometry");
                var be=new YggdrasilHeartcoreBlockEntity(BlockPos.ZERO,YggdrasilRegistration.HEARTCORE.get().defaultBlockState());
                be.setLevel(mc.level);
                var status=new net.minecraft.nbt.CompoundTag();status.putBoolean("Growing",true);be.handleUpdateTag(status,mc.level.registryAccess());
                check(HeartcoreStatus.visible(be,true,false)&&!HeartcoreStatus.visible(be,false,false)&&!HeartcoreStatus.visible(be,true,true),"Yellow status only when looking at heart and GUI visible");
                check(Component.translatable("gui.ae2ts.yggdrasil.growing").getString().equals("巨树生长中"),"Correct Chinese growing text");
                var copy=new YggdrasilHeartcoreBlockEntity(BlockPos.ZERO,be.getBlockState());
                copy.onDataPacket(null,be.getUpdatePacket(),mc.level.registryAccess());check(copy.growing(),"Actual block entity packet updates growing flag");
                status.putBoolean("Growing",false);be.handleUpdateTag(status,mc.level.registryAccess());copy.onDataPacket(null,be.getUpdatePacket(),mc.level.registryAccess());
                check(!HeartcoreStatus.visible(be,true,false)&&!copy.growing(),"Finished status clears via actual packet");
                check(net.neoforged.fml.ModList.get().isLoaded("jade"),"Real Jade installed");
                for(int mode=0;mode<4;mode++){
                    boolean growing=mode==1||mode==3,formed=mode==2;
                    var state=new net.minecraft.nbt.CompoundTag();state.putBoolean("Growing",growing);state.putBoolean("Formed",formed);
                    be.handleUpdateTag(state,mc.level.registryAccess());copy.onDataPacket(null,be.getUpdatePacket(),mc.level.registryAccess());copy.setLevel(mc.level);
                    var data=new net.minecraft.nbt.CompoundTag();
                    var accessor=(snownee.jade.api.BlockAccessor)java.lang.reflect.Proxy.newProxyInstance(snownee.jade.api.BlockAccessor.class.getClassLoader(),new Class[]{snownee.jade.api.BlockAccessor.class},(proxy,method,args)->switch(method.getName()){case "getBlockEntity"->copy;case "getServerData"->data;default->null;});
                    var provider=org.ae2ts.ae2ts.integration.jade.YggdrasilJadePlugin.Provider.INSTANCE;
                    provider.appendServerData(data,accessor);
                    var tooltip=new snownee.jade.impl.Tooltip();provider.appendTooltip(tooltip,accessor,null);
                    check(tooltip.getMessage().contains(formed?"巨树不再生长":"巨树生长中"),"Jade actual provider state "+mode);
                    var line=org.ae2ts.ae2ts.integration.jade.YggdrasilJadePlugin.status(growing,formed);
                    check(line.getStyle().getColor().equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(formed?net.minecraft.ChatFormatting.GREEN:net.minecraft.ChatFormatting.YELLOW)),"Jade correct green/yellow color "+mode);
                }
                check(mc.getBlockEntityRenderDispatcher().getRenderer(be) instanceof HeartcoreRenderer,"World BE renderer registered");
                for(boolean rooted:new boolean[]{false,true}){
                    var heart=new YggdrasilHeartcoreBlockEntity(BlockPos.ZERO,YggdrasilRegistration.HEARTCORE.get().defaultBlockState());
                    heart.setLevel(mc.level);
                    var packet=new net.minecraft.nbt.CompoundTag();packet.putBoolean("Formed",true);packet.putBoolean("NetworkConnected",rooted);
                    heart.handleUpdateTag(packet,mc.level.registryAccess());
                    check(heart.networkConnected()==rooted,"Actual client network packet state");
                    var data=new net.minecraft.nbt.CompoundTag();
                    var accessor=(snownee.jade.api.BlockAccessor)java.lang.reflect.Proxy.newProxyInstance(snownee.jade.api.BlockAccessor.class.getClassLoader(),new Class[]{snownee.jade.api.BlockAccessor.class},(proxy,method,args)->switch(method.getName()){case "getBlockEntity"->heart;case "getServerData"->data;default->null;});
                    var provider=org.ae2ts.ae2ts.integration.jade.YggdrasilJadePlugin.Provider.INSTANCE;
                    provider.appendServerData(data,accessor);
                    check(data.getBoolean("ae2ts:ygg_network")==rooted,"Actual Jade provider includes network state");
                    var tooltip=new snownee.jade.impl.Tooltip();provider.appendTooltip(tooltip,accessor,null);
                    check(tooltip.getMessage().contains(rooted?"巨树根植于网络":"巨树未接入网络")&&tooltip.getMessage().contains("巨树不再生长"),"Jade shows both network and lifecycle lines");
                    var line=org.ae2ts.ae2ts.integration.jade.YggdrasilJadePlugin.networkStatus(rooted);
                    check(line.getStyle().getColor().equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(rooted?net.minecraft.ChatFormatting.GREEN:net.minecraft.ChatFormatting.GRAY)),"Network color green/gray");
                    data.putBoolean("ae2ts:ygg_network",!rooted);
                    var authoritative=new snownee.jade.impl.Tooltip();provider.appendTooltip(authoritative,accessor,null);
                    check(authoritative.getMessage().contains(rooted?"巨树未接入网络":"巨树根植于网络"),"Jade server data overrides stale client state");
                }
                var leaf=mc.getBlockRenderer().getBlockModel(YggdrasilRegistration.LEAVES.get().defaultBlockState());
                for(var quad:leaf.getQuads(YggdrasilRegistration.LEAVES.get().defaultBlockState(),Direction.UP,net.minecraft.util.RandomSource.create()))check(!quad.isTinted(),"No biome recoloring leaves");
                gallery=new Gallery();mc.setScreen(gallery);stage++;return;
            }
            if(stage==1){
                try(var img=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){img.writeToFile(Path.of("yggdrasil-items.png"));}
                stage++;return;
            }
            if(stage==2){
                try(var img=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){img.writeToFile(Path.of("yggdrasil-heart-later.png"));}
                mc.execute(()->mc.reloadResourcePacks());stage++;return;
            }
            if(stage==3){
                check(mc.getItemRenderer().getModel(STACKS.getLast(),mc.level,mc.player,0).isCustomRenderer(),"Resource reload restores wrapper");
                Files.writeString(Path.of("yggdrasil-client-results.txt"),"PASSED real Jade provider incomplete/growing/formed/repair Chinese status and yellow/green colors; disconnected/rooted network states, gray/green, lifecycle and network together, server data precedence, actual status packets; all five light 13, bark, animation and resource reload.\n");
                done=true;mc.stop();
            }
        }catch(Throwable ex){ex.printStackTrace();Files.writeString(Path.of("yggdrasil-client-results.txt"),"FAILED stage="+stage+" "+ex);done=true;mc.stop();}
    }
}
