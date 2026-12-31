package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.me.helpers.MachineSource;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.machine.MegastructureStatusNetwork.TaskCommand;
import org.ae2ts.ae2ts.machine.ProcessingTask.Action;
import org.ae2ts.ae2ts.storage.TimeStorageCellInventory;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class ProcessingTaskGameTests {
    @GameTest(template="empty", batch="task_controls_factory", timeoutTicks=240)
    public static void nucleus(GameTestHelper h) { verify(h, false); }

    @GameTest(template="hollow_empty", batch="task_controls_cube", timeoutTicks=240)
    public static void cube(GameTestHelper h) { verify(h, true); }

    private static void verify(GameTestHelper h, boolean cube) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(cube ? 56 : 7, 3, cube ? 29 : 7));
        if (cube) for (var cell : HollowStructure.cells())
            level.setBlock(cell.at(pos, Direction.NORTH), cell.block().defaultBlockState(), 3);
        else for (var cell : FactoryStructure.cells())
            level.setBlock(cell.at(pos, Direction.NORTH), cell.block().defaultBlockState(), 3);
        var host = level.getBlockEntity(pos);
        var inlet = cube ? ((HollowBlockEntity)host).provider() : ((FactoryBlockEntity)host).provider();
        level.setBlock(inlet.getBlockPos().north(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(), 3);
        h.runAtTickTime(65, () -> {
            var manager = level.getRecipeManager();
            var original = new ArrayList<>(manager.getRecipes());
            var player = GameTestPlayers.create(h);
            try {
                var work = (TierNetworkWork)MachineReflection.get(host, "work");
                var grid = inlet.getMainNode().getGrid();
                var source = new MachineSource(inlet);
                h.assertTrue(inlet.getMainNode().isActive() && MegastructureStatusNetwork.snapshot(host,0).formed(),
                        "Fully formed, powered structure");
                var time = new TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1K.toStack(),null);
                time.insert(TimeKey.INSTANCE,30,Actionable.MODULATE,IActionSource.empty());
                grid.getStorageService().addGlobalStorageProvider(m -> m.mount(time));
                var iron = AEItemKey.of(Items.IRON_INGOT);
                var gold = AEItemKey.of(Items.GOLD_INGOT);
                var gem = AEItemKey.of(Items.DIAMOND);
                var stock = new KeyCounter();
                var capacity = new KeyCounter();
                capacity.set(iron,2);
                capacity.set(gold,1);
                capacity.set(gem,64);
                grid.getStorageService().addGlobalStorageProvider(m -> m.mount(new MEStorage() {
                    public Component getDescription() { return Component.literal("Limited return storage"); }
                    public void getAvailableStacks(KeyCounter out) { out.addAll(stock); }
                    public long insert(AEKey key,long n,Actionable mode,IActionSource s) {
                        long got = Math.min(n,capacity.get(key)-stock.get(key));
                        if (mode==Actionable.MODULATE && got>0) stock.add(key,got);
                        return got;
                    }
                }));
                var recipes = new ArrayList<>(original);
                var input = new GenericStack(iron,1);
                var a = List.of(new GenericStack(gold,2));
                var b = List.of(new GenericStack(gem,1));
                for (var outputs : List.of(a,b)) {
                    var id = ResourceLocation.parse("fixture:control_" + (outputs==a?"first":"second"));
                    var ins = outputs==a ? List.of(input,new GenericStack(TimeKey.INSTANCE,10)) : List.of(input);
                    recipes.add(cube ? new RecipeHolder<>(id,new HollowRecipe(ins,outputs,200,0))
                            : new RecipeHolder<>(id,new FactoryRecipe(ins,outputs,200,0)));
                }
                manager.replaceRecipes(recipes);
                var pattern = PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(input),a),level);
                var other = PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(input),b),level);
                var owner = UUID.randomUUID();
                int side = (cube ? ((HollowBlockEntity)host).provider(-1) : ((FactoryBlockEntity)host).provider(-1)) == inlet ? -1 : 1;
                var offered = new KeyCounter();
                offered.set(iron,8);
                h.assertTrue(ImmediateOrderContext.dispatch(owner, () -> work.accept(host,side,pattern,new KeyCounter[]{offered})),
                        "Accept eight copies");
                offered.set(iron,1);
                h.assertTrue(work.accept(host,side,other,new KeyCounter[]{offered}),"Independent task");
                var task = work.taskViews(0,1).getFirst().control();
                var pause = new TaskCommand(level.dimension().location(),pos,task.id(),Action.PAUSE,1);
                var buf = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
                try {
                    TaskCommand.CODEC.encode(buf,pause);
                    h.assertTrue(TaskCommand.CODEC.decode(buf).equals(pause),"Command round trip");
                } finally { buf.release(); }
                player.setPos(pos.getCenter().add(10,0,0));
                MegastructureStatusNetwork.controlTask(player,pause);
                h.assertFalse(work.taskViews(0,1).getFirst().control().paused(),"Remote command rejected");
                player.setPos(pos.getCenter());
                MegastructureStatusNetwork.controlTask(player,pause);
                Runnable reload = () -> host.loadWithComponents(host.saveWithoutMetadata(level.registryAccess()),level.registryAccess());
                reload.run();
                h.assertTrue(work.taskViews(0,1).getFirst().control().paused(),"Pause persists");
                offered.set(iron,1);
                h.assertFalse(ImmediateOrderContext.dispatch(owner, () -> work.accept(host,side,pattern,new KeyCounter[]{offered})),
                        "Paused task refuses further handoffs");
                h.assertTrue(offered.get(iron)==1 && !work.recall(host,owner).hasContents(),"No CPU withdrawal while paused");
                work.tickImmediate(host,grid,source,owner);
                for (int i=0;i<6;i++) work.tick(host,grid,source);
                h.assertTrue(stock.get(gem)==1 && stock.get(gold)==0 && work.taskCount()==1
                        && time.amountMilliBuckets().longValueExact()==30,"Other task runs, paused task pays nothing");
                MegastructureStatusNetwork.controlTask(player,new TaskCommand(pause.dimension(),pos,task.id(),Action.RESUME,0));
                work.tick(host,grid,source);
                var running = work.taskViews(0,1).getFirst();
                h.assertTrue(running.remaining()==5 && time.amountMilliBuckets().longValueExact()==0
                        && (cube ? running.awaitingOutput() && stock.get(gold)==1 : running.left()==4),
                        "Three paid copies, five queued");
                MegastructureStatusNetwork.controlTask(player,pause);
                capacity.set(gold,64);
                work.tick(host,grid,source);
                h.assertTrue(work.taskViews(0,1).getFirst().left()==running.left() && stock.get(gold)==(cube?1:0),
                        "Pause also freezes started work and output");
                var stop = new TaskCommand(pause.dimension(),pos,task.id(),Action.STOP,0);
                MegastructureStatusNetwork.controlTask(player,stop);
                work.tick(host,grid,source);
                h.assertTrue(stock.get(iron)==2 && work.taskViews(0,1).getFirst().control().refunding()
                        && work.pending().get(iron)==(cube?3:6),"Partial refund retained");
                reload.run();
                MegastructureStatusNetwork.controlTask(player,stop);
                capacity.set(iron,64);
                work.tick(host,grid,source);
                work.tick(host,grid,source);
                h.assertTrue(!work.hasContents() && stock.get(iron)==(cube?5:8) && stock.get(gold)==(cube?6:0)
                        && time.amountMilliBuckets().longValueExact()==(cube?0:30),"Exactly one refund, no phantom product");
                h.assertTrue(work.accept(host,side,pattern,new KeyCounter[]{offered}),"Same recipe can start again");
                MegastructureStatusNetwork.controlTask(player,stop);
                h.assertTrue(work.taskViews(0,1).getFirst().control().phase()==ProcessingTask.Phase.RUNNING,
                        "Delayed command cannot cancel replacement");
                long large = 1_922_222_222_153_802_639L;
                long before = stock.get(iron);
                offered.set(iron,large-1);
                h.assertTrue(work.accept(host,side,pattern,new KeyCounter[]{offered}),"Merge very large delivery");
                var huge = work.taskViews(0,1).getFirst();
                h.assertTrue(huge.remaining()==large && work.control(host,huge.control().id(),Action.STOP),"Cancel large row");
                capacity.set(iron,Long.MAX_VALUE);
                work.tick(host,grid,source);
                h.assertTrue(!work.hasContents() && stock.get(iron)-before==large,"Exact long-sized refund");
                h.succeed();
            } finally {
                manager.replaceRecipes(original);
                level.getServer().getPlayerList().remove(player);
            }
        });
    }
}
