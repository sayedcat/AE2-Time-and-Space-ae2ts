package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;

/** Actual mouse clicks and GUI action packets in one disposable-world client run. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class VectorModeClientSmoke {
    private static boolean started,done;
    private static boolean opening;
    private static boolean managerChecked;
    private static int variant,stage,frames,step;
    private static int wheelStep;
    private static final int[] WHEEL_TIERS={0,0};
    // action (0=input,1=output), expected input mode, output mode, input enabled, output enabled
    private static final int[][] STEPS={
        {1,2,3,1,0},{1,2,0,1,1},{1,2,1,1,1},{1,2,2,1,1},
        {0,3,2,0,1},{1,3,3,0,0},{1,3,0,0,1},{1,3,1,0,1},{1,3,2,0,1},
        {0,0,2,1,1},{1,0,3,1,0},{1,0,0,1,1},{1,0,1,1,1},{1,0,2,1,1},
        {0,1,2,1,1},{1,1,3,1,0},{1,1,0,1,1},{1,1,1,1,1},{1,1,2,1,1}
    };
    private static long deadline;
    private static CompletableFuture<Void> work;
    private static final BlockPos POS=new BlockPos(0,190,0);
    private static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable error){work.completeExceptionally(error);}});
    }
    private static void open(ServerPlayer p){
        p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);
        p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(.5,191,3.5,180,10);
        var block=switch(variant){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();};
        p.serverLevel().setBlock(POS,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
        p.serverLevel().setBlock(POS,block.defaultBlockState(),3);
        var target=POS.offset(4,0,0);p.serverLevel().setBlock(target,net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(),3);
        var links=((TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(POS)).vectorConnections();
        links.connect(links.reserve(net.minecraft.core.Direction.EAST),target,net.minecraft.core.Direction.WEST);
    }
    private static void capture(Minecraft mc,String name,TimeInterfaceToolbarButton button)throws Exception{
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),
                (button.getX()+8)*mc.getWindow().getGuiScale(),(button.getY()+8)*mc.getWindow().getGuiScale());
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.vectorModeSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Client timeout variant="+variant+" stage="+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<15)return;
            if(stage==0){if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);if(mc.screen!=null)return;stage=1;server(VectorModeClientSmoke::open);return;}
            if(stage==1&&!opening){
                if(!(mc.level.getBlockEntity(POS) instanceof TimeTechInterfaceBlockEntity host))return;
                var expected=switch(variant){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();};
                if(!host.getBlockState().is(expected))return;
                opening=true;server(p->{var port=(TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(POS);port.openMenu(p,appeng.menu.locator.MenuLocators.forBlockEntity(port));});return;
            }
            if(!(mc.screen instanceof TimeTechInterfaceScreen screen))return;
            var menu=screen.getMenu();
            var expectedState=step==0?new int[]{0,2,2,1,0}:STEPS[step-1];
            int input=expectedState[1],output=expectedState[2];
            if(menu.vectorInputMode!=input||menu.vectorOutputMode!=output||menu.vectorInput!=(expectedState[3]==1)||menu.vectorOutput!=(expectedState[4]==1))return;
            var buttons=screen.children().stream().filter(TimeInterfaceToolbarButton.class::isInstance).map(TimeInterfaceToolbarButton.class::cast).toList();
            check(buttons.size()==3,"Three sidebar controls preserved");
            if(step==0 && wheelStep<WHEEL_TIERS.length){
                int previous=0;
                if(menu.vectorAccelerationTier!=previous)return;
                var outputButton=buttons.getFirst();
                check(outputButton.getTooltipMessage().stream().anyMatch(c->c.equals(Component.translatable("gui.ae2ts.vector.manager_acceleration"))),"Output points to per-target vector settings");
                double delta=wheelStep==4?-1:1;
                screen.mouseScrolled(outputButton.getX()+8,outputButton.getY()+8,0,delta);
                check(menu.vectorAccelerationTier==previous,"Output wheel cannot change tier");
                wheelStep++;frames=0;return;
            }
            if(step==0 && menu.vectorAccelerationTier!=0)return;
            check(screen.children().stream().noneMatch(c->c.getClass().getName().endsWith("ActionEPPButton")),"EAEP multiplier buttons stay absent");
            for(var b:buttons)if(b.kind()!=TimeInterfaceToolbarButton.Kind.VECTOR){
                String mode=(b.kind()==TimeInterfaceToolbarButton.Kind.OUTPUT?org.ae2ts.ae2ts.vector.VectorResourceMode.fromId(output):org.ae2ts.ae2ts.vector.VectorResourceMode.fromId(input)).name().toLowerCase(java.util.Locale.ROOT);
                var expected=Component.translatable("gui.ae2ts.vector."+b.kind().name().toLowerCase(java.util.Locale.ROOT)+"."+mode);
                check(b.getTooltipMessage().getFirst().equals(expected),"Tooltip must match server mode");
                boolean active=b.kind()==TimeInterfaceToolbarButton.Kind.OUTPUT?menu.vectorOutput:menu.vectorInput;
                check(b.getTooltipMessage().get(1).equals(Component.translatable(mode.equals("reject")?"gui.ae2ts.vector.rejected":active?"gui.ae2ts.vector.active":"gui.ae2ts.vector.inactive")),"Each button exposes its own active state");
            }
            if(step==6&&!managerChecked){
                if(!screen.vectorPanelOpen()){
                    var button=buttons.get(2);check(screen.mouseClicked(button.getX()+8,button.getY()+8,0),"Open manager with both directions rejected");
                    frames=0;return;
                }
                if(!menu.vectorViewOpen||menu.vectorPageData.equals("[]"))return;
                var field=TimeTechInterfaceScreen.class.getDeclaredField("vectorPanel");field.setAccessible(true);var panel=field.get(screen);
                var method=panel.getClass().getDeclaredMethod("mode",boolean.class);method.setAccessible(true);
                for(boolean out:new boolean[]{false,true})check(method.invoke(panel,out).equals(Component.translatable("gui.ae2ts.vector."+(out?"output":"input")+".reject")),"Manager displays reject without stale mode");
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("vector-reject-manager-"+variant+".png"));}
                screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0);managerChecked=true;frames=0;return;
            }
            if(step==4||step==STEPS.length){
                capture(mc,"vector-independent-menu-"+variant+"-"+step+".png",buttons.get(0));
            }
            if(step==0||step==5||step==10||step==15){
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                    image.writeToFile(Path.of("vector-input-icon-"+variant+"-"+input+".png"));
                }
            }
            if(step>=1&&step<=4){
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){
                    image.writeToFile(Path.of("vector-output-icon-"+variant+"-"+output+".png"));
                }
            }
            if(step==STEPS.length){
                server(p->{var host=(TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(POS);check(host.vectorConnections().outputEnabled()&&host.vectorConnections().inputEnabled()&&host.vectorConnections().inputMode()==org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS&&host.vectorConnections().outputMode()==org.ae2ts.ae2ts.vector.VectorResourceMode.BOTH,"Server received input items and output both");p.closeContainer();});
                variant++;stage=0;step=0;opening=false;managerChecked=false;wheelStep=0;
                if(variant<3)return;
                Files.writeString(Path.of("vector-independent-menus-result.txt"),"PASSED: wheel cannot change acceleration; 57 real GUI clicks; independent input/output modes, tooltips and synchronization preserved.");done=true;return;
            }
            boolean isOutput=STEPS[step][0]==1;
            var button=buttons.get(isOutput?0:1);
            check(screen.mouseClicked(button.getX()+8,button.getY()+8,0),"Real mouse click accepted");
            screen.mouseReleased(button.getX()+8,button.getY()+8,0);
            step++;frames=0;
        }catch(Throwable error){error.printStackTrace();Files.writeString(Path.of("vector-independent-menus-result.txt"),"FAILED variant="+variant+" stage="+stage+" step="+step+" "+error);done=true;mc.stop();}
    }
    public static boolean completed(){return done&&variant==3&&(work==null||work.isDone());}
}
