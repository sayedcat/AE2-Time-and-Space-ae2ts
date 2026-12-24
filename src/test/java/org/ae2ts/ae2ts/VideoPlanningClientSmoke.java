package org.ae2ts.ae2ts;

import appeng.api.stacks.*;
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
import java.nio.file.*;
import java.util.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class VideoPlanningClientSmoke {
    private static boolean started,done;private static int stage,frames,checks;private static long deadline;
    private static CraftConfirmMenu preview;
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);checks++;}
    private static void screen(){var mc=Minecraft.getInstance();mc.player.containerMenu=preview;mc.setScreen(new CraftConfirmScreen(preview,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/craft_confirm.json")));}
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();var g=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());mc.screen.render(g,0,0,0);g.flush();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.videoPlanningSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            check(System.nanoTime()<deadline,"Client deadline");if(++frames<25)return;frames=0;
            if(stage==0){
                mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.reloadResourcePacks();mc.options.guiScale().set(2);mc.resizeDisplay();
                var block=appeng.core.definitions.AEBlocks.INTERFACE.block();var host=(appeng.blockentity.misc.InterfaceBlockEntity)block.newBlockEntity(BlockPos.ZERO,block.defaultBlockState());
                preview=new CraftConfirmMenu(73,mc.player.getInventory(),host);((TimePlanningMenu)preview).ae2ts$planningState(1);screen();stage=1;return;
            }
            if(stage>=1&&stage<=3){
                check(preview.getPlan()==null&&TimePlanningMenu.active(preview),"Pending time screen remains active without fabricated plan");
                check(!Component.translatable(PlanningDisplay.phaseKey(stage)).getString().contains("原料不足"),"All three planning phases have no premature missing conclusion");
                capture("pending-"+stage);if(stage<3)((TimePlanningMenu)preview).ae2ts$planningState(stage+1);stage++;return;
            }
            if(stage==4){
                var rows=new ArrayList<appeng.menu.me.crafting.CraftingPlanSummaryEntry>();
                rows.add(new ExactPlanSummary.Entry(AEItemKey.of(Items.CHEST),ExactCount.ONE,ExactCount.ZERO,ExactCount.ZERO));
                for(int i=0;i<57;i++)rows.add(new ExactPlanSummary.Entry(AEItemKey.of(i%2==0?Items.BLAZE_ROD:Items.DIAMOND),ExactCount.ZERO,ExactCount.of(i%5),ExactCount.of(6_377_292L+i)));
                preview.setPlan(new ExactPlanSummary(ExactCount.of(64_722_374),"1",true,rows).withTarget(AEItemKey.of(Items.NETHER_STAR)).asTimePlan());
                screen();stage=5;return;
            }
            if(stage==5){
                var view=new ChronologyView();var entry=new ExactPlanSummary.Entry(AEItemKey.of(Items.DIAMOND),ExactCount.ZERO,ExactCount.ZERO,ExactCount.of(6_377_292));
                check(PlanningDisplay.quantity(ExactCount.of(64_722_374)).equals("64.72M"),"Plan memory compact display");
                check(PlanningDisplay.quantity(ExactCount.of(Long.MAX_VALUE)).equals("9.22E"),"Long limit compact display");
                check(PlanningDisplay.quantity(ExactCount.of(999)).equals("999"),"Small counts remain exact");
                check(ChronologyView.lines(entry).getFirst().getString().contains("6377292"),"Tooltip retains exact amount");
                check(ChronologyView.lines(entry,true).getFirst().getString().contains("6.37M"),"Grid uses compact amount");
                check(Component.translatable("gui.ae2ts.chronology.network_stock").getString().contains("背包"),"Source scope explained");
                capture("missing-wide");var s=(CraftConfirmScreen)mc.screen;var layout=new ChronologyLayout(s.getXSize(),s.getYSize());
                for(int col=0;col<3;col++)check(s.getStackUnderMouse(s.getGuiLeft()+layout.gridX()+col*layout.cellWidth()+6,s.getGuiTop()+layout.gridY()+6)!=null,"Material hover follows rendered column");
                s.resize(mc,380,280);stage=6;return;
            }
            if(stage==6){capture("missing-small");var s=(CraftConfirmScreen)mc.screen;s.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                var key=AEItemKey.of(Items.DIAMOND);preview.setPlan(new ExactPlanSummary(ExactCount.of(64_722_374),"1",false,List.of(new ExactPlanSummary.Entry(key,ExactCount.ZERO,ExactCount.of(1),ExactCount.ZERO))).withTarget(key).asTimePlan());stage=7;return;}
            if(stage==7){capture("ready");Files.writeString(Path.of("result.txt"),"PASS checks="+checks+" pending three phases / compact full tooltip / missing / ready / three-column hover / small layout\n");done=true;mc.stop();}
        }catch(Throwable failure){failure.printStackTrace();Files.writeString(Path.of("result.txt"),"FAIL stage="+stage+" "+failure);done=true;mc.stop();}
    }
}
