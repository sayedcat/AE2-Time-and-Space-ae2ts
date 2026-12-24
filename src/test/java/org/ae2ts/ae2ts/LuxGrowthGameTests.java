package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.ids.AETags;
import appeng.core.definitions.AEBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.crystal.LuxCrystalGrowthRegistration;
import org.ae2ts.ae2ts.motherrock.LuxMotherRockBlock;
import org.ae2ts.ae2ts.motherrock.LuxMotherRockRegistration;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LuxGrowthGameTests {
    private static final BlockPos POS = new BlockPos(6, 4, 6);
    private static void setup(GameTestHelper h) {
        h.getLevel().setDayTime(18000);
        h.getLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, h.getLevel().getServer());
        h.getLevel().getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, h.getLevel().getServer());
    }
    private static class Rolls extends LegacyRandomSource {
        private final int[] values;
        private int index;
        Rolls(int... values) { super(1); this.values=values; }
        @Override public int nextInt(int bound) {
            if (index >= values.length) throw new AssertionError("Unexpected random roll " + bound);
            return values[index++];
        }
    }
    private static void tick(GameTestHelper h, int... values) {
        h.getBlockState(POS).randomTick(h.getLevel(), h.absolutePos(POS), new Rolls(values));
    }
    private static void clearFaces(GameTestHelper h) {
        for (var d : Direction.values()) h.setBlock(POS.relative(d), Blocks.AIR);
    }

    @GameTest(template="lux_growth_empty", timeoutTicks=100)
    public static void growthFacesWaterAndAeDecay(GameTestHelper h) {
        setup(h);
        h.setBlock(POS.offset(0,3,0), Blocks.SEA_LANTERN);
        h.runAtTickTime(10, () -> {
            var mothers=LuxMotherRockRegistration.ALL;
            for (var direction : Direction.values()) for (boolean water : new boolean[]{false,true}) {
                clearFaces(h);
                h.setBlock(POS,mothers.getFirst().block().get());
                if(water) h.setBlock(POS.relative(direction),Blocks.WATER);
                for(var stage:LuxCrystalGrowthRegistration.ALL) {
                    tick(h,0,direction.ordinal());
                    var grown=h.getBlockState(POS.relative(direction));
                    h.assertTrue(grown.is(stage.block().get())
                            && grown.getValue(AmethystClusterBlock.FACING)==direction
                            && grown.getValue(AmethystClusterBlock.WATERLOGGED)==water,"Growth stage, orientation and water");
                    h.assertTrue(h.getBlockState(POS).is(mothers.getFirst().block().get()),"Sparkling never growth-decays");
                }
            }
            for(int i=1;i<4;i++) for(int roll=0;roll<12;roll++) {
                clearFaces(h);h.setBlock(POS,mothers.get(i).block().get());
                tick(h,0,Direction.UP.ordinal(),roll);
                Block next=i<3?mothers.get(i+1).block().get():AEBlocks.QUARTZ_BLOCK.block();
                h.assertTrue(h.getBlockState(POS).is(roll==0?next:mothers.get(i).block().get()),"AE 1/12 decay");
            }
            for(var mother:mothers) {
                h.assertTrue(mother.block().get().defaultBlockState().is(AETags.GROWTH_ACCELERATABLE),"Accelerator tag");
                h.setBlock(POS,mother.block().get());clearFaces(h);
                h.setBlock(POS.above(),Blocks.STONE);
                tick(h,0,Direction.UP.ordinal());
                h.assertTrue(h.getBlockState(POS).is(mother.block().get()),"Failed growth never decays");
                for(int roll=1;roll<5;roll++)tick(h,roll);
            }
            h.succeed();
        });
    }

    @GameTest(template="lux_growth_empty", timeoutTicks=400)
    public static void lightTwelveBlocksGrowthAndThirteenAllowsIt(GameTestHelper h) {
        setup(h);
        // Isolate this light boundary fixture from neighboring tests' completion beacons.
        for(int offset:new int[]{0,20}) for(int x=0;x<=12;x++) for(int y=0;y<=12;y++) for(int z=0;z<=12;z++) {
            if(x==0||y==0||z==0||x==12||y==12||z==12) h.setBlock(x,y,z+offset,Blocks.STONE);
        }
        var thirteen=POS.offset(0,0,20);
        h.setBlock(POS,LuxMotherRockRegistration.FADED.block().get());
        h.setBlock(POS.offset(0,4,0),Blocks.SEA_LANTERN);
        h.setBlock(thirteen,LuxMotherRockRegistration.FADED.block().get());
        h.setBlock(thirteen.above(3),Blocks.SEA_LANTERN);
        // Lighting runs asynchronously; wait for both isolated fixtures to finish propagation.
        h.succeedWhen(()->{
            int light=LuxMotherRockBlock.environmentalLight(h.getLevel(),h.absolutePos(POS));
            h.assertTrue(light==12,"Test light exactly 12, actual="+light);
            int higherLight=LuxMotherRockBlock.environmentalLight(h.getLevel(),h.absolutePos(thirteen));
            h.assertTrue(higherLight==13,"Test light exactly 13, actual="+higherLight);
            tick(h);
            h.assertTrue(h.getBlockState(POS.above()).isAir(),"Light 12 prevents growth without a random roll");
            h.getBlockState(thirteen).randomTick(h.getLevel(),h.absolutePos(thirteen),new Rolls(0,Direction.UP.ordinal(),1));
            h.assertTrue(h.getBlockState(thirteen.above()).is(LuxCrystalGrowthRegistration.BUD.block().get()),"Light 13 allows growth");
        });
    }

    @GameTest(template="lux_growth_empty", timeoutTicks=1250)
    public static void scheduledMinuteCheckDowngradesOnlyBelowEight(GameTestHelper h) {
        setup(h);
        var bright=POS.offset(4,0,0);
        h.setBlock(POS,LuxMotherRockRegistration.SPARKLING.block().get());
        h.setBlock(bright,LuxMotherRockRegistration.SPARKLING.block().get());
        h.setBlock(bright.above(8),Blocks.SEA_LANTERN);
        h.runAtTickTime(10,()->{
            h.assertTrue(LuxMotherRockBlock.environmentalLight(h.getLevel(),h.absolutePos(POS))<8,"Dark fixture");
            h.assertTrue(LuxMotherRockBlock.environmentalLight(h.getLevel(),h.absolutePos(bright))==8,"Boundary fixture exactly 8");
        });
        h.runAtTickTime(1199,()->h.assertTrue(h.getBlockState(POS).is(LuxMotherRockRegistration.SPARKLING.block().get()),"No early downgrade"));
        h.runAtTickTime(1202,()->{
            h.assertTrue(h.getBlockState(POS).is(LuxMotherRockRegistration.FADED.block().get()),"Darkness downgrades after one minute");
            h.assertTrue(h.getBlockState(bright).is(LuxMotherRockRegistration.SPARKLING.block().get()),"Light 8 preserves sparkling");
            h.assertTrue(h.getLevel().getBlockTicks().hasScheduledTick(h.absolutePos(bright),LuxMotherRockRegistration.SPARKLING.block().get()),"Preserved rock schedules another minute");
            h.succeed();
        });
    }

    private static ItemStack tool(GameTestHelper h, boolean silk, int fortune) {
        var stack=new ItemStack(Items.IRON_PICKAXE);
        var registry=h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if(silk) stack.enchant(registry.getOrThrow(Enchantments.SILK_TOUCH),1);
        if(fortune>0) stack.enchant(registry.getOrThrow(Enchantments.FORTUNE),fortune);
        return stack;
    }
    @GameTest(template="lux_growth_empty", timeoutTicks=100)
    public static void harvestDegradesAndFortuneIncreasesCrystalYield(GameTestHelper h) {
        var mothers=LuxMotherRockRegistration.ALL;
        for(int i=0;i<4;i++) for(var pick:List.of(tool(h,false,0),tool(h,true,0),tool(h,false,3))) {
            var state=mothers.get(i).block().get().defaultBlockState();
            var drops=Block.getDrops(state,h.getLevel(),h.absolutePos(POS),null,null,pick);
            var expected=i<3?mothers.get(i+1).item().get():AEBlocks.QUARTZ_BLOCK.asItem();
            h.assertTrue(drops.size()==1&&drops.getFirst().is(expected)&&drops.getFirst().getCount()==1,"Mother always drops one lower tier");
        }
        for(var stage:LuxCrystalGrowthRegistration.ALL) {
            var drops=Block.getDrops(stage.block().get().defaultBlockState(),h.getLevel(),h.absolutePos(POS),null,null,tool(h,true,0));
            h.assertTrue(drops.size()==1&&drops.getFirst().is(stage.item().get())&&drops.getFirst().getCount()==1,"Silk harvests growth stage");
        }
        var cluster=LuxCrystalGrowthRegistration.CLUSTER.block().get().defaultBlockState();
        int normal=0,fortune=0;
        for(int i=0;i<100;i++) for(int f:new int[]{0,3}) {
            var drops=Block.getDrops(cluster,h.getLevel(),h.absolutePos(POS),null,null,tool(h,false,f));
            h.assertTrue(drops.size()==1&&drops.getFirst().is(ModItem.LUX_CRYSTAL.get()),"Cluster yields Lux crystal");
            int count=drops.getFirst().getCount();
            h.assertTrue(count>=4&&count<=4+f,"AE uniform Fortune bounds");
            if(f==0)normal+=count;else fortune+=count;
        }
        h.assertTrue(normal==400&&fortune>normal,"Fortune increases average yield");
        h.succeed();
    }
}
