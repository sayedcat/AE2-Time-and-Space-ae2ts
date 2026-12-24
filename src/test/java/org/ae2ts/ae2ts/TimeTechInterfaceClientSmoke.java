package org.ae2ts.ae2ts;

import appeng.client.gui.style.StyleManager;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration;

/** Opt-in resource/model check, excluded from the distributable jar. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeTechInterfaceClientSmoke {
    private static boolean done;

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Post event) {
        if (done || !Boolean.getBoolean("ae2ts.timeTechInterfaceSmoke")) return;
        var minecraft = Minecraft.getInstance();
        if (minecraft.getOverlay() != null || minecraft.screen == null) return;
        done = true;
        try {
            var style = StyleManager.loadStyleDoc("/screens/ae2ts_time_interface.json");
            if (!style.getSlots().containsKey("CONFIG") || !style.getSlots().containsKey("STORAGE"))
                throw new AssertionError("Invalid AE interface style");
            var blocks = new org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlock[]{
                    TimeTechInterfaceRegistration.TIME_BLOCK.get(), TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(),
                    TimeTechInterfaceRegistration.SURPASS_BLOCK.get()};
            for (var block : blocks) {
                var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
                var model = minecraft.getBlockRenderer().getBlockModel(block.defaultBlockState());
                if (model == minecraft.getModelManager().getMissingModel()) throw new AssertionError("Missing block model " + id);
                for (var face : Direction.values()) {
                    if (model.getQuads(block.defaultBlockState(), face, RandomSource.create(1)).isEmpty())
                        throw new AssertionError("Missing block face " + id + " " + face);
                }
                var itemModel = minecraft.getItemRenderer().getModel(block.asItem().getDefaultInstance(), null, null, 0);
                if (itemModel == minecraft.getModelManager().getMissingModel()) throw new AssertionError("Missing inventory model " + id);
                try (var stream = minecraft.getResourceManager().open(ResourceLocation.fromNamespaceAndPath(
                        Ae2ts.MOD_ID, "textures/block/" + id.getPath() + ".png")); var pixels = NativeImage.read(stream)) {
                    if (pixels.getWidth() != 16 || pixels.getHeight() != 16) throw new AssertionError("Invalid texture dimensions " + id);
                }
                String key = "block." + Ae2ts.MOD_ID + "." + id.getPath();
                if (net.minecraft.network.chat.Component.translatable(key).getString().equals(key))
                    throw new AssertionError("Missing name " + id);
            }
            checkTimeMachines(minecraft);
            checkTimeSubstance(minecraft);
            java.nio.file.Files.writeString(java.nio.file.Path.of("interface-smoke-result.txt"), "PASSED");
            System.out.println("AE2TS_INTERFACE_CLIENT_SMOKE_PASSED");
        } catch (Throwable error) {
            error.printStackTrace();
            try { java.nio.file.Files.writeString(java.nio.file.Path.of("interface-smoke-result.txt"), "FAILED: " + error); }
            catch (java.io.IOException ignored) { }
            System.out.println("AE2TS_INTERFACE_CLIENT_SMOKE_FAILED");
        } finally {
            if (Boolean.getBoolean("ae2ts.machinePreview")) minecraft.setScreen(new MachinePreviewScreen());
            else minecraft.stop();
        }
    }

    /** Review the actual baked models, including the active block model, at useful scale. */
    private static final class MachinePreviewScreen extends net.minecraft.client.gui.screens.Screen {
        private int frames;
        MachinePreviewScreen() { super(net.minecraft.network.chat.Component.literal("AE2TS machine material review")); }
        @Override public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xffe9ecf2);
            graphics.drawCenteredString(font, "AE2TS / AE WHITE + CYAN CONDUITS", width / 2, 12, 0x30384c);
            var blocks = new net.minecraft.world.level.block.Block[]{
                    org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get(),
                    org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get()};
            for (int row = 0; row < 2; row++) for (int col = 0; col < 2; col++) {
                var state = blocks[col].defaultBlockState().setValue(
                        net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, row == 1);
                int x = width * (1 + col * 2) / 4, y = height * (1 + row * 2) / 4 - 6;
                float scale = Math.min(width / 4.8f, height / 4.8f);
                var pose = graphics.pose();
                pose.pushPose();
                pose.translate(x, y, 150);
                pose.scale(scale, -scale, scale);
                pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(30));
                pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(200));
                pose.translate(-.5, -.5, -.5);
                com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
                minecraft.getBlockRenderer().renderSingleBlock(state, pose, minecraft.renderBuffers().bufferSource(),
                        15728880, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                graphics.flush();
                if(col==0&&row==1&&Boolean.getBoolean("ae2ts.injectorAnimationPreview"))
                    org.ae2ts.ae2ts.injector.client.TimeInjectorRenderer.draw(pose,minecraft.renderBuffers().bufferSource(),(frames%120)/20.0,4);
                if(col==1&&row==1&&Boolean.getBoolean("ae2ts.engraverAnimationPreview"))
                    org.ae2ts.ae2ts.engraver.client.TimeEngraverRenderer.draw(pose,minecraft.renderBuffers().bufferSource(),(frames%120)/20.0,4);
                graphics.flush(); pose.popPose();
                graphics.drawCenteredString(font, (col == 0 ? "TIME INJECTOR" : "TIME ENGRAVER")
                        + (row == 0 ? " / IDLE" : " / ACTIVE"), x, y + (int)(scale * .97), 0x30384c);
            }
            graphics.flush();
            if (++frames == 30 || frames == 65) {
                try (var pixels = net.minecraft.client.Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
                    pixels.writeToFile(java.nio.file.Path.of("machine-preview-" + frames + ".png"));
                } catch (java.io.IOException error) { throw new RuntimeException(error); }
            }
            if (frames == 66) minecraft.stop();
        }
    }

    private static void checkTimeMachines(Minecraft minecraft) {
        if(Boolean.getBoolean("ae2ts.engraverAnimationPreview")){
            var be=new org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity(net.minecraft.core.BlockPos.ZERO,org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get().defaultBlockState());
            if(!(minecraft.getBlockEntityRenderDispatcher().getRenderer(be) instanceof org.ae2ts.ae2ts.engraver.client.TimeEngraverRenderer))throw new AssertionError("Engraver renderer registration");
            for(int cards=0;cards<=4;cards++)for(double t=0;t<6;t+=.05)for(var p:org.ae2ts.ae2ts.engraver.client.TimeEngraverAnimation.sample(t,cards)){
                boolean ok=p.top()?p.x()>=5&&p.x()<=10&&p.y()>=4&&p.y()<=10:p.x()>=4&&p.x()<=11&&p.y()>=3&&p.y()<=9||p.y()==13&&(p.x()==5||p.x()==8||p.x()==10);
                if(!ok)throw new AssertionError("Animation outside approved panels");
            }
            var tag=new net.minecraft.nbt.CompoundTag();tag.putInt("VisualProgress",50);tag.putInt("VisualDuration",100);tag.putInt("VisualSpeed",16);tag.putInt("VisualCards",4);tag.putBoolean("VisualWorking",false);be.handleUpdateTag(tag,null);
            if(be.animationSeconds(0)!=3||!be.animationVisible())throw new AssertionError("Paused visual decoding");
            var state=be.getBlockState();var quads=minecraft.getBlockRenderer().getBlockModel(state).getQuads(state,Direction.NORTH,RandomSource.create());
            if(quads.isEmpty())quads=minecraft.getBlockRenderer().getBlockModel(state).getQuads(state,null,RandomSource.create());
            for(var q:quads){var v=q.getVertices();for(int i=0;i<4;i++){float z=Float.intBitsToFloat(v[i*8+2]);if(z!=0&&z!=1)throw new AssertionError("Old cutout geometry remains");}}
            System.out.println("AE2TS_ENGRAVER_ANIMATION_CLIENT_PASSED");
        }
        if(Boolean.getBoolean("ae2ts.injectorAnimationPreview")){
            var be=new org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity(net.minecraft.core.BlockPos.ZERO,org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get().defaultBlockState());
            if(!(minecraft.getBlockEntityRenderDispatcher().getRenderer(be) instanceof org.ae2ts.ae2ts.injector.client.TimeInjectorRenderer))throw new AssertionError("Injector renderer not registered");
            for(int cards=0;cards<=4;cards++)for(double t=0;t<6;t+=.05){
                var quads=org.ae2ts.ae2ts.injector.client.TimeInjectorAnimation.sample(t,cards);
                for(var q:quads){if(q.alpha()<0||q.alpha()>1)throw new AssertionError("Alpha");for(var p:java.util.List.of(q.a(),q.b(),q.c(),q.d()))if(p.x()<0||p.x()>16||p.y()<0||p.y()>16||p.z()<0||p.z()>16)throw new AssertionError("Effect outside block");}
            }
            var tag=new net.minecraft.nbt.CompoundTag();tag.putInt("VisualProgress",50);tag.putInt("VisualDuration",100);tag.putInt("VisualSpeed",16);tag.putInt("VisualCards",4);tag.putBoolean("VisualWorking",false);
            be.handleUpdateTag(tag,null);if(!be.animationVisible()||be.animationSeconds(0)!=3||be.visualCardCount()!=4)throw new AssertionError("Paused packet phase");
            var copy=new org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity(net.minecraft.core.BlockPos.ZERO,be.getBlockState());copy.handleUpdateTag(tag,null);
            if(copy.animationSeconds(0)!=3||copy.visualCardCount()!=4)throw new AssertionError("Visual update decoding");
            System.out.println("AE2TS_INJECTOR_ANIMATION_CLIENT_PASSED");
        }
        var blocks = new net.minecraft.world.level.block.Block[]{
                org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get(),
                org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get()};
        for (var block : blocks) {
            for (boolean lit : new boolean[]{false, true}) {
                for (var facing : Direction.Plane.HORIZONTAL) {
                    var state = block.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, lit)
                            .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, facing);
                    var model = minecraft.getBlockRenderer().getBlockModel(state);
                    if (model == minecraft.getModelManager().getMissingModel()) throw new AssertionError("Missing machine model");
                    var quads = model.getQuads(state, null, RandomSource.create(1));
                    var allQuads = new java.util.ArrayList<>(quads);
                    for (var side : Direction.values()) allQuads.addAll(model.getQuads(state, side, RandomSource.create(1)));
                    if (allQuads.isEmpty()) throw new AssertionError("Machine has no geometry");
                    for (var quad : allQuads) {
                        var name = quad.getSprite().contents().name().toString();
                        String prefix = block instanceof org.ae2ts.ae2ts.injector.TimeInjectorBlock
                                ? "ae2ts:block/time_injector_" : "ae2ts:block/engraver_";
                        if (!name.startsWith(prefix) || name.contains("missingno"))
                            throw new AssertionError("Unexpected machine sprite: " + name);
                    }
                }
            }
            var item = minecraft.getItemRenderer().getModel(block.asItem().getDefaultInstance(), null, null, 0);
            if (item == minecraft.getModelManager().getMissingModel()) throw new AssertionError("Missing machine item");
        }
        if (net.neoforged.fml.ModList.get().isLoaded("jade")) checkJade(blocks);
        System.out.println("AE2TS_MACHINE_MODELS_AND_JADE_PASSED");
    }

    private static void checkJade(net.minecraft.world.level.block.Block[] blocks) {
        var provider = org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.INSTANCE;
        var registration = snownee.jade.impl.WailaClientRegistration.instance();
        var common = snownee.jade.impl.WailaCommonRegistration.instance();
        for (var block : blocks) {
            var state = block.defaultBlockState();
            var be = ((net.minecraft.world.level.block.EntityBlock)block).newBlockEntity(net.minecraft.core.BlockPos.ZERO, state);
            if (!registration.getBlockProviders(block, p -> true).contains(provider))
                throw new AssertionError("Jade did not discover machine client provider");
            if (!common.getBlockNBTProviders(block, be).contains(provider))
                throw new AssertionError("Jade did not discover machine server provider");
            for (var status : new String[]{"offline", "online", "missing_channel"}) {
                var tag = new net.minecraft.nbt.CompoundTag();
                tag.putString("ae2ts:device_status", status);
                var accessor = registration.blockAccessor().blockState(state).blockEntity(be).serverData(tag)
                        .hit(new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.ZERO,
                                Direction.NORTH, net.minecraft.core.BlockPos.ZERO, false)).build();
                var tooltip = new snownee.jade.impl.Tooltip();
                provider.appendTooltip(tooltip, accessor, null);
                var expected = switch (status) {
                    case "online" -> appeng.core.localization.InGameTooltip.DeviceOnline;
                    case "offline" -> appeng.core.localization.InGameTooltip.DeviceOffline;
                    case "missing_channel" -> appeng.core.localization.InGameTooltip.DeviceMissingChannel;
                    default -> throw new AssertionError("Unknown machine status " + status);
                };
                if (!tooltip.getMessage().contains(expected.text().getString()))
                    throw new AssertionError("Missing translated Jade machine state " + status);
            }
        }
    }
    private static void checkTimeSubstance(Minecraft minecraft) throws java.io.IOException {
        var key = org.ae2ts.ae2ts.substance.TimeKey.INSTANCE;
        if (appeng.api.client.AEKeyRendering.get(key.getType()) == null)
            throw new AssertionError("Time key renderer missing");
        var atlas = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS);
        for (var id : new ResourceLocation[]{org.ae2ts.ae2ts.substance.TimeSubstanceClient.STILL,
                org.ae2ts.ae2ts.substance.TimeSubstanceClient.FLOW}) {
            if (id == null) throw new AssertionError("Time fluid texture extension is missing");
            var sprite = atlas.apply(id);
            if (!sprite.contents().name().equals(id)) throw new AssertionError("Time fluid atlas sprite missing " + id);
            if (sprite.contents().getUniqueFrames().count() != 64) throw new AssertionError("Time animation must have 64 frames " + id);
            try (var stream = minecraft.getResourceManager().open(ResourceLocation.fromNamespaceAndPath(
                    id.getNamespace(), "textures/" + id.getPath() + ".png")); var pixels = NativeImage.read(stream)) {
                if (pixels.getWidth() != 16 || pixels.getHeight() != 1024)
                    throw new AssertionError("Invalid time fluid spritesheet " + id);
            }
        }
        var name = key.getDisplayName().getString();
        if (!name.equals("Time") && !name.equals("时间")) throw new AssertionError("Missing time translation " + name);
        System.out.println("AE2TS_TIME_SUBSTANCE_TEXTURES_PASSED");
    }

}
