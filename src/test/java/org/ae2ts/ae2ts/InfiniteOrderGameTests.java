package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.menu.me.crafting.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InfiniteOrderGameTests {
    static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT), GOLD=AEItemKey.of(Items.GOLD_INGOT), DIAMOND=AEItemKey.of(Items.DIAMOND);
    static IPatternDetails pattern(GameTestHelper h,AEKey in,AEKey out){return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(in,1)),List.of(new GenericStack(out,1))),h.getLevel());}
    static ExactCraftingPlan plan(GameTestHelper h,List<IPatternDetails> recipes,Map<AEKey,Long> inventory,ExactCount amount){
        return new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
            public long available(AEKey key){return inventory.getOrDefault(key,0L);}
            public List<IPatternDetails> patterns(AEKey key){return recipes.stream().filter(p->p.getPrimaryOutput().what().equals(key)).toList();}
            public boolean canEmit(AEKey key){return false;}
            public Level level(){return h.getLevel();}
        }).plan(DIAMOND,amount);
    }
    @GameTest(template="empty")
    public static void exactInfiniteThresholdAndMissingPacket(GameTestHelper h){
        var recipe=pattern(h,IRON,DIAMOND);var amount=ExactCount.of(OrderAmount.parse(OrderAmount.REFERENCE_EXPRESSION));
        var plan=plan(h,List.of(recipe),Map.of(IRON,Long.MAX_VALUE),amount);
        h.assertTrue(!plan.simulation()&&plan.infiniteKeys().contains(IRON),"Long maximum inventory completes arbitrary demand");
        h.assertTrue(plan.infiniteCompletion().get(IRON).compareTo(amount.subtract(Long.MAX_VALUE))==0,"Hover missing excess remains exact");
        var finite=plan(h,List.of(recipe),Map.of(IRON,Long.MAX_VALUE-1),amount);
        h.assertTrue(finite.simulation()&&finite.infiniteKeys().isEmpty(),"One item below max is finite");
        h.assertTrue(InfiniteOrderSupport.fits(Long.MAX_VALUE,plan.bytes())&&!InfiniteOrderSupport.fits(Long.MAX_VALUE-1,plan.bytes())
            &&!InfiniteOrderSupport.unlimited(9_200_000_000_000_000_000L),"Only exact max CPU is infinite");
        var summary=ExactPlanSummary.from(plan,OrderAmount.REFERENCE_EXPRESSION);
        var b=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{
            summary.write(b);var decoded=(ExactPlanSummary)CraftingPlanSummary.read(b);
            var row=(ExactPlanSummary.Entry)decoded.getEntries().stream().filter(e->e.getWhat().equals(IRON)).findFirst().orElseThrow();
            h.assertTrue(row.infiniteCompletion&&row.missing.compareTo(amount.subtract(Long.MAX_VALUE))==0&&!decoded.isSimulation(),"Infinite suffix flag and missing count roundtrip");
            b.clear();var exact=new ExactStatusEntry(5,IRON,amount,amount.subtract(1),amount.subtract(2));CraftingStatusEntry.write(b,exact);
            var copy=(ExactStatusEntry)CraftingStatusEntry.read(b);
            h.assertTrue(copy.stored.compareTo(amount)==0&&copy.active.compareTo(amount.subtract(1))==0&&copy.pending.compareTo(amount.subtract(2))==0,"Exact monitor packet roundtrip");
            b.clear();CraftingStatusEntry.write(b,new CraftingStatusEntry(9,IRON,2,3,4));
            var ordinary=CraftingStatusEntry.read(b);h.assertTrue(ordinary.getStoredAmount()==2&&ordinary.getActiveAmount()==3&&ordinary.getPendingAmount()==4,"Ordinary monitor codec unaffected");
        }finally{b.release();}
        h.succeed();
    }
    @GameTest(template="empty")
    public static void infiniteSourceSharedBranchesAreNotReservedTwice(GameTestHelper h){
        var a=pattern(h,IRON,GOLD);
        var b=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1),new GenericStack(GOLD,1)),List.of(new GenericStack(DIAMOND,1))),h.getLevel());
        var n=ExactCount.of(OrderAmount.parse("1e65536"));var plan=plan(h,List.of(a,b),Map.of(IRON,Long.MAX_VALUE),n);
        h.assertTrue(!plan.simulation()&&plan.used().get(IRON).asLong().orElseThrow()==Long.MAX_VALUE,"Both branches reuse one infinite supply");
        h.assertTrue(plan.infiniteCompletion().get(IRON).compareTo(n.multiply(2).subtract(Long.MAX_VALUE))==0,"Shared source excess accounted once");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void infiniteNativeCpuRetainsOneHugeJob(GameTestHelper h){runtime(h,0,false);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void infiniteQuantumCpuRetainsOneHugeJob(GameTestHelper h){runtime(h,1,false);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void infiniteTimewheelCpuRetainsOneHugeJob(GameTestHelper h){runtime(h,2,false);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void infiniteSupplySmallOrderFinishesAndReturnsResults(GameTestHelper h){runtime(h,0,true);}
    static void runtime(GameTestHelper h,int kind,boolean finish){
        if(kind==1&&!net.neoforged.fml.ModList.get().isLoaded("advanced_ae")
                ||kind==2&&!net.neoforged.fml.ModList.get().isLoaded("ae2lt")){h.succeed();return;}
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.INTERFACE.block());
        h.setBlock(3,1,1,kind==3?org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get():AEBlocks.CRAFTING_STORAGE_64K.block());
        if(kind==1)h.setBlock(1,1,2,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("advanced_ae:quantum_storage_128")));
        h.runAtTickTime(90,()->{
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var node=host.getActionableNode();
            var block=(appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            if(block.getActionableNode().getGrid()!=node.getGrid())GridHelper.createConnection(block.getActionableNode(),node);
            if(kind==1){var anchor=(appeng.api.networking.security.IActionHost)h.getBlockEntity(new BlockPos(1,1,2));if(anchor.getActionableNode().getGrid()!=node.getGrid())GridHelper.createConnection(anchor.getActionableNode(),node);}
            var grid=node.getGrid();ICraftingCPU cpu=(kind==0||kind==3)?block.getCluster():kind==1?org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.quantum(h.getBlockEntity(new BlockPos(1,1,2))):org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.timeWheel(h.getLevel(),grid);
            var logic=ExactCpuJob.logic(cpu);var stored=new KeyCounter();var enabled=new boolean[]{true};var gate=new boolean[]{false};var pushes=new int[1];
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Infinite exact test source");}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){if(key.equals(IRON))return enabled[0]?n:0;return 0;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(mode==Actionable.MODULATE)stored.add(key,n);return n;}
                public void getAvailableStacks(KeyCounter out){if(enabled[0])out.set(IRON,Long.MAX_VALUE);out.addAll(stored);}
            }));
            var recipe=pattern(h,IRON,DIAMOND);
            grid.getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(recipe);}
                public boolean isBusy(){return !gate[0];}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] in){
                    h.assertTrue(in.length==1&&in[0].get(IRON)==1,"Only a physical recipe amount is dispatched");pushes[0]++;
                    h.runAfterDelay(1,()->{long used=((Number)MachineReflection.call(logic,"insert",DIAMOND,1L,Actionable.MODULATE)).longValue();if(used==0)grid.getStorageService().getInventory().insert(DIAMOND,1,Actionable.MODULATE,IActionSource.empty());});return true;
                }
            });
            h.runAfterDelay(4,()->{
                var amount=finish?ExactCount.of(3):ExactCount.of(OrderAmount.parse(kind==0?"2e((6.02e23)^(6.02e23)+65536)":"1e65536"));
                var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),DIAMOND,amount);
                if(kind!=3)MachineReflection.set(cpu,kind==0?"storage":kind==1?"bytes":"storageBytes",Long.MAX_VALUE-1);
                if(!finish&&kind!=3)h.assertTrue(!ExactCpuJob.submit(cpu,grid,plan,IActionSource.empty()).successful()&&!cpu.isBusy(),"Max minus one CPU refuses without extraction");
                if(kind!=3)MachineReflection.set(cpu,kind==0?"storage":kind==1?"bytes":"storageBytes",Long.MAX_VALUE);
                var submitted=ExactCpuJob.submit(cpu,grid,plan,IActionSource.empty());
                h.assertTrue(submitted.successful()&&cpu.isBusy(),"Infinite CPU starts a single whole job: "+submitted.errorCode());
                var player=GameTestPlayers.create(h);
                var statuses=new java.util.ArrayList<appeng.menu.me.crafting.CraftingStatus>();
                player.connection.getConnection().channel().pipeline().addLast(new io.netty.channel.ChannelOutboundHandlerAdapter(){
                    @Override public void write(io.netty.channel.ChannelHandlerContext ctx,Object msg,io.netty.channel.ChannelPromise promise)throws Exception{
                        if(msg instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket packet&&packet.payload() instanceof appeng.core.network.clientbound.CraftingStatusPacket status)statuses.add(status.status());
                        super.write(ctx,msg,promise);
                    }
                });
                var monitor=new CraftingCPUMenu(CraftingCPUMenu.TYPE,47,player.getInventory(),block);
                org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.select(monitor,cpu);player.containerMenu=monitor;statuses.clear();monitor.broadcastChanges();
                h.assertTrue(!statuses.isEmpty(),"Actual monitoring menu emits status packet");
                var sent=statuses.getLast();var row=(ExactStatusEntry)sent.getEntries().stream().filter(e->e.getWhat()!=null&&e.getWhat().equals(DIAMOND)).findFirst().orElseThrow();
                h.assertTrue(row.pending.compareTo(amount)==0,"Last packet sent by vanilla/addon menu preserves exact counts");
                monitor.removed(player);player.containerMenu=player.inventoryMenu;
                var job=ExactCpuJob.get(logic);var link=((ICraftingLink)MachineReflection.call(logic,"getLastLink")).getCraftingID();
                h.assertTrue(job.remaining.compareTo(amount)==0,"Exact original request retained");
                var saved=new net.minecraft.nbt.CompoundTag();MachineReflection.call(cpu,"writeToNBT",saved,h.getLevel().registryAccess());
                MachineReflection.call(cpu,"readFromNBT",saved,h.getLevel().registryAccess());
                if(kind==2)MachineReflection.call(logic,"resolvePendingLoad");
                var restored=ExactCpuJob.get(logic);
                h.assertTrue(restored.remaining.compareTo(amount)==0&&restored.tasks.values().iterator().next().compareTo(amount)==0,"Huge tasks survive real CPU save and load");
                h.assertTrue(((ICraftingLink)MachineReflection.call(logic,"getLastLink")).getCraftingID().equals(link),"One original UUID survives reload");
                enabled[0]=false;gate[0]=true;restored.tick(logic);h.assertTrue(pushes[0]==0,"Missing infinite cell pauses dispatch");
                enabled[0]=true;MachineReflection.call(logic,"setJobSuspended",true);restored.tick(logic);h.assertTrue(pushes[0]==0,"Suspend blocks exact dispatch");
                MachineReflection.call(logic,"setJobSuspended",false);restored.tick(logic);gate[0]=finish;
                h.runAfterDelay(finish?15:3,()->{
                    if(finish){h.assertTrue(!cpu.isBusy()&&stored.get(DIAMOND)==3&&pushes[0]==3,"Finite exact job completes without child jobs and returns 3 outputs");}
                    else {h.assertTrue(ExactCpuJob.get(logic).remaining.compareTo(amount.subtract(1))==0,"Physical return decrements exact remainder by one");cpu.cancelJob();h.assertTrue(!cpu.isBusy()&&ExactCpuJob.get(logic)==null,"Cancel clears task with no child orders");}
                    h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void exactNativeImmediateRejectedWithoutArray(GameTestHelper h){immediate(h,0);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void exactQuantumImmediateRejectedWithoutArray(GameTestHelper h){immediate(h,1);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void exactTimewheelImmediateRejectedWithoutArray(GameTestHelper h){immediate(h,2);}
    static void immediate(GameTestHelper h,int kind){
        if(kind==1&&!net.neoforged.fml.ModList.get().isLoaded("advanced_ae")
                ||kind==2&&!net.neoforged.fml.ModList.get().isLoaded("ae2lt")){h.succeed();return;}
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,kind==3?org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get():AEBlocks.CRAFTING_STORAGE_64K.block());
        h.setBlock(3,1,1,AEBlocks.PATTERN_PROVIDER.block());h.setBlock(4,1,1,AEBlocks.INSCRIBER.block());
        if(kind==1)h.setBlock(1,1,2,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("advanced_ae:quantum_storage_128")));
        h.runAtTickTime(90,()->{
            var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            var block=(appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            if(block.getActionableNode().getGrid()!=provider.getActionableNode().getGrid())GridHelper.createConnection(block.getActionableNode(),provider.getActionableNode());
            var grid=provider.getGrid();
            if(kind==1){var anchor=(appeng.api.networking.security.IActionHost)h.getBlockEntity(new BlockPos(1,1,2));if(anchor.getActionableNode().getGrid()!=grid)GridHelper.createConnection(anchor.getActionableNode(),provider.getActionableNode());}
            ICraftingCPU cpu=(kind==0||kind==3)?block.getCluster():kind==1?org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.quantum(h.getBlockEntity(new BlockPos(1,1,2))):org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.timeWheel(h.getLevel(),grid);
            var logic=ExactCpuJob.logic(cpu);var stored=new KeyCounter();
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Infinite press test");}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){return key.equals(DIAMOND)?n:0;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(mode==Actionable.MODULATE)stored.add(key,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.set(DIAMOND,Long.MAX_VALUE);out.addAll(stored);}
            }));
            var output=AEItemKey.of(appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR_PRINT);
            var recipe=pattern(h,DIAMOND,output);
            provider.getLogic().getPatternInv().setItemDirect(0,recipe.getDefinition().toStack());provider.getLogic().updatePatterns();
            var machine=(appeng.blockentity.misc.InscriberBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
            machine.getInternalInventory().setItemDirect(0,appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
            h.runAfterDelay(3,()->{
                var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),output,ExactCount.of(10));
                h.assertTrue(ExactCpuJob.submit(cpu,grid,plan,IActionSource.empty()).successful(),"Exact inscriber task starts");
                ExactCpuJob.get(logic).tick(logic);
                h.assertTrue(machine.getInternalInventory().getStackInSlot(2).getCount()==1,"Exact runtime tracks one real inscriber input");
                if(kind==0||kind==3){((org.ae2ts.ae2ts.crafting.ImmediateExecutionBridge)logic).ae2ts$requestImmediateExecution();org.ae2ts.ae2ts.crafting.ImmediateExecution.start((appeng.crafting.execution.CraftingCpuLogic)logic,List.of(output));org.ae2ts.ae2ts.crafting.ImmediateExecution.tick((appeng.crafting.execution.CraftingCpuLogic)logic);}
                else org.ae2ts.ae2ts.crafting.OptionalImmediateCpus.request(cpu,List.of(output));
                h.runAfterDelay(12,()->{
                    h.assertTrue(cpu.isBusy()&&!org.ae2ts.ae2ts.crafting.ImmediateExecutionAccess.allowed(cpu)&&stored.get(output)==0,"Non-array exact CPU cannot execute immediately");
                    h.assertTrue(!machine.getInternalInventory().getStackInSlot(2).isEmpty()&&!machine.getInternalInventory().getStackInSlot(0).isEmpty(),"Denied request leaves real machine work and reusable press intact");
                    org.ae2ts.ae2ts.crafting.MachineReflection.call(cpu,"cancelJob");h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void cancelledExactSurplusSurvivesFullStorageAndReload(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.CRAFTING_STORAGE_64K.block());
        h.runAtTickTime(90,()->{
            var block=(appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var cpu=block.getCluster();var grid=cpu.getGrid();var stored=new java.util.HashMap<AEKey,ExactCount>();var full=new boolean[]{true};
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Full exact recovery test");}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){return key.equals(IRON)?n:0;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(full[0])return 0;if(mode==Actionable.MODULATE)stored.merge(key,ExactCount.of(n),ExactCount::add);return n;}
                public void getAvailableStacks(KeyCounter out){out.set(IRON,Long.MAX_VALUE);}
            }));
            h.runAfterDelay(3,()->{
                var recipe=pattern(h,IRON,DIAMOND);var plan=plan(h,List.of(recipe),Map.of(IRON,Long.MAX_VALUE),ExactCount.of(1));
                h.assertTrue(ExactCpuJob.submit(cpu,grid,plan,IActionSource.empty()).successful(),"Recovery test starts");
                var job=ExactCpuJob.get(cpu);var leftovers=ExactCount.of(Long.MAX_VALUE).multiply(2).add(7);job.inventory.put(GOLD,leftovers);
                cpu.cancelJob();h.assertTrue(cpu.isBusy(),"CPU reserves its exact recovery ledger while network is full");
                var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,h.getLevel().registryAccess());cpu.readFromNBT(saved,h.getLevel().registryAccess());
                var restored=ExactCpuJob.get(cpu);h.assertTrue(restored.recovering&&restored.inventory.get(GOLD).compareTo(ExactCount.of(Long.MAX_VALUE).add(7))==0,"Exact excess and physical long-max portion save separately without loss");
                full[0]=false;
                for(int i=0;i<4;i++){var j=ExactCpuJob.get(cpu);if(j!=null)j.tick(cpu.craftingLogic);else cpu.craftingLogic.storeItems();}
                h.assertTrue(!cpu.isBusy()&&stored.get(GOLD).compareTo(leftovers)==0&&cpu.craftingLogic.getInventory().list.isEmpty(),"All exact leftovers returned without duplication after space becomes available");h.succeed();
            });
        });
    }

}

