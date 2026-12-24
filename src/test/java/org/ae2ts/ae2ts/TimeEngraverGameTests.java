package org.ae2ts.ae2ts;

import appeng.api.networking.GridHelper;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.api.config.PowerUnit;
import appeng.api.util.AECableType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.engraver.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeEngraverGameTests {
    private static final BlockPos POS=new BlockPos(2,1,1);
    private static void work(GameTestHelper h,TimeEngraverBlockEntity be,int ticks) {
        for(int i=0;i<ticks;i++)TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
    }
    @GameTest(template="engraver_network_empty",timeoutTicks=160)
    public static void rearConnectionCarriesPowerAndChannelsInEveryFacing(GameTestHelper h) {
        Direction[] facings={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
        for(int i=0;i<facings.length;i++) {
            var pos=new BlockPos(2+i*5,1,2);
            var front=facings[i];
            h.setBlock(pos,TimeEngraverRegistration.BLOCK.get().defaultBlockState().setValue(TimeEngraverBlock.FACING,front));
            h.setBlock(pos.relative(front.getClockWise()),AEBlocks.CREATIVE_ENERGY_CELL.block());
            h.setBlock(pos.relative(front.getOpposite()),AEBlocks.INTERFACE.block());
        }
        h.runAtTickTime(100,()->{
            for(int i=0;i<facings.length;i++) {
                var pos=new BlockPos(2+i*5,1,2);
                var front=facings[i];var back=front.getOpposite();
                var machine=(TimeEngraverBlockEntity)h.getBlockEntity(pos);
                var rearHost=GridHelper.getNodeHost(h.getLevel(),h.absolutePos(pos.relative(back)));
                var rearNode=rearHost.getGridNode(front);
                var machineNode=machine.getGridNode(back);
                h.assertTrue(machineNode!=null && rearNode!=null && rearNode.getGrid()==machineNode.getGrid(),
                        "Rear interface must join the network through the engraver: "+front);
                h.assertTrue(rearNode.isPowered() && rearNode.isActive(),"Power and a channel must reach the rear interface: "+front);
                var link=machineNode.getInWorldConnections().get(back);
                h.assertTrue(link!=null && link.getUsedChannels()>0,"Rear connection must carry a real channel: "+front);
                h.assertTrue(machine.getGridNode(front)==null && !machineNode.getInWorldConnections().containsKey(front),
                        "Front must remain disconnected: "+front);
            }
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void batches2048EightSecondsSpeedCardsAndPersistence(GameTestHelper h) {
        h.setBlock(POS,TimeEngraverRegistration.BLOCK.get());
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.runAtTickTime(40,()->{
            var be=(TimeEngraverBlockEntity)h.getBlockEntity(POS);var inv=be.inventory();
            var front=be.getBlockState().getValue(TimeEngraverBlock.FACING);
            h.assertTrue(be.getCableConnectionType(front)==AECableType.NONE && be.getCableConnectionType(front.getOpposite())==AECableType.COVERED
                    && be.getCableConnectionType(front.getClockWise())==AECableType.COVERED,"Front isolates AE channels and power while back and sides remain connectable");
            h.assertTrue(be.getGridNode(front)==null && be.getGridNode(front.getOpposite())!=null && be.getGridNode(front.getClockWise())!=null,"Only the front must hide the AE grid node");
            h.assertTrue(TimeEngraverBlockEntity.TASK_ENERGY_FE==16_000_000,"Engraver task power budget must be sixteen million FE");
            h.assertTrue(PowerUnit.FE.convertTo(PowerUnit.AE,TimeEngraverBlockEntity.TASK_ENERGY_FE)>0,"Task FE budget must convert to AE power");
            var manager=h.getLevel().getRecipeManager();
            var original=new java.util.ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>(manager.getRecipes());
            var json=com.google.gson.JsonParser.parseString("{\"ingredient\":{\"item\":\"minecraft:diamond\"},\"result\":{\"id\":\"minecraft:iron_ingot\",\"count\":1}}");
            var ops=h.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
            var recipe=TimeEngravingRecipe.CODEC.codec().parse(ops,json).getOrThrow();
            h.assertTrue(recipe.ticks()==160,"Recipe default must be eight seconds at twenty ticks per second");
            var fixtures=new java.util.ArrayList<>(original);
            fixtures.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceLocation.parse("ae2ts:test_engraving_batch"),recipe));
            manager.replaceRecipes(fixtures);
            try {
                h.assertTrue(be.mainNode().getGrid()!=null,"Machine must have a real AE power connection");
                inv.setStackInSlot(0,new ItemStack(Items.DIAMOND,4097));
                work(h,be,159);
                h.assertTrue(inv.getStackInSlot(1).isEmpty() && be.data.get(0)==159 && be.data.get(2)==2048,"Full batch must wait all 160 powered ticks");
                var restored=new TimeEngraverBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());
                restored.loadWithComponents(be.saveWithoutMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
                h.assertTrue(restored.data.get(0)==159 && restored.data.get(1)==160 && restored.data.get(2)==2048 && restored.inventory().getStackInSlot(0).getCount()==4097,"Save must retain a 2048-item batch and exact progress");restored.setRemoved();
                work(h,be,1);
                h.assertTrue(inv.getStackInSlot(0).getCount()==2049 && inv.getStackInSlot(1).getCount()==2048,"First task must process exactly 2048 items");
                work(h,be,160);
                h.assertTrue(inv.getStackInSlot(0).getCount()==1 && inv.getStackInSlot(1).getCount()==4096,"Excess inputs must wait for the next full task");
                work(h,be,159);
                h.assertTrue(inv.getStackInSlot(0).getCount()==1 && inv.getStackInSlot(1).getCount()==4096,"A partial batch still takes eight seconds");
                work(h,be,1);
                h.assertTrue(inv.getStackInSlot(0).isEmpty() && inv.getStackInSlot(1).getCount()==4097,"Partial batch processes only the available input");
                for(int cards=1;cards<=4;cards++) {
                    inv.setStackInSlot(1,ItemStack.EMPTY);inv.setStackInSlot(0,new ItemStack(Items.DIAMOND,2048));
                    inv.setStackInSlot(cards+1,new ItemStack(AEItems.SPEED_CARD.asItem()));
                    int ticks=160/(1<<cards);
                    work(h,be,ticks-1);
                    h.assertTrue(inv.getStackInSlot(1).isEmpty(),"Cards may not finish earlier than their speed multiplier");
                    work(h,be,1);
                    h.assertTrue(inv.getStackInSlot(0).isEmpty() && inv.getStackInSlot(1).getCount()==2048,"Acceleration must shorten time without changing batch output");
                }
                inv.setStackInSlot(0,new ItemStack(Items.DIAMOND,2048));inv.setStackInSlot(1,new ItemStack(Items.IRON_INGOT,65000));
                work(h,be,160);
                h.assertTrue(be.data.get(0)==0 && be.data.get(3)==3 && inv.getStackInSlot(0).getCount()==2048 && inv.getStackInSlot(1).getCount()==65000,"Insufficient output capacity must preserve the whole batch");
            } finally {manager.replaceRecipes(original);}
            h.assertTrue(manager.byKey(net.minecraft.resources.ResourceLocation.parse("ae2ts:test_engraving_batch")).isEmpty(),"Temporary test recipe must be removed");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void registrationCardsMenuSaveAndOutput(GameTestHelper h) {
        h.setBlock(POS,TimeEngraverRegistration.BLOCK.get());
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(POS.relative(Direction.SOUTH),Blocks.CHEST);
        h.runAtTickTime(40,()->{
            var be=(TimeEngraverBlockEntity)h.getBlockEntity(POS);var inv=be.inventory();
            h.assertTrue(TimeEngraverRegistration.ITEM.get().getBlock()==be.getBlockState().getBlock(),"Registered machine item must place the engraver");
            h.assertTrue(GridHelper.getNodeHost(h.getLevel(),be.getBlockPos())==be && be.mainNode().getGrid()!=null,"Engraver must expose a working AE node");
            h.assertTrue(h.getLevel().getRecipeManager().getAllRecipesFor(TimeEngraverRegistration.RECIPE_TYPE.get()).size()>=3,"Engraver must load base processor recipes");
            h.assertTrue(inv.getSlots()==11 && inv.getSlotLimit(0)==65536 && inv.getSlotLimit(1)==65536,"Six input buffers, one output buffer and four independent upgrade slots");
            h.assertTrue(inv.insertItem(0,new ItemStack(AEItems.FLUIX_CRYSTAL.asItem()),false).isEmpty(),"Input buffer accepts stored materials even before recipes are defined");
            h.assertTrue(!inv.insertItem(2,new ItemStack(Items.DIRT),false).isEmpty(),"Card slots must reject unrelated items");
            for(int card=0;card<4;card++) {
                h.assertTrue(inv.insertItem(2+card,new ItemStack(AEItems.SPEED_CARD.asItem(),2),false).getCount()==1,"Each card slot must accept exactly one card");
                h.assertTrue(be.speedMultiplier()==1<<(card+1),"Each installed card must update the processing speed multiplier");
            }
            var player=net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"engraver-menu-test"));
            var absolute=h.absolutePos(POS);player.setPos(absolute.getX()+.5,absolute.getY()+.5,absolute.getZ()+.5);
            var menu=new TimeEngraverMenu(1,player.getInventory(),be);
            h.assertTrue(menu.stillValid(player) && menu.slots.size()==47,"Machine menu must open with eleven machine slots and player inventory");
            menu.clicked(4,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
            h.assertTrue(menu.getCarried().is(AEItems.SPEED_CARD.asItem()) && be.speedMultiplier()==8,"Cards must be removable through the menu");
            menu.clicked(4,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
            h.assertTrue(menu.getCarried().isEmpty() && be.speedMultiplier()==16,"Cards must reinstall without loss");
            int initialMask=be.outputMask();
            h.assertTrue(initialMask==0,"New machines require manual output face selection");
            h.assertTrue(!menu.clickMenuButton(player,14) && !menu.clickMenuButton(player,16)
                    && be.outputMask()==initialMask,"Disabled auto-output must reject face configuration");
            h.assertTrue(menu.clickMenuButton(player,0) && be.autoOutput(),"Auto-output button must operate");
            h.assertTrue(be.outputMask()==0,"Enabling auto-output must leave every face unselected");
            h.assertTrue(menu.clickMenuButton(player,14) && be.outputMask()==16,"Selecting up must not also select the back");
            h.assertTrue(menu.clickMenuButton(player,11) && be.outputMask()==18,"Back output requires explicit selection");
            h.assertTrue(menu.clickMenuButton(player,0) && !be.autoOutput(),"Auto-output must switch off");
            h.assertTrue(!menu.clickMenuButton(player,14) && !menu.clickMenuButton(player,16)
                    && be.outputMask()==18,"Disabling auto-output preserves faces and rejects hidden controls");
            h.assertTrue(menu.clickMenuButton(player,0) && be.autoOutput(),"Auto-output can resume with saved faces");
            menu.setConfiguring(true);for(var slot:menu.slots)h.assertTrue(!slot.isActive(),"Output panel must hide inventory");menu.setConfiguring(false);
            var restored=new TimeEngraverBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());
            restored.loadWithComponents(be.saveWithoutMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
            h.assertTrue(restored.speedMultiplier()==16 && restored.autoOutput() && restored.outputMask()==18,"Cards and configuration must persist");restored.setRemoved();
            // Fixture output exercises export before the user defines real recipes.
            inv.setStackInSlot(1,new ItemStack(Items.IRON_INGOT,7));
            TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            var chest=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,be.getBlockPos().relative(Direction.SOUTH),Direction.NORTH);
            h.assertTrue(chest!=null && chest.getStackInSlot(0).getCount()==7 && inv.getStackInSlot(1).isEmpty(),"Configured auto-output must transfer exact items");
            h.assertTrue(be.data.get(0)==0 && !be.getBlockState().getValue(TimeEngraverBlock.LIT),"Recipe-free machine must remain idle");
            h.assertTrue(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(be.getBlockState()) && !new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(be.getBlockState()),"Harvest level must be iron or better");
            inv.setStackInSlot(0,new ItemStack(Items.DIAMOND,3));
            h.destroyBlock(POS);
            h.assertItemEntityCountIs(AEItems.SPEED_CARD.asItem(),POS,3,4);
            h.assertItemEntityCountIs(Items.DIAMOND,POS,3,3);
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void largeBuffersSafeTransfersSidesAndPersistence(GameTestHelper h) {
        h.setBlock(POS,TimeEngraverRegistration.BLOCK.get());
        h.setBlock(POS.relative(Direction.SOUTH),Blocks.CHEST);
        h.runAtTickTime(30,()->{
            var be=(TimeEngraverBlockEntity)h.getBlockEntity(POS);var inv=be.inventory();
            var input=new ItemStack(Items.DIAMOND,65536);
            h.assertTrue(inv.insertItem(0,input.copyWithCount(65537),false).getCount()==1 && inv.getStackInSlot(0).getCount()==65536,"Input must accept exactly 65536 and return overflow");
            inv.setStackInSlot(1,new ItemStack(Items.IRON_INGOT,65536));
            h.assertTrue(inv.insertItem(1,new ItemStack(Items.IRON_INGOT),false).getCount()==1,"Output remains extraction-only");
            var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try {
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer,input);
                h.assertTrue(ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer).getCount()==65536,"Menu item synchronization must preserve counts above 65535");
            } finally {buffer.release();}
            inv.setStackInSlot(0,input.copyWithCount(65535));
            for(var side:Direction.values()) {
                h.assertTrue(be.automation(side).isItemValid(0,input) && be.automation(side).insertItem(0,input.copyWithCount(1),true).isEmpty(),"Every face must allow input");
            }
            inv.setStackInSlot(0,input);
            var restored=new TimeEngraverBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());
            var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());saved.putInt("inputMask",0);
            restored.loadWithComponents(saved,h.getLevel().registryAccess());
            h.assertTrue(restored.inventory().getStackInSlot(0).getCount()==65536 && restored.inventory().getStackInSlot(1).getCount()==65536,"Both full buffers survive saves without truncation");
            restored.inventory().setStackInSlot(0,input.copyWithCount(65535));
            for(var side:Direction.values())h.assertTrue(restored.automation(side).insertItem(0,input.copyWithCount(1),true).isEmpty(),"Old disabled input settings must be ignored after reload");
            h.assertTrue(!restored.saveWithoutMetadata(h.getLevel().registryAccess()).contains("inputMask"),"Removed input setting must not be saved");restored.setRemoved();
            var player=net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"large-engraver-test"));
            var pos=h.absolutePos(POS);player.setPos(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);player.getInventory().clearContent();
            var menu=new TimeEngraverMenu(1,player.getInventory(),be);
            for(int slot=0;slot<2;slot++) {
                h.assertTrue(menu.slots.get(slot).getMaxStackSize()==65536,"Menu capacities must agree with storage");
                menu.clicked(slot,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
                h.assertTrue(menu.getCarried().getCount()==64 && inv.getStackInSlot(slot).getCount()==65472,"Normal clicks may only withdraw legal stacks");
                menu.setCarried(ItemStack.EMPTY);
                inv.setStackInSlot(slot,inv.getStackInSlot(slot).copyWithCount(65536));
                menu.quickMoveStack(player,slot);
                h.assertTrue(inv.getStackInSlot(slot).getCount()==65472,"Shift withdrawals are capped to one ordinary stack");
                int total=0;for(var stack:player.getInventory().items) {h.assertTrue(stack.isEmpty() || stack.getCount()<=stack.getMaxStackSize(),"Player inventory must never contain oversized stacks");total+=stack.getCount();}
                h.assertTrue(total==64,"Shift transfer must preserve exact quantities");
                player.getInventory().clearContent();
                player.getInventory().setItem(0,ItemStack.EMPTY);
                menu.clicked(slot,0,net.minecraft.world.inventory.ClickType.SWAP,player);
                h.assertTrue(player.getInventory().getItem(0).getCount()==64 && inv.getStackInSlot(slot).getCount()==65408,"Hotbar withdrawals must preserve quantities");
                player.getInventory().clearContent();
            }
            inv.setStackInSlot(1,new ItemStack(Items.IRON_INGOT,65536));
            menu.setCarried(new ItemStack(Items.IRON_INGOT,12));
            menu.clicked(1,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
            h.assertTrue(menu.getCarried().getCount()==64 && inv.getStackInSlot(1).getCount()==65484,"Output pickup only fills the space in the carried stack");
            menu.setCarried(new ItemStack(Items.DIRT,32));menu.clicked(1,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
            h.assertTrue(menu.getCarried().is(Items.DIRT) && inv.getStackInSlot(1).is(Items.IRON_INGOT),"Output may not swap with unrelated carried items");menu.setCarried(ItemStack.EMPTY);
            for(int id=20;id<=26;id++)h.assertTrue(!menu.clickMenuButton(player,id),"Removed input controls must be rejected");
            h.assertTrue(be.outputMask()==0,"Removed controls must not select an output face");
            inv.setStackInSlot(1,new ItemStack(Items.IRON_INGOT,65536));be.toggleAutoOutput();
            TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            var chest=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,be.getBlockPos().relative(Direction.SOUTH),Direction.NORTH);
            h.assertTrue(chest!=null && chest.getStackInSlot(0).isEmpty() && inv.getStackInSlot(1).getCount()==65536,"Enabling auto-output without selecting a face must retain all output");
            be.toggleOutputSide(1);
            TimeEngraverBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            h.assertTrue(chest!=null && chest.getStackInSlot(0).getCount()==64 && inv.getStackInSlot(1).getCount()==65472,"Auto-output offers a legal stack while retaining the huge remainder");
            be.toggleAutoOutput();inv.setStackInSlot(0,input);inv.setStackInSlot(1,new ItemStack(Items.IRON_INGOT,65536));
            h.destroyBlock(POS);
            h.assertItemEntityCountIs(Items.DIAMOND,POS,3,65536);h.assertItemEntityCountIs(Items.IRON_INGOT,POS,3,65536);
            h.succeed();
        });
    }
}
