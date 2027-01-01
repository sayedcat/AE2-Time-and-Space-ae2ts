package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.menu.me.crafting.CraftAmountMenu;
import appeng.menu.me.crafting.CraftConfirmMenu;
import appeng.menu.me.crafting.CraftingPlanSummary;
import appeng.menu.locator.MenuLocators;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExactOrderGameTests {
    @GameTest(template = "empty",timeoutTicks = 150)
    public static void timeWheelAcceptsWholeGreaterThanIntPlan(GameTestHelper h) { optionalCpu(h,true); }
    @GameTest(template = "empty",timeoutTicks = 150)
    public static void quantumCpuAcceptsWholeGreaterThanIntPlan(GameTestHelper h) { optionalCpu(h,false); }
    private static void optionalCpu(GameTestHelper h,boolean wheel) {
        String className=wheel ? "com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCPU" : "net.pedroksl.advanced_ae.common.cluster.AdvCraftingCPU";
        try{Class.forName(className);}catch(ClassNotFoundException absent){h.succeed();return;}
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,AEBlocks.INTERFACE.block());
        if(!wheel)h.setBlock(1,1,2,net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("advanced_ae:quantum_storage_128")));
        h.runAtTickTime(90,() -> {
            var target=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var grid=target.getActionableNode().getGrid();
            if(!wheel){
                var anchor=(appeng.api.networking.security.IActionHost)h.getBlockEntity(new BlockPos(1,1,2));
                if(anchor.getActionableNode().getGrid()!=grid)GridHelper.createConnection(anchor.getActionableNode(),target.getActionableNode());
            }
            var stored=new KeyCounter(); stored.add(AEItemKey.of(Items.IRON_INGOT),1);
            grid.getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(new MEStorage(){
                @Override public Component getDescription(){return Component.literal("Optional exact test inventory");}
                @Override public long insert(AEKey key,long n,Actionable action,IActionSource src){if(action==Actionable.MODULATE)stored.add(key,n);return n;}
                @Override public long extract(AEKey key,long n,Actionable action,IActionSource src){long taken=Math.min(n,stored.get(key));if(action==Actionable.MODULATE)stored.remove(key,taken);return taken;}
                @Override public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
            }));
            var cpu=wheel ? org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.timeWheel(h.getLevel(),grid)
                    : org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.quantum(h.getBlockEntity(new BlockPos(1,1,2)));
            try{
                var capacity=cpu.getClass().getDeclaredField(wheel ? "storageBytes" : "bytes");capacity.setAccessible(true);capacity.setLong(cpu,64_000_000_000L);
            }catch(ReflectiveOperationException error){throw new IllegalStateException(error);}
            var pattern=pattern(h,List.of(stack(Items.IRON_INGOT,1)),List.of(stack(Items.DIAMOND,3_000_000_000L)));
            var plan=planner(h,List.of(pattern),Map.of(AEItemKey.of(Items.IRON_INGOT),1L)).plan(AEItemKey.of(Items.DIAMOND),ExactCount.of(3_000_000_000L));
            var bridge=ExactPlanBridge.toAePlan(plan);
            var submit=org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.submit(cpu,grid,bridge);
            h.assertTrue(submit.successful() && cpu.isBusy(),"Optional CPU accepts the exact whole order: "+submit.errorCode());
            Object logic;
            try{
                logic=wheel ? cpu.getClass().getMethod("getCraftingLogic").invoke(cpu) : cpu.getClass().getField("craftingLogic").get(cpu);
                var finalOutput=(GenericStack)logic.getClass().getMethod("getFinalJobOutput").invoke(logic);
                h.assertTrue(finalOutput.amount()==3_000_000_000L,"Optional job quantity is not split or capped");
                var saved=new net.minecraft.nbt.CompoundTag();
                cpu.getClass().getMethod("writeToNBT",net.minecraft.nbt.CompoundTag.class,net.minecraft.core.HolderLookup.Provider.class)
                        .invoke(cpu,saved,h.getLevel().registryAccess());
                h.assertTrue(saved.toString().contains("3000000000"),"Optional CPU serializes the original amount");
            }catch(ReflectiveOperationException error){throw new IllegalStateException(error);}
            cpu.cancelJob();
            h.assertTrue(!cpu.isBusy(),"Cancel leaves no queued suborders");h.succeed();
        });
    }
    @GameTest(template = "empty", timeoutTicks = 170)
    public static void greaterThanIntOrderExecutesAsOneRealCpuJobAndSaves(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,AEBlocks.INTERFACE.block());
        h.setBlock(3,1,1,org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get());
        h.runAtTickTime(90,() -> {
            var target=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var block=(appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            var node=target.getActionableNode();
            var energy=GridHelper.getNodeHost(h.getLevel(),h.absolutePos(new BlockPos(1,1,1))).getGridNode(Direction.EAST);
            if(node.getGrid()!=energy.getGrid())GridHelper.createConnection(node,energy);
            if(block.getActionableNode().getGrid()!=node.getGrid())GridHelper.createConnection(block.getActionableNode(),node);
            var cpu=block.getCluster();
            h.assertTrue(cpu!=null,"Physical AE CPU assembled");
            try {
                // A test-only large CPU preserves production capacity rules while exercising >int execution.
                var capacity=CraftingCPUCluster.class.getDeclaredField("storage");capacity.setAccessible(true);capacity.setLong(cpu,64_000_000_000L);
            } catch(ReflectiveOperationException failure){throw new IllegalStateException(failure);}
            var stored=new KeyCounter();stored.add(AEItemKey.of(Items.IRON_INGOT),1);
            node.getGrid().getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(new MEStorage(){
                @Override public Component getDescription(){return Component.literal("Exact order test inventory");}
                @Override public long insert(AEKey key,long count,Actionable action,IActionSource src){
                    if(action==Actionable.MODULATE)stored.add(key,count);return count;
                }
                @Override public long extract(AEKey key,long count,Actionable action,IActionSource src){
                    long taken=Math.min(count,stored.get(key));if(action==Actionable.MODULATE)stored.remove(key,taken);return taken;
                }
                @Override public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
            }));
            var recipe=pattern(h,List.of(stack(Items.IRON_INGOT,1)),List.of(stack(Items.DIAMOND,3_000_000_000L)));
            var pushes=new int[1];
            node.getGrid().getCraftingService().addGlobalCraftingProvider(new appeng.api.networking.crafting.ICraftingProvider(){
                @Override public List<IPatternDetails> getAvailablePatterns(){return List.of(recipe);}
                @Override public boolean isBusy(){return false;}
                @Override public boolean pushPattern(IPatternDetails details,KeyCounter[] inputs){
                    pushes[0]++;
                    h.runAfterDelay(2,() -> node.getGrid().getStorageService().getInventory()
                            .insert(AEItemKey.of(Items.DIAMOND),3_000_000_000L,Actionable.MODULATE,IActionSource.empty()));
                    return true;
                }
            });
            h.runAfterDelay(4,() -> {
                var player=GameTestPlayers.create(h);
                player.teleportTo(target.getBlockPos().getX()+0.5,target.getBlockPos().getY(),target.getBlockPos().getZ()+0.5);
                target.openMenu(player,MenuLocators.forBlockEntity(target));
                CraftAmountMenu.open(player,MenuLocators.forBlockEntity(target),AEItemKey.of(Items.DIAMOND),1);
                var amountMenu=(CraftAmountMenu)player.containerMenu;
                OrderAmountNetwork.handle(player,new OrderAmountNetwork.Request(amountMenu.containerId,"3B",false,false));
                var confirmation=(CraftConfirmMenu)player.containerMenu;
                waitForPlan(h,confirmation,() -> {
                confirmation.broadcastChanges();
                try {
                    var capacity=CraftingCPUCluster.class.getDeclaredField("storage");capacity.setAccessible(true);capacity.setLong(cpu,65536);
                    confirmation.startJob();
                    h.assertTrue(!cpu.isBusy() && stored.get(AEItemKey.of(Items.IRON_INGOT))==1,
                            "Insufficient original CPU capacity extracts no materials and starts no partial order");
                    capacity.setLong(cpu,64_000_000_000L);
                } catch(ReflectiveOperationException failure){throw new IllegalStateException(failure);}
                confirmation.broadcastChanges();
                confirmation.startJob();
                h.assertTrue(cpu.isBusy() && cpu.craftingLogic.getFinalJobOutput().amount()==3_000_000_000L,"One CPU receives the complete >int request");
                var link=cpu.craftingLogic.getLastLink().getCraftingID();
                var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,h.getLevel().registryAccess());
                cpu.readFromNBT(saved,h.getLevel().registryAccess());
                h.assertTrue(cpu.craftingLogic.getLastLink().getCraftingID().equals(link)
                        && cpu.craftingLogic.getFinalJobOutput().amount()==3_000_000_000L,"Save/reload keeps original quantity and single task UUID");
                h.runAfterDelay(15,() -> {
                    h.assertTrue(!cpu.isBusy() && pushes[0]==1,"Single recipe invocation completes the single order");
                    h.assertTrue(stored.get(AEItemKey.of(Items.DIAMOND))==3_000_000_000L
                            && stored.get(AEItemKey.of(Items.IRON_INGOT))==0,"Whole result returns with exact material conservation");
                    h.succeed();
                });
                });
            });
        });
    }
    @GameTest(template = "empty")
    public static void reusableSeedIsNotMultipliedByMaximumOrder(GameTestHelper h) {
        var recipe = pattern(h,List.of(stack(Items.IRON_INGOT,1),stack(Items.REDSTONE,1)),
                List.of(stack(Items.DIAMOND,1),stack(Items.IRON_INGOT,1)));
        var amount = ExactCount.of(OrderAmount.parse(OrderAmount.REFERENCE_EXPRESSION));
        var plan = planner(h,List.of(recipe),Map.of(AEItemKey.of(Items.IRON_INGOT),1L,AEItemKey.of(Items.REDSTONE),10L))
                .plan(AEItemKey.of(Items.DIAMOND),amount);
        h.assertTrue(!plan.missing().containsKey(AEItemKey.of(Items.IRON_INGOT)),"Only one reusable seed is required");
        h.assertTrue(plan.used().get(AEItemKey.of(Items.IRON_INGOT)).asLong().orElseThrow()==1,"Seed extracted once");
        h.assertTrue(plan.missing().get(AEItemKey.of(Items.REDSTONE)).compareTo(amount.subtract(10))==0,"Consumed material is still exact");
        h.assertTrue(plan.tasks().get(recipe).compareTo(amount)==0,"All invocations retained in one plan");
        h.assertTrue(plan.surplus().get(AEItemKey.of(Items.IRON_INGOT)).asLong().orElseThrow()==1,"One final seed remains");
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void finiteSeedPlanMatchesAeCapacityAndLargeOrder(GameTestHelper h) {
        var recipe = pattern(h,List.of(stack(Items.IRON_INGOT,1),stack(Items.REDSTONE,1)),
                List.of(stack(Items.DIAMOND,1),stack(Items.IRON_INGOT,1)));
        long count = 3_000_000_000L;
        var plan = planner(h,List.of(recipe),Map.of(AEItemKey.of(Items.IRON_INGOT),1L,AEItemKey.of(Items.REDSTONE),count))
                .plan(AEItemKey.of(Items.DIAMOND),ExactCount.of(count));
        h.assertTrue(!plan.simulation(),"Seed can be reused in one complete order");
        h.assertTrue(plan.bytes().asLong().orElseThrow()==count*4+24,"Original AE node, operation, and item byte accounting");
        h.assertTrue(ExactPlanBridge.toAePlan(plan).patternTimes().get(recipe)==count,"No split at execution boundary");
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void scientificNegativeExponentNormalizesOnlyWholeItems(GameTestHelper h) {
        h.assertTrue(OrderAmount.parse("1000e-3").asLong().orElseThrow()==1,"Negative exponent can normalize to integer");
        for(var invalid : List.of("1e-3","0","-1","2^-1","2^(-1)","1e(2^-1)")) {
            try { OrderAmount.parse(invalid); h.fail("Accepted invalid quantity "+invalid); }
            catch(IllegalArgumentException expected) {}
        }
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void alternativesShareFiniteStockWithinOneOrder(GameTestHelper h) {
        var first = pattern(h,List.of(stack(Items.IRON_INGOT,1)),List.of(stack(Items.DIAMOND,1)));
        var second = pattern(h,List.of(stack(Items.GOLD_INGOT,1)),List.of(stack(Items.DIAMOND,1)));
        var plan = planner(h,List.of(first,second),Map.of(AEItemKey.of(Items.IRON_INGOT),4L,AEItemKey.of(Items.GOLD_INGOT),6L))
                .plan(AEItemKey.of(Items.DIAMOND),ExactCount.of(10));
        h.assertTrue(!plan.simulation(),"Mixed stock satisfies one order");
        h.assertTrue(plan.tasks().get(first).asLong().orElseThrow()==4 && plan.tasks().get(second).asLong().orElseThrow()==6,"Pattern priority and exact allocations retained");
        h.assertTrue(plan.used().get(AEItemKey.of(Items.IRON_INGOT)).asLong().orElseThrow()==4
                && plan.used().get(AEItemKey.of(Items.GOLD_INGOT)).asLong().orElseThrow()==6,"No failed-trial reservations leak");
        h.succeed();
    }
    private static void waitForPlan(GameTestHelper h,CraftConfirmMenu menu,Runnable ready) {
        menu.broadcastChanges();
        if (menu.getPlan() instanceof ExactPlanSummary) ready.run();
        else { h.assertTrue(menu.isValidMenu(),"Background planning did not fail"); h.runAfterDelay(1,() -> waitForPlan(h,menu,ready)); }
    }
    @GameTest(template = "empty",timeoutTicks = 150)
    public static void exactCapacityMatchesOriginalAeCalculation(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,AEBlocks.INTERFACE.block());
        h.runAtTickTime(80,() -> {
            var target=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var node=target.getActionableNode();
            var energy=GridHelper.getNodeHost(h.getLevel(),h.absolutePos(new BlockPos(1,1,1))).getGridNode(Direction.EAST);
            if(node.getGrid()!=energy.getGrid())GridHelper.createConnection(node,energy);
            var inventory=new KeyCounter();
            inventory.add(AEItemKey.of(Items.IRON_INGOT),4);inventory.add(AEItemKey.of(Items.GOLD_INGOT),6);
            var first=pattern(h,List.of(stack(Items.IRON_INGOT,1)),List.of(stack(Items.DIAMOND,1)));
            var second=pattern(h,List.of(stack(Items.GOLD_INGOT,1)),List.of(stack(Items.DIAMOND,1)));
            node.getGrid().getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(new MEStorage(){
                @Override public Component getDescription(){return Component.literal("Capacity parity test");}
                @Override public long extract(AEKey key,long n,Actionable mode,IActionSource source){return Math.min(n,inventory.get(key));}
                @Override public void getAvailableStacks(KeyCounter out){out.addAll(inventory);}
            }));
            node.getGrid().getCraftingService().addGlobalCraftingProvider(new appeng.api.networking.crafting.ICraftingProvider(){
                @Override public List<IPatternDetails> getAvailablePatterns(){return List.of(first,second);}
                @Override public boolean isBusy(){return false;}
                @Override public boolean pushPattern(IPatternDetails pattern,KeyCounter[] inputs){return false;}
            });
            h.runAfterDelay(3,() -> {
                var source=new appeng.me.helpers.MachineSource(target);
                var exact=ExactCraftingPlanner.plan(node.getGrid(),source,h.getLevel(),AEItemKey.of(Items.DIAMOND),ExactCount.of(10));
                var original=node.getGrid().getCraftingService().beginCraftingCalculation(h.getLevel(),() -> source,
                        AEItemKey.of(Items.DIAMOND),10,appeng.api.networking.crafting.CalculationStrategy.REPORT_MISSING_ITEMS);
                h.succeedWhen(() -> {
                    h.assertTrue(original.isDone(),"Original AE planner complete");
                    try {
                        var ae=original.get();
                        h.assertTrue(!ae.simulation() && !exact.simulation(),"Both planners fulfill the mixed order");
                        h.assertTrue(exact.bytes().asLong().orElseThrow()==ae.bytes(),"Exact capacity matches original AE byte accounting: "+exact.bytes().display()+" vs "+ae.bytes());
                    } catch(java.util.concurrent.ExecutionException | InterruptedException error){throw new IllegalStateException(error);}
                });
            });
        });
    }
    @GameTest(template = "empty")
    public static void sparseArithmeticPropertyRegression(GameTestHelper h) {
        ExactCountCheck.main(new String[0]);
        h.succeed();
    }
    private static IPatternDetails pattern(GameTestHelper h, List<GenericStack> input, List<GenericStack> output) {
        return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(input,output),h.getLevel());
    }
    private static GenericStack stack(net.minecraft.world.item.Item item, long amount) { return new GenericStack(AEItemKey.of(item),amount); }
    private static ExactCraftingPlanner planner(GameTestHelper h, List<IPatternDetails> patterns, Map<AEKey,Long> inventory) {
        return new ExactCraftingPlanner(new ExactCraftingPlanner.Source() {
            @Override public long available(AEKey key) { return inventory.getOrDefault(key,0L); }
            @Override public List<IPatternDetails> patterns(AEKey key) {
                return patterns.stream().filter(p -> p.getPrimaryOutput().what().equals(key)).toList();
            }
            @Override public boolean canEmit(AEKey key) { return false; }
            @Override public Level level() { return h.getLevel(); }
        });
    }
    @GameTest(template = "empty")
    public static void maximumOrderPlansExactMaterialsAndCpuCapacity(GameTestHelper h) {
        var first = pattern(h,List.of(stack(Items.IRON_INGOT,3)),List.of(stack(Items.GOLD_INGOT,4)));
        var second = pattern(h,List.of(stack(Items.GOLD_INGOT,2)),List.of(stack(Items.DIAMOND,1)));
        var amount = ExactCount.of(OrderAmount.parse(OrderAmount.REFERENCE_EXPRESSION));
        var plan = planner(h,List.of(first,second),Map.of(AEItemKey.of(Items.IRON_INGOT),100L))
                .plan(AEItemKey.of(Items.DIAMOND),amount);
        h.assertTrue(plan.amount().compareTo(amount)==0,"The whole original request is retained");
        h.assertTrue(plan.tasks().get(second).compareTo(amount)==0,"All final invocations stay exact");
        h.assertTrue(plan.tasks().get(first).compareTo(amount.multiply(2).divideCeiling(4))==0,"Intermediate recipe output ratio is exact");
        h.assertTrue(plan.missing().get(AEItemKey.of(Items.IRON_INGOT))
                .compareTo(amount.multiply(2).divideCeiling(4).multiply(3).subtract(100))==0,"Missing materials retain low digits");
        h.assertTrue(plan.bytes().compareTo(ExactCount.of(Long.MAX_VALUE))>0,"Original CPU capacity cannot hold the request");
        h.assertTrue(plan.simulation(),"Missing material prevents starting");
        try { ExactPlanBridge.toAePlan(plan); h.fail("No truncation at the execution boundary"); }
        catch(IllegalArgumentException expected) {}
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void aboveFormerLimitPlansWithoutClamping(GameTestHelper h) {
        var recipe = pattern(h,List.of(stack(Items.IRON_INGOT,3)),List.of(stack(Items.DIAMOND,4)));
        var oldLimit = ExactCount.of(OrderAmount.parse(OrderAmount.REFERENCE_EXPRESSION));
        var expression = "2e((6.02e23)^(6.02e23)+65536)";
        var amount = ExactCount.of(OrderAmount.parse(expression));
        h.assertTrue(amount.compareTo(oldLimit)>0,"New order strictly exceeds the former numeric limit");
        var plan = planner(h,List.of(recipe),Map.of(AEItemKey.of(Items.IRON_INGOT),7L))
                .plan(AEItemKey.of(Items.DIAMOND),amount);
        h.assertTrue(plan.amount().compareTo(amount)==0,"No clamping above the former maximum");
        h.assertTrue(plan.tasks().get(recipe).compareTo(amount.divideCeiling(4))==0,"Exact recipe ratio above old limit");
        h.assertTrue(plan.missing().get(AEItemKey.of(Items.IRON_INGOT))
                .compareTo(amount.divideCeiling(4).multiply(3).subtract(7))==0,"Exact missing ingredients above old limit");
        var summary=ExactPlanSummary.from(plan,expression);
        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try {
            summary.write(buffer);
            var copy=(ExactPlanSummary)appeng.menu.me.crafting.CraftingPlanSummary.read(buffer);
            h.assertTrue(copy.expression().equals(expression)&&copy.exactBytes().compareTo(plan.bytes())==0,
                    "Confirmation packet preserves expression and capacity above former limit");
        } finally { buffer.release(); }
        h.assertTrue(plan.simulation()&&!InfiniteOrderSupport.fits(Long.MAX_VALUE-1,plan.bytes())
                &&InfiniteOrderSupport.fits(Long.MAX_VALUE,plan.bytes()),"Ordinary capacity and infinite CPU rules retained");
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void depletedInventoryCannotBeReservedTwice(GameTestHelper h) {
        var left = pattern(h,List.of(stack(Items.IRON_INGOT,1)),List.of(stack(Items.GOLD_INGOT,1)));
        var right = pattern(h,List.of(stack(Items.IRON_INGOT,1)),List.of(stack(Items.EMERALD,1)));
        var root = pattern(h,List.of(stack(Items.GOLD_INGOT,1),stack(Items.EMERALD,1)),List.of(stack(Items.DIAMOND,1)));
        var plan = planner(h,List.of(left,right,root),Map.of(AEItemKey.of(Items.IRON_INGOT),1L))
                .plan(AEItemKey.of(Items.DIAMOND),ExactCount.ONE);
        h.assertTrue(plan.used().get(AEItemKey.of(Items.IRON_INGOT)).asLong().orElseThrow()==1,"Reserve stored iron once");
        h.assertTrue(plan.missing().get(AEItemKey.of(Items.IRON_INGOT)).asLong().orElseThrow()==1,"Second branch reports missing iron");
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void alternativesRollBackAndByproductsAreShared(GameTestHelper h) {
        var expensive = pattern(h,List.of(stack(Items.NETHER_STAR,1)),List.of(stack(Items.DIAMOND,1)));
        var cheap = pattern(h,List.of(stack(Items.IRON_INGOT,1)),List.of(stack(Items.DIAMOND,1),stack(Items.GOLD_INGOT,1)));
        var root = pattern(h,List.of(stack(Items.DIAMOND,1),stack(Items.GOLD_INGOT,1)),List.of(stack(Items.EMERALD,1)));
        var plan = planner(h,List.of(expensive,cheap,root),Map.of(AEItemKey.of(Items.IRON_INGOT),10L))
                .plan(AEItemKey.of(Items.EMERALD),ExactCount.of(10));
        h.assertTrue(!plan.simulation() && plan.tasks().size()==2 && !plan.tasks().containsKey(expensive),"Failed alternative rolls back");
        h.assertTrue(plan.used().size()==1 && plan.used().get(AEItemKey.of(Items.IRON_INGOT)).asLong().orElseThrow()==10,"Byproduct is used by the dependent branch");
        h.assertTrue(plan.surplus().isEmpty(),"No unused output invented");
        var ae = ExactPlanBridge.toAePlan(plan);
        h.assertTrue(ae.finalOutput().amount()==10 && ae.usedItems().get(AEItemKey.of(Items.IRON_INGOT))==10,"Lossless whole-task bridge");
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void exactConfirmationPacketRoundTripsAndNormalPacketsRemainCompatible(GameTestHelper h) {
        var recipe = pattern(h,List.of(stack(Items.IRON_INGOT,3)),List.of(stack(Items.DIAMOND,9)));
        var amount = ExactCount.of(OrderAmount.parse("1e65536"));
        var plan = planner(h,List.of(recipe),Map.of()).plan(AEItemKey.of(Items.DIAMOND),amount);
        var summary = ExactPlanSummary.from(plan,"1e65536");
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),h.getLevel().registryAccess());
        try {
            summary.write(buffer);
            var decoded = (ExactPlanSummary)CraftingPlanSummary.read(buffer);
            h.assertTrue(decoded.exactBytes().compareTo(summary.exactBytes())==0 && decoded.expression().equals("1e65536"),"CPU bytes and request survive the actual AE packet codec");
            for(int i=0;i<decoded.getEntries().size();i++) {
                var a=(ExactPlanSummary.Entry)summary.getEntries().get(i);
                var b=(ExactPlanSummary.Entry)decoded.getEntries().get(i);
                h.assertTrue(a.missing.compareTo(b.missing)==0 && a.crafting.compareTo(b.crafting)==0,"Exact material counts survive packets");
            }
            buffer.clear();
            var regular = new CraftingPlanSummary(123,false,List.of());
            regular.write(buffer); var regularRead=CraftingPlanSummary.read(buffer);
            h.assertTrue(!(regularRead instanceof ExactPlanSummary) && regularRead.getUsedBytes()==123,"Normal AE confirmation is unaffected");
        } finally { buffer.release(); }
        h.succeed();
    }
    @GameTest(template = "empty", timeoutTicks = 150)
    public static void realAmountMenuRejectsWrongContainerAndShowsExactCapacity(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(1,2,1,org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get());
        h.setBlock(2,1,1,AEBlocks.INTERFACE.block());
        h.setBlock(3,1,1,AEBlocks.PATTERN_PROVIDER.block());
        h.runAtTickTime(80,() -> {
            var target=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var provider=(PatternProviderBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            var node=target.getActionableNode();
            var energy=GridHelper.getNodeHost(h.getLevel(),h.absolutePos(new BlockPos(1,1,1))).getGridNode(Direction.EAST);
            if(node.getGrid()!=energy.getGrid())GridHelper.createConnection(node,energy);
            if(provider.getActionableNode().getGrid()!=node.getGrid())GridHelper.createConnection(provider.getActionableNode(),node);
            provider.getLogic().getPatternInv().setItemDirect(0,PatternDetailsHelper.encodeProcessingPattern(
                    List.of(stack(Items.IRON_INGOT,1)),List.of(stack(Items.DIAMOND,1))));
            provider.getLogic().updatePatterns();
            var player=GameTestPlayers.create(h);
            player.setPos(target.getBlockPos().getCenter());
            target.openMenu(player,MenuLocators.forBlockEntity(target));
            CraftAmountMenu.open(player,MenuLocators.forBlockEntity(target),AEItemKey.of(Items.DIAMOND),1);
            var menu=(CraftAmountMenu)player.containerMenu;
            OrderAmountNetwork.handle(player,new OrderAmountNetwork.Request(menu.containerId+1,"1e65536",false,false));
            h.assertTrue(player.containerMenu==menu,"Stale or forged container cannot submit");
            OrderAmountNetwork.handle(player,new OrderAmountNetwork.Request(menu.containerId,"1e65536",false,false));
            h.assertTrue(player.containerMenu instanceof CraftConfirmMenu,"The actual order screen opens exact confirmation");
            var confirmation=(CraftConfirmMenu)player.containerMenu;
            waitForPlan(h,confirmation,() -> {
            h.assertTrue(confirmation.getPlan() instanceof ExactPlanSummary,"Whole exact plan retained by server menu");
            var exact=(ExactPlanSummary)confirmation.getPlan();
            h.assertTrue(exact.expression().equals("1e65536") && exact.exactBytes().compareTo(ExactCount.of(Long.MAX_VALUE))>0,"Original expression and capacity never clamp");
            confirmation.startJob();
            h.assertTrue(player.containerMenu==confirmation,"No smaller job starts when capacity or ingredients are missing");
            h.succeed();
            });
        });
    }
}
