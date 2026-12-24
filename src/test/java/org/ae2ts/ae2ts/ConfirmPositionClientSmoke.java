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
public final class ConfirmPositionClientSmoke {
    static boolean started,done;static int stage,frames;static long deadline;static CraftConfirmMenu menu;static String report="";
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static net.minecraft.client.gui.components.Button start()throws Exception{var f=CraftConfirmScreen.class.getDeclaredField("start");f.setAccessible(true);return (net.minecraft.client.gui.components.Button)f.get(Minecraft.getInstance().screen);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.confirmPositionSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(++frames<25)return;frames=0;
            if(stage==0){
                var host=(appeng.blockentity.misc.InterfaceBlockEntity)appeng.core.definitions.AEBlocks.INTERFACE.block().newBlockEntity(BlockPos.ZERO,appeng.core.definitions.AEBlocks.INTERFACE.block().defaultBlockState());
                menu=new CraftConfirmMenu(70,mc.player.getInventory(),host);menu.noCPU=false;mc.player.containerMenu=menu;
                try{
                    var cls=Class.forName("org.ae2ts.ae2ts.crafting.amount.TimePlanning$Job");var ctor=cls.getDeclaredConstructors()[0];ctor.setAccessible(true);
                    var normal=(java.util.concurrent.Future<?>)ctor.newInstance(null,null,null,null,null,null,false,false);
                    var timed=(java.util.concurrent.Future<?>)ctor.newInstance(null,null,null,null,null,null,false,true);
                    check(TimePlanning.state(normal)==0,"Ordinary exact pending task keeps native layout");check(TimePlanning.state(timed)==1,"Time pending task retains chronology layout");
                }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
                ((TimePlanningMenu)menu).ae2ts$planningState(0);
                mc.setScreen(new CraftConfirmScreen(menu,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/craft_confirm.json")));stage++;return;
            }
            if(stage==1){var screen=(CraftConfirmScreen)mc.screen;check(screen.getXSize()==238,"Pending ordinary layout width");report+="Ordinary pending does not select chronology\n";menu.setPlan(new ExactPlanSummary(ExactCount.of(2766),"1000",false,List.of(new ExactPlanSummary.Entry(AEItemKey.of(Items.OAK_PLANKS),ExactCount.ZERO,ExactCount.ZERO,ExactCount.of(1000)))));stage++;return;}
            if(stage==2){var screen=(CraftConfirmScreen)mc.screen;int y=screen.getGuiTop();check(y==(screen.height-screen.getYSize())/2,"Centered fallback y="+y+" h="+screen.getYSize()+" height="+screen.height);report+="Ordinary result centered\n";stage++;return;}
            if(stage==3){menu.cpuName=Component.literal("CPU");stage++;return;}
            if(stage==4){var screen=(CraftConfirmScreen)mc.screen;check(screen.getGuiTop()==(screen.height-screen.getYSize())/2,"CPU change centered");Files.writeString(Path.of("confirm-position-results.txt"),"PASSED\n"+report);done=true;mc.stop();}
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("confirm-position-results.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
}
