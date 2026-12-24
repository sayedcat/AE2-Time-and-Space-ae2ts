package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.TimeAccessPortScreen;

/** Opt-in full client/server check in the existing disposable test world. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeAccessPortClientSmoke {
    private static boolean started, done, infoCaptured;
    private static int stage, frames;
    private static CompletableFuture<Void> work;
    private static BlockPos pos;
    private static java.util.Map<net.minecraft.world.item.Item,Integer> dropsBefore;
    private static final java.util.Map<net.minecraft.world.item.Item,Integer> spawnedDrops = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.function.Consumer<net.neoforged.neoforge.event.entity.EntityJoinLevelEvent> dropListener = join -> {
        if(!join.getLevel().isClientSide && join.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity item) {
            check(!item.isNoGravity(),"Dismantle drop must fall with gravity");
            check(item.getItem().getCount()<=item.getItem().getMaxStackSize(),"Oversized dropped stack");
            spawnedDrops.merge(item.getItem().getItem(),item.getItem().getCount(),Integer::sum);
        }
    };
    private static void server(Runnable action) {
        work = new CompletableFuture<>();
        Minecraft.getInstance().getSingleplayerServer().execute(()->{
            try { action.run(); work.complete(null); } catch(Throwable error) { work.completeExceptionally(error); }
        });
    }
    private static void check(boolean value,String message) { if(!value)throw new AssertionError(message); }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) {
        if(done||!Boolean.getBoolean("ae2ts.timePortSmoke"))return;
        var mc=Minecraft.getInstance();
        if(!started&&mc.getOverlay()==null&&mc.screen!=null) {
            started=true; mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);
        }
        if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
        try {
            if(stage==0&&mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen){mc.player.respawn();mc.setScreen(null);frames=0;return;}
            if(stage==0&&mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);
            if(work!=null) { if(!work.isDone())return; work.join(); work=null; frames=0; }
            if(++frames<40)return;
            if(stage==0) {
                stage=1;
                server(()->{
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    var level=player.serverLevel();
                    player.setNoGravity(true);player.setInvulnerable(true);player.setHealth(player.getMaxHealth());
                    pos=new BlockPos(player.blockPosition().getX()+1,120,player.blockPosition().getZ());
                    player.teleportTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
                    for(var cell:RecursiveTimeEntropyBlueprint.cells())level.getChunkAt(pos.offset(cell.offset()));
                    level.setBlockAndUpdate(pos,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState());
                    player.getInventory().clearContent();
                    player.getInventory().setItem(9,new ItemStack(Items.QUARTZ_BLOCK,32));
                    var hit=new BlockHitResult(pos.getCenter(),Direction.UP,pos,false);
                    player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit);
                    check(!(player.containerMenu instanceof TimeAccessPortMenu),"Incomplete shell opened with empty hand");
                    var scheduler=Item.ModItem.STRUCTURE_SCHEDULER.get().getDefaultInstance();
                    player.setItemInHand(InteractionHand.MAIN_HAND,scheduler);
                    player.gameMode.useItemOn(player,level,scheduler,InteractionHand.MAIN_HAND,hit);
                    check(!(player.containerMenu instanceof TimeAccessPortMenu),"Incomplete shell opened while holding item");
                    // Build a fresh shell with no quartz support; the blueprint supplies the entire base.
                    for(var cell:RecursiveTimeEntropyBlueprint.cells())level.removeBlock(pos.offset(cell.offset()),false);
                    level.removeBlock(pos.below(),false);
                    player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    player.setShiftKeyDown(true);
                    check(player.gameMode.useItemOn(player,level,scheduler,InteractionHand.MAIN_HAND,hit).consumesAction(),"Creative scheduler did not build new shell");
                    check(((AccessPortBlockEntity)level.getBlockEntity(pos)).refreshShellState(),"Creative scheduler shell incomplete");
                    check(player.getMainHandItem().is(Item.ModItem.STRUCTURE_SCHEDULER.get()),"Creative build consumed scheduler");
                    check(level.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK),"Creative builder omitted quartz below port");
                    var missingQuartz=RecursiveTimeEntropyBlueprint.cells().stream()
                            .filter(cell->cell.block()==net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK
                                && !cell.offset().equals(new BlockPos(0,-1,0))).findFirst().orElseThrow();
                    var secondQuartz=pos.offset(missingQuartz.offset());
                    level.removeBlock(pos.below(),false);level.removeBlock(secondQuartz,false);
                    player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    player.getInventory().setItem(9,new ItemStack(Items.QUARTZ_BLOCK,1));
                    check(!player.gameMode.useItemOn(player,level,scheduler,InteractionHand.MAIN_HAND,hit).consumesAction(),"Insufficient base quartz must reject whole repair");
                    check(level.isEmptyBlock(pos.below())&&level.isEmptyBlock(secondQuartz)
                            && player.getInventory().getItem(9).getCount()==1,"Failed quartz repair placed blocks or consumed materials");
                    player.getInventory().setItem(9,new ItemStack(Items.QUARTZ_BLOCK,3));
                    check(player.gameMode.useItemOn(player,level,scheduler,InteractionHand.MAIN_HAND,hit).consumesAction(),"Survival quartz base repair failed");
                    check(level.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK),"Survival repair omitted support quartz");
                    check(level.getBlockState(secondQuartz).is(net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK),"Survival repair omitted second quartz");
                    check(player.getInventory().getItem(9).getCount()==1,"Survival repair must consume exactly two missing quartz");
                    check(player.gameMode.useItemOn(player,level,scheduler,InteractionHand.MAIN_HAND,hit).consumesAction()
                            && player.getInventory().getItem(9).getCount()==1,"Complete base charged duplicate quartz");
                    player.getInventory().setItem(9,new ItemStack(Items.QUARTZ_BLOCK,32));
                    player.setShiftKeyDown(false);
                    // Also recognize manually restored shells independently of the scheduler flag.
                    level.removeBlock(pos,false);
                    level.setBlockAndUpdate(pos,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState());
                    player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit);
                    check(player.containerMenu instanceof TimeAccessPortMenu,"Right click did not open port menu");
                    var menu=(TimeAccessPortMenu)player.containerMenu;
                    check(menu.slots.size()==36,"Only the 36 real player slots should exist");
                    check(menu.stillValid(player),"Menu validity rejected nearby controller");
                    check(menu.shellBuilt(),"Manual shell not recognized");
                    check(menu.quickMoveStack(player,0).getCount()==32,"Shift move did not move main inventory to hotbar");
                    check(player.getInventory().getItem(0).getCount()==32,"Wrong hotbar shift destination");
                    check(menu.quickMoveStack(player,27).getCount()==32,"Shift move did not return stack");
                    check(player.getInventory().getItem(9).getCount()==32,"Shift move lost items");
                    menu.clicked(0,0,ClickType.PICKUP,player);
                    check(menu.getCarried().getCount()==32,"Normal inventory pickup failed");
                    menu.clicked(1,0,ClickType.PICKUP,player);
                    check(menu.getCarried().isEmpty()&&player.getInventory().getItem(10).getCount()==32,"Normal inventory placement failed");
                    coreTests(player,(AccessPortBlockEntity)level.getBlockEntity(pos),menu);
                    player.getAbilities().mayfly=true;player.getAbilities().flying=true;player.onUpdateAbilities();
                    player.teleportTo(pos.getX()+.5,pos.getY()+2,pos.getZ()+.5);
                    menu.broadcastChanges();
                });
            } else if(stage==1) {
                if(!(mc.screen instanceof TimeAccessPortScreen screen)) { if(frames>600)throw new AssertionError("Client screen did not open"); return; }
                check(mc.player.containerMenu instanceof TimeAccessPortMenu,"Client has wrong menu");
                check(((TimeAccessPortMenu)mc.player.containerMenu).shellBuilt(),"Client status did not synchronize");
                org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),5,mc.getWindow().getScreenHeight()-5);
                mc.getToasts().clear();
                capture(mc,"time-port-overview.png");
                int left=(screen.width-TimeAccessPortMenu.WIDTH)/2,top=(screen.height-TimeAccessPortMenu.HEIGHT)/2;
                if(!infoCaptured&&!screen.coreInfoOpen()){
                    check(screen.mouseClicked(left+165,top+25,0)&&screen.coreInfoOpen(),"Core info did not open");frames=0;return;
                }
                capture(mc,"time-port-core-info.png");infoCaptured=true;
                check(screen.mouseClicked(left+70,top+96,0)&&((TimeAccessPortMenu)mc.player.containerMenu).selectedCore()==0,"Info overlay leaked click to core arrow");
                check(screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0)&&!screen.coreInfoOpen(),"Escape should close info only");
                check(screen.mouseClicked(left+70,top+96,0),"Next core arrow failed");
                stage=2; frames=0;
            } else if(stage==2) {
                check(((TimeAccessPortMenu)mc.player.containerMenu).selectedCore()==1,"Client arrow packet did not select computation core");
                capture(mc,"time-port-computation.png");
                var screen=(TimeAccessPortScreen)mc.screen;
                check(screen.mouseClicked((screen.width-TimeAccessPortMenu.WIDTH)/2+40,(screen.height-TimeAccessPortMenu.HEIGHT)/2+128,0),"Build button click failed");
                stage=3;frames=0;
            } else if(stage==3) {
                check(((TimeAccessPortMenu)mc.player.containerMenu).buildResult()==1,"Client build packet failed");
                check(((TimeAccessPortMenu)mc.player.containerMenu).recognizedCore()==1,"Built core did not synchronize to client");
                stage=4;
                server(()->{
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    check(player.getInventory().items.stream().allMatch(ItemStack::isEmpty),"GUI build did not consume exact materials");
                    var center=TimeCoreAssembly.center(pos);
                    check(player.level().getBlockState(center).is(TimeCoreRegistration.COMPUTATION.block().get()),"GUI built wrong core");
                    for(var direction:Direction.values())check(player.level().getBlockState(center.relative(direction)).is(TimeUnitRegistration.ENTROPY_REDUCTION.block().get()),"GUI omitted entropy face");
                    ((AccessPortBlockEntity)player.level().getBlockEntity(pos)).markShellBuilt();
                    player.containerMenu.broadcastChanges();
                });
            } else if(stage==4) {
                check(((TimeAccessPortMenu)mc.player.containerMenu).shellBuilt(),"Live shell state did not sync");
                capture(mc,"time-port-core-built.png");stage=5;
                server(()->{
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    var menu=(TimeAccessPortMenu)player.containerMenu;
                    var port=(AccessPortBlockEntity)player.level().getBlockEntity(pos);
                    var broken=RecursiveTimeEntropyBlueprint.cells().get(100);
                    var brokenPos=pos.offset(broken.offset());
                    player.level().removeBlock(brokenPos,false);
                    check(!port.refreshShellState()&&!menu.stillValid(player),"Broken shell kept menu valid");
                    check(!menu.clickMenuButton(player,2),"Broken shell allowed core assembly");
                    player.closeContainer();
                    var blockedHit=new BlockHitResult(pos.getCenter(),Direction.UP,pos,false);
                    player.gameMode.useItemOn(player,player.serverLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,blockedHit);
                    check(!(player.containerMenu instanceof TimeAccessPortMenu),"Historical shellBuilt flag allowed reopening damaged shell");
                    player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    player.setShiftKeyDown(true);
                    var repairScheduler=Item.ModItem.STRUCTURE_SCHEDULER.get().getDefaultInstance();
                    player.setItemInHand(InteractionHand.MAIN_HAND,repairScheduler);
                    player.gameMode.useItemOn(player,player.serverLevel(),repairScheduler,InteractionHand.MAIN_HAND,blockedHit);
                    check(player.level().getBlockState(brokenPos).is(broken.block()),"Sneaking scheduler did not repair damaged shell");
                    check(!(player.containerMenu instanceof TimeAccessPortMenu),"Scheduler repair opened GUI");
                    player.setShiftKeyDown(false);player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    player.gameMode.useItemOn(player,player.serverLevel(),ItemStack.EMPTY,InteractionHand.MAIN_HAND,blockedHit);
                    check(player.containerMenu instanceof TimeAccessPortMenu,"Repaired shell failed to reopen");
                    menu=(TimeAccessPortMenu)player.containerMenu;
                    player.teleportTo(pos.getX()+20,pos.getY(),pos.getZ());
                    check(!menu.stillValid(player),"Distant controller menu remained valid");
                    player.closeContainer();player.teleportTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
                    var level=player.serverLevel();
                    player.setShiftKeyDown(true);
                    var scheduler=Item.ModItem.STRUCTURE_SCHEDULER.get().getDefaultInstance();
                    player.setItemInHand(InteractionHand.MAIN_HAND,scheduler);
                    var schedulerHit=new BlockHitResult(pos.getCenter(),Direction.UP,pos,false);
                    player.gameMode.useItemOn(player,level,scheduler,InteractionHand.MAIN_HAND,schedulerHit);
                    check(!(player.containerMenu instanceof TimeAccessPortMenu),"Sneaking scheduler was intercepted by GUI");
                    player.setShiftKeyDown(false);
                    player.gameMode.useItemOn(player,level,scheduler,InteractionHand.MAIN_HAND,schedulerHit);
                    check(player.containerMenu instanceof TimeAccessPortMenu,"Held-item right click did not open GUI");
                    player.closeContainer();
                    player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                    level.setBlockAndUpdate(pos,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState());
                    var hit=new BlockHitResult(pos.getCenter(),Direction.UP,pos,false);
                    player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit);
                    check(!(player.containerMenu instanceof TimeAccessPortMenu),"Spatial port wrongly opened time GUI");
                    level.setBlockAndUpdate(pos,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState());
                    player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit);
                    check(player.containerMenu instanceof TimeAccessPortMenu,"Reopening controller failed");
                    menu=(TimeAccessPortMenu)player.containerMenu;
                    level.removeBlock(pos,false);
                    check(!menu.stillValid(player),"Removed controller menu remained valid");
                    player.closeContainer();
                    level.setBlockAndUpdate(pos,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState());
                    player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,hit);
                    check(player.containerMenu instanceof TimeAccessPortMenu,"Dismantle setup did not reopen menu");
                    menu=(TimeAccessPortMenu)player.containerMenu;
                    java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.BreakEvent> deny=breakEvent->breakEvent.setCanceled(true);
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(deny);
                    try{check(!menu.clickMenuButton(player,3)&&((AccessPortBlockEntity)level.getBlockEntity(pos)).refreshShellState(),"Denied dismantle mutated shell");}
                    finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(deny);}
                    level.setBlockAndUpdate(pos.offset(40,0,0),net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK.defaultBlockState());
                    dropsBefore=countDrops(level);
                    spawnedDrops.clear();net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dropListener);
                });
            } else if(stage==5) {
                var screen=(TimeAccessPortScreen)mc.screen;
                check(screen.mouseClicked((screen.width-TimeAccessPortMenu.WIDTH)/2+64,(screen.height-TimeAccessPortMenu.HEIGHT)/2+71,0),"Dismantle button failed");
                stage=6;frames=0;
            } else if(stage==6) {
                if(mc.screen instanceof TimeAccessPortScreen){if(frames>600)throw new AssertionError("Dismantle GUI did not close");return;}
                stage=7;
                server(()->{
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());var level=player.serverLevel();
                    for(var cell:RecursiveTimeEntropyBlueprint.cells())check(level.isEmptyBlock(pos.offset(cell.offset())),"Shell cell left after dismantle");
                    check(level.getBlockState(pos).is(AccessPortRegistration.TIME_CUBE.block().get()),"Dismantle removed controller");
                    check(level.getBlockState(TimeCoreAssembly.center(pos)).is(TimeCoreRegistration.COMPUTATION.block().get()),"Dismantle removed center core");
                    for(var direction:Direction.values())check(level.getBlockState(TimeCoreAssembly.center(pos).relative(direction)).is(TimeUnitRegistration.ENTROPY_REDUCTION.block().get()),"Dismantle removed entropy unit");
                    check(level.getBlockState(pos.offset(40,0,0)).is(net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK),"Dismantle removed unrelated block");
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(dropListener);
                    var after=spawnedDrops;
                    for(var entry:RecursiveTimeEntropyBlueprint.materials().entrySet())check(after.getOrDefault(entry.getKey().asItem(),0).intValue()==entry.getValue().intValue(),"Wrong generated shell drop total: "+entry.getKey()+" expected="+entry.getValue()+" generated="+after.getOrDefault(entry.getKey().asItem(),0));
                    check(!(player.containerMenu instanceof TimeAccessPortMenu),"Server menu not closed");
                    var beforeRepeat=countDrops(level);
                    check(!TimeShellDismantle.dismantle(player,(AccessPortBlockEntity)level.getBlockEntity(pos))&&countDrops(level).equals(beforeRepeat),"Repeated dismantle duplicated items");
                });
            } else {
                Files.writeString(Path.of("time-port-smoke-result.txt"),"PASSED: shell dismantle button/server packet; exact 10137 block drops in creative; controller/core/entropy/unrelated blocks preserved; automatic GUI close; permission cancellation and repeat no duplication; fresh creative scheduler builds 10137-block shell without preplaced quartz; survival repairs missing base/support quartz and charges exact missing quantity; insufficient quartz atomicity and repeat no charge; incomplete empty/held right click refused; manual shell accepted; damaged shell invalidates menu and blocks assembly; scheduler repairs and allows reopening; all four core types/order/wrap; survival exact 1 core + 104 entropy + 218 casing costs; outer obstruction and missing material atomicity; both layer repairs charge only missing blocks; 20 inner cells untouched; core-info open/close/click interception and screenshot; insufficient and blocked atomicity; denied placement rollback; repeat build no charge; partial repair charges only missing blocks; creative free; GUI arrow/build packets and recognized core sync; center Y+26 and six entropy faces; inventory movement; scheduler and spatial port preserved; screenshots.");
                done=true;mc.stop();
            }
        } catch(Throwable error) {
            error.printStackTrace();
            try { Files.writeString(Path.of("time-port-smoke-result.txt"),"FAILED: "+error); }catch(Exception ignored){}
            done=true;mc.stop();
        }
    }
    private static java.util.Map<net.minecraft.world.item.Item,Integer> countDrops(net.minecraft.server.level.ServerLevel level) {
        var counts=new java.util.HashMap<net.minecraft.world.item.Item,Integer>();
        for(var entity:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(6)))
            counts.merge(entity.getItem().getItem(),entity.getItem().getCount(),Integer::sum);
        var owner=level.getServer().getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
        for(var stack:owner.getInventory().items)if(!stack.isEmpty())counts.merge(stack.getItem(),stack.getCount(),Integer::sum);
        return counts;
    }
    private static void clearCore(net.minecraft.server.level.ServerPlayer player) {
        var center=TimeCoreAssembly.center(pos);
        player.level().removeBlock(center,false);
        for(var direction:Direction.values())player.level().removeBlock(center.relative(direction),false);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++)
            if(TimeCubeAssembly.enclosureBlock(x,y,z)!=null)player.level().removeBlock(center.offset(x,y,z),false);
    }
    private static void supply(net.minecraft.server.level.ServerPlayer player,int core,int units) {
        player.getInventory().clearContent();
        player.getInventory().setItem(9,new ItemStack(TimeCoreAssembly.CORES.get(core).item().get()));
        player.getInventory().setItem(10,new ItemStack(TimeUnitRegistration.ENTROPY_REDUCTION.item().get(),units));
        player.getInventory().setItem(11,new ItemStack(TimeUnitRegistration.ENTROPY_REDUCTION.item().get(),64));
        player.getInventory().setItem(12,new ItemStack(TimeUnitRegistration.ENTROPY_REDUCTION.item().get(),34));
        for(int slot=13;slot<=15;slot++)player.getInventory().setItem(slot,new ItemStack(FieldFoundationRegistration.FIELD_SHELL_ITEM.get(),64));
        player.getInventory().setItem(16,new ItemStack(FieldFoundationRegistration.FIELD_SHELL_ITEM.get(),26));
    }
    private static void coreTests(net.minecraft.server.level.ServerPlayer player,AccessPortBlockEntity port,TimeAccessPortMenu menu) {
        var level=player.serverLevel();var center=TimeCoreAssembly.center(pos);
        // Reset only the disposable fixture's free cells, which may contain terrain from earlier runs.
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)
            if(Math.abs(x)+Math.abs(y)+Math.abs(z)>1)level.setBlock(center.offset(x,y,z),
                    (x==1&&y==1&&z==1?TimeUnitRegistration.MEMORY.block().get():net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(),2);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        clearCore(player);supply(player,0,5);
        menu.clickMenuButton(player,2);
        check(menu.buildResult()==2,"Insufficient materials should reject whole build");
        check(level.isEmptyBlock(center)&&player.getInventory().getItem(9).getCount()==1&&player.getInventory().getItem(10).getCount()==5,"Missing materials consumed/placed something");
        supply(player,0,6);level.setBlockAndUpdate(center.east(),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        menu.clickMenuButton(player,2);
        check(menu.buildResult()==3&&level.isEmptyBlock(center)&&player.getInventory().getItem(10).getCount()==6,"Obstruction should reject without charge");
        clearCore(player);
        level.setBlockAndUpdate(center.offset(3,3,3),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        menu.clickMenuButton(player,2);
        check(menu.buildResult()==3&&level.isEmptyBlock(center),"Outer casing obstruction must reject all placements");
        clearCore(player);
        player.getInventory().getItem(16).shrink(1);menu.clickMenuButton(player,2);
        check(menu.buildResult()==2&&level.isEmptyBlock(center),"Missing field casing must reject all placements");
        supply(player,0,6);
        java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityMultiPlaceEvent> deny=event->event.setCanceled(true);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(deny);
        try {
            menu.clickMenuButton(player,2);
            check(menu.buildResult()==5&&level.isEmptyBlock(center)&&player.getInventory().getItem(10).getCount()==6,"Protection cancellation did not roll back");
            for(var direction:Direction.values())check(level.isEmptyBlock(center.relative(direction)),"Rollback left entropy unit behind");
        }finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(deny);}
        for(int core=0;core<4;core++) {
            check(menu.selectedCore()==core,"Core cycling order incorrect");
            clearCore(player);supply(player,core,6);menu.clickMenuButton(player,2);
            check(menu.buildResult()==1&&level.getBlockState(center).is(TimeCoreAssembly.CORES.get(core).block().get()),"Wrong center for selected core");
            check(player.getInventory().items.stream().allMatch(ItemStack::isEmpty),"Survival cost must be exactly one core, 104 entropy units and 218 field shells");
            for(var direction:Direction.values())check(level.getBlockState(center.relative(direction)).is(TimeUnitRegistration.ENTROPY_REDUCTION.block().get()),"Missing face-adjacent entropy block");
            check(TimeCubeAssembly.enclosureComplete(level,pos),"Auto-build omitted outer layers");
            for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)
                if(Math.abs(x)+Math.abs(y)+Math.abs(z)>1)check(x==1&&y==1&&z==1
                        ?level.getBlockState(center.offset(x,y,z)).is(TimeUnitRegistration.MEMORY.block().get())
                        :level.isEmptyBlock(center.offset(x,y,z)),"Auto-build modified a player-choice unit cell");
            check(menu.recognizedCore()==core,"Core detection failed");
            supply(player,core,6);menu.clickMenuButton(player,2);
            check(menu.buildResult()==6&&player.getInventory().getItem(9).getCount()==1&&player.getInventory().getItem(10).getCount()==6,"Repeat click consumed duplicates");
            level.removeBlock(center.above(),false);player.getInventory().clearContent();
            player.getInventory().setItem(11,new ItemStack(TimeUnitRegistration.ENTROPY_REDUCTION.item().get()));
            menu.clickMenuButton(player,2);
            check(menu.buildResult()==1&&player.getInventory().items.stream().allMatch(ItemStack::isEmpty),"Repair should only charge the missing unit");
            for(int radius:new int[]{2,3}){
                var target=center.offset(radius,radius,radius);var block=TimeCubeAssembly.enclosureBlock(radius,radius,radius);
                level.removeBlock(target,false);player.getInventory().clearContent();player.getInventory().setItem(17,new ItemStack(block));
                menu.clickMenuButton(player,2);
                check(menu.buildResult()==1&&player.getInventory().items.stream().allMatch(ItemStack::isEmpty)&&level.getBlockState(target).is(block),"Outer layer repair did not charge exactly one block");
            }
            menu.clickMenuButton(player,1);
        }
        check(menu.selectedCore()==0,"Next arrow must wrap to stability");
        menu.clickMenuButton(player,0);check(menu.selectedCore()==3,"Previous arrow must wrap to Euler");
        menu.clickMenuButton(player,1);
        check(!menu.clickMenuButton(player,99),"Invalid menu button accepted");
        clearCore(player);player.getInventory().clearContent();player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        menu.clickMenuButton(player,2);check(menu.buildResult()==1,"Creative assembly requires no materials");
        clearCore(player);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        supply(player,1,6);
    }
    private static void capture(Minecraft mc,String name)throws Exception {
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}
    }
}
