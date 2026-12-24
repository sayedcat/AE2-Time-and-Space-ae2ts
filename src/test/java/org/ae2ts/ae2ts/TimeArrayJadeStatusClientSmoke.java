package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.TimeAccessPortScreen;

/** Opt-in real server/client unit transfers, inventory overflow and GUI packet verification. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeArrayJadeStatusClientSmoke {
    private static final BlockPos ORIGIN=new BlockPos(0,180,0);
    private static int stage,frames;
    private static boolean started,done;
    private static long deadline,networkReady;
    private static CompletableFuture<Void> work;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static int count(ServerPlayer p,int type){
        var block=TimeCubeUnitControl.units().get(type).block().get();
        return (int)TimeCubeUnitControl.cells(ORIGIN).stream().filter(pos->p.level().getBlockState(pos).is(block)).count();
    }
    private static int held(ServerPlayer p,int type){
        return p.getInventory().items.stream().filter(s->s.is(TimeCubeUnitControl.units().get(type).item().get())).mapToInt(ItemStack::getCount).sum();
    }
    private static void clear(ServerPlayer p){for(var pos:TimeCubeUnitControl.cells(ORIGIN))p.serverLevel().setBlock(pos,Blocks.AIR.defaultBlockState(),2);}
    private static void click(TimeAccessPortMenu m,ServerPlayer p,int type,boolean add,int result){
        check(m.clickMenuButton(p,4+type*2+(add?1:0)),"Menu refused unit command");
        check(m.unitResult()==result,"Wrong result "+m.unitResult()+" expected "+result);
    }
    private static void jadeStatus(AccessPortBlockEntity port,int expected){
        jadeStatus(port,expected,false);
    }
    private static void jadeStatus(AccessPortBlockEntity port,int expected,boolean online){
        var tag=new net.minecraft.nbt.CompoundTag();
        var accessor=(snownee.jade.api.BlockAccessor)java.lang.reflect.Proxy.newProxyInstance(
                snownee.jade.api.BlockAccessor.class.getClassLoader(),new Class[]{snownee.jade.api.BlockAccessor.class},
                (proxy,method,args)->method.getName().equals("getBlockEntity")?port:null);
        var provider=org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.INSTANCE;
        provider.appendServerData(tag,accessor);
        check(tag.getInt("ae2ts:array_formation")==expected,"Wrong Jade formation stage");
        check(tag.getBoolean("ae2ts:array_online")== online,"Wrong online state: expected "+online+", node="+port.mainNode().getNode()+", powered="+port.mainNode().isPowered()+", nodeOnline="+port.mainNode().isOnline());
        check(!tag.contains("ae2ts:ground_distance")&&!tag.contains("ae2ts:shell_built"),"Old Jade fields still sent");
        var lines=org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.arrayStatusLines(tag);
        check(lines.size()==2,"Unexpected Jade description lines");
        check(lines.get(1).getStyle().getColor().equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(net.minecraft.ChatFormatting.GRAY)),"Status not AE gray");
        check(lines.get(1).getContents().equals((online?appeng.core.localization.InGameTooltip.DeviceOnline:appeng.core.localization.InGameTooltip.DeviceOffline).text().getContents()),"Status not native AE text");
        var formation=(net.minecraft.network.chat.contents.TranslatableContents)lines.getFirst().getContents();
        check(formation.getKey().equals("jade.ae2ts.entropy_array.formation"),"Old formation message remains");
    }
    private static void setup(ServerPlayer p){
        var level=p.serverLevel();p.closeContainer();level.removeBlock(ORIGIN.east(),false);p.setInvulnerable(true);p.setHealth(p.getMaxHealth());p.setNoGravity(true);
        p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.getAbilities().mayfly=true;p.onUpdateAbilities();
        p.teleportTo(.5,182,.5);
        for(var c:RecursiveTimeEntropyBlueprint.cells())level.getChunkAt(ORIGIN.offset(c.offset()));
        level.setBlock(ORIGIN,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
        for(var c:RecursiveTimeEntropyBlueprint.cells())level.setBlock(ORIGIN.offset(c.offset()),c.block().defaultBlockState(),2);
        var port=(AccessPortBlockEntity)level.getBlockEntity(ORIGIN);check(port.refreshShellState(),"Shell failed");
        var shellCell=RecursiveTimeEntropyBlueprint.cells().getFirst();
        level.removeBlock(ORIGIN.offset(shellCell.offset()),false);jadeStatus(port,0);
        level.setBlock(ORIGIN.offset(shellCell.offset()),shellCell.block().defaultBlockState(),2);
        var center=TimeCoreAssembly.center(ORIGIN);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++)level.setBlock(center.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);
        check(TimeCoreAssembly.build(p,port,0)==1,"Fixed head setup failed");jadeStatus(port,1);
        var m=new TimeAccessPortMenu(1,p.getInventory(),port);
        p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();
        for(int type=0;type<3;type++){
            var block=TimeCubeUnitControl.units().get(type).block().get();
            p.getInventory().setItem(9,new ItemStack(block,2));
            click(m,p,type,true,1);check(count(p,type)==1&&held(p,type)==1&&m.unitCount(type)==1,"Insert/count/cost mismatch");
            click(m,p,type,false,2);check(count(p,type)==0&&held(p,type)==2,"Return mismatch");
            click(m,p,type,false,6);
            p.getInventory().clearContent();click(m,p,type,true,4);
        }
        for(int i=0;i<20;i++)level.setBlock(TimeCubeUnitControl.cells(ORIGIN).get(i),TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);
        p.getInventory().setItem(9,new ItemStack(TimeUnitRegistration.PARALLEL.item().get()));
        click(m,p,2,true,5);check(held(p,2)==1&&port.refreshCubeAnimation(),"Full head insertion changed blocks or item");
        jadeStatus(port,2);click(m,p,0,false,2);jadeStatus(port,1);check(!port.cubeAnimationFormed(),"Removal did not stop animation");
        click(m,p,2,true,1);check(port.cubeAnimationFormed()&&count(p,0)==19&&count(p,2)==1,"Refill did not restore animation");
        jadeStatus(port,2);clear(p);p.getInventory().clearContent();
        var first=TimeCubeUnitControl.cells(ORIGIN).getFirst();
        level.setBlock(first,Blocks.STONE.defaultBlockState(),2);
        p.getInventory().setItem(9,new ItemStack(TimeUnitRegistration.MEMORY.item().get()));
        click(m,p,1,true,1);check(level.getBlockState(first).is(Blocks.STONE)&&count(p,1)==1,"Insertion overwrote occupied cell");
        clear(p);p.getInventory().clearContent();p.getInventory().setItem(9,new ItemStack(TimeUnitRegistration.MEMORY.item().get()));
        java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityMultiPlaceEvent> denyPlace=e->e.setCanceled(true);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(denyPlace);
        try{click(m,p,0,true,7);check(count(p,0)==0&&held(p,0)==1,"Denied placement leaked cost/block");}
        finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(denyPlace);}
        click(m,p,0,true,1);
        java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.BreakEvent> denyBreak=e->e.setCanceled(true);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(denyBreak);
        try{click(m,p,0,false,7);check(count(p,0)==1&&held(p,0)==0,"Denied removal returned item");}
        finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(denyBreak);}
        // Full inventory overflow must retain a normal falling item, including creative mode.
        for(var mode:new GameType[]{GameType.SURVIVAL,GameType.CREATIVE}){
            p.setGameMode(mode);clear(p);level.setBlock(first,TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);
            for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));
            var box=new AABB(ORIGIN).inflate(3);
            int before=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,box).stream().mapToInt(e->e.getItem().getCount()).sum();
            click(m,p,0,false,3);
            int after=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,box).stream().mapToInt(e->{check(!e.isNoGravity(),"Overflow has no gravity");return e.getItem().getCount();}).sum();
            check(after==before+1&&count(p,0)==0,"Overflow lost/duplicated unit");
            click(m,p,0,false,6);
        }
        clear(p);p.getInventory().clearContent();
        click(m,p,0,true,4);p.getInventory().setItem(9,new ItemStack(TimeUnitRegistration.MEMORY.item().get()));
        click(m,p,0,true,1);check(held(p,0)==0,"Creative insertion must consume supplied item");
        click(m,p,0,false,2);check(held(p,0)==1,"Creative removal lost item");
        clear(p);p.getInventory().clearContent();p.setGameMode(GameType.SURVIVAL);
        for(int type=0;type<3;type++)p.getInventory().setItem(9+type,new ItemStack(TimeCubeUnitControl.units().get(type).item().get(),2));
        check(TimeCubeAssembly.enclosureComplete(level,ORIGIN),"Controls modified outer layers");
        p.openMenu(port,buf->buf.writeBlockPos(ORIGIN));check(p.containerMenu instanceof TimeAccessPortMenu,"Failed to open actual menu");p.containerMenu.broadcastChanges();
    }
    private static void capture(Minecraft mc,String name)throws Exception{
        mc.getToasts().clear();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name));}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.timeArrayJadeSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try{
            if(stage==0&&mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen){mc.player.respawn();mc.setScreen(null);return;}
            if(stage==0&&mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);
            check(System.nanoTime()<deadline,"Timeout at stage "+stage);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<35)return;
            if(stage==0){if(mc.screen!=null)return;stage=1;server(TimeArrayJadeStatusClientSmoke::setup);return;}
            if(stage>=8){
                if(stage==8){stage=9;server(p->{
                    p.closeContainer();p.teleportTo(.5,180,-3.5);p.setYRot(0);p.setXRot(15.6f);
                    var level=p.serverLevel();var port=(AccessPortBlockEntity)level.getBlockEntity(ORIGIN);
                    for(var cell:TimeCubeUnitControl.cells(ORIGIN))level.setBlock(cell,TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);
                    jadeStatus(port,2,false);
                    check(appeng.api.networking.GridHelper.getNodeHost(level,ORIGIN)==port,"AE host capability absent");
                    level.setBlock(ORIGIN.east(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                    networkReady=level.getGameTime()+200;
                });return;}
                if(stage==9){if(mc.level.getGameTime()<networkReady)return;capture(mc,"time-port-jade-online.png");stage=10;server(p->{
                    var port=(AccessPortBlockEntity)p.level().getBlockEntity(ORIGIN);jadeStatus(port,2,true);
                    check(port.mainNode().getNode().hasFlag(appeng.api.networking.GridFlags.REQUIRE_CHANNEL),"No channel requirement");
                    check(port.mainNode().getNode().getInWorldConnections().containsKey(net.minecraft.core.Direction.EAST),"No physical AE connection");
                    p.serverLevel().removeBlock(TimeCubeUnitControl.cells(ORIGIN).getFirst(),false);jadeStatus(port,1,false);
                    p.serverLevel().setBlock(TimeCubeUnitControl.cells(ORIGIN).getFirst(),TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);jadeStatus(port,2,true);
                    p.serverLevel().removeBlock(ORIGIN.east(),false);networkReady=p.level().getGameTime()+200;
                });return;}
                if(stage==10){if(mc.level.getGameTime()<networkReady)return;stage=11;server(p->{
                    var port=(AccessPortBlockEntity)p.level().getBlockEntity(ORIGIN);jadeStatus(port,2,false);
                    p.serverLevel().setBlock(ORIGIN.east(),appeng.core.definitions.AEBlocks.ENERGY_ACCEPTOR.block().defaultBlockState(),3);
                    networkReady=p.level().getGameTime()+200;
                });return;}
                if(stage==11){if(mc.level.getGameTime()<networkReady)return;capture(mc,"time-port-jade-offline.png");stage=12;server(p->{
                    var port=(AccessPortBlockEntity)p.level().getBlockEntity(ORIGIN);jadeStatus(port,2,false);
                    check(!port.mainNode().getNode().getConnections().isEmpty(),"Unpowered network not physically connected");
                    p.serverLevel().removeBlock(ORIGIN.east(),false);networkReady=p.level().getGameTime()+200;
                });return;}
                Files.writeString(Path.of("jade-array-status-result.txt"),"PASSED: complete disconnected array offline; real AE capability and adjacent powered network online; powered incomplete array offline; repaired array online; network removed offline; physically connected unpowered network offline; native AE gray status text; formation stages; existing core unit management and inventory regression checks.");done=true;mc.stop();return;
            }
            if(!(mc.screen instanceof TimeAccessPortScreen screen))return;
            var menu=(TimeAccessPortMenu)mc.player.containerMenu;int left=(screen.width-TimeAccessPortMenu.WIDTH)/2,top=(screen.height-TimeAccessPortMenu.HEIGHT)/2;
            if(stage==1){check(screen.mouseClicked(left+165,top+25,0)&&screen.coreInfoOpen(),"Info did not open");stage=2;frames=0;}
            else if(stage>=2&&stage<=4){int type=stage-2;check(screen.mouseClicked(left+58+57*type,top+105,0),"Plus button failed");stage++;frames=0;}
            else if(stage==5){
                check(menu.unitCount(0)==1&&menu.unitCount(1)==1&&menu.unitCount(2)==1,"Actual server counts not synced to cards");
                capture(mc,"time-port-unit-controls.png");check(screen.mouseClicked(left+20,top+105,0),"Minus button failed");stage=6;frames=0;
            }else if(stage==6){
                check(menu.unitCount(0)==0&&menu.unitCount(1)==1&&menu.unitCount(2)==1,"Minus count sync failed");
                stage=7;server(p->{check(held(p,0)==2,"GUI transfer inventory mismatch");var m=(TimeAccessPortMenu)p.containerMenu;m.clicked(0,0,ClickType.PICKUP,p);check(m.getCarried().getCount()==2,"Inventory unusable with info open");m.clicked(0,0,ClickType.PICKUP,p);});
            }else{
                check(screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0)&&!screen.coreInfoOpen(),"Escape did not return to overview");
                stage=8;frames=0;
            }
        }catch(Throwable error){error.printStackTrace();capture(mc,"unit-controls-failure.png");Files.writeString(Path.of("jade-array-status-result.txt"),"FAILED: "+error);done=true;mc.stop();}
    }
}
