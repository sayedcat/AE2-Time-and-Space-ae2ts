package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import appeng.api.stacks.AEItemKey;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.StyleManager;
import appeng.menu.me.crafting.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class MixedCraftingClientSmoke {
 static boolean started,done;static int stage,frames,submissions;static long deadline;static CraftConfirmMenu menu;
 static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.mixedClient"))return;
  var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
  if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
  try{
   check(System.nanoTime()<deadline,"Client timeout stage="+stage);
   if(++frames<35)return;frames=0;
   if(stage==0){
    var host=appeng.core.definitions.AEBlockEntities.INTERFACE.get().create(BlockPos.ZERO,appeng.core.definitions.AEBlocks.INTERFACE.block().defaultBlockState());host.setLevel(mc.level);
    menu=new CraftConfirmMenu(78,mc.player.getInventory(),host){@Override public void startJob(){submissions++;}};mc.player.containerMenu=menu;
    menu.noCPU=false;menu.cpuBytesAvail=1024;
    MachineReflection.set(menu,"neoecoae$ecoPlannerAvailable",true);MachineReflection.set(menu,"neoecoae$ecoReportReady",true);
    menu.setPlan(new ExactPlanSummary(ExactCount.of(128),"999",false,List.of(new ExactPlanSummary.Entry(AEItemKey.of(Items.GOLD_INGOT),ExactCount.ZERO,ExactCount.ZERO,ExactCount.of(999)))).asTimePlan());
    mc.setScreen(new CraftConfirmScreen(menu,mc.player.getInventory(),Component.literal("Mixed confirmation"),StyleManager.loadStyleDoc("/screens/craft_confirm.json")));stage=1;return;
   }
   if(stage==1){
    check(mc.screen instanceof CraftConfirmScreen,"Time plan retains native confirmation screen with ECO loaded");
    check(!(boolean)MachineReflection.call(menu,"neoecoae$isEcoPlannerAvailable"),"Exact summary overrides stale ECO planner availability");
    check(!(boolean)MachineReflection.call(menu,"neoecoae$isEcoReportReady"),"Exact summary overrides stale ECO report");
    MachineReflection.call(mc.screen,"start");check(submissions==1,"Actual Start handler submits exact summary through its own menu action");
    try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("time-confirmation.png"));}
    menu.setPlan(new CraftingPlanSummary(128,false,List.of(new CraftingPlanSummaryEntry(AEItemKey.of(Items.GOLD_INGOT),0,0,1000))));
    mc.setScreen(new CraftConfirmScreen(menu,mc.player.getInventory(),Component.literal("ECO confirmation"),StyleManager.loadStyleDoc("/screens/craft_confirm.json")));stage=2;return;
   }
   if(stage==2){
    check(mc.screen.getClass().getName().equals("cn.dancingsnow.neoecoae.client.gui.crafting.ECOCraftConfirmScreen"),"Ordinary ECO planner still routes to its original screen");
    try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("eco-confirmation.png"));}
    Files.writeString(Path.of("result.txt"),"PASS actual client: time summary retains its confirmation screen despite stale ECO flags; actual Start handler calls menu once; ordinary ECO summary still opens original ECO screen. Server submission tested separately.");done=true;mc.stop();
   }
  }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("result.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
 }
}
