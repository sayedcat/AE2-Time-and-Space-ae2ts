package org.ae2ts.ae2ts.crafting.memory;
import org.ae2ts.ae2ts.crafting.amount.PlannerDebug;
import java.util.*;
import appeng.api.stacks.*;
import appeng.api.networking.crafting.*;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Real CPU orders run before the terminal-only memory steps, never as synthetic providers. */
@EventBusSubscriber(modid="ae2ts")
public final class MemoryPrerequisites {
 private static final class Work {
  final appeng.menu.AEBaseMenu menu;final ArrayDeque<Map.Entry<AEKey,Long>> queue;final Runnable done;
  java.util.concurrent.Future<ICraftingPlan> calculation;Map.Entry<AEKey,Long> current;ICraftingLink link;
  Work(appeng.menu.AEBaseMenu menu,Map<AEKey,Long> needs,Runnable done){this.menu=menu;this.queue=new ArrayDeque<>(needs.entrySet());this.done=done;}
 }
 private static final Map<ServerPlayer,Work> WORK=new WeakHashMap<>();
 public static void begin(ServerPlayer p,appeng.menu.AEBaseMenu menu,Map<AEKey,Long> needs,Runnable done){if(needs.isEmpty()){done.run();return;}WORK.put(p,new Work(menu,needs,done));}
 @SubscribeEvent public static void tick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e){
  for(var p:List.copyOf(WORK.keySet())){var w=WORK.get(p);if(w==null)continue;
   if(p.hasDisconnected()||p.containerMenu!=w.menu||!w.menu.isValidMenu()||!w.menu.stillValid(p)){PlannerDebug.assistanceStopped(p,null);if(w.calculation!=null)w.calculation.cancel(true);if(w.link!=null)w.link.cancel();WORK.remove(p);continue;}
   try{
    var gridMenu=(appeng.helpers.ICraftingGridMenu)w.menu;var node=gridMenu.getGridNode();if(node==null||!node.isActive())throw new IllegalStateException("终端断网");var grid=node.getGrid();var service=grid.getCraftingService();
    if(w.link!=null){if(w.link.isCanceled())throw new IllegalStateException("前置CPU任务取消");if(!w.link.isDone())continue;w.link=null;w.current=null;}
    if(w.calculation!=null){if(!w.calculation.isDone())continue;var plan=w.calculation.get();w.calculation=null;if(plan.simulation())throw new IllegalStateException("前置材料仍缺失");
     var submit=service.submitJob(plan,null,null,false,w.menu.getActionSource());if(!submit.successful())throw new IllegalStateException("前置CPU无法接单："+submit.errorCode());w.link=submit.link();continue;
    }
    if(w.queue.isEmpty()){WORK.remove(p);w.done.run();continue;}
    w.current=w.queue.removeFirst();if(w.current.getValue()>Integer.MAX_VALUE)throw new IllegalStateException("前置订单数量过大");
    w.calculation=service.beginCraftingCalculation(p.level(),()->w.menu.getActionSource(),w.current.getKey(),w.current.getValue(),CalculationStrategy.REPORT_MISSING_ITEMS);
   }catch(Exception failure){PlannerDebug.assistanceStopped(p,failure);WORK.remove(p);if(w.link!=null)w.link.cancel();p.sendSystemMessage(net.minecraft.network.chat.Component.literal("记忆辅助已停止："+failure.getMessage()));}
  }
 }
 private MemoryPrerequisites(){}
}
