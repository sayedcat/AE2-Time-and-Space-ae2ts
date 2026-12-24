package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.assembly.MolecularDisassemblyBlock;
import org.ae2ts.ae2ts.assembly.MolecularDisassemblyBlockEntity;
import org.ae2ts.ae2ts.assembly.MolecularDisassemblyMenu;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MolecularDisassemblyGameTests {
    @GameTest(template = "empty")
    public static void workbenchMenuTracksFourHorizontalOrientations(GameTestHelper helper) {
        var pos = new BlockPos(2, 1, 2);
        for (var direction : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            helper.setBlock(pos, org.ae2ts.ae2ts.Ae2ts.MOLECULAR_DISASSEMBLY_WORKBENCH.get()
                    .defaultBlockState().setValue(MolecularDisassemblyBlock.FACING, direction));
            var blockEntity = helper.getBlockEntity(pos);
            helper.assertTrue(blockEntity instanceof MolecularDisassemblyBlockEntity,
                    "Workbench creates its menu host while facing " + direction);
            var menu = new MolecularDisassemblyMenu(1,
                    helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL).getInventory(),
                    (MolecularDisassemblyBlockEntity) blockEntity);
            helper.assertTrue(menu.facing() == direction && menu.hasNoFunctionalSlots(),
                    "Preview menu preserves face orientation and has no functional inventory slots");
            var machine = (MolecularDisassemblyBlockEntity) blockEntity;
            var input = machine.itemHandler(direction);
            helper.assertTrue(input != null && input.insertItem(0, new ItemStack(Items.STONE, 3), false).isEmpty(),
                    "Configured input face exposes item insertion capability");
            helper.assertTrue(machine.itemHandler(Direction.UP) == null && machine.itemHandler(Direction.DOWN) == null,
                    "Vertical faces expose no item capability");
            machine.cycleSideMode(0);
            var output = machine.itemHandler(direction);
            helper.assertTrue(output != null && output.insertItem(1, new ItemStack(Items.DIRT), false).getCount() == 1,
                    "Configured output face rejects insertion");
            helper.assertTrue(output.extractItem(0, 1, false).is(Items.STONE),
                    "Configured output face exposes item extraction");
            machine.cycleSideMode(0);
        }
        helper.succeed();
    }
}
