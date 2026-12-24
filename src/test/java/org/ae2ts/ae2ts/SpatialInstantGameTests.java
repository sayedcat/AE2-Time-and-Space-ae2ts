package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.api.networking.security.IActionSource;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpatialInstantGameTests {
    @GameTest(template="empty",batch="spatial_ordered_cycle",timeoutTicks=140)
    public static void orderedWorkbenchCycleSettlesWitnessAndConservesSeed(GameTestHelper h){ready(h,f->{
        var unpack=f.publish(EquivalentMatterGameTests.gold(h));
        var slots=EquivalentMatterGameTests.slots();Arrays.fill(slots,new ItemStack(Items.GOLD_INGOT));
        var pack=f.publish(EquivalentMatterGameTests.craft(h,"gold_block",slots,new ItemStack(Items.GOLD_BLOCK)));
        var input=AEItemKey.of(Items.GOLD_BLOCK);var output=AEItemKey.of(Items.GOLD_INGOT);f.stock().add(input,1);
        var tasks=new LinkedHashMap<IPatternDetails,ExactCount>();tasks.put(unpack,ExactCount.of(2));tasks.put(pack,ExactCount.ONE);
        var witness=List.of(ExactSchedule.step(unpack,ExactCount.ONE),ExactSchedule.step(pack,ExactCount.ONE),ExactSchedule.step(unpack,ExactCount.ONE));
        var plan=new ExactCraftingPlan(output,ExactCount.of(9),ExactCount.of(64),Map.of(input,ExactCount.ONE),Map.of(),Map.of(),tasks,Map.of(),false,Map.of(),Set.of(),witness);
        var cpu=EquivalentMatterGameTests.cpu(f);h.assertTrue(ExactCpuJob.submit(cpu,f.grid(),plan,IActionSource.empty()).successful(),"Ordered crafting cycle admitted");
        cpu.craftingLogic.setJobSuspended(true);EquivalentMatter.exactTick(cpu.craftingLogic);h.assertTrue(cpu.isBusy()&&f.stock().get(output)==0,"Pause protects ordered conversion");
        cpu.craftingLogic.setJobSuspended(false);
        var unit=net.minecraft.core.BlockPos.betweenClosedStream(f.port().getBlockPos().offset(-1,-1,-1),f.port().getBlockPos().offset(1,1,1)).filter(p->h.getLevel().getBlockState(p).is(AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get())).findFirst().orElseThrow().immutable();
        h.getLevel().setBlock(unit,AeUnitRegistration.SPACETIME_PATTERN.block().get().defaultBlockState(),3);
        f.port().spatial().instantReady(true);EquivalentMatter.exactTick(cpu.craftingLogic);
        h.assertTrue(cpu.isBusy()&&f.stock().get(output)==0,"Seven modules cannot settle an ordered cycle instantly");
        h.getLevel().setBlock(unit,AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get().defaultBlockState(),3);
        f.port().spatial().instantReady(true);EquivalentMatter.exactTick(cpu.craftingLogic);
        h.assertTrue(!cpu.isBusy()&&f.stock().get(output)==9&&f.stock().get(input)==0&&f.port().spatial().activeCrafts()==0,"Ordered cycle completes synchronously without duplicate seed or delayed work");h.succeed();
    });}
    @GameTest(template="empty",batch="instant_real_infinite_output",timeoutTicks=220)
    public static void realInfiniteLogDiskDoesNotCreateUnstoredPlanks(GameTestHelper h){ready(h,f->{
        f.refuse()[0]=true;
        var slots=EquivalentMatterGameTests.slots();slots[0]=new ItemStack(Items.OAK_LOG);
        f.publish(EquivalentMatterGameTests.craft(h,"oak_planks",slots,new ItemStack(Items.OAK_PLANKS,4)));
        var origin=f.port().getBlockPos();var pos=origin.offset(3,0,2);
        h.getLevel().setBlock(pos,appeng.core.definitions.AEBlocks.DRIVE.block().defaultBlockState(),3);
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getLevel().getBlockEntity(pos);
        var cell=org.ae2ts.ae2ts.storage.SpacetimeCellRegistration.ITEM.toStack();
        var log=AEItemKey.of(Items.OAK_LOG);var plank=AEItemKey.of(Items.OAK_PLANKS);
        org.ae2ts.ae2ts.storage.SpacetimeCellRegistration.ITEM.get().getConfigInventory(cell).setStack(0,new GenericStack(log,1));drive.getInternalInventory().setItemDirect(0,cell);
        h.runAfterDelay(5,()->{appeng.api.networking.GridHelper.createConnection(f.port().getActionableNode(),drive.getActionableNode());
            h.runAfterDelay(25,()->{
                var storage=f.grid().getStorageService();var net=storage.getInventory();var total=ExactCount.of(OrderAmount.parse("1e108"));
                h.assertTrue(net.getAvailableStacks().get(log)==Long.MAX_VALUE,"Real source disk mounted");
                h.assertTrue(EquivalentMatter.order(f.grid(),IActionSource.empty(),h.getLevel(),plank,total),"Actual huge spatial order accepted");
                h.assertTrue(net.getAvailableStacks().get(plank)==0&&f.port().spatial().equivalentReturns().get(plank).compareTo(total)==0,"No storage means all products held in array");
                h.runAfterDelay(20,()->{
                    h.assertTrue(storage.getCachedInventory().get(plank)==0&&net.getAvailableStacks().get(plank)==0,"No ghost cached output after real world ticks");
                    h.assertTrue(f.port().spatial().equivalentReturns().get(plank).compareTo(total)==0,"No false insertion receipts over repeated flushes");h.succeed();
                });
            });
        });
    });}
    private static void ready(GameTestHelper h,java.util.function.Consumer<EquivalentMatterGameTests.Fixture> run){
        EquivalentMatterGameTests.setup(h,0,8,f->{
            h.assertTrue(f.port().spatial().capacity().assemblers()==8&&f.port().spatial().capacity().matterUnits()==0,"Eight actual assembly modules and no matter units");
            h.assertTrue(f.port().spatial().instantReady(false)&&!f.port().spatial().equivalentReady(false),"Assembly effect independent of old matter-unit threshold");run.accept(f);
        });
    }
    @GameTest(template="empty",batch="instant_eight_menu",timeoutTicks=240)
    public static void nextPreviewsThenStartCompletesWithoutCpuAndCannotReplay(GameTestHelper h){EquivalentMatterGameTests.setup(h,0,8,false,f->{
        f.publish(EquivalentMatterGameTests.gold(h));var input=AEItemKey.of(Items.GOLD_BLOCK);var output=AEItemKey.of(Items.GOLD_INGOT);f.stock().add(input,2);
        planning(h,f.port(),output,"10",true,(player,menu)->{
            h.assertTrue(f.grid().getCraftingService().getCpus().isEmpty(),"No CPU available in actual grid");
            h.assertTrue(f.stock().get(input)==2&&f.stock().get(output)==0,"Next and autoStart consume nothing");
            double energy=f.grid().getEnergyService().getStoredPower();menu.startJob();
            h.assertTrue(player.containerMenu!=menu&&f.stock().get(output)==18&&f.stock().get(input)==0,"Start commits rounded result");
            h.assertTrue(f.port().spatial().activeCrafts()==0&&f.grid().getEnergyService().getStoredPower()==energy,"No delayed work or extra energy");
            menu.startJob();h.assertTrue(f.stock().get(output)==18,"Stale Start cannot repeat");player.discard();h.succeed();
        });
    });}
    @GameTest(template="empty",batch="instant_eight_chain",timeoutTicks=240)
    public static void entirelyCraftingDependencyTreeFinishesOnStart(GameTestHelper h){ready(h,f->{
        var a=EquivalentMatterGameTests.slots();a[0]=new ItemStack(Items.OAK_LOG);
        f.publish(EquivalentMatterGameTests.craft(h,"oak_planks",a,new ItemStack(Items.OAK_PLANKS,4)));
        a=EquivalentMatterGameTests.slots();a[0]=a[3]=new ItemStack(Items.OAK_PLANKS);
        f.publish(EquivalentMatterGameTests.craft(h,"stick",a,new ItemStack(Items.STICK,4)));f.stock().add(AEItemKey.of(Items.OAK_LOG),2);
        planning(h,f.port(),AEItemKey.of(Items.STICK),"16",false,(player,menu)->{
            h.assertTrue(f.stock().get(AEItemKey.of(Items.OAK_LOG))==2,"Dependency preview consumes nothing");menu.startJob();
            h.assertTrue(f.stock().get(AEItemKey.of(Items.STICK))==16&&f.stock().get(AEItemKey.of(Items.OAK_LOG))==0&&f.stock().get(AEItemKey.of(Items.OAK_PLANKS))==0,"Start completes whole dependency tree");player.discard();h.succeed();
        });
    });}
    @GameTest(template="empty",batch="instant_eight_types",timeoutTicks=140)
    @SuppressWarnings("unchecked")
    public static void stonecuttingSmithingAndContainerRemaindersFinishImmediately(GameTestHelper h){ready(h,f->{
        var recipes=h.getLevel().getRecipeManager();
        var stone=(net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.StonecutterRecipe>)(Object)recipes.byKey(net.minecraft.resources.ResourceLocation.parse("minecraft:stone_bricks_from_stone_stonecutting")).orElseThrow();
        var smith=(net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.SmithingRecipe>)(Object)recipes.byKey(net.minecraft.resources.ResourceLocation.parse("minecraft:netherite_sword_smithing")).orElseThrow();
        f.publish(PatternDetailsHelper.encodeStonecuttingPattern(stone,AEItemKey.of(Items.STONE),AEItemKey.of(Items.STONE_BRICKS),false));
        f.publish(PatternDetailsHelper.encodeSmithingTablePattern(smith,AEItemKey.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),AEItemKey.of(Items.DIAMOND_SWORD),AEItemKey.of(Items.NETHERITE_INGOT),AEItemKey.of(Items.NETHERITE_SWORD),false));
        for(var item:List.of(Items.STONE,Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE,Items.DIAMOND_SWORD,Items.NETHERITE_INGOT))f.stock().add(AEItemKey.of(item),1);
        h.assertTrue(f.order(Items.STONE_BRICKS,1)&&f.order(Items.NETHERITE_SWORD,1),"Actual stonecutting and smithing complete synchronously");
        f.module().patterns.clear();f.publish(EquivalentMatterGameTests.cake(h));
        f.stock().add(AEItemKey.of(Items.MILK_BUCKET),3);f.stock().add(AEItemKey.of(Items.SUGAR),2);f.stock().add(AEItemKey.of(Items.EGG),1);f.stock().add(AEItemKey.of(Items.WHEAT),3);
        h.assertTrue(f.order(Items.CAKE,1)&&f.stock().get(AEItemKey.of(Items.BUCKET))==3,"Real recipe containers preserved");h.succeed();
    });}
    @GameTest(template="empty",batch="instant_eight_infinite",timeoutTicks=240)
    public static void hugeStartFromInfiniteMaterialsRetainsOutputExactly(GameTestHelper h){ready(h,f->{
        f.publish(EquivalentMatterGameTests.gold(h));var input=AEItemKey.of(Items.GOLD_BLOCK);var output=AEItemKey.of(Items.GOLD_INGOT);
        f.stock().set(input,Long.MAX_VALUE);f.refuse()[0]=true;
        planning(h,f.port(),output,"1e40",true,(player,menu)->{
            h.assertTrue(f.port().spatial().equivalentReturns().isEmpty(),"Huge Next only previews");menu.startJob();
            var amount=ExactCount.of(OrderAmount.parse("1e40"));var held=f.port().spatial().equivalentReturns().get(output);
            h.assertTrue(held.compareTo(amount.divideCeiling(9).multiply(9))==0&&f.stock().get(input)==Long.MAX_VALUE,"Huge Start completes exactly");
            var tag=f.port().saveWithoutMetadata(h.getLevel().registryAccess());f.port().loadWithComponents(tag,h.getLevel().registryAccess());
            h.assertTrue(f.port().spatial().equivalentReturns().get(output).compareTo(held)==0,"Overflow persists");player.discard();h.succeed();
        });
    });}
    @GameTest(template="empty",batch="instant_eight_guards",timeoutTicks=140)
    public static void sevenUnitsMissingMaterialsAndBrokenStructureCannotBorrowEffect(GameTestHelper h){ready(h,f->{
        f.publish(EquivalentMatterGameTests.gold(h));var input=AEItemKey.of(Items.GOLD_BLOCK);f.stock().add(input,1);
        h.assertTrue(!f.order(Items.GOLD_INGOT,100)&&f.stock().get(input)==1,"Missing materials commit nothing");
        net.minecraft.core.BlockPos replaced=null;
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){
            var p=f.port().getBlockPos().offset(x,y,z);if(h.getLevel().getBlockState(p).is(AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get()))replaced=p;
        }
        var old=h.getLevel().getBlockState(replaced);h.getLevel().setBlock(replaced,AeUnitRegistration.SPACETIME_PATTERN.block().get().defaultBlockState(),3);
        h.assertTrue(!f.port().spatial().instantReady(true)&&!f.order(Items.GOLD_INGOT,9)&&f.stock().get(input)==1,"Seven assembly units plus one pattern unit do not enable conversion");
        h.getLevel().setBlock(replaced,old,3);h.assertTrue(f.port().spatial().instantReady(true),"Restored eighth assembly unit enables conversion");
        var cell=SpatialStructure.cells().getFirst();h.getLevel().setBlock(f.port().getBlockPos().offset(cell.offset()),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
        h.assertTrue(!f.order(Items.GOLD_INGOT,9)&&f.stock().get(input)==1,"Same-tick structural break prevents deduction");h.succeed();
    });}
    @GameTest(template="empty",batch="instant_eight_exact_mixed",timeoutTicks=140)
    public static void mixedExactOrderWaitsForRealProcessingAndKeepsPauseAndUuid(GameTestHelper h){ready(h,f->{
        var pattern=f.publish(EquivalentMatterGameTests.gold(h));var cpu=EquivalentMatterGameTests.cpu(f);var input=AEItemKey.of(Items.GOLD_BLOCK);var output=AEItemKey.of(Items.GOLD_INGOT);
        var plan=new ExactCraftingPlan(output,ExactCount.of(9),ExactCount.of(64),Map.of(),Map.of(),Map.of(input,ExactCount.ONE),Map.of(pattern,ExactCount.ONE),Map.of(),false);
        h.assertTrue(ExactCpuJob.submit(cpu,f.grid(),plan,IActionSource.empty()).successful(),"Mixed exact order admitted");
        var logic=cpu.craftingLogic;var id=logic.getLastLink().getCraftingID();EquivalentMatter.exactTick(logic);
        h.assertTrue(cpu.isBusy()&&f.stock().get(output)==0,"Unfinished processing intermediate is never fabricated");
        logic.setJobSuspended(true);h.assertTrue(logic.insert(input,1,Actionable.MODULATE)==1,"Actual intermediate enters original CPU");EquivalentMatter.exactTick(logic);
        h.assertTrue(cpu.isBusy()&&logic.getLastLink().getCraftingID().equals(id),"Pause and UUID preserved");logic.setJobSuspended(false);EquivalentMatter.exactTick(logic);
        h.assertTrue(!cpu.isBusy()&&f.stock().get(output)==9&&f.port().spatial().activeCrafts()==0,"Ready crafting step completes immediately under same job");h.succeed();
    });}
    @GameTest(template="empty",batch="instant_eight_time_array_start",timeoutTicks=280)
    public static void actualTimeArrayTerminalStartCompletesTenBillionWithoutCpuReservation(GameTestHelper h){SpatialArrayBatchGameTests.ready(h,f->{
        var output=AEItemKey.of(Items.OAK_PLANKS);var input=AEItemKey.of(Items.OAK_LOG);
        planning(h,f.array(),output,"10000000000",false,(player,menu)->{
            h.assertTrue(f.stored().get(output)==0&&f.stored().get(input)==2_500_000_000L,"Ten billion Next consumes nothing");
            double energy=f.grid().getEnergyService().getStoredPower();menu.startJob();
            h.assertTrue(f.stored().get(output)==10_000_000_000L&&f.stored().get(input)==0,"Start produces ten billion");
            h.assertTrue(f.array().craftingCpu().tasks().isEmpty()&&f.spatial().spatial().activeCrafts()==0&&f.grid().getEnergyService().getStoredPower()==energy,"No CPU task or extra energy");player.discard();h.succeed();
        });
    });}
    @GameTest(template="empty",batch="instant_eight_time_array_infinite",timeoutTicks=280)
    public static void liveInfiniteTimeArrayStartCompletesBeyondLongAndPreservesOverflow(GameTestHelper h){SpatialArrayBatchGameTests.ready(h,f->{
        var output=AEItemKey.of(Items.OAK_PLANKS);f.live()[0]=true;
        planning(h,f.array(),output,"1e40",false,(player,menu)->{
            h.assertTrue(f.stored().get(output)==0&&f.spatial().spatial().equivalentReturns().isEmpty(),"Infinite Next previews only");menu.startJob();
            var total=ExactCount.of(f.stored().get(output)).add(f.spatial().spatial().equivalentReturns().getOrDefault(output,ExactCount.ZERO));
            h.assertTrue(total.compareTo(ExactCount.of(OrderAmount.parse("1e40")))==0&&f.array().craftingCpu().tasks().isEmpty(),"Infinite Start preserves all outputs");player.discard();h.succeed();
        });
    });}
    @GameTest(template="empty",batch="instant_start_guards",timeoutTicks=260)
    public static void changedMaterialsAndStructureRejectStartAndClosedPlanCannotCommit(GameTestHelper h){ready(h,f->{
        f.publish(EquivalentMatterGameTests.gold(h));var input=AEItemKey.of(Items.GOLD_BLOCK);var output=AEItemKey.of(Items.GOLD_INGOT);f.stock().add(input,2);
        planning(h,f.port(),output,"10",false,(player,menu)->{
            f.stock().set(input,1);menu.startJob();h.assertTrue(player.containerMenu==menu&&f.stock().get(input)==1&&f.stock().get(output)==0,"Missing materials after preview deduct nothing");
            f.stock().set(input,2);var pos=f.port().getBlockPos().offset(SpatialStructure.cells().getFirst().offset());var old=h.getLevel().getBlockState(pos);
            h.getLevel().setBlock(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);menu.startJob();
            h.assertTrue(f.stock().get(input)==2&&f.stock().get(output)==0,"Broken structure rejects stale preview");h.getLevel().setBlock(pos,old,3);
            player.closeContainer();menu.startJob();h.assertTrue(f.stock().get(input)==2&&f.stock().get(output)==0,"Closed preview cannot commit");player.discard();h.succeed();
        });
    });}
    private static void planning(GameTestHelper h,AccessPortBlockEntity port,AEKey output,String expression,boolean autoStart,java.util.function.BiConsumer<net.minecraft.server.level.ServerPlayer,appeng.menu.me.crafting.CraftConfirmMenu> done){
        var pos=port.getBlockPos().offset(5,0,0);h.getLevel().setBlock(pos,appeng.core.definitions.AEBlocks.INTERFACE.block().defaultBlockState(),3);
        h.runAfterDelay(5,()->{
            var target=(appeng.blockentity.misc.InterfaceBlockEntity)h.getLevel().getBlockEntity(pos);
            appeng.api.networking.GridHelper.createConnection(port.getActionableNode(),target.getActionableNode());
            h.runAfterDelay(35,()->{
                var player=GameTestPlayers.create(h);player.setPos(pos.getCenter());
                appeng.menu.me.crafting.CraftAmountMenu.open(player,appeng.menu.locator.MenuLocators.forBlockEntity(target),output,1);
                var amount=(appeng.menu.me.crafting.CraftAmountMenu)player.containerMenu;
                if(expression.equals("10")||expression.equals("16"))amount.confirm(Integer.parseInt(expression),false,autoStart);
                else OrderAmountNetwork.handle(player,new OrderAmountNetwork.Request(amount.containerId,expression,false,autoStart));
                h.assertTrue(player.containerMenu instanceof appeng.menu.me.crafting.CraftConfirmMenu,"Next opens real planning menu");
                waitPlan(h,player,(appeng.menu.me.crafting.CraftConfirmMenu)player.containerMenu,done);
            });
        });
    }
    private static void waitPlan(GameTestHelper h,net.minecraft.server.level.ServerPlayer player,appeng.menu.me.crafting.CraftConfirmMenu menu,java.util.function.BiConsumer<net.minecraft.server.level.ServerPlayer,appeng.menu.me.crafting.CraftConfirmMenu> done){
        menu.broadcastChanges();
        if(menu.getPlan() instanceof ExactPlanSummary summary){
            h.assertTrue(summary.instantCompletion()&&!menu.isAutoStart()&&player.containerMenu==menu,"Instant preview explicitly waits for Start: instant="+summary.instantCompletion()+" auto="+menu.isAutoStart()+" current="+(player.containerMenu==menu));
            var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{summary.writeExact(buf);buf.readVarLong();h.assertTrue(ExactPlanSummary.readExact(buf).instantCompletion(),"Client receives instant Start eligibility");}finally{buf.release();}
            done.accept(player,menu);
        }else{h.assertTrue(menu.isValidMenu(),"Planning remains valid");h.runAfterDelay(1,()->waitPlan(h,player,menu,done));}
    }

}
