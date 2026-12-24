package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.*;
import appeng.api.stacks.AEItemKey;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.StyleManager;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.crafting.amount.*;
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpatialStartClientSmoke {
    static boolean started,done;static int stage,frames;static long deadline;static CraftConfirmMenu menu;static String report="";
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static net.minecraft.client.gui.components.Button start()throws Exception{var f=CraftConfirmScreen.class.getDeclaredField("start");f.setAccessible(true);return (net.minecraft.client.gui.components.Button)f.get(Minecraft.getInstance().screen);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.spatialStartSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(++frames<25)return;frames=0;
            if(stage==0){
                var host=(appeng.blockentity.misc.InterfaceBlockEntity)appeng.core.definitions.AEBlocks.INTERFACE.block().newBlockEntity(BlockPos.ZERO,appeng.core.definitions.AEBlocks.INTERFACE.block().defaultBlockState());
                menu=new CraftConfirmMenu(70,mc.player.getInventory(),host);menu.noCPU=true;mc.player.containerMenu=menu;
                var rows=List.<appeng.menu.me.crafting.CraftingPlanSummaryEntry>of(new ExactPlanSummary.Entry(AEItemKey.of(Items.OAK_LOG),ExactCount.ZERO,ExactCount.of(25),ExactCount.ZERO),new ExactPlanSummary.Entry(AEItemKey.of(Items.OAK_PLANKS),ExactCount.ZERO,ExactCount.ZERO,ExactCount.of(100)));
                menu.setPlan(new ExactPlanSummary(ExactCount.of(800),"100",false,rows).asInstantCompletion());
                mc.setScreen(new CraftConfirmScreen(menu,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/craft_confirm.json")));stage++;return;
            }
            if(stage==1){
                check(start().active,"Instant Start enabled without CPU");
                try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("spatial-start-no-cpu.png"));}
                var screen=(CraftConfirmScreen)mc.screen;screen.resize(mc,280,230);stage++;return;
            }
            if(stage==2){check(start().active,"Instant Start enabled in small layout");var old=(ExactPlanSummary)menu.getPlan();menu.setPlan(new ExactPlanSummary(old.exactBytes(),"100",false,old.getEntries()));stage++;return;}
            if(stage==3){check(!start().active,"Ordinary plan still requires CPU");var old=(ExactPlanSummary)menu.getPlan();menu.setPlan(new ExactPlanSummary(old.exactBytes(),"100",true,old.getEntries()).asInstantCompletion());stage++;return;}
            if(stage==4){check(!start().active,"Missing material plan cannot Start");report="PASSED actual CraftConfirmScreen: no-CPU instant Start, small layout, ordinary CPU guard, simulation guard\n";Files.writeString(Path.of("spatial-start-client-results.txt"),report);done=true;mc.stop();}
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("spatial-start-client-results.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
}
