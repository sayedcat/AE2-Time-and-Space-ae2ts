package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageCells;
import appeng.api.util.AEColor;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.terminal.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpacetimeInventoryTerminalGameTests {
    @GameTest(template="empty",timeoutTicks=140)
    public static void overviewWithoutMarkerSelectsExactItemAndRejectsForgedClicks(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());var pos=h.absolutePos(new BlockPos(2,1,1));
        PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var part=PartHelper.setPart(h.getLevel(),pos,Direction.NORTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));drive.getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_64K.stack());
        h.runAtTickTime(65,()->{
            var net=part.getMainNode().getGrid().getStorageService().getInventory();var source=IActionSource.ofMachine(drive);
            var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
            net.insert(iron,40,Actionable.MODULATE,source);net.extract(iron,7,Actionable.MODULATE,source);
            net.insert(gold,10,Actionable.SIMULATE,source);
            var player=GameTestPlayers.create(h);player.setPos(pos.getCenter());part.onUseWithoutItem(player,player.position());var menu=(SpacetimeInventoryMenu)player.containerMenu;menu.broadcastChanges();
            h.assertTrue(menu.slots.size()==1&&part.marker().isEmpty(),"No player slots and no marker required for overview");
            h.assertTrue(menu.activityRows().size()==2&&menu.activityRows().stream().allMatch(r->r.icon().equals("minecraft:iron_ingot")),"Only successful changing item appears in both directions");
            var row=menu.activityRows().getFirst();menu.selectActivity("forged");h.assertTrue(part.marker().isEmpty(),"Forged monitor token refused");
            menu.selectActivity(row.token());h.assertTrue(part.marker().getStackInSlot(0).is(Items.IRON_INGOT)&&part.flows().input.total.intValueExact()==40&&part.flows().output.total.intValueExact()==7,"Select overview preserves exact earlier per-item input/output history");
            h.assertTrue(net.getAvailableStacks().get(iron)==33&&menu.getCarried().isEmpty(),"Selection neither consumes nor creates an item");
            player.closeContainer();menu.selectActivity(row.token());player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=140)
    public static void liveRefreshAndRemovedSourceHistory(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var pos=h.absolutePos(new BlockPos(2,1,1));
        PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var part=PartHelper.setPart(h.getLevel(),pos,Direction.NORTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());
        var sourcePart=PartHelper.setPart(h.getLevel(),pos,Direction.SOUTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        var cell=AEItems.ITEM_CELL_4K.stack();var key=AEItemKey.of(Items.IRON_INGOT);
        StorageCells.getCellInventory(cell,null).insert(key,100,Actionable.MODULATE,IActionSource.empty());
        drive.getInternalInventory().setItemDirect(0,cell);
        part.marker().setItemDirect(0,new ItemStack(Items.IRON_INGOT));
        h.runAtTickTime(60,()->{
            var player=GameTestPlayers.create(h);player.setPos(pos.getCenter());
            part.onUseWithoutItem(player,pos.getCenter());
            var menu=(SpacetimeInventoryMenu)player.containerMenu;
            var network=part.getMainNode().getGrid().getStorageService().getInventory();
            network.extract(key,30,Actionable.MODULATE,IActionSource.ofMachine(sourcePart));
            h.runAfterDelay(3,()->{
                menu.broadcastChanges();
                h.assertTrue(part.faceDisplay().stock().equals("70")&&part.faceDisplay().netRate().equals("-30"),"World display refreshes within three ticks of an actual transaction");
                h.assertTrue(menu.outputTotal.equals("30")&&menu.outputRate.equals("30")&&menu.displayRows().getFirst().status().equals("active"),"Menu reports live source and current transaction without reopening");
                var row=menu.displayRows().getFirst();
                var json=new com.google.gson.Gson();
                String request=json.toJson(java.util.Map.of("id",row.sourceId(),"icon",row.icon()));
                var target=menu.locationRequest(request);
                h.assertTrue(row.locatable()&&target!=null&&target.pos().equals(pos)&&target.side()==Direction.SOUTH,
                        "Locator resolves actual visible part source and attachment side");
                h.assertTrue(menu.locationRequest("{\"id\":\"forged\",\"icon\":\"ae2:drive\"}")==null
                        &&menu.locationRequest("bad json")==null&&menu.locationRequest("x".repeat(1025))==null,
                        "Forged, malformed and excessive locator requests are rejected");
                var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
                try{
                    var payload=new TerminalFlowLocatorNetwork.Update(target.dimension(),pos,Direction.SOUTH.get3DDataValue(),row.icon());
                    TerminalFlowLocatorNetwork.Update.CODEC.encode(wire,payload);
                    h.assertTrue(TerminalFlowLocatorNetwork.Update.CODEC.decode(wire).equals(payload)&&wire.readableBytes()==0,
                            "Locator packet preserves selected device, dimension and part face");
                }finally{wire.release();}
                player.closeContainer();h.assertTrue(menu.locationRequest(request)==null,"Closed menu cannot issue location requests");
                player.containerMenu=menu;
                PartHelper.getPartHost(h.getLevel(),pos).removePartFromSide(Direction.SOUTH);
                h.assertTrue(menu.locationRequest(request)==null,"Removed source cannot be located even before the next row refresh");
                h.runAfterDelay(1,()->{
                    menu.broadcastChanges();
                    h.assertTrue(menu.displayRows().isEmpty()&&menu.outputPages==1,"Removed source disappears from rows and pagination immediately");
                    h.assertTrue(menu.outputTotal.equals("30"),"Removing a source row preserves global cumulative totals");
                    var drivePos=h.absolutePos(new BlockPos(3,1,1));
                    var address=new TerminalFlowLocation(h.getLevel().dimension().location(),drivePos,null);
                    h.assertTrue(address.matches(h.getLevel(),"ae2:drive")&&!address.matches(h.getLevel(),"minecraft:barrel"),
                            "Block source locator rejects replacement item identities");
                    h.assertTrue(!new TerminalFlowLocation(net.minecraft.resources.ResourceLocation.parse("minecraft:the_nether"),drivePos,null).loaded(h.getLevel())
                            &&!new TerminalFlowLocation(address.dimension(),new BlockPos(30000000,64,30000000),null).loaded(h.getLevel()),
                            "Other dimensions and unloaded chunks cannot be located or force-loaded");
                    h.runAfterDelay(22,()->{
                        menu.broadcastChanges();
                        h.assertTrue(menu.outputTotal.equals("30")&&menu.outputRate.equals("0")&&part.faceDisplay().netRate().equals("0"),"Historical cumulative count survives removal while live rates expire without reopening");
                        player.closeContainer();player.getServer().getPlayerList().remove(player);h.succeed();
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=140)
    public static void wrappedFERealCellAndWorldDisplay(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("appflux")){h.succeed();return;}
        FluxChecks.run(h);
    }
    private static final class FluxChecks {
        static void run(GameTestHelper h){
        var key=com.glodblock.github.appflux.common.me.key.FluxKey.of(com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var pos=h.absolutePos(new BlockPos(2,1,1));
        PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var part=PartHelper.setPart(h.getLevel(),pos,Direction.NORTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,new ItemStack(com.glodblock.github.appflux.common.AFSingletons.FE_CELL_1k));
        part.marker().setItemDirect(0,appeng.api.stacks.GenericStack.wrapInItemStack(key,1000));
        h.runAtTickTime(60,()->{
            var network=part.getMainNode().getGrid().getStorageService().getInventory();
            var source=IActionSource.ofMachine(part);
            network.insert(key,9000,Actionable.SIMULATE,source);
            h.assertTrue(part.flows().rows.isEmpty(),"FE simulation does not count");
            h.assertTrue(network.insert(key,12000,Actionable.MODULATE,source)==12000,"Real AppFlux cell accepts FE");
            h.assertTrue(network.extract(key,3000,Actionable.MODULATE,source)==3000,"Real AppFlux cell supplies FE");
            network.insert(AEItemKey.of(Items.IRON_INGOT),100,Actionable.MODULATE,source);
            h.assertTrue(part.flows().input.total.intValueExact()==12000&&part.flows().output.total.intValueExact()==3000,"Wrapped marker tracks actual FE rather than wrapper item transfers");
            part.marker().setItemDirect(0,appeng.api.stacks.GenericStack.wrapInItemStack(key,999999));
            h.assertTrue(part.flows().input.total.intValueExact()==12000,"Different wrapper amounts preserve the same FE ledger");
            var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{
                part.writeToStream(wire);var client=SpacetimeInventoryTerminalRegistration.ITEM.get().createPart();
                client.setPartHostInfo(Direction.NORTH,PartHelper.getPartHost(h.getLevel(),pos),part.getBlockEntity());
                client.readFromStream(wire);
                h.assertTrue(client.faceDisplay().item().equals(key)&&client.faceDisplay().unit().equals("FE")
                        &&client.faceDisplay().netRate().equals("+9K"),"World sync preserves FE resource key, units and net throughput");
            }finally{wire.release();}
            var saved=new CompoundTag();part.writeToNBT(saved,h.getLevel().registryAccess());
            var restored=SpacetimeInventoryTerminalRegistration.ITEM.get().createPart();
            restored.setPartHostInfo(Direction.NORTH,PartHelper.getPartHost(h.getLevel(),pos),part.getBlockEntity());
            restored.readFromNBT(saved,h.getLevel().registryAccess());
            h.assertTrue(restored.matchesFlowKey(key)&&restored.flows().output.total.intValueExact()==3000,"Wrapped FE marker and exact statistics survive NBT reload");
            h.runAfterDelay(45,()->{
                h.assertTrue(part.faceDisplay().stock().equals("9K")&&part.faceDisplay().unit().equals("FE")
                        &&part.faceDisplay().netRate().equals("0"),"Closed-menu FE stock reads real cell and idle rate expires");
                part.marker().setItemDirect(0,new ItemStack(Items.IRON_INGOT));
                h.assertTrue(!part.matchesFlowKey(key)&&part.flows().rows.isEmpty(),"Returning to ordinary items resets and stops FE tracking");
                h.succeed();
            });
        });
        }
    }
    @GameTest(template="empty",timeoutTicks=160)
    public static void realNetworkMenuLightAndPersistence(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var pos=h.absolutePos(new BlockPos(2,1,1));
        PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var part=PartHelper.setPart(h.getLevel(),pos,Direction.NORTH,null,
                SpacetimeInventoryTerminalRegistration.ITEM.get());
        h.assertTrue(part!=null,"New registered item installs on AE cable");
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        var cell=AEItems.ITEM_CELL_4K.stack();
        var inv=StorageCells.getCellInventory(cell,null);
        inv.insert(AEItemKey.of(Items.IRON_INGOT),40,Actionable.MODULATE,IActionSource.empty());
        drive.getInternalInventory().setItemDirect(0,cell);
        h.runAtTickTime(60,()->{
            h.assertTrue(part.getMainNode().isActive(),"Native channel and power connect");
            h.assertTrue(part.isLightSource()&&part.getLightLevel()==15,"Powered terminal emits level15 light");
            h.assertTrue(part.getStaticModels().getModels().contains(SpacetimeInventoryTerminalPart.ON),"Powered appearance selected");
            var player=GameTestPlayers.create(h);
            player.setPos(pos.getCenter());
            part.onUseWithoutItem(player,pos.getCenter());
            h.assertTrue(player.containerMenu instanceof SpacetimeInventoryMenu
                    && player.containerMenu.getType()==SpacetimeInventoryTerminalRegistration.MENU.get(),
                    "Right click opens the dedicated flow menu");
            var terminal=(SpacetimeInventoryTerminalPart)part;
            var menu=(SpacetimeInventoryMenu)player.containerMenu;
            player.getInventory().setItem(9,new ItemStack(Items.IRON_INGOT,12));
            menu.setFilter(0,new ItemStack(Items.IRON_INGOT));
            h.assertTrue(menu.slots.size()==1,"Monitoring window contains only ghost slot, no player inventory");
            h.assertTrue(terminal.marker().getStackInSlot(0).is(Items.IRON_INGOT)&&terminal.marker().getStackInSlot(0).getCount()==1,"Shift sets a single ghost marker");
            h.assertTrue(player.getInventory().getItem(9).getCount()==12&&menu.getCarried().isEmpty(),"Marking never consumes or creates real items");
            var network=terminal.getMainNode().getGrid().getStorageService().getInventory();
            var key=AEItemKey.of(Items.IRON_INGOT);
            var device=IActionSource.ofMachine(terminal);
            var initialWire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{
                terminal.writeToStream(initialWire);
                var client=SpacetimeInventoryTerminalRegistration.ITEM.get().createPart();
                client.setPartHostInfo(Direction.NORTH,PartHelper.getPartHost(h.getLevel(),pos),part.getBlockEntity());
                client.readFromStream(initialWire);
                h.assertTrue(client.faceDisplay().stock().equals("40"),"World face reads actual stored stock, including items present before marking");
            }finally{initialWire.release();}
            network.extract(key,10,Actionable.SIMULATE,device);
            network.insert(key,15,Actionable.SIMULATE,device);
            h.assertTrue(terminal.flows().rows.isEmpty(),"Simulation never counts as flow");
            h.assertTrue(network.extract(key,10,Actionable.MODULATE,device)==10,"Real extraction succeeds");
            h.assertTrue(network.insert(key,7,Actionable.MODULATE,IActionSource.ofMachine(drive))==7,"Real insertion succeeds");
            h.assertTrue(network.extract(key,100,Actionable.MODULATE,device)==37,"Partial extraction counts the accepted amount");
            network.extract(key,1,Actionable.MODULATE,device);
            network.insert(AEItemKey.of(Items.GOLD_INGOT),3,Actionable.MODULATE,device);
            h.assertTrue(terminal.flows().input.total.intValueExact()==7&&terminal.flows().output.total.intValueExact()==47,"Counts successful matching-item transfers separately, including simultaneous directions");
            h.assertTrue(terminal.flows().rows.size()==2,"Distinct real devices have separate rows");
            h.assertTrue(terminal.flows().rows.values().stream().anyMatch(r->r.source.icon().equals("ae2ts:spacetime_inventory_management_terminal"))
                    &&terminal.flows().rows.values().stream().anyMatch(r->r.source.icon().equals("ae2:drive")),"Real part and block transaction sources provide their own registered item icons");
            menu.setPage("in:0");
            h.assertTrue(menu.inputTotal.equals("7")&&menu.outputTotal.equals("47")&&menu.inputRate.equals("7")&&menu.outputRate.equals("47"),"Menu synchronizes totals and rolling rates");
            h.assertTrue(menu.displayRows().stream().allMatch(r->!r.icon().isEmpty()),"Visible device rows synchronize item identifiers with names retained for tooltips");
            menu.setFilter(0,new ItemStack(Items.IRON_INGOT));
            h.assertTrue(terminal.flows().output.total.intValueExact()==47,"Selecting the same key preserves the ledger");
            part.getViewCellStorage().setItemDirect(0,AEItems.VIEW_CELL.stack());
            var saved=new CompoundTag();part.writeToNBT(saved,h.getLevel().registryAccess());
            var restored=SpacetimeInventoryTerminalRegistration.ITEM.get().createPart();
            var host=PartHelper.getPartHost(h.getLevel(),pos);
            restored.setPartHostInfo(Direction.NORTH,host,part.getBlockEntity());
            restored.readFromNBT(saved,h.getLevel().registryAccess());
            h.assertTrue(restored.getViewCellStorage().getStackInSlot(0).is(AEItems.VIEW_CELL.asItem()),
                    "Native view-cell inventory survives save/load");
            h.assertTrue(restored.marker().getStackInSlot(0).is(Items.IRON_INGOT)&&restored.flows().input.total.intValueExact()==7&&restored.flows().output.total.intValueExact()==47,"Marker, device rows and totals survive NBT reload");
            h.assertTrue(restored.flows().output.rate(h.getLevel().getGameTime()).signum()==0,"Reload does not invent current traffic");
            h.assertTrue(restored.flows().rows.values().stream().allMatch(r->!r.source.icon().isEmpty()),"Source icons survive ledger save and reload");
            var legacy=saved.getCompound("FlowLedger").copy();
            var legacyRows=legacy.getList("Rows",10);
            for(int i=0;i<legacyRows.size();i++)legacyRows.getCompound(i).remove("Icon");
            var migrated=new TerminalFlowTracker.Ledger();migrated.load(legacy);
            h.assertTrue(migrated.rows.values().stream().allMatch(r->!r.source.icon().isEmpty())&&migrated.output.total.intValueExact()==47,
                    "Existing pre-icon histories resolve part and block translation keys without losing counts");
            var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{
                terminal.writeToStream(wire);int bytes=wire.readableBytes();
                h.assertTrue(restored.readFromStream(wire),"Adding a marker requests the new static face once");
                var display=restored.faceDisplay();
                h.assertTrue(display.item().equals(key)&&display.input().equals("7")&&display.output().equals("47")
                        &&display.inputRate().equals("7")&&display.outputRate().equals("47"),"World summary carries both actual directions, totals and rates");
                h.assertTrue(display.netRate().equals("-40"),"Input-minus-output net throughput synchronizes independently of the cached stock snapshot");
                h.assertTrue(wire.readableBytes()==0&&bytes<256,"World packet contains a compact summary rather than device histories");
                terminal.flows().record(new TerminalFlowTracker.Source("extra","Extra",""),true,Long.MAX_VALUE,h.getLevel().getGameTime());
                wire.clear();terminal.writeToStream(wire);
                h.assertTrue(!restored.readFromStream(wire)&&restored.faceDisplay().input().equals("9.2E"),"Numeric changes preserve full source precision without rebuilding static chunks");
                terminal.marker().setItemDirect(0,ItemStack.EMPTY);wire.clear();terminal.writeToStream(wire);
                h.assertTrue(restored.readFromStream(wire)&&restored.faceDisplay().equals(TerminalFlowDisplay.EMPTY),"Clearing the marker clears face data and requests black-hole restoration");
                terminal.readFromNBT(saved,h.getLevel().registryAccess());
            }finally{wire.release();}
            player.closeContainer();player.getServer().getPlayerList().remove(player);
            h.setBlock(1,1,1,Blocks.AIR);
            h.runAfterDelay(40,()->{
                h.assertTrue(!part.isPowered()&&part.getLightLevel()==0,"Power removal turns world light off");
                h.assertTrue(part.getStaticModels().getModels().contains(SpacetimeInventoryTerminalPart.OFF),"Power removal selects unlit face");
                h.assertTrue(terminal.flows().output.rate(h.getLevel().getGameTime()).signum()==0,"One-second window expires to zero");
                network.insert(key,5,Actionable.MODULATE,device);
                h.assertTrue(terminal.flows().input.total.intValueExact()==7,"Offline terminal does not record traffic");
                terminal.marker().setItemDirect(0,new ItemStack(Items.GOLD_INGOT));
                h.assertTrue(terminal.flows().rows.isEmpty()&&terminal.flows().output.total.signum()==0,"Changing marker starts a fresh ledger");
                h.succeed();
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=20)
    public static void exactLargeTotalsAndRollingWindow(GameTestHelper h){
        var ledger=new TerminalFlowTracker.Ledger();var source=new TerminalFlowTracker.Source("device","Device","[1,2,3]");
        ledger.record(source,true,Long.MAX_VALUE,100);ledger.record(source,true,Long.MAX_VALUE,100);
        var exact=java.math.BigInteger.valueOf(Long.MAX_VALUE).multiply(java.math.BigInteger.TWO);
        h.assertTrue(ledger.input.total.equals(exact)&&ledger.input.rate(119).equals(exact),"Totals and rate exceed long without overflow");
        h.assertTrue(ledger.input.rate(120).signum()==0,"Rolling window is exactly 20 ticks");
        var display=TerminalFlowDisplay.of(AEItemKey.of(Items.IRON_INGOT),ledger,119);
        h.assertTrue(display.input().equals("18.4E")&&display.inputRate().equals("18.4E")
                &&TerminalFlowDisplay.of(display.item(),ledger,120).inputRate().equals("0"),"World face formats above-long quantities and expires idle rates");
        h.assertTrue(TerminalFlowDisplay.quantity("1"+"0".repeat(200)).equals("1e200"),"Extreme exact totals remain bounded for world packets and face text");
        h.assertTrue(TerminalFlowDisplay.signedNet("120","2").equals("+118")
                &&TerminalFlowDisplay.signedNet("2","120").equals("-118")
                &&TerminalFlowDisplay.signedNet("120","120").equals("0"),"Net throughput uses input minus output with positive, negative and neutral states");
        h.assertTrue(TerminalFlowDisplay.signedNet("1000001","1000000").equals("+1"),"Net subtraction precedes compact formatting so close large rates do not cancel incorrectly");
        h.assertTrue(TerminalFlowDisplay.netColour("+1",false)==TerminalFlowDisplay.POSITIVE
                &&TerminalFlowDisplay.netColour("-1",true)==TerminalFlowDisplay.FACE_NEGATIVE
                &&TerminalFlowDisplay.directed("120",true).equals("+120")
                &&TerminalFlowDisplay.directed("2",false).equals("-2")
                &&TerminalFlowDisplay.directionColour(true)==TerminalFlowDisplay.POSITIVE
                &&TerminalFlowDisplay.directionColour(false)==TerminalFlowDisplay.NEGATIVE,"GUI input is green positive and output red negative, matching net conventions");
        var restored=new TerminalFlowTracker.Ledger();restored.load(ledger.save());
        h.assertTrue(restored.input.total.equals(exact)&&restored.rows.size()==1&&restored.input.rate(100).signum()==0,"Exact totals persist and rate restarts at zero");
        var offline=TerminalFlowDisplay.of(display.item(),ledger,119,0,false);
        h.assertTrue(offline.input().equals(display.input())&&offline.inputRate().equals("0")&&offline.outputRate().equals("0")&&offline.netRate().equals("0"),"Offline face retains totals but stops live rates immediately");
        var duplicate=ledger.save();var duplicateRows=duplicate.getList("Rows",10);duplicateRows.add(duplicateRows.getCompound(0).copy());
        var deduplicated=new TerminalFlowTracker.Ledger();deduplicated.load(duplicate);
        h.assertTrue(deduplicated.rows.size()==1&&deduplicated.input.total.equals(exact),"Duplicate persisted source identities cannot inflate global totals");
        for(int i=0;i<300;i++)ledger.record(new TerminalFlowTracker.Source("device"+i,"Device "+i,""),false,1,121);
        restored=new TerminalFlowTracker.Ledger();restored.load(ledger.save());
        h.assertTrue(restored.rows.size()==301&&restored.output.total.intValueExact()==300,"More than 256 devices remain independently visible and persistent");
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=130)
    public static void realStockRefreshesWithoutOpeningMenu(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var pos=h.absolutePos(new BlockPos(2,1,1));
        PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var part=PartHelper.setPart(h.getLevel(),pos,Direction.NORTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        var cell=AEItems.ITEM_CELL_4K.stack();var key=AEItemKey.of(Items.IRON_INGOT);
        StorageCells.getCellInventory(cell,null).insert(key,100,Actionable.MODULATE,IActionSource.empty());
        drive.getInternalInventory().setItemDirect(0,cell);
        part.marker().setItemDirect(0,new ItemStack(Items.IRON_INGOT));
        h.runAtTickTime(60,()->{
            h.assertTrue(part.faceDisplay().stock().equals("100"),"World stock refreshes while menu remains closed");
            part.getMainNode().getGrid().getStorageService().getInventory().extract(key,30,Actionable.MODULATE,IActionSource.ofMachine(part));
            h.runAfterDelay(45,()->{
                h.assertTrue(part.faceDisplay().stock().equals("70"),"World stock follows actual AE cached inventory updates");
                h.assertTrue(part.faceDisplay().netRate().equals("0"),"Idle net throughput returns to neutral zero after the rolling window expires");
                h.succeed();
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void allCableColoursKeepTheSameModelsAndNativePartFaces(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,1,1));
        PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var host=PartHelper.getPartHost(h.getLevel(),pos);
        for(var face:Direction.values()){
            var part=host.addPart(SpacetimeInventoryTerminalRegistration.ITEM.get(),face,null);
            h.assertTrue(part!=null&&part.getSide()==face,"All six attachment faces supported");
        }
        var model=host.getPart(Direction.NORTH).getStaticModels().getModels();
        for(var colour:AEColor.values()){
            ((appeng.parts.networking.CablePart)host.getPart(null)).changeColor(colour,null);
            for(var face:Direction.values())h.assertTrue(host.getPart(face).getStaticModels().getModels().equals(model),
                    "Cable colour never chooses a different screen model: "+colour);
        }
        h.succeed();
    }
}
