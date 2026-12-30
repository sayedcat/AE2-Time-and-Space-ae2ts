package org.ae2ts.ae2ts;

import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.assembly.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpacetimeAssemblyMachineGameTests {
    private static final BlockPos POS = new BlockPos(2,1,2);
    private static SpacetimeAssemblyBlockEntity place(GameTestHelper h) {
        h.setBlock(POS,SpacetimeAssemblyRegistration.BLOCK.get());
        return (SpacetimeAssemblyBlockEntity)h.getBlockEntity(POS);
    }
    private static void energy(SpacetimeAssemblyBlockEntity be,double amount) {
        var tag=new CompoundTag();tag.putDouble("StoredEnergyFE",amount);be.energyBuffer().load(tag);
    }
    @GameTest(template="empty",timeoutTicks=120)
    public static void realAeNetworkAndHundredMillionFe(GameTestHelper h) {
        var be=place(h);
        h.runAtTickTime(20,()->{
            h.assertTrue(be.deviceStatus().equals("offline"),"Disconnected machine is offline");
            h.setBlock(POS.relative(Direction.WEST),AEBlocks.CREATIVE_ENERGY_CELL.block());
        });
        h.runAtTickTime(80,()->{
            h.assertTrue(GridHelper.getNodeHost(h.getLevel(),be.getBlockPos())==be,"Real AE node capability");
            h.assertTrue(be.mainNode().getNode()!=null && !be.mainNode().getNode().hasFlag(GridFlags.REQUIRE_CHANNEL),"Working machine needs power but no channel");
            h.assertTrue(be.deviceStatus().equals("online") && be.energyBuffer().getEnergyStored()==100_000_000,"Real AE energy fills 100M FE and reports online");
            var cap=h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,be.getBlockPos(),null);
            h.assertTrue(cap==be.energyBuffer() && cap.receiveEnergy(1000,false)==0 && cap.extractEnergy(1000,false)==0,"Jade reads actual energy, external capability cannot fabricate energy");
            h.setBlock(POS.relative(Direction.WEST),Blocks.AIR);
        });
        h.runAtTickTime(105,()->{
            h.assertTrue(be.deviceStatus().equals("offline"),"Removing power updates real online status");
            h.assertTrue(be.energyBuffer().getEnergyStored()==100_000_000,"Idle storage is retained offline");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void allInputsOpenAndOutputFacesRespectRotationAndSimulation(GameTestHelper h) {
        var be=place(h);
        for(var front:Direction.Plane.HORIZONTAL) {
            h.setBlock(POS,be.getBlockState().setValue(SpacetimeAssemblyBlock.FACING,front));
            be.clearOutputSides();
            for(int i=0;i<6;i++) {
                var handler=be.automation(be.relativeDirection(i));
                for(int slot=0;slot<9;slot++) {
                    h.assertTrue(handler.getSlots()==10 && handler.insertItem(slot,new ItemStack(Items.DIAMOND),true).isEmpty(),"Every input accepts items from every face by default");
                    h.assertTrue(be.inventory().getStackInSlot(slot).isEmpty(),"Simulation does not change inputs");
                }
                var otherFace=be.automation(be.relativeDirection((i+1)%6));
                be.inventory().setStackInSlot(9,new ItemStack(Items.GOLD_INGOT,8));
                h.assertTrue(handler.extractItem(9,8,true).isEmpty(),"Input face does not enable output");
                be.toggleOutputSide(i);
                h.assertTrue(handler.extractItem(9,8,true).getCount()==8 && be.inventory().getStackInSlot(9).getCount()==8,"Retained handler observes output change and simulation");
                h.assertTrue(!handler.insertItem(9,new ItemStack(Items.DIAMOND),false).isEmpty() && handler.extractItem(0,8,false).isEmpty(),"No output insertion or input extraction");
                h.assertTrue(otherFace.extractItem(9,8,true).isEmpty() && otherFace.insertItem(0,new ItemStack(Items.DIAMOND),true).isEmpty(),"Unselected output face still permits input");
                be.toggleOutputSide(i);
                h.assertTrue(handler.insertItem(0,new ItemStack(Items.DIAMOND),true).isEmpty() && handler.extractItem(9,8,true).isEmpty(),"Output changes never disable input");
            }
            h.assertTrue(be.automation(null).insertItem(0,new ItemStack(Items.DIAMOND),true).isEmpty() && be.automation(null).extractItem(9,8,true).isEmpty(),"Unsided input is open and output still requires an enabled face");
        }
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void assemblyCapacityAcrossSlotsAutomationAndReload(GameTestHelper h) {
        var be=place(h);
        var player=GameTestPlayers.create(h);
        try {
            player.setPos(be.getBlockPos().getCenter());
            var menu=new SpacetimeAssemblyMenu(1,player.getInventory(),be);
            var client=new SpacetimeAssemblyMenu(2,player.getInventory(),(SpacetimeAssemblyBlockEntity)null);
            var handler=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,be.getBlockPos(),Direction.UP);
            for(int i=0;i<14;i++){
                int expected=i<10?8192:1;
                h.assertTrue(menu.getSlot(i).getMaxStackSize()==expected&&client.getSlot(i).getMaxStackSize()==expected,
                        "Both menus agree on capacity of slot "+i);
                if(i<10)h.assertTrue(handler.getSlotLimit(i)==expected,"Automation capacity "+i);
            }
            for(int i=0;i<9;i++){
                var offered=new ItemStack(Items.IRON_INGOT,8193);
                h.assertTrue(handler.insertItem(i,offered,true).getCount()==1&&handler.getStackInSlot(i).isEmpty(),"Side-effect free simulation");
                h.assertTrue(handler.insertItem(i,offered,false).getCount()==1&&handler.getStackInSlot(i).getCount()==8192,"Only excess is returned");
            }
            menu.setCarried(new ItemStack(Items.IRON_INGOT,64));
            menu.clicked(0,0,ClickType.PICKUP,player);
            h.assertTrue(menu.getCarried().getCount()==64,"Full input refuses a manual deposit");
            be.inventory().extractItem(0,1,false);
            menu.clicked(0,0,ClickType.PICKUP,player);
            h.assertTrue(menu.getCarried().getCount()==63,"Only the final missing item was deposited");
            be.inventory().setStackInSlot(9,new ItemStack(Items.DIAMOND,8192));
            var registry=h.getLevel().registryAccess();
            be.loadWithComponents(be.saveWithoutMetadata(registry),registry);
            for(int i=0;i<10;i++)h.assertTrue(handler.getStackInSlot(i).getCount()==8192,"Full stack survives reload "+i);
            be.toggleOutputSide(4);
            h.assertTrue(handler.extractItem(9,8192,false).getCount()==64&&handler.getStackInSlot(9).getCount()==8128,
                    "One normal stack leaves the output without losing the rest");
        } finally {h.getLevel().getServer().getPlayerList().remove(player);}
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=60)
    public static void menuNineInputsCardsAndSecureSideCommands(GameTestHelper h) {
        var be=place(h);var player=GameTestPlayers.create(h);
        try {
            player.setPos(be.getBlockPos().getCenter());player.getInventory().clearContent();
            var menu=new SpacetimeAssemblyMenu(1,player.getInventory(),be);
            h.assertTrue(menu.stillValid(player) && menu.slots.size()==50,"Fourteen machine and thirty-six player slots");
            for(int i=0;i<9;i++)h.assertTrue(menu.slots.get(i).x==20+i%3*18 && menu.slots.get(i).y==20+i/3*18,"Nine inputs use 3x3 grid");
            h.assertTrue(menu.slots.get(9).x==122 && menu.slots.get(9).y==38 && !menu.slots.get(9).mayPlace(new ItemStack(Items.DIRT)),"Right output rejects manual insertion");
            player.getInventory().setItem(9,new ItemStack(AEItems.SPEED_CARD.asItem(),5));
            menu.quickMoveStack(player,14);
            h.assertTrue(be.speedMultiplier()==16 && player.getInventory().getItem(9).getCount()==1,"Four cards installed, excess stays in inventory; multiplier="+be.speedMultiplier()+", remainder="+player.getInventory().getItem(9)+", slots="+java.util.stream.IntStream.range(10,14).mapToObj(i->be.inventory().getStackInSlot(i).toString()).toList());
            for(int i=10;i<14;i++)h.assertTrue(be.inventory().getStackInSlot(i).getCount()==1 && !menu.slots.get(i).mayPlace(new ItemStack(Items.DIRT)),"Cards limited to one speed card per slot");
            player.getInventory().setItem(10,new ItemStack(Items.IRON_INGOT,64));menu.quickMoveStack(player,15);
            h.assertTrue(be.inventory().getStackInSlot(0).getCount()==64,"Shift inserts materials into inputs");
            be.inventory().setStackInSlot(9,new ItemStack(Items.DIAMOND,12));menu.quickMoveStack(player,9);
            h.assertTrue(be.inventory().getStackInSlot(9).isEmpty() && player.getInventory().countItem(Items.DIAMOND)==12,"Shift withdraws real output");
            menu.setCarried(new ItemStack(Items.DIRT));menu.clicked(9,0,ClickType.PICKUP,player);
            h.assertTrue(be.inventory().getStackInSlot(9).isEmpty() && menu.getCarried().getCount()==1,"Manual output insertion is rejected");
            h.assertTrue(!menu.clickMenuButton(player,10) && !menu.clickMenuButton(player,16),"Output configuration unavailable while auto export is off, like injector and engraver");
            h.assertTrue(menu.clickMenuButton(player,0) && menu.clickMenuButton(player,16) && menu.clickMenuButton(player,15),"Enable export before selecting output faces");
            h.assertTrue(be.outputMask()==32 && be.autoOutput(),"Output controls use the same command IDs as the other machines");
            h.assertTrue(menu.clickMenuButton(player,0) && be.outputMask()==32 && !menu.clickMenuButton(player,15),"Turning export off retains output selection and blocks edits");
            for(var side:Direction.values())h.assertTrue(be.automation(side).insertItem(8,new ItemStack(Items.DIAMOND),true).isEmpty(),"All inputs remain open through output configuration");
            h.assertTrue(!menu.clickMenuButton(player,20) && !menu.clickMenuButton(player,26),"Removed face commands cannot alter input or output settings");
            h.assertTrue(!menu.clickMenuButton(player,999),"Unknown commands rejected");
            player.setPos(be.getBlockPos().getCenter().add(20,0,0));
            h.assertTrue(!menu.stillValid(player) && !menu.clickMenuButton(player,0),"Remote commands rejected");
            player.setPos(be.getBlockPos().getCenter());player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            h.assertTrue(!menu.clickMenuButton(player,0),"Spectators cannot reconfigure machine");
        } finally {h.getLevel().getServer().getPlayerList().remove(player);}
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void energyPacketsInventorySettingsAndLegacySave(GameTestHelper h) {
        var be=place(h);var player=GameTestPlayers.create(h);
        try {
            var server=new SpacetimeAssemblyMenu(1,player.getInventory(),be);
            var client=new SpacetimeAssemblyMenu(1,player.getInventory(),(SpacetimeAssemblyBlockEntity)null);
            server.addSlotListener(new ContainerListener(){
                @Override public void slotChanged(AbstractContainerMenu menu,int index,ItemStack stack){}
                @Override public void dataChanged(AbstractContainerMenu menu,int index,int value){client.setData(index,(short)value);}
            });
            for(int value:new int[]{0,32768,65535,65536,99_999_999,100_000_000,0}) {
                energy(be,value);server.broadcastChanges();
                h.assertTrue(client.energyStored()==value && client.energyCapacity()==100_000_000,"Signed 16-bit menu packets preserve 100M FE");
                h.assertTrue(client.progress()==0 && client.duration()==0,"No invented processing progress");
            }
            for(int i=0;i<14;i++)be.inventory().setStackInSlot(i,new ItemStack(i>=10?AEItems.SPEED_CARD.asItem():Items.IRON_INGOT,i>=10?1:i+1));
            be.toggleOutputSide(5);be.toggleAutoOutput();energy(be,12_345_678.5);
            var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());
            var restored=new SpacetimeAssemblyBlockEntity(be.getBlockPos(),be.getBlockState());
            restored.loadWithComponents(saved,h.getLevel().registryAccess());
            for(int i=0;i<14;i++)h.assertTrue(ItemStack.matches(restored.inventory().getStackInSlot(i),be.inventory().getStackInSlot(i)),"Every slot survives reload");
            h.assertTrue(restored.outputMask()==32 && restored.autoOutput() && restored.energyBuffer().storedFE()==12_345_678.5,"Settings and exact FE survive reload");restored.setRemoved();
            var legacy=new SpacetimeAssemblyBlockEntity(be.getBlockPos(),be.getBlockState());legacy.loadWithComponents(new CompoundTag(),h.getLevel().registryAccess());
            h.assertTrue(legacy.inventory().getSlots()==14 && legacy.outputMask()==0 && !legacy.autoOutput() && legacy.energyBuffer().getEnergyStored()==0,"Old renderer-only saves gain safe defaults");legacy.setRemoved();
            saved.putInt("inputMask",0);
            var oldConfigured=new SpacetimeAssemblyBlockEntity(be.getBlockPos(),be.getBlockState());oldConfigured.loadWithComponents(saved,h.getLevel().registryAccess());
            for(var side:Direction.values())h.assertTrue(oldConfigured.automation(side).insertItem(0,new ItemStack(Items.IRON_INGOT),true).isEmpty(),"Old disabled input configuration cannot block six-face input");
            h.assertTrue(oldConfigured.outputMask()==32 && oldConfigured.autoOutput() && !oldConfigured.saveWithoutMetadata(h.getLevel().registryAccess()).contains("inputMask"),"Legacy input setting is discarded while output and inventory survive");oldConfigured.setRemoved();
        } finally {h.getLevel().getServer().getPlayerList().remove(player);}
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void selectedAutomaticOutputAndIdleDoesNotProcess(GameTestHelper h) {
        var be=place(h);
        h.setBlock(POS.relative(Direction.SOUTH),Blocks.CHEST);h.setBlock(POS.relative(Direction.EAST),Blocks.CHEST);
        var chosen=(ChestBlockEntity)h.getBlockEntity(POS.relative(Direction.SOUTH));
        var other=(ChestBlockEntity)h.getBlockEntity(POS.relative(Direction.EAST));
        be.inventory().setStackInSlot(0,new ItemStack(Items.DIAMOND,4));
        be.inventory().setStackInSlot(9,new ItemStack(Items.GOLD_INGOT,16));
        be.toggleOutputSide(1);energy(be,100_000_000);
        SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(chosen.isEmpty() && be.inventory().getStackInSlot(9).getCount()==16,"Automatic export defaults off");
        be.toggleAutoOutput();SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(chosen.countItem(Items.GOLD_INGOT)==16 && other.isEmpty() && be.inventory().getStackInSlot(9).isEmpty(),"Only selected face receives real output");
        be.inventory().setStackInSlot(9,new ItemStack(Items.GOLD_INGOT,8));be.clearOutputSides();
        for(int i=0;i<30;i++)SpacetimeAssemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.inventory().getStackInSlot(9).getCount()==8 && be.inventory().getStackInSlot(0).getCount()==4 && !be.working() && be.energyBuffer().getEnergyStored()==100_000_000,"No selected output and no recipe means no transfer, fabricated work or energy consumption");
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=50)
    public static void removalReturnsRealInventoryAndDestroysNetworkNode(GameTestHelper h) {
        var be=place(h);
        h.runAtTickTime(15,()->{
            int expected=0;
            for(int i=0;i<14;i++) {
                int count=i<10?i+1:1;expected+=count;
                be.inventory().setStackInSlot(i,new ItemStack(i<10?Items.IRON_INGOT:AEItems.SPEED_CARD.asItem(),count));
            }
            h.assertTrue(be.mainNode().getNode()!=null,"Node initialized before removal");
            h.getLevel().destroyBlock(be.getBlockPos(),false);
            int actual=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(1)).stream().mapToInt(item->item.getItem().getCount()).sum();
            h.assertTrue(actual==expected,"Removal returns all real input/output/card items once");
            h.assertTrue(be.isRemoved() && be.mainNode().getNode()==null,"Removal destroys AE node");
            h.succeed();
        });
    }
}
