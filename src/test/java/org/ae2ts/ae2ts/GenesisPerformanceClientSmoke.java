package org.ae2ts.ae2ts;
import Item.ModItem;
import java.nio.file.*;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import appeng.core.definitions.*;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.api.networking.security.IActionSource;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.items.tools.powered.WirelessTerminalItem;
import org.ae2ts.ae2ts.genesis.*;
import org.ae2ts.ae2ts.equipment.travel.*;
import org.ae2ts.ae2ts.equipment.gravity.*;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class GenesisPerformanceClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
    private static final BlockPos BASE=new BlockPos(32,120,32);
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT);
    private static final AEItemKey GOLD=AEItemKey.of(Items.GOLD_INGOT);
    private static java.util.UUID teamId;private static String rewardKey;
    private static Object team(ServerPlayer p)throws Exception{return Class.forName("dev.ftb.mods.ftbquests.quest.TeamData").getMethod("get",net.minecraft.world.entity.player.Player.class).invoke(null,p);}
    private static CompoundTag quests(ServerPlayer p)throws Exception{var t=team(p);return (CompoundTag)t.getClass().getMethod("serializeNBT").invoke(t);}
    private static void setQuests(ServerPlayer p,long amount)throws Exception{
        var t=team(p);var type=t.getClass();var tag=quests(p);
        var progress=new CompoundTag();progress.putLong("1234",amount);tag.put("task_progress",progress);
        var claims=new CompoundTag();claims.putLong(rewardKey,123456789L);tag.put("claimed_rewards",claims);
        type.getMethod("deserializeNBT",tag.getClass()).invoke(t,tag);type.getMethod("markDirty").invoke(t);
    }
    private static void checkQuests(ServerPlayer p,long n)throws Exception {
        var t=team(p);check(t.getClass().getMethod("getTeamId").invoke(t).equals(teamId),"FTB team identity preserved");
        check(((Number)t.getClass().getMethod("getProgress",long.class).invoke(t,0x1234L)).longValue()==n,"FTB task progress synchronized: "+n);
        check(quests(p).getCompound("claimed_rewards").getLong(rewardKey)==123456789L,"FTB reward claim record preserved");
    }
    private static dev.ftb.mods.ftblibrary.ui.Panel findRow(dev.ftb.mods.ftblibrary.ui.Panel panel){
        if(GenesisFtbWaypoints.rowPoint(panel)!=null)return panel;
        for(var widget:panel.getWidgets())if(widget instanceof dev.ftb.mods.ftblibrary.ui.Panel child){var found=findRow(child);if(found!=null)return found;}
        return null;
    }
    private static void check(boolean b,String text){if(!b)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    private static void server(java.util.function.Consumer<ServerPlayer> f){var mc=Minecraft.getInstance();var s=mc.getSingleplayerServer();var id=mc.player.getUUID();work=new CompletableFuture<>();s.execute(()->{try{f.accept(s.getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.genesisPerformanceSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.createWorldOpenFlows().openWorld("Source",mc::stop);return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<30)return;frames=0;
            if(stage==0){mc.setScreen(null);server(p->{
                p.server.setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);p.closeContainer();p.getInventory().clearContent();p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setInvulnerable(true);
                p.setItemSlot(EquipmentSlot.CHEST,TravelArmorRegistration.CHESTPLATE.toStack());p.getInventory().setItem(0,new ItemStack(TravelArmorModules.module(5)));
                var probe=ModItem.GRAVITY_PROBE.toStack();GravityProbeItem.setGravity(probe,1);p.getInventory().setItem(1,probe);
                TravelArmorModules.handle(p,5,p.getItemBySlot(EquipmentSlot.CHEST).copy());TravelArmorModules.handle(p,6,p.getItemBySlot(EquipmentSlot.CHEST).copy());
                p.getInventory().setItem(2,new ItemStack(Items.DIAMOND,7));p.setHealth(13);p.getFoodData().setFoodLevel(17);p.getFoodData().setSaturation(0);p.experienceLevel=17;
                var w=p.server.overworld();w.setBlock(new BlockPos(40,120,40),Blocks.STONE.defaultBlockState(),3);p.teleportTo(w,32.5,122,32.5,0,0);w.setBlock(BASE,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);w.setBlock(BASE.east(),AEBlocks.DRIVE.block().defaultBlockState(),3);w.setBlock(BASE.above(),appeng.api.orientation.IOrientationStrategy.get(AEBlocks.WIRELESS_ACCESS_POINT.block().defaultBlockState()).setFacing(AEBlocks.WIRELESS_ACCESS_POINT.block().defaultBlockState(),Direction.UP),3);
                var drive=(DriveBlockEntity)w.getBlockEntity(BASE.east());var cell=AEItems.ITEM_CELL_4K.stack();var inv=StorageCells.getCellInventory(cell,null);inv.insert(IRON,100,Actionable.MODULATE,IActionSource.empty());inv.persist();drive.getInternalInventory().setItemDirect(0,cell);
                var cable=BASE.west();appeng.api.parts.PartHelper.setPart(w,cable,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));appeng.api.parts.PartHelper.setPart(w,cable,Direction.WEST,null,AEParts.STORAGE_BUS.get());
                w.setBlock(cable.west(),Blocks.BARREL.defaultBlockState(),3);((net.minecraft.world.level.block.entity.BarrelBlockEntity)w.getBlockEntity(cable.west())).setItem(0,new ItemStack(Items.GOLD_INGOT,19));
                p.getPersistentData().putString("genesis-test","preserved");
                var terminal=AEItems.WIRELESS_TERMINAL.stack();terminal.set(appeng.api.ids.AEComponents.WIRELESS_LINK_TARGET,GlobalPos.of(w.dimension(),BASE.above()));((WirelessTerminalItem)terminal.getItem()).injectAEPower(terminal,100000,Actionable.MODULATE);
                p.getInventory().setItem(3,terminal);
                check(!GenesisTrigger.qualifies(p,true,java.math.BigInteger.valueOf(65536)),"Ordinary overworld cannot trigger crossing");
            });stage=1;return;}
            if(stage==1){
                var manager=dev.ftb.mods.ftbchunks.client.map.MapManager.getInstance().orElse(null);if(manager==null)return;
                var waypoint=manager.getDimension(net.minecraft.world.level.Level.OVERWORLD).getWaypointManager().addWaypointAt(new BlockPos(40,120,40),"Original base");
                server(p->{
                var stack=p.getInventory().getItem(3);var grid=((WirelessTerminalItem)stack.getItem()).getLinkedGrid(stack,p.level(),null);
                if(grid==null||(grid.getStorageService().getInventory().getAvailableStacks().get(IRON)!=100||grid.getStorageService().getInventory().getAvailableStacks().get(GOLD)!=19)){System.out.println("GENESIS_WAIT_GRID "+(grid==null?"null":grid.getStorageService().getInventory().getAvailableStacks().get(IRON)));stage=1;return;}
                stage=2;
                try{var t=team(p);teamId=(java.util.UUID)t.getClass().getMethod("getTeamId").invoke(t);var key=Class.forName("dev.ftb.mods.ftbquests.util.QuestKey").getConstructor(java.util.UUID.class,long.class).newInstance(p.getUUID(),0x4567L);rewardKey=key.toString();setQuests(p,42);}catch(Exception e){throw new RuntimeException(e);}
                GenesisLedger l;try{l=GenesisLedger.open(p.server,true);}catch(Exception e){throw new RuntimeException(e);} // Production preparation captures a real mounted AE cell.
                try{GenesisOffline.prepare(p,l);}catch(Exception e){throw new RuntimeException(e);}
                check(GenesisOffline.marked(p.getInventory().getItem(3)),"Wireless terminal receives actual source save identity");
                var dimension=p.server.getLevel(org.ae2ts.ae2ts.dimension.TimeCollapseDimension.KEY);check(dimension!=null,"Collapse dimension is available");
                p.teleportTo(dimension,0.5,150,0.5,0,0);p.setOnGround(false);p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();
                check(TravelFtlFlight.active(p),"Production flight activation holds in Collapse dimension");
                for(int i=0;i<578;i++){
                    p.setItemSlot(EquipmentSlot.CHEST,p.getItemBySlot(EquipmentSlot.CHEST).copy());
                    TravelFtlFlight.advance(p);
                }
                check(TravelFtlFlight.speed(p).intValueExact()==524288,"Real acceleration survives 578 equivalent equipment replacements");
                check(!GenesisTrigger.pending(p),"99 qualifying light-speed ticks have not crossed");
                TravelFtlFlight.advance(p);check(GenesisTrigger.pending(p),"Production acceleration and 100-tick timer initiate crossing");
            });stage=11;return;}
            if(stage==11)return;
            if(stage==2){if(!mc.getSingleplayerServer().getWorldData().getLevelName().equals("创世纪"))return;mc.setScreen(null);server(p->{
                check(p.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD),"New independent save opens normal overworld");
                check(p.getInventory().countItem(Items.DIAMOND)==7&&TravelArmorModules.tier(p.getItemBySlot(EquipmentSlot.CHEST))==5,"Equipment and exact inventory transferred once");
                check(p.getHealth()==13&&p.experienceLevel==17,"Health and XP preserved: health="+p.getHealth()+" xp="+p.experienceLevel);
                check(TravelFtlFlight.speed(p).intValue()==2,"FTL speed resets to 2");
                check(p.getPersistentData().getString("genesis-test").equals("preserved"),"Persistent player data preserved");
                check(GenesisClient.nextName(GenesisLedger.world(p.server).getParent()).equals("创世纪 2"),"Existing Genesis name receives sequential suffix");
                try{checkQuests(p,42);setQuests(p,84);}catch(Exception e){throw new RuntimeException(e);}
                var terminal=p.getInventory().getItem(3);var storage=GenesisOffline.storage(p,terminal);check(storage!=null&&storage.getAvailableStacks().get(IRON)==100,"Offline bridge reads actual stopped source cell");
                try{GenesisOffline.begin(p);long n=storage.extract(IRON,37,Actionable.MODULATE,IActionSource.empty());check(n==37,"Offline extraction returns requested actual quantity");p.getInventory().add(new ItemStack(Items.IRON_INGOT,(int)n));GenesisOffline.finish(p);}catch(Exception e){throw new RuntimeException(e);}
                check(storage.getAvailableStacks().get(IRON)==63,"Source cell persists reduced quantity");
                check(storage.extract(IRON,1,Actionable.MODULATE,IActionSource.empty())==0,"Unjournaled extraction is refused");
                try{GenesisOffline.begin(p);storage.extract(IRON,5,Actionable.MODULATE,IActionSource.empty());GenesisOffline.abort(p);}catch(Exception e){throw new RuntimeException(e);}
                check(storage.getAvailableStacks().get(IRON)==63,"Interrupted uncommitted extraction rolls back");
                var item=(WirelessTerminalItem)terminal.getItem();var host=item.getMenuHost(p,appeng.menu.locator.MenuLocators.forStack(terminal),null);
                check(host.getLinkStatus().connected()&&host.getInventory().getAvailableStacks().get(IRON)==63,"Actual native wireless host connects to offline storage");
                var menu=new appeng.menu.me.common.MEStorageMenu(appeng.menu.me.common.MEStorageMenu.WIRELESS_TYPE,77,p.getInventory(),host);p.containerMenu=menu;
                menu.broadcastChanges();
                try{var field=appeng.menu.me.common.MEStorageMenu.class.getDeclaredField("updateHelper");field.setAccessible(true);var helper=(appeng.menu.me.common.IncrementalUpdateHelper)field.get(menu);long serial=helper.getOrAssignSerial(IRON);menu.handleInteraction(serial,appeng.helpers.InventoryAction.PICKUP_OR_SET_DOWN);
                    check(menu.getCarried().is(Items.IRON_INGOT)&&menu.getCarried().getCount()==63,"Native terminal interaction uses transaction and actual cursor");
                    check(storage.getAvailableStacks().get(IRON)==0,"Native terminal interaction empties source cell exactly");p.closeContainer();
                }catch(Exception e){throw new RuntimeException(e);}
                check(storage.getAvailableStacks().get(GOLD)==19,"Offline external barrel reads actual finite resources");
                try{
                    GenesisOffline.begin(p);long n=storage.extract(GOLD,11,Actionable.MODULATE,IActionSource.empty());check(n==11,"Barrel extraction participates in transaction");p.getInventory().add(new ItemStack(Items.GOLD_INGOT,11));
                    GenesisOffline.finish(p);
                }catch(Exception e){throw new RuntimeException(e);}
            });stage=3;return;}
            if(stage==3){
                var points=GenesisFtbWaypoints.foreignPoints();check(points.size()==1&&points.getFirst().source.world().equals("Source"),"Original save waypoint appears in Genesis with save identity");
                new dev.ftb.mods.ftbchunks.client.gui.WaypointEditorScreen().openGui();stage=31;return;
            }
            if(stage==31){
                var screen=dev.ftb.mods.ftblibrary.util.client.ClientUtils.getCurrentGuiAs(dev.ftb.mods.ftbchunks.client.gui.WaypointEditorScreen.class);check(screen!=null,"Actual FTB waypoint manager opens");
                var row=findRow(screen);check(row!=null,"Original waypoint has a real native FTB row");
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("ftb-waypoint-return.png"));}
                screen.updateMouseOver(row.getX()+8,row.getY()+6);row.updateMouseOver(row.getX()+8,row.getY()+6);
                check(row.mousePressed(dev.ftb.mods.ftblibrary.ui.input.MouseButton.LEFT),"Clicking FTB waypoint row initiates save return");
                stage=4;return;
            }
            if(stage==4){if(!GenesisLedger.world(mc.getSingleplayerServer()).getFileName().toString().equals("Source"))return;server(p->{
                check(p.getInventory().countItem(Items.DIAMOND)==7&&p.getInventory().countItem(Items.IRON_INGOT)==100,"Returning source uses current inventory with no cloned equipment");
                check(p.getInventory().countItem(Items.GOLD_INGOT)==11,"Gold inventory preserved through clicked waypoint return");
                var barrel=(net.minecraft.world.level.block.entity.BarrelBlockEntity)p.server.overworld().getBlockEntity(BASE.west(2));check(barrel.getItem(0).getCount()==8,"Barrel 8 plus player 11 equals 19 after clicked return");
                check(!GenesisLedger.get(p.server).data().contains("Pending"),"Successful recovery clears pending transaction");
                try{checkQuests(p,84);}catch(Exception e){throw new RuntimeException(e);}
                var spawn=p.server.overworld().getSharedSpawnPos();check(p.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD)&&p.blockPosition().distSqr(spawn)<4,"FTB clicked return arrives at source overworld spawn");
                check(p.blockPosition().distSqr(new BlockPos(40,121,40))>100,"Waypoint coordinates do not override source spawn");
                check(!GenesisLedger.get(p.server).data().contains("WaypointArrival"),"Return request consumed after spawn arrival");
                var drive=(DriveBlockEntity)p.server.overworld().getBlockEntity(BASE.east());var cell=drive.getOriginalCellInventory(0);check(cell.getAvailableStacks().get(IRON)==0,"Real source AE cell is empty, total remains 100");
            });stage=5;return;}
            if(stage==5){Files.writeString(Path.of("result.txt"),report+"PASS completed\n");done=true;mc.stop();}
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("result.txt"),report+"FAIL stage="+stage+" "+t);done=true;mc.stop();}
    }
}
