package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.*;
import appeng.api.config.*;
import appeng.api.parts.*;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.*;
import appeng.blockentity.storage.DriveBlockEntity;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.dimension.*;
import org.ae2ts.ae2ts.dimension.portal.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.storage.TimeStorageCellInventory;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.lens.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CollapseInterfaceTimeGameTests {
    private static final BlockPos LIGHT=new BlockPos(0,2,4), CABLE=LIGHT.east(), BLOCK=CABLE.east(), DRIVE=CABLE.above();
    private static final long[] FEES={512_000,2_048_000,65_536_000};
    private record Fixture(TimeTechInterfaceHost host,DriveBlockEntity drive,TimeStorageCellInventory cell) {}
    private static void force(ServerLevel l,BlockPos p){var c=new net.minecraft.world.level.ChunkPos(p);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)l.setChunkForced(c.x+x,c.z+z,true);}
    private static void mount(ServerLevel l,BlockPos p,boolean mirror){
        l.setBlock(p.east(),org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        l.setBlock(p,(mirror?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,true).setValue(GravitationalLensBlock.FACING,Direction.SOUTH),3);
    }
    private static void clear(ServerLevel l) {
        for(var p:List.of(BLOCK,DRIVE,CABLE,LIGHT,new BlockPos(0,2,-10)))l.removeBlock(p,false);
    }
    private static Fixture setup(ServerLevel l,int variant) {
        clear(l);
        PartHelper.setPart(l,LIGHT,null,null,(IPartItem<?>)ModItem.OPTICAL_FIBER.get());
        PartHelper.setPart(l,CABLE,null,null,(IPartItem<?>)ModItem.OPTICAL_FIBER.get());
        int tier=variant%3;
        TimeTechInterfaceHost host;
        if(variant<3){
            var b=List.of(TimeTechInterfaceRegistration.TIME_BLOCK.get(),TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(),TimeTechInterfaceRegistration.SURPASS_BLOCK.get()).get(tier);
            l.setBlock(BLOCK,b.defaultBlockState(),3);host=(TimeTechInterfaceHost)l.getBlockEntity(BLOCK);
        }else{
            var item=List.of(TimeTechInterfaceRegistration.TIME_PART.get(),TimeTechInterfaceRegistration.CATCHUP_PART.get(),TimeTechInterfaceRegistration.SURPASS_PART.get()).get(tier);
            var part=PartHelper.setPart(l,CABLE,Direction.EAST,null,item);host=part;
            for(boolean out:new boolean[]{false,true})while(part.resourceMode(out)!=org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT)part.cycleMode(out);
        }
        l.setBlock(DRIVE,AEBlocks.DRIVE.block().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,Direction.SOUTH),3);
        var drive=(DriveBlockEntity)l.getBlockEntity(DRIVE);
        var stack=ModItem.TIME_STORAGE_CELL_16M.toStack();drive.getInternalInventory().setItemDirect(0,stack);
        return new Fixture(host,drive,(TimeStorageCellInventory)appeng.api.storage.StorageCells.getCellInventory(stack,null));
    }
    private static void flush(TimeTechInterfaceHost host){
        if(host instanceof TimeTechInterfaceBlockEntity block)block.returnItemsToNetwork();
        else ((TimeTechInterfacePart)host).returnItemsToNetwork();
    }
    private static long stored(Fixture f){return f.cell().amountMilliBuckets().longValueExact();}
    @GameTest(template="empty",batch="collapseInterfaceTime",timeoutTicks=1600)
    public static void sixFormsNativeTicksExactRatesFullStorageDarkAndRecovery(GameTestHelper h){
        var l=h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY);
        force(l,BlockPos.ZERO);
        force(l,new BlockPos(0,2,-50));
        for(var p:BlockPos.betweenClosed(new BlockPos(-2,0,-51),new BlockPos(5,5,10)))l.removeBlock(p,false);
        // Genuine daylight lens -> formed external sphere -> imported optical beam.
        var outer=h.getLevel();outer.setDayTime(6000);outer.updateSkyBrightness();
        outer.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false,outer.getServer());
        var center=h.absolutePos(new BlockPos(400,240,0));force(outer,center);
        var mirror=center.north(7);var source=mirror.above(2);
        mount(outer,source,false);mount(outer,mirror,true);
        outer.setBlock(center,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState(),3);
        var field=(TimeCollapsePortalBlockEntity)outer.getBlockEntity(center);var tag=field.saveWithoutMetadata(outer.registryAccess());tag.putInt("FormationTicks",160);field.loadWithComponents(tag,outer.registryAccess());
        h.onEachTick(()->{
            outer.setDayTime(6000);outer.updateSkyBrightness();
            if(outer.getBlockEntity(source) instanceof LensBlockEntity be)LensBlockEntity.tick(outer,source,outer.getBlockState(source),be);
            if(outer.getBlockEntity(mirror) instanceof LensBlockEntity be)LensBlockEntity.tick(outer,mirror,outer.getBlockState(mirror),be);
            CollapseLight.field(outer,center,true);CollapseLight.lens(outer,source,true);CollapseLight.lens(outer,mirror,true);
        });
        h.runAfterDelay(30,()->{
            h.assertTrue(field.isFormed()&&LensBeam.emitted(outer,source,Direction.DOWN)>0&&LensBeam.emitted(outer,mirror,Direction.SOUTH)>0,
                    "Fixture light source: formed="+field.isFormed()+" source="+LensBeam.emitted(outer,source,Direction.DOWN)+" mirror="+LensBeam.emitted(outer,mirror,Direction.SOUTH)+" state="+outer.getBlockState(source)+" day="+outer.isDay()+" excited="+field.isExcited());
        });
        runVariant(h,l,0,()->{
            outer.removeBlock(center,false);outer.removeBlock(source,false);outer.removeBlock(mirror,false);clear(l);h.succeed();
        });
    }
    private static void runVariant(GameTestHelper h,ServerLevel l,int variant,Runnable done){
        var f=setup(l,variant);long fee=FEES[variant%3];
        h.runAfterDelay(100,()->{
            h.assertTrue(f.host().getMainNode().isActive()&&f.drive().getMainNode().isActive(),"Real optically powered host and drive: "+variant+" rays="+CollapseLight.rays(l)+" host="+f.host().getMainNode().isActive()+" drive="+f.drive().getMainNode().isActive());
            h.assertTrue(f.host().timeLogic().getConfig().isEmpty(),"No time stocking filter required");
            long before=stored(f),start=l.getGameTime();
            flush(f.host());flush(f.host());long afterFirst=stored(f);flush(f.host());
            h.assertTrue(stored(f)==afterFirst&&afterFirst-before<=fee,"Same tick repeats never multiply production: "+variant);
            h.runAfterDelay(10,()->{
                long elapsed=l.getGameTime()-start;
                h.assertTrue(stored(f)-afterFirst==fee*elapsed,"Native block/part every tick exact B rate: "+variant+" delta="+(stored(f)-afterFirst)+" ticks="+elapsed);
                // A save/read cycle of the live host must not mint an extra same-tick batch.
                flush(f.host());
                var state=new net.minecraft.nbt.CompoundTag();
                if(f.host() instanceof TimeTechInterfaceBlockEntity block){state=block.saveWithoutMetadata(l.registryAccess());block.loadWithComponents(state,l.registryAccess());}
                else {var part=(TimeTechInterfacePart)f.host();part.writeToNBT(state,l.registryAccess());part.readFromNBT(state,l.registryAccess());}
                long saved=stored(f);flush(f.host());flush(f.host());
                h.assertTrue(stored(f)==saved,"NBT reload retains transient same-tick guard: "+variant);
                h.runAfterDelay(2,()->testFullAndDark(h,l,variant,f,fee,done));
            });
        });
    }
    private static void testFullAndDark(GameTestHelper h,ServerLevel l,int variant,Fixture f,long fee,Runnable done){
        var cell=f.cell();cell.insert(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,IActionSource.empty());
        cell.extract(TimeKey.INSTANCE,123,Actionable.MODULATE,IActionSource.empty());
        h.runAfterDelay(2,()->{
            h.assertTrue(cell.amountMilliBuckets().equals(cell.capacityMilliBuckets()),"Partial real capacity accepts exactly 123 then stays full: "+variant);
            h.assertTrue(f.host().getReturnInventory().isEmpty(),"No rejected generation accumulates in return buffer: "+variant);
            cell.extract(TimeKey.INSTANCE,fee*5,Actionable.MODULATE,IActionSource.empty());long before=stored(f),start=l.getGameTime();
            h.runAfterDelay(1,()->{
                h.assertTrue(stored(f)-before==fee*(l.getGameTime()-start),"Full period never creates deferred bonus: "+variant);
                l.setBlock(new BlockPos(0,2,-10),Blocks.STONE.defaultBlockState(),3);
                long dark=stored(f);
                h.runAfterDelay(12,()->{
                    h.assertTrue(!f.host().getMainNode().isActive()&&stored(f)==dark,"Dark inactive grid earns no time: "+variant);
                    l.removeBlock(new BlockPos(0,2,-10),false);
                    h.runAfterDelay(50,()->{
                        h.assertTrue(f.host().getMainNode().isActive(),"Relight restores host: "+variant);
                        cell.extract(TimeKey.INSTANCE,fee*20,Actionable.MODULATE,IActionSource.empty());long resumed=stored(f),tick=l.getGameTime();
                        h.runAfterDelay(3,()->{
                            h.assertTrue(stored(f)-resumed==fee*(l.getGameTime()-tick),"Relight resumes per tick without offline catch-up: "+variant);
                            clear(l);long removed=stored(f);flush(f.host());
                            h.assertTrue(stored(f)==removed,"Removed host cannot produce: "+variant);
                            if(variant<5)runVariant(h,l,variant+1,done);else done.run();
                        });
                    });
                });
            });
        });
    }
    @GameTest(template="empty",batch="collapseInterfaceOutside",timeoutTicks=150)
    public static void overworldOnlineInterfaceNeverGenerates(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        var stack=ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack();drive.getInternalInventory().setItemDirect(0,stack);
        h.runAfterDelay(80,()->{
            h.assertTrue(host.getMainNode().isActive(),"Outside comparison grid is online");
            var cell=(TimeStorageCellInventory)appeng.api.storage.StorageCells.getCellInventory(stack,null);
            h.assertTrue(cell.amountMilliBuckets().signum()==0,"No generation outside collapse dimension");h.succeed();
        });
    }
}
