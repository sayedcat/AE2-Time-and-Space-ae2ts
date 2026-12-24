package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.helpers.patternprovider.PatternContainer;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class PlanningPatternCreate {
    public static int priority(String name){
        if(name.equals("org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity"))return 0;
        if(name.equals("com.moakiee.ae2lt.blockentity.TianshuPatternStorageBlockEntity")||name.equals("com.moakiee.ae2lt.blockentity.MatrixPatternStorageBlockEntity"))return 1;
        if(name.startsWith("com.lumina.ae2_gvt.")&&name.contains("TwinStar"))return 2;
        if(name.equals("cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingPatternBusBlockEntity"))return 3;
        if(name.equals("com.atir.molecularmanipulator.blockentity.AssemblerMatrixMolecularCoreBlockEntity"))return 4;
        if(name.startsWith("com.extendedae_plus.content.matrix."))return 5;
        if(name.startsWith("com.glodblock.github.extendedae.")&&(name.contains("matrix")||name.contains("Matrix")))return 6;
        return Integer.MAX_VALUE;
    }
    public static void handle(CraftConfirmMenu menu,ServerPlayer player,PlanningPatternNetwork.Create request){
        if(!PlanningPatterns.allowed(menu,player)||menu.getPlan()==null||menu.getPlan().getEntries().stream().noneMatch(e->e.getWhat().equals(request.key())&&ChronologyMissing.missing(e)))return;
        String result=create(menu,player,request);player.displayClientMessage(Component.literal(result),true);net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,new PlanningPatternNetwork.CreateResult(menu.containerId,request.key(),result));
    }
    private static String create(CraftConfirmMenu menu,ServerPlayer player,PlanningPatternNetwork.Create request){
        boolean processing=request.slots()==0;
        if(!processing&&request.slots()!=1&&request.slots()!=3&&request.slots()!=9)return "配方类型无效";
        if((!processing&&request.inputs().size()!=request.slots())||request.inputs().size()>81||request.outputs().size()>27)return "配方槽位无效";
        ItemStack encoded;
        try{var original=processing?PatternDetailsHelper.encodeProcessingPattern(List.of(new appeng.api.stacks.GenericStack(request.key(),1)),List.of(new appeng.api.stacks.GenericStack(request.key(),1))):ItemStack.EMPTY;encoded=PlanningPatternEdit.encode(original,request.inputs(),request.outputs(),false,false,menu.getLevel());}catch(RuntimeException invalid){return "配方无效";}
        var details=encoded.isEmpty()?null:PatternDetailsHelper.decodePattern(encoded,menu.getLevel());
        if(details==null||!details.getPrimaryOutput().what().equals(request.key()))return "配方产物与缺失物品不符";
        var grid=PlanningPatterns.grid(menu);
        if(!grid.getCraftingService().getCraftingFor(request.key()).isEmpty())return "网络已有此物品的样板，请重新规划";
        int blank=-1;for(int i=0;i<36;i++)if(player.getInventory().getItem(i).is(appeng.core.definitions.AEItems.BLANK_PATTERN.asItem())){blank=i;break;}
        var blankKey=appeng.api.stacks.AEItemKey.of(appeng.core.definitions.AEItems.BLANK_PATTERN.asItem());
        var storage=grid.getStorageService().getInventory();
        var source=new appeng.me.helpers.PlayerSource(player,(appeng.api.networking.security.IActionHost)menu.getTarget());
        if(blank<0&&storage.extract(blankKey,1,appeng.api.config.Actionable.SIMULATE,source)!=1)return "背包或网络中需要一个空白样板";
        var targets=new ArrayList<PatternContainer>();var seen=Collections.newSetFromMap(new IdentityHashMap<PatternContainer,Boolean>());
        for(var type:grid.getMachineClasses())if(PatternContainer.class.isAssignableFrom(type))for(var machine:grid.getActiveMachines(type))if(machine instanceof PatternContainer c&&seen.add(c)&&c.getGrid()==grid&&c.isVisibleInTerminal()&&(processing?ProcessingPatternTargets.matches(c,request.machines()):priority(c)<Integer.MAX_VALUE))targets.add(c);
        if(!processing)targets.sort(Comparator.comparingInt(PlanningPatternCreate::priority));
        for(var target:targets){var inv=target.getTerminalPatternInventory();if(inv==null)continue;
            for(int slot=0;slot<inv.size();slot++)if(inv.getStackInSlot(slot).isEmpty()&&inv.isItemValid(slot,encoded)&&inv.insertItem(slot,encoded.copy(),true).isEmpty()){
                boolean fromNetwork=blank<0;
                var paid=fromNetwork?(storage.extract(blankKey,1,appeng.api.config.Actionable.MODULATE,source)==1?blankKey.toStack(1):ItemStack.EMPTY):player.getInventory().removeItem(blank,1);
                if(paid.isEmpty())return "空白样板提取失败，未编写";
                var remainder=inv.insertItem(slot,encoded.copy(),false);
                if(!remainder.isEmpty()){if(fromNetwork&&storage.insert(blankKey,1,appeng.api.config.Actionable.MODULATE,source)==1)paid=ItemStack.EMPTY;if(!paid.isEmpty()&&!player.getInventory().add(paid))player.drop(paid,false);return "目标拒绝接收，空白样板已退还";}
                ((PlanningPatternMenu)menu).ae2ts$patternsChanged();menu.broadcastChanges();var machine=processing?ProcessingPatternTargets.machineName(target,request.machines()):target.getTerminalGroup().name();return "已成功将"+request.key().getDisplayName().getString()+"的配方样板上传至"+(machine==null?target.getTerminalGroup().name():machine).getString();
            }
        }
        return processing?"没有找到相邻配方机器且有空位的在线样板供应器，未消耗空白样板":"没有在线且有空位的兼容矩阵，未消耗空白样板";
    }
    private static int priority(PatternContainer container){
        int rank=priority(container.getClass().getName());
        for(Class<?> type=container.getClass().getSuperclass();type!=null;type=type.getSuperclass())rank=Math.min(rank,priority(type.getName()));
        if(rank==6)try{
            var cluster=container.getClass().getMethod("getCluster").invoke(container);
            if(cluster!=null){var entities=(Iterator<?>)cluster.getClass().getMethod("getBlockEntities").invoke(cluster);
                while(entities.hasNext())rank=Math.min(rank,priority(entities.next().getClass().getName()));}
        }catch(ReflectiveOperationException ignored){}
        return rank;
    }
    // Keep server code independent of the client-only ChronologyView.
    private static final class ChronologyMissing {
        static boolean missing(appeng.menu.me.crafting.CraftingPlanSummaryEntry e){return e instanceof ExactPlanSummary.Entry x?x.missing.signum()>0&&!x.infiniteCompletion:e.getMissingAmount()>0;}
    }
    private PlanningPatternCreate(){}
}
