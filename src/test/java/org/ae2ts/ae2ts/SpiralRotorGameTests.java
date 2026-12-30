package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.lithography.*;

@GameTestHolder("ae2ts_molecular")
@PrefixGameTestTemplate(false)
public final class SpiralRotorGameTests {
    @GameTest(template="empty", batch="rotor_recipe")
    public static void fourChipsAndFiveIronIngots(GameTestHelper h) {
        var level = h.getLevel();
        var chip = ModItem.MECHANICAL_CHIP.toStack();
        var iron = new ItemStack(Items.IRON_INGOT);
        var slots = java.util.List.of(iron, chip, iron, chip, iron, chip, iron, chip, iron);
        var input = CraftingInput.of(3, 3, slots);
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
        h.assertTrue(recipe.id().toString().equals("ae2ts:spiral_rotor"), "Workbench resolves the rotor recipe");
        var result = recipe.value().assemble(input, level.registryAccess());
        h.assertTrue(ItemStack.matches(result, ModItem.SPIRAL_ROTOR.toStack()), "Four chips and five iron ingots yield one rotor");
        h.assertTrue(recipe.value().getRemainingItems(input).stream().allMatch(ItemStack::isEmpty), "No ingredients are returned");
        for (int i = 0; i < slots.size(); i++) {
            var changed = new java.util.ArrayList<>(slots);
            changed.set(i, ItemStack.EMPTY);
            h.assertFalse(recipe.value().matches(CraftingInput.of(3, 3, changed), level), "Missing ingredient in slot " + i);
            changed.set(i, i % 2 == 0 ? chip : iron);
            h.assertFalse(recipe.value().matches(CraftingInput.of(3, 3, changed), level), "Wrong ingredient in slot " + i);
        }
        h.succeed();
    }

    private static void click(net.minecraft.server.level.ServerPlayer player, BlockPos pos) {
        var hit = new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), Direction.NORTH, pos, false);
        var event = new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(
                player, net.minecraft.world.InteractionHand.MAIN_HAND, pos, hit);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
    }

    @GameTest(template="empty", batch="rotor_hand", timeoutTicks=100)
    public static void insertAndRetrieveRotorsOnExistingInput(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(2, 10, 2));
        for (var cell : LithographyStructure.cells()) level.setBlock(origin.offset(cell.pos()), cell.state(), 3);
        var pos = origin.offset(3, 0, 0);
        var be = (LithographyInputEntity) level.getBlockEntity(pos);
        var old = new net.neoforged.neoforge.items.ItemStackHandler(9);
        for (int i=0; i<9; i++) old.setStackInSlot(i, ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.toStack(64));
        var tag = be.saveWithoutMetadata(level.registryAccess());
        tag.put("Input",old.serializeNBT(level.registryAccess()));
        be.loadWithComponents(tag,level.registryAccess());
        h.assertTrue(be.input().getSlots()==10 && be.input().getStackInSlot(8).getCount()==64,"Old nine slots migrate intact");
        var player=GameTestPlayers.create(h);
        try {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setPos(pos.getCenter().add(0,0,-2));
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.SPIRAL_ROTOR.toStack(8));
            click(player,pos);
            h.assertTrue(player.getMainHandItem().isEmpty() && be.rotors()==8 && be.automatic(),"Eight rotors transfer to the spare slot");
            player.setShiftKeyDown(true);
            click(player,pos);
            h.assertTrue(be.rotors()==0 && player.getInventory().countItem(ModItem.SPIRAL_ROTOR.get())==8
                    && !be.automatic(),"Sneak-use returns the stack and restores manual operation");
            var rows = new int[16];
            rows[0] = 0x8000;
            tag.putIntArray("CutRows",rows);
            be.loadWithComponents(tag,level.registryAccess());
            be.input().insertItem(9, ModItem.SPIRAL_ROTOR.toStack(),false);
            be.tickCut();
            h.assertTrue(!be.automatic() && be.cutRow(0)==0x8000 && be.rotorStep()==-1,"Inserting a rotor preserves unfinished manual work");
            be.control(5);
            h.assertTrue(be.automatic() && be.pendingExport().is(ModItem.ETCHED_MONOCRYSTALLINE_SILICON.get()),
                    "Only the next wafer becomes automatic");
            h.succeed();
        } finally { player.discard(); }
    }

    @GameTest(template="empty", batch="rotor", timeoutTicks=200)
    public static void actualRotorSequenceAndRecovery(GameTestHelper h) {
        var level=h.getLevel();
        level.setDayTime(6000);
        var origin=h.absolutePos(new BlockPos(40,180,40));
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
            level.setChunkForced((origin.getX()>>4)+x,(origin.getZ()>>4)+z,true);
        for(var c:LithographyStructure.cells())level.setBlock(origin.offset(c.pos()),c.state(),3);
        var pos=origin.offset(3,0,0);
        var input=(LithographyInputEntity)level.getBlockEntity(pos);
        var receiver=origin.offset(2,3,1);
        var lens=receiver.above(3);
        for(int y=1;y<=20;y++)level.setBlock(receiver.above(y),Blocks.AIR.defaultBlockState(),3);
        for(var side:new Direction[]{Direction.EAST,Direction.WEST})
            level.setBlock(lens.relative(side),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        level.setBlock(lens,LensRegistration.LENS.get().defaultBlockState(),3);
        h.runAfterDelay(10,()->{
            var handler=level.getCapability(Capabilities.ItemHandler.BLOCK,pos,Direction.DOWN);
            h.assertTrue(handler!=null && input.hasCutPower(),"Machine has real light and an input capability");
            var rotor=ModItem.SPIRAL_ROTOR.toStack();
            var wafer=ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.toStack(3);
            h.assertTrue(handler.insertItem(0,rotor,true).isEmpty() && input.rotors()==0,"Simulated insertion changes nothing");
            h.assertTrue(handler.insertItem(0,rotor,false).isEmpty() && input.displayed().isEmpty(),"Rotor is never displayed as silicon");
            input.tickCut();
            h.assertTrue(input.rotors()==1 && !input.running() && !input.exportChip(),"Rotor alone cannot create chips");
            h.assertTrue(!handler.insertItem(1,ModItem.HALF_DOPED_MONOCRYSTALLINE_SILICON.toStack(),false).isEmpty(),"Intermediate rejected");
            h.assertTrue(handler.insertItem(1,wafer,false).isEmpty() && input.displayed().is(wafer.getItem()),"Wafer accepted after rotor");
            h.assertTrue(RotorProgram.size()==52,"All 52 cuts are executed");
            boolean cw=false,ccw=false,up=false,down=false;
            for(int t=1;t<=520;t++){
                input.tickCut();
                if(t==65) {
                    h.assertTrue(!input.control(5)&&!input.control(0)&&!input.control(4),"Manual input cannot corrupt the rotor pass");
                    level.setBlock(receiver.above(),Blocks.STONE.defaultBlockState(),3);
                    SpectrumNetwork.recalculate(level);
                    for(int n=0;n<25;n++)input.tickCut();
                    h.assertTrue(input.rotorStep()==6 && input.progress()==5 && !input.running(),"Lost light freezes mid-turn");
                    level.setBlock(receiver.above(),Blocks.AIR.defaultBlockState(),3);
                    SpectrumNetwork.recalculate(level);
                }
                if(t==159) {
                    var saved=input.saveWithoutMetadata(level.registryAccess());
                    input.loadWithComponents(saved,level.registryAccess());
                    h.assertTrue(input.rotorStep()==15&&input.progress()==9&&input.rotors()==1,"Save/reload preserves the ninth tick and rotor");
                }
                if(t==300) {
                    h.assertTrue(handler.insertItem(0,ModItem.SPIRAL_ROTOR.toStack(12),false).isEmpty(),"Additional rotors are accepted");
                }
                if(t==520)break;
                int step=t/10;
                h.assertTrue(input.rotorStep()==step && input.progress()==t%10,"10 powered ticks per cell at tick "+t);
                int count=0;
                for(int r=0;r<16;r++)count+=Integer.bitCount(input.cutRow(r));
                h.assertTrue(count==step,"Exactly one new cell per step at tick "+t);
                if(step>0&&t%10==1){
                    var m=RotorProgram.motion(step,1);
                    var prev=RotorProgram.cell(step-1);
                    cw|=m.angle()>90*prev.quarterTurns();
                    ccw|=m.angle()<90*prev.quarterTurns();
                    down|=m.row()>prev.row();
                    up|=m.row()<prev.row();
                }
            }
            h.assertTrue(cw&&ccw&&up&&down,"Both rotation and both travel directions animate");
            h.assertTrue(input.pendingExport().is(ModItem.CHIP_SUBSTRATE.get())&&handler.getStackInSlot(1).getCount()==2,
                    "Missing destination holds exactly one correct substrate after 520 ticks");
            input.loadWithComponents(input.saveWithoutMetadata(level.registryAccess()),level.registryAccess());
            level.setBlock(pos.below(),Blocks.BARREL.defaultBlockState(),3);
            var barrel=(BarrelBlockEntity)level.getBlockEntity(pos.below());
            for(int i=0;i<barrel.getContainerSize();i++)barrel.setItem(i,new ItemStack(Items.DIRT,64));
            for(int t=0;t<32;t++)input.tickCut();
            h.assertTrue(!input.pendingExport().isEmpty()&&handler.getStackInSlot(1).getCount()==2&&input.rotorStep()==-1,
                    "Blocked output survives retries and prevents further consumption");
            barrel.clearContent();
            for(int t=0;t<10&&!input.pendingExport().isEmpty();t++)input.tickCut();
            h.assertTrue(barrel.getItem(0).is(ModItem.CHIP_SUBSTRATE.get())&&barrel.getItem(0).getCount()==1,"Retry exports once");
            for(int t=0;t<1040;t++)input.tickCut();
            h.assertTrue(barrel.getItem(0).getCount()==3&&input.rotors()==13&&input.displayed().isEmpty()
                    &&input.pendingExport().isEmpty()&&!input.running(),"Two more full cycles at fixed speed, all rotors retained");
            for(int t=0;t<40;t++)input.tickCut();
            h.assertTrue(barrel.getItem(0).getCount()==3&&handler.extractItem(0,1,false).isEmpty(),"No repeat or external extraction");
            h.succeed();
        });
    }
}
