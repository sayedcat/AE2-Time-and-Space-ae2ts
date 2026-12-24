package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.transform.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeInfusedCircuitGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void cancelReloadAndRetrieveBoard(GameTestHelper h) {
        BlockPos support = new BlockPos(2,1,2);
        h.setBlock(support, Blocks.STONE);
        var player = GameTestPlayers.create(h);
        player.setShiftKeyDown(true);
        BlockPos absolute = h.absolutePos(support);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0,.5,0), Direction.UP, absolute, false);
        var stack = new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(),64);
        h.assertTrue(TimeTransformPlacement.place(player,stack,hit), "Board must place on the ground");
        var display = h.getLevel().getEntitiesOfClass(TimeCrystalDisplay.class,new AABB(absolute).inflate(2)).stream().filter(e -> !e.isRemoved()).findFirst().orElseThrow();
        for (int i=0;i<600;i++) display.tick();
        player.setShiftKeyDown(false);
        display.interact(player,InteractionHand.MAIN_HAND);
        h.assertTrue(display.isRemoved() && player.getInventory().countItem(ModItem.FIXED_TIME_CIRCUIT.get())==1, "Early retrieval must return original board");
        for (int i=0;i<1300;i++) display.tick();
        h.assertTrue(player.getInventory().countItem(ModItem.TIME_INFUSED_CIRCUIT.get())==0, "Cancelled board must not create output");
        player.setShiftKeyDown(true);
        h.assertTrue(TimeTransformPlacement.place(player,stack,hit), "Board must be replaceable");
        h.assertTrue(stack.getCount()==62, "Each placement must consume only one board");
        display=h.getLevel().getEntitiesOfClass(TimeCrystalDisplay.class,new AABB(absolute).inflate(2)).stream().filter(e -> !e.isRemoved()).findFirst().orElseThrow();
        h.assertTrue(display.elapsedTicks()==0, "Replacement must start a fresh timer");
        for (int i=0;i<400;i++) display.tick();
        var tag=new CompoundTag();
        display.save(tag);
        display.discard();
        var loaded=(TimeCrystalDisplay)EntityType.loadEntityRecursive(tag,h.getLevel(),e -> e);
        h.assertTrue(loaded!=null && loaded.elapsedTicks()==400,"Board transformation must preserve progress through save/reload");
        h.getLevel().addFreshEntity(loaded);
        for (int i=0;i<799;i++) loaded.tick();
        h.assertTrue(loaded.getItem().is(ModItem.FIXED_TIME_CIRCUIT.get()), "Board must not convert early after reload");
        loaded.tick();
        h.assertTrue(loaded.getItem().is(ModItem.TIME_INFUSED_CIRCUIT.get()), "Board must convert at 1200 loaded ticks");
        for(int i=0;i<player.getInventory().items.size();i++) player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        player.setShiftKeyDown(false);
        loaded.interact(player,InteractionHand.MAIN_HAND);
        h.assertFalse(loaded.isRemoved(), "Full inventory must leave the finished board on the ground");
        player.getInventory().setItem(9,ItemStack.EMPTY);
        loaded.interact(player,InteractionHand.MAIN_HAND);
        h.assertTrue(loaded.isRemoved() && player.getInventory().getItem(9).is(ModItem.TIME_INFUSED_CIRCUIT.get()), "Right-click must put finished board directly into the inventory");
        loaded.interact(player,InteractionHand.OFF_HAND);
        h.assertTrue(player.getInventory().countItem(ModItem.TIME_INFUSED_CIRCUIT.get())==1, "Repeated retrieval must not duplicate board");
        h.succeed();
    }
}