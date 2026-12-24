package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class VectorManagerClientSmoke {
    private static final BlockPos POS=new BlockPos(0,190,0);
    private static boolean started,done,opening;
    private static int stage,variant,frames,returnCase;
    private static int accelerationStep;
    private static final int[][] RETURN_POINTS={{307,8},{347,8},{307,24},{347,24},{327,15}};
    private static long deadline;
    private static CompletableFuture<Void> work;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});
    }
    private static void setup(ServerPlayer p){
        p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);
        p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(.5,191,3.5,180,10);
        var block=switch(variant){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();};
        p.serverLevel().setBlock(POS,Blocks.AIR.defaultBlockState(),3);p.serverLevel().setBlock(POS,block.defaultBlockState(),3);
        var host=(TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(POS);var links=host.vectorConnections();
        for(int i=0;i<2;i++)host.getConfig().setStack(i,new appeng.api.stacks.GenericStack(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,75_000));
        links.cycleMode(false);links.cycleMode(false);links.cycleMode(false);
        links.cycleMode(true);links.cycleMode(true);links.cycleMode(true);links.cycleMode(true);
        for(int i=0;i<6;i++){
            var target=POS.offset(4,0,i*2);
            p.serverLevel().setBlock(target,(i%2==0?Blocks.CHEST:Blocks.FURNACE).defaultBlockState(),3);
            links.connect(links.reserve(Direction.EAST),target,Direction.values()[i]);
        }
    }
    private static void click(TimeTechInterfaceScreen screen,int x,int y){
        var mc=Minecraft.getInstance();float scale=Math.min(1F,Math.min((screen.width-8F)/358,(screen.height-8F)/246));
        double px=(int)((screen.width-358*scale)/2)+x*scale,py=(int)((screen.height-246*scale)/2)+y*scale;
        check(!net.neoforged.neoforge.client.ClientHooks.onScreenMouseClickedPre(screen,px,py,0),"Recipe browser must not intercept panel click");
        check(screen.mouseClicked(px,py,0),"Panel mouse click accepted");screen.mouseReleased(px,py,0);
    }
    private static void shot(Minecraft mc,String name)throws Exception{
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.vectorManagerSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;mc.options.hideGui=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Client timeout variant="+variant+" stage="+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<22)return;
            if(stage==0){if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);if(mc.screen!=null)return;stage=1;server(VectorManagerClientSmoke::setup);return;}
            if(stage==1&&!opening){
                if(!(mc.level.getBlockEntity(POS) instanceof TimeTechInterfaceBlockEntity host))return;
                var expected=switch(variant){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();};
                if(!host.getBlockState().is(expected)||host.vectorConnections().lines().size()!=6)return;
                opening=true;server(p->{var port=(TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(POS);port.openMenu(p,appeng.menu.locator.MenuLocators.forBlockEntity(port));});return;
            }
            if(!(mc.screen instanceof TimeTechInterfaceScreen screen))return;var menu=screen.getMenu();
            if(stage==1){
                var output=screen.children().stream().filter(TimeInterfaceToolbarButton.class::isInstance).map(TimeInterfaceToolbarButton.class::cast).filter(b->b.kind()==TimeInterfaceToolbarButton.Kind.OUTPUT).findFirst().orElseThrow();
                screen.mouseScrolled(output.getX()+8,output.getY()+8,0,1);
                screen.mouseScrolled(output.getX()+8,output.getY()+8,0,-1);
                check(menu.vectorAccelerationTier==0,"Wheel on output cannot change acceleration");
                var button=screen.children().stream().filter(TimeInterfaceToolbarButton.class::isInstance).map(TimeInterfaceToolbarButton.class::cast).filter(b->b.kind()==TimeInterfaceToolbarButton.Kind.VECTOR).findFirst().orElseThrow();
                check(screen.mouseClicked(button.getX()+8,button.getY()+8,0),"Actual Vector toolbar click");screen.mouseReleased(button.getX()+8,button.getY()+8,0);
                check(screen.vectorPanelOpen(),"Vector manager opens in current menu");stage=2;frames=0;return;
            }
            if(stage==2){
                if(!menu.vectorViewOpen||menu.vectorPageCount!=2)return;
                var rows=com.google.gson.JsonParser.parseString(menu.vectorPageData).getAsJsonArray();if(rows.size()!=4)return;
                int initial=0;
                int thresholdTier=variant==0?0:1;
                int first=variant==0?0:variant==1?2:3;
                int second=initial;
                check(menu.vectorAccelerationMask==(variant==0?1:variant==1?7:15),"Cumulative interface tier mask synced");
                if(accelerationStep==0){
                    if(menu.vectorConfiguredTime!=150_000)return;
                    click(screen,135,78);accelerationStep++;frames=0;return;
                }
                if(accelerationStep==1){
                    if(rows.get(0).getAsJsonObject().get("tier").getAsInt()!=thresholdTier)return;
                    check(rows.get(1).getAsJsonObject().get("tier").getAsInt()==initial,"Other target tier unchanged");
                    click(screen,166,78);accelerationStep++;frames=0;return;
                }
                if(accelerationStep==2){
                    check(rows.get(0).getAsJsonObject().get("tier").getAsInt()==thresholdTier,"200 B row tier disabled with only 150 B configured or interface restriction");
                    server(p->{var host=(TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(POS);
                        for(int i=0;i<4;i++)host.getConfig().setStack(i,new appeng.api.stacks.GenericStack(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,100_000));});
                    accelerationStep++;return;
                }
                if(accelerationStep==3){
                    if(menu.vectorConfiguredTime!=400_000)return;
                    // Hidden tier areas must remain inert even with enough configured time.
                    if(variant<2){click(screen,197,78);accelerationStep=30;frames=0;return;}
                    click(screen,104+first*31,78);accelerationStep++;frames=0;return;
                }
                if(accelerationStep==30){
                    check(rows.get(0).getAsJsonObject().get("tier").getAsInt()==thresholdTier,"Hidden unsupported tier area cannot change selection");
                    click(screen,104+first*31,78);accelerationStep=4;frames=0;return;
                }
                if(accelerationStep==4){
                    if(rows.get(0).getAsJsonObject().get("tier").getAsInt()!=first)return;
                    // Scrolling anywhere in the manager may page, but cannot change acceleration.
                    screen.mouseScrolled(screen.width/2.,screen.height/2.,0,1);
                    check(rows.get(0).getAsJsonObject().get("tier").getAsInt()==first,"Manager scroll cannot change tier");
                    shot(mc,"vector-acceleration-"+variant+".png");
                    screen.resize(mc,320,230);click(screen,104+second*31,119);accelerationStep++;frames=0;return;
                }
                if(accelerationStep==5){
                    if(rows.get(1).getAsJsonObject().get("tier").getAsInt()!=second)return;
                    check(rows.get(0).getAsJsonObject().get("tier").getAsInt()==first,"Scaled second target edit preserves first");
                    shot(mc,"vector-acceleration-scaled-"+variant+".png");
                    screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                    click(screen,130,54);accelerationStep++;frames=0;return;
                }
                if(accelerationStep==6){
                    if(rows.get(0).getAsJsonObject().get("input").getAsInt()!=2)return;
                    check(rows.get(1).getAsJsonObject().get("input").getAsInt()==1,"Input changed only for first row");
                    click(screen,130,107);accelerationStep++;frames=0;return;
                }
                if(accelerationStep==7){
                    if(rows.get(1).getAsJsonObject().get("output").getAsInt()!=3)return;
                    check(rows.get(0).getAsJsonObject().get("output").getAsInt()==2,"Output changed only for second row");
                    server(p->{var host=(TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(POS);
                        check(host.vectorConnections().settings(host.vectorConnections().get(1)).tier()==first,"Server first row tier");
                        check(host.vectorConnections().settings(host.vectorConnections().get(2)).tier()==second,"Server second row tier");});
                    accelerationStep++;return;
                }
                if(accelerationStep==8){
                    menu.cycleVectorMode(false);menu.cycleVectorMode(false);menu.cycleVectorMode(true);
                    accelerationStep++;frames=0;return;
                }
                if(accelerationStep==9){
                    if(menu.vectorInputMode!=3||menu.vectorOutputMode!=3)return;
                    for(var entry:rows){var row=entry.getAsJsonObject();check(row.get("input").getAsInt()==3&&row.get("output").getAsInt()==3
                            &&!row.get("inputEnabled").getAsBoolean()&&!row.get("outputEnabled").getAsBoolean(),"Toolbar reject synchronizes all independent rows");}
                    menu.cycleVectorMode(false);menu.cycleVectorMode(true);accelerationStep++;frames=0;return;
                }
                if(accelerationStep==10){
                    if(menu.vectorInputMode!=0||menu.vectorOutputMode!=0)return;
                    for(var entry:rows){var row=entry.getAsJsonObject();check(row.get("input").getAsInt()==3&&row.get("output").getAsInt()==3,"Ordinary toolbar changes do not resume independent rows");}
                    click(screen,130,54);accelerationStep++;frames=0;return;
                }
                if(accelerationStep==11){
                    if(rows.get(0).getAsJsonObject().get("input").getAsInt()!=0)return;
                    check(rows.get(1).getAsJsonObject().get("input").getAsInt()==3&&rows.get(0).getAsJsonObject().get("output").getAsInt()==3,"Only clicked row and direction re-enabled after global reject");
                }
                shot(mc,"vector-manager-"+variant+".png");
                click(screen,288,228);stage=3;frames=0;return;
            }
            if(stage==3){if(menu.vectorPage!=1)return;check(com.google.gson.JsonParser.parseString(menu.vectorPageData).getAsJsonArray().size()==2,"Second page has remaining two targets");click(screen,323,65);stage=4;frames=0;return;}
            if(stage==4){
                var host=(TimeTechInterfaceBlockEntity)mc.level.getBlockEntity(POS);
                if(host.vectorConnections().get(5).connected()||com.google.gson.JsonParser.parseString(menu.vectorPageData).getAsJsonArray().size()!=1)return;
                check(host.vectorConnections().get(6).connected()&&host.vectorConnections().lines().size()==5,"Only selected port disconnected and mesh updated");
                click(screen,323,65);stage=5;frames=0;return;
            }
            if(stage==5){if(menu.vectorPage!=0||menu.vectorPageCount!=1)return;click(screen,323,65);stage=6;frames=0;return;}
            if(stage==6){
                var host=(TimeTechInterfaceBlockEntity)mc.level.getBlockEntity(POS);if(host.vectorConnections().get(1).connected())return;
                check(host.vectorConnections().get(2).connected(),"Port numbering preserved after removal");
                check(screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0)&&!screen.vectorPanelOpen(),"Escape returns to interface");
                check(mc.player.containerMenu==menu,"Return keeps original menu and inventory");
                stage=8;frames=0;return;
            }
            if(stage==8){
                if(!screen.vectorPanelOpen()){
                    var button=screen.children().stream().filter(TimeInterfaceToolbarButton.class::isInstance).map(TimeInterfaceToolbarButton.class::cast).filter(b->b.kind()==TimeInterfaceToolbarButton.Kind.VECTOR).findFirst().orElseThrow();
                    screen.mouseClicked(button.getX()+8,button.getY()+8,0);screen.mouseReleased(button.getX()+8,button.getY()+8,0);frames=0;return;
                }
                if(!menu.vectorViewOpen)return;
                int[] point=RETURN_POINTS[returnCase%RETURN_POINTS.length];
                float scale=Math.min(1F,Math.min((screen.width-8F)/358,(screen.height-8F)/246));
                double px=(int)((screen.width-358*scale)/2)+point[0]*scale,py=(int)((screen.height-246*scale)/2)+point[1]*scale;
                check(screen.getExclusionZones().stream().anyMatch(r->r.contains((int)px,(int)py)),"Visible button covered by exclusion zone");
                if(returnCase%RETURN_POINTS.length==0){
                    // Outside the top/right edges must neither close the panel nor click hidden controls.
                    click(screen,349,6);check(screen.vectorPanelOpen(),"Outside return button remains modal");
                    shot(mc,"vector-return-"+variant+"-"+returnCase+".png");
                }
                click(screen,point[0],point[1]);check(!screen.vectorPanelOpen(),"Return edge/corner click closes panel case="+returnCase);
                check(mc.player.containerMenu==menu,"Return keeps same menu");returnCase++;
                if(returnCase==5){screen.resize(mc,320,230);frames=0;return;}
                if(returnCase<10){frames=0;return;}
                screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                stage=7;server(p->{
                    var port=(TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(POS);
                    check(!port.vectorConnections().get(1).connected()&&!port.vectorConnections().get(5).connected()&&!port.vectorConnections().get(6).connected(),"Real action packets applied on server");
                    p.closeContainer();
                });return;
            }
            if(stage==7)return;
        }catch(Throwable error){error.printStackTrace();Files.writeString(Path.of("vector-return-hitbox-result.txt"),"FAILED variant="+variant+" stage="+stage+" "+error);done=true;mc.stop();}
        finally{
            if(stage==7&&work==null&&!done){variant++;stage=0;opening=false;frames=0;returnCase=0;accelerationStep=0;
                if(variant==3){Files.writeString(Path.of("vector-return-hitbox-result.txt"),"PASSED: cumulative tiers: time 128x, catchup 128x/256x/512x, surpass all four; unsupported buttons hidden and clicks blocked even at 400 B; config thresholds retained; per-target input/output and tier independent; wheel unchanged; normal/scaled clicks, JEI exclusion zones, 30 return clicks, pagination/disconnection/Escape preserved; screenshots.");done=true;mc.stop();}}
        }
    }
}
