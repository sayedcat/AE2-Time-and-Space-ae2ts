package org.ae2ts.ae2ts;

import static org.ae2ts.ae2ts.LargeDropGameTests.*;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessing;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.*;

/** Loaded only by the isolated server with Create installed. Run the same entry points as AirCurrent. */
@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LargeDropCreateGameTests {
    private static void process(GameTestHelper h,ItemEntity input,FanProcessingType fan) {
        h.assertTrue(FanProcessing.canProcess(input,fan),"Create must accept "+input.getItem());
        for(int i=0;i<2000;i++) {
            var original=input.getItem().getItem();
            boolean produced=FanProcessing.applyProcessing(input,fan);
            if(produced || input.isRemoved() || !input.getItem().is(original))return;
            input.tickCount++;
            input.tick();
            h.assertTrue(input.isAlive(),"The reserve expired while the fan was processing");
        }
        h.fail("Fan did not complete "+input.getItem());
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void encasedFanAirCurrentCollectsRemainders(GameTestHelper h) {
        var level=h.getLevel();
        var source=h.absolutePos(new BlockPos(1,55,1));
        var p=source.east(2);
        var fanBlock=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:encased_fan"));
        level.setBlock(source,fanBlock.defaultBlockState().setValue(
                net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,net.minecraft.core.Direction.EAST),3);
        level.setBlock(source.east(),net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState(),3);
        level.setBlock(p.east(),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
        var fan=(com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity)level.getBlockEntity(source);
        fan.setSpeed(256);
        if(fan.getAirFlowDirection()!=fan.getAirflowOriginSide())fan.setSpeed(-256);
        var flow=fan.getAirCurrent();
        flow.rebuild();
        h.assertTrue(flow.getTypeAt(1.5f)==AllFanProcessingTypes.BLASTING,"Lava creates a real blasting air current");
        for(int left=321;left>0;left-=64)drop(h,p,Items.RAW_IRON,Math.min(left,64));
        var first=near(h,p).getFirst();first.tickCount=40;first.tick();
        h.assertTrue(count(first)==321 && near(h,p).size()==1,"Start with a naturally merged pile");
        for(int t=0;t<2200;t++){
            if(t%5==0)flow.findEntities();
            flow.tick();
            for(var e:near(h,p))if(e.isAlive()){e.tickCount++;e.tick();}
            long input=total(h,p,Items.RAW_IRON),result=total(h,p,Items.IRON_INGOT);
            h.assertTrue(input+result==321,"Fan lost or duplicated material at tick "+t+" raw="+input+" ingots="+result);
            if(result==321){
                System.out.println("AE2TS real fan current 321 raw iron -> 321 ingots, ticks="+(t+1));
                clean(h,p);
                for(int x=0;x<4;x++)level.removeBlock(source.east(x),false);
                h.succeed();
                return;
            }
        }
        h.fail("Fan did not finish, raw="+total(h,p,Items.RAW_IRON));
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void createFanSmeltsEntirePile(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,40,1));
        for (int amount:new int[]{255,256,257,320,321,1025}) {
            if(amount>256)drop(h,p,Items.RAW_IRON,amount);
            else for(int n=amount;n>0;n-=64)drop(h,p,Items.RAW_IRON,Math.min(n,64));
            long processed=0;
            while(processed<amount) {
                var input=near(h,p).stream().filter(e->e.getItem().is(Items.RAW_IRON)).findFirst().orElseThrow();
                int visible=input.getItem().getCount();
                process(h,input,AllFanProcessingTypes.BLASTING);
                processed+=visible;
                h.assertTrue(total(h,p,Items.IRON_INGOT)==processed && total(h,p,Items.RAW_IRON)==amount-processed,
                        "Blasting input="+amount+" processed="+processed+" ingots="+total(h,p,Items.IRON_INGOT)+" raw="+total(h,p,Items.RAW_IRON));
            }
            clean(h,p);
        }
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void createFanWashingYieldsAndByproducts(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,42,1));
        var crushed=BuiltInRegistries.ITEM.get(ResourceLocation.parse("create:crushed_raw_iron"));
        drop(h,p,crushed,321);
        int processed=0;
        while(processed<321) {
            var input=near(h,p).stream().filter(e->e.getItem().is(crushed)).findFirst().orElseThrow();
            processed+=input.getItem().getCount();
            process(h,input,AllFanProcessingTypes.SPLASHING);
            long dust=total(h,p,Items.REDSTONE);
            h.assertTrue(total(h,p,crushed)==321-processed && total(h,p,Items.IRON_NUGGET)==9L*processed
                    && dust>=0 && dust<=processed,"Create washing must roll per input and deliver 9 nuggets each");
        }
        System.out.println("AE2TS Create washing 321 -> "+total(h,p,Items.IRON_NUGGET)+" iron nuggets + "+total(h,p,Items.REDSTONE)+" redstone");
        clean(h,p);h.succeed();
    }

    @GameTest(template="empty")
    public static void onlyActiveBulkProcessingPausesAge(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,46,1));
        var e=drop(h,p,Items.RAW_IRON,321);
        e.tick();e.tick();
        int age=e.getAge();
        for(int i=0;i<20;i++) {
            FanProcessing.applyProcessing(e,AllFanProcessingTypes.BLASTING);
            FanProcessing.applyProcessing(e,AllFanProcessingTypes.BLASTING);
            e.tick();
        }
        h.assertTrue(e.getAge()==age,"Multiple fans must not rewind age");
        e.tick();
        h.assertTrue(e.getAge()==age+1,"Ordinary aging resumes without an active fan");
        e.lifespan=e.getAge()+1;
        e.tick();
        h.assertTrue(e.isRemoved(),"Idle drops still expire");
        e=drop(h,p,Items.RAW_IRON,64);
        FanProcessing.applyProcessing(e,AllFanProcessingTypes.BLASTING);
        e.tick();
        h.assertTrue(e.getAge()==1,"Ordinary stacks have unmodified age");
        clean(h,p);h.succeed();
    }

    @GameTest(template="empty")
    public static void createBasinIntake(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,48,1));
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:basin"));
        h.getLevel().setBlock(p,block.defaultBlockState(),3);
        var basin=(com.simibubi.create.content.processing.basin.BasinBlockEntity)h.getLevel().getBlockEntity(p);
        var e=drop(h,p,Items.COBBLESTONE,320);
        block.updateEntityAfterFallOn(h.getLevel(),e);
        h.assertTrue(!e.isRemoved() && count(e)==256 && basin.inputInventory.getStackInSlot(0).getCount()==64,
                "A basin can only take one stack, remaining="+count(e)+" removed="+e.isRemoved());
        e.tick();
        h.assertTrue(total(h,p,Items.COBBLESTONE)==256 && near(h,p).size()==4,"Remainder unpacked");
        clean(h,p);h.succeed();
    }

    @GameTest(template="empty")
    public static void createEmptyOutputAndJoinVeto(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,44,1));
        var entity=drop(h,p,Items.STICK,512);
        process(h,entity,AllFanProcessingTypes.BLASTING);
        h.assertTrue(entity.isRemoved() && total(h,p,Items.STICK)==448,"An empty fan result consumes exactly one window");
        clean(h,p);
        var input=drop(h,p,Items.RAW_IRON,321);
        java.util.function.Consumer<EntityJoinLevelEvent> veto=event->{
            if(event.getEntity() instanceof ItemEntity e && e.getItem().is(Items.RAW_IRON) && e.blockPosition().equals(p))event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(veto);
        try {
            for(int i=0;i<900;i++) FanProcessing.applyProcessing(input,AllFanProcessingTypes.BLASTING);
            h.assertTrue(count(input)==321 && total(h,p,Items.IRON_INGOT)==0,"No material lost on rejected join");
        } finally {NeoForge.EVENT_BUS.unregister(veto);}
        process(h,input,AllFanProcessingTypes.BLASTING);
        h.assertTrue(total(h,p,Items.RAW_IRON)==257 && total(h,p,Items.IRON_INGOT)==64,"Retry without duplicate output");
        clean(h,p);h.succeed();
    }
}
