package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.util.AEColor;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.*;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.parts.encoding.EncodingMode;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.terminal.PatternCycle;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class PatternCycleGameTests {
    private static GenericStack stack(Item item, long amount) {
        return new GenericStack(AEItemKey.of(item),amount);
    }

    @GameTest(template="empty",timeoutTicks=160)
    public static void cycleWoodenSword(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(3,6,3));
        PartHelper.setPart(level,pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var part = PartHelper.setPart(level,pos,Direction.SOUTH,null,AEParts.PATTERN_ENCODING_TERMINAL.get());
        level.setBlockAndUpdate(pos.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
        level.setBlockAndUpdate(pos.west(),AEBlocks.DRIVE.block().defaultBlockState());
        ((DriveBlockEntity)level.getBlockEntity(pos.west())).getInternalInventory()
                .setItemDirect(0,AEItems.ITEM_CELL_64K.stack());
        level.setBlockAndUpdate(pos.east(),AEBlocks.PATTERN_PROVIDER.block().defaultBlockState());
        var provider = ((PatternProviderBlockEntity)level.getBlockEntity(pos.east())).getLogic().getPatternInv();
        provider.setItemDirect(0,PatternDetailsHelper.encodeProcessingPattern(
                List.of(stack(Items.OAK_LOG,1)),List.of(stack(Items.OAK_PLANKS,4))));
        provider.setItemDirect(1,PatternDetailsHelper.encodeProcessingPattern(
                List.of(stack(Items.BIRCH_LOG,1)),List.of(stack(Items.BIRCH_PLANKS,4))));
        h.runAtTickTime(35,()->{
            var storage = part.getGridNode().getGrid().getStorageService().getInventory();
            storage.insert(AEItemKey.of(Items.BIRCH_PLANKS),1,Actionable.MODULATE,IActionSource.empty());
            storage.insert(AEItemKey.of(Items.ACACIA_PLANKS),1000,Actionable.MODULATE,IActionSource.empty());
        });
        h.runAtTickTime(60,()->{
            var p = GameTestPlayers.create(h);
            try {
                p.setPos(pos.getCenter().add(0,0,2));
                var menu = new PatternEncodingTermMenu(71,p.getInventory(),part);
                p.containerMenu = menu;
                var logic = part.getLogic();
                var input = logic.getEncodedInputInv();
                var output = logic.getEncodedOutputInv();
                var grid = menu.getGridNode().getGrid();
                h.assertTrue(menu.getGridNode().isActive() && menu.stillValid(p)
                        && grid.getCraftingService().isCraftable(AEItemKey.of(Items.OAK_PLANKS))
                        && grid.getCraftingService().isCraftable(AEItemKey.of(Items.BIRCH_PLANKS)),
                        "online terminal sees both encoded patterns");
                logic.setMode(EncodingMode.CRAFTING);
                input.setStack(1,stack(Items.MANGROVE_PLANKS,1));
                input.setStack(4,stack(Items.MANGROVE_PLANKS,1));
                input.setStack(7,stack(Items.STICK,1));
                logic.getBlankPatternInv().setItemDirect(0,AEItems.BLANK_PATTERN.stack(2));
                menu.broadcastChanges();
                PatternCycle.apply(p,new PatternCycle.Request(73,EncodingMode.CRAFTING));
                PatternCycle.apply(p,new PatternCycle.Request(71,EncodingMode.PROCESSING));
                h.assertTrue(input.getStack(1).equals(stack(Items.MANGROVE_PLANKS,1)),"stale menu and mode ignored");
                for (var item : List.of(Items.BIRCH_PLANKS,Items.OAK_PLANKS,Items.ACACIA_PLANKS,Items.BIRCH_PLANKS)) {
                    PatternCycle.apply(p,new PatternCycle.Request(71,EncodingMode.CRAFTING));
                    h.assertTrue(input.getStack(1).equals(stack(item,1)) && input.getStack(4).equals(stack(item,1))
                            && input.getStack(7).equals(stack(Items.STICK,1)), "cycle grouped sword ingredients to "+item+" got "+input.getStack(1));
                }
                h.assertTrue(logic.getBlankPatternInv().getStackInSlot(0).getCount()==2
                        && logic.getEncodedPatternInv().getStackInSlot(0).isEmpty()
                        && grid.getStorageService().getCachedInventory().get(AEItemKey.of(Items.ACACIA_PLANKS))==1000,
                        "no stock extraction or pattern consumption");
                menu.encode();
                var decoded = PatternDetailsHelper.decodePattern(logic.getEncodedPatternInv().getStackInSlot(0),level);
                h.assertTrue(decoded != null && decoded.getPrimaryOutput().equals(stack(Items.WOODEN_SWORD,1)),
                        "AE2 encodes the same wooden sword");
                var encoded = logic.getEncodedPatternInv().getStackInSlot(0).copy();
                logic.setMode(EncodingMode.PROCESSING);
                input.clear();
                input.setStack(0,stack(Items.OAK_PLANKS,20));
                input.setStack(1,stack(Items.STICK,10));
                menu.broadcastChanges();
                var cycle = new PatternCycle.Request(71,EncodingMode.PROCESSING);
                PatternCycle.apply(p,cycle);
                h.assertTrue(input.getStack(0).equals(stack(Items.OAK_PLANKS,20)),"no output keeps input");
                output.setStack(0,stack(Items.STONE,10));
                PatternCycle.apply(p,cycle);
                h.assertTrue(input.getStack(0).equals(stack(Items.OAK_PLANKS,20)),"wrong output keeps input");
                output.setStack(0,stack(Items.WOODEN_SWORD,10));
                PatternCycle.apply(p,cycle);
                h.assertTrue(input.getStack(0).equals(stack(Items.ACACIA_PLANKS,20))
                        && input.getStack(1).equals(stack(Items.STICK,10))
                        && output.getStack(0).equals(stack(Items.WOODEN_SWORD,10))
                        && ItemStack.matches(encoded,logic.getEncodedPatternInv().getStackInSlot(0)),
                        "merged batch changes only its input key and preserves the encoded pattern");
                h.succeed();
            } finally { p.server.getPlayerList().remove(p); }
        });
    }
}
