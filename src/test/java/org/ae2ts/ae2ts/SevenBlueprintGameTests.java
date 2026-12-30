package org.ae2ts.ae2ts;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure;
import org.ae2ts.ae2ts.factory.FactoryStructure;
import org.ae2ts.ae2ts.hollow.HollowBlockEntity;
import org.ae2ts.ae2ts.ishtar.IshtarGateStructure;
import org.ae2ts.ae2ts.parity.ParityHelixStructure;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SevenBlueprintGameTests {
    // Hash the sorted, placed coordinates and registry IDs, independently of the compressed layout encoding.
    @GameTest(template="empty", batch="seven_time", timeoutTicks=300)
    public static void timeLayout(GameTestHelper h) {
        verify(h, 0, "5e7526332ed42e31b0c0dde30e94ed78877f82224e658b0dbcaf70ec9dc9ae89");
    }

    @GameTest(template="empty", batch="seven_photo", timeoutTicks=300)
    public static void photoLayout(GameTestHelper h) {
        verify(h, 2, "52754d06e318c90c170bb4b9823e62c1ca8bfa33dc39137086d6e03fe984dd20");
    }

    @GameTest(template="empty", batch="seven_helix", timeoutTicks=300)
    public static void helixLayout(GameTestHelper h) {
        verify(h, 3, "b2c486229757800743d2a168c0861f62929079566ab0a586ff67ac8cae5cb070");
    }

    @GameTest(template="empty", batch="seven_gate", timeoutTicks=300)
    public static void gateLayout(GameTestHelper h) {
        verify(h, 4, "a8aa2db5f19bd351d1a1e169ee1f99ec3da3c338c91ad3e986d0b4f6ee071275");
    }

    @GameTest(template="empty", batch="seven_cube", timeoutTicks=300)
    public static void cubeLayout(GameTestHelper h) {
        verify(h, 5, "e4ea3f765000a66cbbf5bd77983a5c36b761445b827cfb233d3bd421c9cc4410");
    }

    @GameTest(template="empty", batch="seven_factory", timeoutTicks=300)
    public static void factoryLayout(GameTestHelper h) {
        verify(h, 6, "bc6c7940713c4ad76f7470cc5960333cebfbf42eb066fe7d978ead7ffe286836");
    }

    @GameTest(template="empty", batch="seven_portal", timeoutTicks=300)
    public static void portalLayout(GameTestHelper h) {
        verify(h, 9, "7db0dbb66e1f465e66b6532cd86761957895a0bb264e0df02391ecb2948fcd1a");
    }

    private static void verify(GameTestHelper h, int id, String hash) {
        var level = h.getLevel();
        // Keep clear of other large structures that extend beyond their test templates.
        var origin = new BlockPos(h.absolutePos(BlockPos.ZERO).getX()+2, level.getMaxBuildHeight()-96,
                h.absolutePos(BlockPos.ZERO).getZ()+2);
        for (int x=(origin.getX()-72)>>4; x<=(origin.getX()+72)>>4; x++)
            for (int z=(origin.getZ()-72)>>4; z<=(origin.getZ()+72)>>4; z++) level.getChunk(x,z);
        var player = GameTestPlayers.create(h);
        player.setGameMode(GameType.CREATIVE);
        player.setPos(origin.getCenter());
        var directions = switch(id) {
            case 0 -> List.of(Direction.values());
            case 2, 4, 6 -> List.of(Direction.SOUTH, Direction.NORTH, Direction.WEST, Direction.EAST);
            case 3, 9 -> List.of(Direction.SOUTH, Direction.EAST);
            default -> List.of(Direction.SOUTH);
        };
        try {
            for (var facing : directions) {
                String label = SchedulerCatalog.entries().get(id).name()+" "+facing;
                var positions = new TreeSet<BlockPos>(Comparator.<BlockPos>comparingInt(BlockPos::getX)
                        .thenComparingInt(BlockPos::getY).thenComparingInt(BlockPos::getZ));
                for (var cell : SchedulerCatalog.entries().get(id).cells()) {
                    if (!cell.state().isAir()) positions.add(SchedulerCatalog.orientCell(id, cell.pos(), facing));
                }
                if (id == 0) positions.add(BlockPos.ZERO.relative(facing.getOpposite(), 15));
                try {
                    if (facing == Direction.SOUTH) {
                        var air = SchedulerCatalog.entries().get(id).cells().stream().filter(c -> c.state().isAir())
                                .findFirst().map(c -> origin.offset(SchedulerCatalog.orientCell(id,c.pos(),facing)));
                        air.ifPresent(pos -> {
                            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
                            h.assertFalse(SchedulerCatalog.build(player, id, facing, origin), "Occupied aperture "+label);
                            h.assertTrue(level.getBlockState(pos).is(Blocks.DIRT) && level.isEmptyBlock(origin),
                                    "No partial build or obstacle removal "+label);
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        });
                    }
                    h.assertTrue(SchedulerCatalog.build(player, id, facing, origin), "Scheduler failed for "+label);
                    boolean formed = switch(id) {
                        case 0 -> clock(h, origin, facing, player);
                        case 2 -> PhotoelectricStructure.matches(level, origin, facing);
                        case 3 -> ParityHelixStructure.inspect(level, origin).formed();
                        case 4 -> IshtarGateStructure.matches(level, origin, facing);
                        case 5 -> ((HollowBlockEntity)level.getBlockEntity(origin)).formed();
                        case 6 -> FactoryStructure.matches(level, origin, facing);
                        case 9 -> TimeCollapsePortalStructure.matches(level, origin);
                        default -> false;
                    };
                    h.assertTrue(formed, "Unformed "+label);
                    var direct=SchedulerCatalog.target(id,facing.getOpposite(),level,origin,Direction.UP);
                    h.assertTrue(direct.origin().equals(origin) && (id==9 || direct.facing()==facing),
                            "Preplaced controller should determine the anchor and facing "+label);
                    h.assertTrue(SchedulerCatalog.build(player, id, facing, origin), "Repeated build "+label);
                    if (facing == Direction.SOUTH) {
                        var digest = MessageDigest.getInstance("SHA-256");
                        for (var pos : positions) {
                            var block = level.getBlockState(origin.offset(pos)).getBlock();
                            String row = pos.getX()+","+pos.getY()+","+pos.getZ()+"="+BuiltInRegistries.BLOCK.getKey(block)+"\n";
                            digest.update(row.getBytes(StandardCharsets.UTF_8));
                        }
                        String result = HexFormat.of().formatHex(digest.digest());
                        h.assertTrue(hash.equals(result), label+" layout mismatch "+result+" count="+positions.size());
                    }
                    if (id == 0) {
                        var port = (AccessPortBlockEntity)level.getBlockEntity(origin);
                        level.setBlock(origin.offset(RecursiveTimeEntropyBlueprint.cells(port.getBlockState()).getFirst().offset()),
                                Blocks.AIR.defaultBlockState(), 3);
                        h.assertFalse(port.refreshShellState() || port.switchedOn(), "Broken clock must switch off");
                        port.modules.clearContent();
                    }
                } catch (java.security.NoSuchAlgorithmException error) {
                    throw new AssertionError(error);
                } finally {
                    level.setBlock(origin, Blocks.AIR.defaultBlockState(), 2);
                    for (var pos : positions) level.setBlock(origin.offset(pos), Blocks.AIR.defaultBlockState(), 2);
                }
            }
            h.succeed();
        } finally {
            player.discard();
        }
    }

    private static boolean clock(GameTestHelper h, BlockPos origin, Direction facing, ServerPlayer player) {
        var level = h.getLevel();
        var port = (AccessPortBlockEntity)level.getBlockEntity(origin);
        var socket = origin.relative(facing.getOpposite(),15);
        h.assertTrue(level.isEmptyBlock(socket) && RecursiveTimeEntropyBlueprint.rear(port).equals(socket), "Rear socket "+facing);
        port.modules.setItem(3, new ItemStack(TimeArrayModules.item(3),50));
        for (int core=3;core>=0;core--) {
            h.assertTrue(TimeCoreAssembly.placeRear(player,port,core)==1,"Place core "+core);
            port.setSwitchedOn(true);
            h.assertTrue(port.refreshCubeAnimation(), "Formation "+facing+" core "+core);
            if (core>0) {
                port.setSwitchedOn(false);
                level.setBlock(socket,Blocks.AIR.defaultBlockState(),3);
            }
        }
        int time=0, space=0, outerLux=0, innerLux=0;
        for (var cell : RecursiveTimeEntropyBlueprint.cells()) {
            var p=cell.offset();
            int r2=p.getX()*p.getX()+p.getZ()*p.getZ();
            int depth=-p.getY();
            var actual=level.getBlockState(origin.offset(RecursiveTimeEntropyBlueprint.orient(p,facing)));
            if ((depth==3 || depth==5) && r2>=51*51) {
                if (actual.is(ConstraintCubeRegistration.TIME.get())) time++;
                if (actual.is(PolishedCrystalRegistration.LUX_BLOCK.block().get())) outerLux++;
            } else if ((depth==4 || depth==5) && r2>=36*36 && r2<=40*40) {
                if (actual.is(ConstraintCubeRegistration.SPACE.get())) space++;
                if (actual.is(PolishedCrystalRegistration.LUX_BLOCK.block().get())) innerLux++;
            }
        }
        h.assertTrue(time==232+684 && outerLux==76, "Outer rim must replace 684 of 760 Lux blocks");
        h.assertTrue(space==450 && innerLux==50, "Inner rim must replace 450 of 500 Lux blocks");
        h.assertTrue(TimeArrayMovement.cells().size()==3151 && TimeArrayMovement.groups().stream()
                .map(TimeArrayMovement.Group::period).toList().equals(List.of(120,40,12,-60,40,-20,-20,-20,-20)), "Clock motion groups");
        var handNames = List.of("hour","minute","second");
        var materials = List.of("time_constraint_cube","polished_lux_crystal_block","space_constraint_cube");
        for (int i=0; i<3; i++) {
            var hand = TimeArrayMovement.groups().get(i);
            String material = "ae2ts:" + materials.get(i);
            h.assertTrue(hand.key().equals(handNames.get(i)) && hand.cells().size()==(i==0?147:123)
                    && hand.cells().stream().allMatch(c -> BuiltInRegistries.BLOCK.getKey(c.block()).toString().equals(material)),
                    "Classic hand layout and material " + handNames.get(i));
        }
        for(var cell:TimeArrayMovement.cells()) {
            var at=RecursiveTimeEntropyBlueprint.orient(cell.offset(), facing);
            h.assertTrue(level.getBlockState(origin.offset(at)).is(cell.block())
                    && RecursiveTimeEntropyBlueprint.local(at, facing).equals(cell.offset()), "Moving cell mismatch");
        }
        h.assertTrue(TimeArrayImmediateInvalidation.preventsMonsterSpawn(level,origin.relative(facing,30))
                && !TimeArrayImmediateInvalidation.preventsMonsterSpawn(level,origin.relative(facing,31)), "Clock protection boundary");
        return port.cubeAnimationFormed();
    }
}
