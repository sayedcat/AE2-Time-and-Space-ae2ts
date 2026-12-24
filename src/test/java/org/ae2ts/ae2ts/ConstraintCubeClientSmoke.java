package org.ae2ts.ae2ts;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.ConstraintCubeConnections;
import org.ae2ts.ae2ts.block.ConstraintCubeRegistration;
import org.ae2ts.ae2ts.block.client.ConstraintCubeClient;

/** Tests real client-baked models and atlas sprites without opening or modifying a saved world. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class ConstraintCubeClientSmoke {
    private static boolean done;

    @SubscribeEvent
    public static void frame(RenderFrameEvent.Post event) {
        if (done || !Boolean.getBoolean("ae2ts.constraintConnectedSmoke")) return;
        var mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || mc.screen == null) return;
        done = true;
        try {
            int checks = 0;
            for (var block : new Block[]{ConstraintCubeRegistration.TIME.get(), ConstraintCubeRegistration.SPACE.get()}) {
                var state = block.defaultBlockState();
                var model = mc.getBlockRenderer().getBlockModel(state);
                require(model instanceof ConstraintCubeClient.ConnectedModel, "Connected model was not baked");
                String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
                for (Direction face : Direction.values()) {
                    Direction right = ConstraintCubeConnections.right(face), down = ConstraintCubeConnections.down(face);
                    Direction[] edges = {right.getOpposite(), right, down.getOpposite(), down};
                    int[][] corners = {{0,2},{1,2},{0,3},{1,3}};
                    for (int mask = 0; mask < 256; mask++) {
                        boolean valid = true;
                        for (int i = 0; i < 4; i++) if ((mask & (1 << (4+i))) != 0
                                && ((mask & (1 << corners[i][0])) == 0 || (mask & (1 << corners[i][1])) == 0)) valid = false;
                        if (!valid) continue;
                        Map<BlockPos, BlockState> blocks = new HashMap<>();
                        blocks.put(BlockPos.ZERO, state);
                        for (int i = 0; i < 4; i++) if ((mask & (1 << i)) != 0) blocks.put(BlockPos.ZERO.relative(edges[i]), state);
                        for (int i = 0; i < 4; i++) if ((mask & (1 << (4+i))) != 0)
                            blocks.put(BlockPos.ZERO.relative(edges[corners[i][0]]).relative(edges[corners[i][1]]), state);
                        BlockAndTintGetter level = (BlockAndTintGetter) Proxy.newProxyInstance(
                                ConstraintCubeClientSmoke.class.getClassLoader(), new Class<?>[]{BlockAndTintGetter.class},
                                (proxy, method, args) -> {
                                    if (method.getName().equals("getBlockState")) return blocks.getOrDefault(args[0], Blocks.AIR.defaultBlockState());
                                    throw new UnsupportedOperationException(method.getName());
                                });
                        var data = model.getModelData(level, BlockPos.ZERO, state, ModelData.EMPTY);
                        var quads = model.getQuads(state, face, RandomSource.create(0), data, RenderType.solid());
                        require(quads.size() == 1, "Expected exactly one quad per exposed face");
                        var quad = quads.getFirst();
                        require(quad.getSprite().contents().name().equals(ResourceLocation.parse("ae2ts:block/connected/" + name + "_" + mask)),
                                "Wrong connection sprite on " + face + " mask " + mask);
                        verifyAxes(quad, right, down);
                        checks++;
                    }
                }
                var item = mc.getModelManager().getModel(ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath("ae2ts", name)));
                require(item != mc.getModelManager().getMissingModel() && !(item instanceof ConstraintCubeClient.ConnectedModel), "Ordinary item model retained");
                require(item.getQuads(null, Direction.UP, RandomSource.create()).getFirst().getSprite().contents().name()
                        .equals(ResourceLocation.parse("ae2ts:block/" + name)), "Item keeps original full border");
            }
            Files.writeString(Path.of("constraint-connected-client-result.txt"), "PASSED: " + checks + " face/mask combinations; UV axes and item models verified");
            System.out.println("AE2TS_CONSTRAINT_CONNECTED_CLIENT_PASSED " + checks);
        } catch (Throwable error) {
            error.printStackTrace();
            try { Files.writeString(Path.of("constraint-connected-client-result.txt"), "FAILED: " + error); }
            catch (Exception ignored) { }
        } finally { mc.stop(); }
    }

    private static void verifyAxes(BakedQuad quad, Direction right, Direction down) {
        int[] v = quad.getVertices();
        float minU = Float.POSITIVE_INFINITY, maxU = Float.NEGATIVE_INFINITY;
        float minV = Float.POSITIVE_INFINITY, maxV = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < 4; i++) {
            minU = Math.min(minU, Float.intBitsToFloat(v[i*8+4])); maxU = Math.max(maxU, Float.intBitsToFloat(v[i*8+4]));
            minV = Math.min(minV, Float.intBitsToFloat(v[i*8+5])); maxV = Math.max(maxV, Float.intBitsToFloat(v[i*8+5]));
        }
        float uDot = 0, vDot = 0;
        for (int i = 0; i < 4; i++) {
            float x = Float.intBitsToFloat(v[i*8]), y = Float.intBitsToFloat(v[i*8+1]), z = Float.intBitsToFloat(v[i*8+2]);
            float u = Float.intBitsToFloat(v[i*8+4]), t = Float.intBitsToFloat(v[i*8+5]);
            uDot += (u > (minU+maxU)/2 ? 1 : -1) * (x*right.getStepX()+y*right.getStepY()+z*right.getStepZ());
            vDot += (t > (minV+maxV)/2 ? 1 : -1) * (x*down.getStepX()+y*down.getStepY()+z*down.getStepZ());
        }
        require(uDot > 1.9F && vDot > 1.9F, "Face UV orientation does not match neighbor directions: " + quad.getDirection());
    }

    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
