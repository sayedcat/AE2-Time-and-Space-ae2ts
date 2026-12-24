package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionHost;
import appeng.api.stacks.AEKey;
import appeng.helpers.patternprovider.PatternContainer;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Server-owned handles to actual pattern slots. Display stacks never authorize extraction. */
public final class PlanningPatterns {
    public static final int PAGE_SIZE=8;
    public record Entry(int handle,ItemStack stack,String provider) {}
    public record View(int revision,AEKey key,boolean scanning,int outputPage,int inputPage,int outputCount,int inputCount,
                       List<Entry> outputs,List<Entry> inputs,boolean changed) {}
    private record Match(PatternContainer container,int slot,ItemStack expected,int mask) {}
    public static final class Session {
        final int revision; final AEKey key; final IGrid grid;
        final List<PatternContainer> containers=new ArrayList<>();
        final List<Match> matches=new ArrayList<>();
        final Map<appeng.api.stacks.AEItemKey,Integer> relations=new HashMap<>();
        int containerIndex,slot,outputPage,inputPage; boolean scanning=true,changed;
        private View cachedView;
        public IGrid grid(){return grid;}
        public boolean scanning(){return scanning;}
        Session(int revision,AEKey key,IGrid grid) {
            this.revision=revision;this.key=key;this.grid=grid;
            var seen=Collections.newSetFromMap(new IdentityHashMap<PatternContainer,Boolean>());
            for(var type:grid.getMachineClasses()) if(PatternContainer.class.isAssignableFrom(type))
                for(var machine:grid.getActiveMachines(type)) if(machine instanceof PatternContainer c && seen.add(c)
                        && c.getGrid()==grid && c.isVisibleInTerminal()) containers.add(c);
            // The crafting service already indexes producers. Search these inventories first,
            // while retaining the complete scan for consumers and optional container formats.
            var preferred=Collections.newSetFromMap(new IdentityHashMap<PatternContainer,Boolean>());
            if(grid.getCraftingService() instanceof appeng.me.service.CraftingService service)
                for(var pattern:service.getCraftingFor(key))for(var provider:service.getProviders(pattern)) {
                    Object host=provider instanceof org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor access
                            ?access.ae2ts$getHost():provider;
                    if(host instanceof PatternContainer c)preferred.add(c);
                }
            containers.sort(Comparator.comparingInt(c->preferred.contains(c)?0:1));
        }
        public void advance(CraftConfirmMenu menu) {
            if(!scanning||!TimePlanningMenu.active(menu))return;
            long until=System.nanoTime()+2_000_000;int budget=256;
            var activeNow=new IdentityHashMap<PatternContainer,Boolean>();
            while(containerIndex<containers.size() && budget-->0 && System.nanoTime()<until) {
                var container=containers.get(containerIndex);
                if(!activeNow.computeIfAbsent(container,c->active(c,grid))){containerIndex++;slot=0;continue;}
                var inv=container.getTerminalPatternInventory();
                if(slot>=inv.size()){containerIndex++;slot=0;continue;}
                int index=slot++;var stack=inv.getStackInSlot(index);
                if(stack.isEmpty())continue;
                var definition=appeng.api.stacks.AEItemKey.of(stack);
                int mask=relations.computeIfAbsent(definition,ignored->relation(stack,key,menu.getLevel()));
                if(mask!=0){matches.add(new Match(container,index,stack.copy(),mask));cachedView=null;}
            }
            scanning=containerIndex<containers.size();
            if(!scanning)cachedView=null;
        }
        public void page(boolean inputs,int page) { if(inputs)inputPage=Math.max(0,page);else outputPage=Math.max(0,page);cachedView=null; }
        public View view() {
            if(cachedView!=null)return cachedView;
            var outputs=new ArrayList<Entry>();var inputs=new ArrayList<Entry>();int out=0,in=0;
            for(int i=0;i<matches.size();i++) {
                var m=matches.get(i);if(m==null)continue;
                if((m.mask()&1)!=0){if(out/PAGE_SIZE==outputPage)outputs.add(new Entry(i,m.expected().copy(),m.container().getTerminalGroup().name().getString()));out++;}
                if((m.mask()&2)!=0){if(in/PAGE_SIZE==inputPage)inputs.add(new Entry(i,m.expected().copy(),m.container().getTerminalGroup().name().getString()));in++;}
            }
            int op=Math.min(outputPage,Math.max(0,(out-1)/PAGE_SIZE)),ip=Math.min(inputPage,Math.max(0,(in-1)/PAGE_SIZE));
            if(op!=outputPage||ip!=inputPage){outputPage=op;inputPage=ip;return view();}
            return cachedView=new View(revision,key,scanning,outputPage,inputPage,out,in,List.copyOf(outputs),List.copyOf(inputs),changed);
        }
        public boolean take(CraftConfirmMenu menu,ServerPlayer player,int revision,int handle,boolean toInventory) {
            if(!allowed(menu,player)||this.revision!=revision || handle<0 || handle>=matches.size() || PlanningPatterns.grid(menu)!=grid)return false;
            var m=matches.get(handle);if(m==null || !active(m.container(),grid))return false;
            var inv=m.container().getTerminalPatternInventory();
            if(m.slot()>=inv.size())return false;
            var actual=inv.getStackInSlot(m.slot());
            if(!ItemStack.matches(actual,m.expected()) || relation(actual,key,menu.getLevel())==0)return false;
            // Validate destination first. Never swap a player's carried item into a remote slot.
            if(!toInventory && !menu.getCarried().isEmpty())return false;
            if(toInventory && !canFit(player,actual))return false;
            var extracted=inv.extractItem(m.slot(),actual.getCount(),false);
            if(extracted.isEmpty())return false;
            var removedPattern=extracted.copy();
            if(toInventory) { if(!player.getInventory().add(extracted)&&!extracted.isEmpty())player.drop(extracted,false); }
            else menu.setCarried(extracted);
            matches.set(handle,null);changed=true;cachedView=null;
            // AppEngInternalInventory notifies the real provider on extraction; optional
            // containers use their own inventory listener, just like the pattern terminal.
            var bridge=(PlanningPatternMenu)menu;
            bridge.ae2ts$patternRemoved(removedPattern);bridge.ae2ts$patternsChanged();menu.broadcastChanges();return true;
        }
        public boolean edit(CraftConfirmMenu menu,ServerPlayer player,int revision,int handle,ItemStack expected,
                List<ItemStack> inputs,List<ItemStack> outputs,boolean substitute,boolean fluids){
            if(!allowed(menu,player)||this.revision!=revision||handle<0||handle>=matches.size()||PlanningPatterns.grid(menu)!=grid)return false;
            var m=matches.get(handle);if(m==null||!active(m.container(),grid))return false;
            var inv=m.container().getTerminalPatternInventory();if(m.slot()>=inv.size())return false;
            var actual=inv.getStackInSlot(m.slot());
            if(actual.getCount()!=1||!ItemStack.matches(actual,m.expected())||!ItemStack.matches(actual,expected))return false;
            ItemStack encoded;
            try{encoded=PlanningPatternEdit.encode(actual,inputs,outputs,substitute,fluids,menu.getLevel());}catch(RuntimeException invalid){return false;}
            if(encoded.isEmpty()||!inv.isItemValid(m.slot(),encoded))return false;
            inv.setItemDirect(m.slot(),encoded);
            ((ExactOrderConfirmation)menu).ae2ts$patternReplaced(actual,encoded);
            matches.set(handle,new Match(m.container(),m.slot(),encoded.copy(),relation(encoded,key,menu.getLevel())));changed=true;cachedView=null;
            ((PlanningPatternMenu)menu).ae2ts$patternsChanged();menu.broadcastChanges();return true;
        }
    }
    private PlanningPatterns() {}
    public static appeng.menu.me.crafting.CraftingPlanSummary withoutRemoved(
            appeng.menu.me.crafting.CraftingPlanSummary summary,
            Collection<appeng.api.crafting.IPatternDetails> original,
            Collection<appeng.api.crafting.IPatternDetails> removed) {
        if(summary==null||removed.isEmpty())return summary;
        var removedDefinitions=new HashSet<appeng.api.stacks.AEItemKey>();
        var hidden=new HashSet<AEKey>();var retained=new HashSet<AEKey>();
        for(var pattern:removed){removedDefinitions.add(pattern.getDefinition());resources(pattern,hidden);}
        for(var pattern:original)if(!removedDefinitions.contains(pattern.getDefinition()))resources(pattern,retained);
        hidden.removeAll(retained);
        var rows=summary.getEntries().stream().filter(row->!hidden.contains(row.getWhat())).toList();
        if(rows.size()==summary.getEntries().size())return summary;
        if(summary instanceof ExactPlanSummary exact){
            var filtered=new ExactPlanSummary(exact.exactBytes(),exact.expression(),exact.isSimulation(),rows).withTarget(exact.target());
            if(exact.instantCompletion())filtered.asInstantCompletion();
            return exact.timePlanning()?filtered.asTimePlan():filtered;
        }
        return new appeng.menu.me.crafting.CraftingPlanSummary(summary.getUsedBytes(),summary.isSimulation(),rows);
    }
    private static void resources(appeng.api.crafting.IPatternDetails pattern,Set<AEKey> keys){
        for(var output:pattern.getOutputs())keys.add(output.what());
        for(var input:pattern.getInputs())for(var possible:input.getPossibleInputs())keys.add(possible.what());
    }
    public static int relation(ItemStack stack,AEKey key,net.minecraft.world.level.Level level) {
        if(stack.isEmpty() || !PatternDetailsHelper.isEncodedPattern(stack))return 0;
        var pattern=PatternDetailsHelper.decodePattern(stack,level);if(pattern==null)return 0;
        int mask=pattern.getOutputs().stream().anyMatch(s->s.what().equals(key))?1:0;
        for(var input:pattern.getInputs()) if(Arrays.stream(input.getPossibleInputs()).anyMatch(s->s.what().equals(key))) {mask|=2;break;}
        return mask;
    }
    private static boolean active(PatternContainer container,IGrid grid) {
        if(container.getGrid()!=grid || !container.isVisibleInTerminal())return false;
        // Use the network's active membership, including integrated matrix containers and parts.
        return grid.getActiveMachines(container.getClass()).contains(container);
    }
    private static boolean canFit(ServerPlayer player,ItemStack stack) {
        int needed=stack.getCount();
        for(int i=0;i<36;i++) {
            var current=player.getInventory().getItem(i);
            int space=current.isEmpty()?stack.getMaxStackSize():ItemStack.isSameItemSameComponents(current,stack)
                    ?Math.max(0,Math.min(current.getMaxStackSize(),player.getInventory().getMaxStackSize())-current.getCount()):0;
            needed-=space;if(needed<=0)return true;
        }
        return false;
    }
    public static IGrid grid(CraftConfirmMenu menu) {
        if(!(menu.getTarget() instanceof IActionHost host))return null;
        var node=host.getActionableNode();return node!=null&&node.isActive()?node.getGrid():null;
    }
    public static boolean allowed(CraftConfirmMenu menu,ServerPlayer player) {
        return player.containerMenu==menu&&menu.isValidMenu()&&menu.stillValid(player)
                &&!player.isSpectator()&&player.mayBuild()&&grid(menu)!=null
                &&TimePlanningMenu.active(menu);
    }
    public static Session select(CraftConfirmMenu menu,AEKey key,int revision) {
        if(!(menu.getPlayer() instanceof ServerPlayer player)||!allowed(menu,player))return null;
        var plan=menu.getPlan();var grid=grid(menu);
        return grid!=null&&plan!=null&&plan.getEntries().stream().anyMatch(e->e.getWhat().equals(key))?new Session(revision,key,grid):null;
    }
}
