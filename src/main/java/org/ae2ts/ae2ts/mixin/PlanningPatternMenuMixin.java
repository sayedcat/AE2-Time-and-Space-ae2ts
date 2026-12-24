package org.ae2ts.ae2ts.mixin;

import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.server.level.ServerPlayer;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=CraftConfirmMenu.class,remap=false)
public abstract class PlanningPatternMenuMixin implements PlanningPatternMenu {
    @Shadow private appeng.api.networking.crafting.ICraftingPlan result;
    @Unique private PlanningPatterns.Session ae2ts$session;
    @Unique private PlanningPatterns.View ae2ts$view;
    @Unique private Object ae2ts$stalePlan;
    @Unique private boolean ae2ts$dirty,ae2ts$waiting;
    @Unique private long ae2ts$replanAt;
    @Unique private final java.util.List<appeng.api.crafting.IPatternDetails> ae2ts$removed=new java.util.ArrayList<>();
    @Unique private final java.util.List<appeng.api.crafting.IPatternDetails> ae2ts$original=new java.util.ArrayList<>();
    @Unique private appeng.menu.me.crafting.CraftingPlanSummary ae2ts$filteredFrom,ae2ts$filtered;
    public java.util.Collection<appeng.api.crafting.IPatternDetails> ae2ts$plannedPatterns(){
        var exact=((ExactOrderConfirmation)this).ae2ts$currentExactPlan();
        return exact!=null?exact.tasks().keySet():result!=null?result.patternTimes().keySet():java.util.List.of();
    }
    public void ae2ts$patternRemoved(net.minecraft.world.item.ItemStack stack){
        var menu=(CraftConfirmMenu)(Object)this;
        if(!TimePlanningMenu.active(menu))return;
        var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(stack,menu.getLevel());
        if(pattern==null)return;
        ((ExactOrderConfirmation)this).ae2ts$patternReplaced(stack,net.minecraft.world.item.ItemStack.EMPTY);
        if(ae2ts$removed.isEmpty())ae2ts$original.addAll(ae2ts$plannedPatterns());
        ae2ts$removed.add(pattern);ae2ts$filteredFrom=null;ae2ts$filtered=null;
        ae2ts$filterAndSend(menu);
    }
    @Unique private void ae2ts$filterAndSend(CraftConfirmMenu menu){
        var summary=menu.getPlan();if(summary==null||summary==ae2ts$filteredFrom||summary==ae2ts$filtered)return;
        var patterns=new java.util.ArrayList<>(ae2ts$original);
        patterns.addAll(ae2ts$plannedPatterns());
        var filtered=PlanningPatterns.withoutRemoved(summary,patterns,ae2ts$removed);
        ae2ts$filteredFrom=summary;ae2ts$filtered=filtered;
        if(filtered!=summary){menu.setPlan(filtered);net.neoforged.neoforge.network.PacketDistributor.sendToPlayer((ServerPlayer)menu.getPlayer(),new appeng.core.network.clientbound.CraftConfirmPlanPacket(filtered));}
    }
    public PlanningPatterns.Session ae2ts$patternSession(){return ae2ts$session;}
    public void ae2ts$patternSession(PlanningPatterns.Session session){ae2ts$session=session;}
    public PlanningPatterns.View ae2ts$patternView(){return ae2ts$view;}
    public void ae2ts$patternView(PlanningPatterns.View view){ae2ts$view=view;}
    public void ae2ts$patternsChanged(){var menu=(CraftConfirmMenu)(Object)this;if(!TimePlanningMenu.active(menu))return;ae2ts$dirty=true;ae2ts$waiting=false;ae2ts$replanAt=menu.getLevel().getGameTime()+5;menu.setAutoStart(false);}
    public boolean ae2ts$patternsDirty(){var menu=(CraftConfirmMenu)(Object)this;return TimePlanningMenu.active(menu)&&ae2ts$dirty&&(!ae2ts$waiting||menu.getPlan()==null||menu.getPlan()==ae2ts$stalePlan);}
    @Inject(method="broadcastChanges",at=@At("TAIL"))
    private void update(CallbackInfo ci) {
        var menu=(CraftConfirmMenu)(Object)this;
        if(menu.isClientSide())return;
        if(!TimePlanningMenu.active(menu)){
            ae2ts$session=null;ae2ts$view=null;ae2ts$dirty=false;ae2ts$waiting=false;
            ae2ts$removed.clear();ae2ts$original.clear();ae2ts$filteredFrom=null;ae2ts$filtered=null;ae2ts$stalePlan=null;
            return;
        }
        if(ae2ts$dirty&&!ae2ts$waiting&&menu.getLevel().getGameTime()>=ae2ts$replanAt) {
            ae2ts$stalePlan=menu.getPlan();ae2ts$waiting=true;menu.replan();
        }
        if(ae2ts$dirty&&ae2ts$waiting&&menu.getPlan()!=null&&menu.getPlan()!=ae2ts$stalePlan)ae2ts$dirty=false;
        ae2ts$filterAndSend(menu);
        if(ae2ts$session==null)return;
        if(!PlanningPatterns.allowed(menu,(ServerPlayer)menu.getPlayer())||PlanningPatterns.grid(menu)!=ae2ts$session.grid()){ae2ts$session=null;return;}
        if(ae2ts$session.scanning()) {ae2ts$session.advance(menu);PlanningPatternNetwork.send(menu,ae2ts$session);}
    }
    @Inject(method="startJob",at=@At("HEAD"),cancellable=true)
    private void stale(CallbackInfo ci){var menu=(CraftConfirmMenu)(Object)this;if(!menu.isClientSide()&&ae2ts$patternsDirty()){menu.setAutoStart(false);ci.cancel();}}
    @Inject(method="removed",at=@At("HEAD"))
    private void close(net.minecraft.world.entity.player.Player player,CallbackInfo ci){ae2ts$session=null;ae2ts$view=null;}
}
