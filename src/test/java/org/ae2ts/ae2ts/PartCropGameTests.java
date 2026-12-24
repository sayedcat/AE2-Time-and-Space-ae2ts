package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.core.definitions.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class PartCropGameTests {
    private static final BlockPos POS=new BlockPos(3,4,3);
    private static TimeTechInterfacePart setup(GameTestHelper h,int tier,Direction face,Block plant){
        h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING).set(0,h.getLevel().getServer());
        var power=face==Direction.NORTH?Direction.SOUTH:Direction.NORTH;
        h.setBlock(POS.relative(power),AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(POS.relative(power,2),AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.relative(power,2));
        // AE drives do not connect through their front. Keep the actual storage on the grid in every direction.
        appeng.api.orientation.BlockOrientation.get(power,Direction.UP).setOn(drive);
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        PartHelper.setPart(h.getLevel(),h.absolutePos(POS),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var item=tier==0?TimeTechInterfaceRegistration.TIME_PART.get():tier==1?TimeTechInterfaceRegistration.CATCHUP_PART.get():TimeTechInterfaceRegistration.SURPASS_PART.get();
        TimeTechInterfacePart part=PartHelper.setPart(h.getLevel(),h.absolutePos(POS),face,null,item);
        TimeAttachedProductionGameTests.rejectBoth(part);
        var target=POS.relative(face);
        if(face!=Direction.UP)h.setBlock(target.below(),plant instanceof MushroomBlock?Blocks.MYCELIUM:plant instanceof CropBlock?Blocks.FARMLAND:Blocks.DIRT);
        if(plant==Blocks.SUGAR_CANE)h.setBlock(target.below().east(),Blocks.WATER);
        h.setBlock(target,plant);
        return part;
    }
    private static void cycle(GameTestHelper h,Runnable action){long d=Math.floorMod(-h.getLevel().getGameTime(),10);h.runAfterDelay(d==0?10:d,action);}
    private static long balance(TimeTechInterfacePart p){return TimeAttachedProductionGameTests.balance(p);}
    private static void fund(TimeTechInterfacePart p,long n){TimeAttachedProductionGameTests.fund(p,n);}
    private static long amount(TimeTechInterfacePart p,AEItemKey key){long n=0;for(int i=0;i<9;i++)if(key.equals(p.getReturnInventory().getKey(i)))n+=p.getReturnInventory().getAmount(i);return n;}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void faceUp(GameTestHelper h){paid(h,0,Direction.UP,Blocks.HAY_BLOCK);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void faceDown(GameTestHelper h){paid(h,0,Direction.DOWN,Blocks.HAY_BLOCK);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void faceNorth(GameTestHelper h){paid(h,0,Direction.NORTH,Blocks.HAY_BLOCK);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void faceSouth(GameTestHelper h){paid(h,0,Direction.SOUTH,Blocks.HAY_BLOCK);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void faceWest(GameTestHelper h){paid(h,0,Direction.WEST,Blocks.HAY_BLOCK);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void faceEast(GameTestHelper h){paid(h,0,Direction.EAST,Blocks.HAY_BLOCK);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void wheat(GameTestHelper h){paid(h,0,Direction.EAST,Blocks.WHEAT);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void oak(GameTestHelper h){paid(h,0,Direction.EAST,Blocks.OAK_SAPLING);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void mushroom(GameTestHelper h){paid(h,0,Direction.EAST,Blocks.RED_MUSHROOM);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void itemMushroomTag(GameTestHelper h){paid(h,0,Direction.EAST,Blocks.DEAD_BUSH);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void cropsTag(GameTestHelper h){paid(h,0,Direction.EAST,Blocks.SUGAR_CANE);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void catchup(GameTestHelper h){paid(h,1,Direction.EAST,Blocks.OAK_SAPLING);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void surpass(GameTestHelper h){paid(h,2,Direction.EAST,Blocks.OAK_SAPLING);}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void menril(GameTestHelper h){optional(h,"integrateddynamics:menril_sapling");}
    @GameTest(template="part_crop_empty",timeoutTicks=220) public static void mendosteen(GameTestHelper h){optional(h,"ars_nouveau:green_archwood_sapling");}
    private static void optional(GameTestHelper h,String id){var key=ResourceLocation.parse(id);if(!BuiltInRegistries.BLOCK.containsKey(key)){h.succeed();return;}paid(h,0,Direction.EAST,BuiltInRegistries.BLOCK.get(key));}
    private static void paid(GameTestHelper h,int tier,Direction face,Block plant){
        var part=setup(h,tier,face,plant);var pos=h.absolutePos(POS.relative(face));
        long cost=tier==0?30_000:tier==1?300_000:1_000_000,yield=tier==0?1000:tier==1?100_000:5_000_000;
        // Another adjacent plant must not be targeted without a mounted part on its face.
        var other=POS.relative(face==Direction.WEST?Direction.EAST:Direction.WEST);
        h.setBlock(other,Blocks.HAY_BLOCK);
        h.runAtTickTime(80,()->{
            var expected=TimeCropProduction.products(h.getLevel(),pos,h.getLevel().getBlockState(pos));
            h.assertTrue(!expected.isEmpty()&&part.attachedProduction().hasTarget(),"Recognized mounted target wakes production");
            fund(part,cost-1);
            cycle(h,()->{
                part.attachedProduction().tick();
                h.assertTrue(balance(part)==cost-1&&part.getReturnInventory().isEmpty()&&!TimeCropProduction.frozen(h.getLevel(),pos),"Short one mB: no payment, product or freeze; balance="+balance(part)+" active="+part.getMainNode().isActive()+" buffer="+part.getReturnInventory().isEmpty()+" target="+h.getLevel().getBlockState(pos)+" face="+part.getSide());
                for(int i=0;i<9;i++)part.getReturnInventory().setStack(i,new GenericStack(AEItemKey.of(Items.COBBLESTONE),Integer.MAX_VALUE));
                fund(part,1);
                h.runAfterDelay(10,()->{
                    part.attachedProduction().tick();
                    h.assertTrue(balance(part)==cost&&!TimeCropProduction.frozen(h.getLevel(),pos),"Full buffer: no payment or freeze");
                    part.getReturnInventory().clear();
                    h.runAfterDelay(10,()->{
                        part.attachedProduction().tick();part.cropProduction().tick();part.attachedProduction().tick();
                        h.assertTrue(balance(part)==0,"One exact tier payment");
                        for(var key:expected)h.assertTrue(amount(part,key)==yield,"Each actual product exactly tier yield: "+key);
                        h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos)&&!TimeCropProduction.frozen(h.getLevel(),h.absolutePos(other)),"Only the mounted face freezes, all six faces supported");
                        var state=h.getLevel().getBlockState(pos);
                        if(plant instanceof SaplingBlock sapling)sapling.advanceTree(h.getLevel(),pos,state,h.getLevel().random);
                        if(plant instanceof MushroomBlock mushroom)h.assertTrue(!mushroom.growMushroom(h.getLevel(),pos,state,h.getLevel().random),"Huge mushroom growth blocked");
                        if(plant instanceof CropBlock crop)crop.growCrops(h.getLevel(),pos,state);
                        h.assertTrue(h.getLevel().getBlockState(pos).equals(state),"Native growth blocked in paid interval");
                        var tag=new CompoundTag();part.writeToNBT(tag,h.getLevel().registryAccess());part.getReturnInventory().clear();part.readFromNBT(tag,h.getLevel().registryAccess());
                        for(var key:expected)h.assertTrue(amount(part,key)==yield,"Real part NBT retains every product");
                        h.runAfterDelay(10,()->{h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"Unfunded interval releases plant");h.succeed();});
                    });
                });
            });
        });
    }
    @GameTest(template="part_crop_empty",timeoutTicks=220)
    public static void sleepingTargetChangeRealReturnAndOffline(GameTestHelper h){
        var part=setup(h,1,Direction.EAST,Blocks.STONE);var pos=h.absolutePos(POS.east());
        h.runAtTickTime(80,()->{
            var grid=part.timeLogic().grid();var source=part.timeLogic().source();var received=new KeyCounter();
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Partial crop network");}
                public void getAvailableStacks(KeyCounter out){out.addAll(received);}
                public long insert(AEKey key,long n,Actionable action,appeng.api.networking.security.IActionSource s){
                    if(!AEItemKey.of(Items.POTATO).equals(key)&&!AEItemKey.of(Items.POISONOUS_POTATO).equals(key))return 0;
                    long accepted=Math.min(n,37-received.get(key));if(action==Actionable.MODULATE)received.add(key,accepted);return accepted;
                }
            }));
            fund(part,300_000);h.runAfterDelay(3,()->{
                h.setBlock(POS.east().below(),Blocks.FARMLAND);h.setBlock(POS.east(),Blocks.POTATOES);
                cycle(h,()->{
                    // No manual production call: neighbour change must wake the real grid ticker.
                    part.returnItemsToNetwork();
                    for(var item:List.of(Items.POTATO,Items.POISONOUS_POTATO)){
                        var key=AEItemKey.of(item);h.assertTrue(received.get(key)==37&&amount(part,key)==100_000-37,"Partial network accepts actual output, all remainder retained");
                    }
                    h.assertTrue(balance(part)==0&&TimeCropProduction.frozen(h.getLevel(),pos),"New target wakes sleeping part and pays one batch");
                    h.setBlock(POS.east(),Blocks.CARROTS);
                    h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"Target replacement invalidates lease immediately");
                    h.setBlock(POS.east(),Blocks.POTATOES);part.getReturnInventory().clear();fund(part,600_000);
                    h.runAfterDelay(10,()->{
                        h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"Replacement can produce next interval");
                        h.setBlock(POS.north(),Blocks.AIR);h.setBlock(POS.north(2),Blocks.AIR);
                        h.runAfterDelay(3,()->{
                            h.assertTrue(!part.getMainNode().isActive()&&!TimeCropProduction.frozen(h.getLevel(),pos),"Offline part releases paid crop immediately");
                            var state=h.getLevel().getBlockState(pos);((CropBlock)state.getBlock()).growCrops(h.getLevel(),pos,state);
                            h.assertTrue(!h.getLevel().getBlockState(pos).equals(state),"Native growth actually resumes offline");h.succeed();
                        });
                    });
                });
            });
        });
    }
    @GameTest(template="part_crop_empty",timeoutTicks=220)
    public static void infinityPartialAcceptanceAndFullRelease(GameTestHelper h){
        var part=setup(h,2,Direction.EAST,Blocks.OAK_SAPLING);var pos=h.absolutePos(POS.east());part.setInfinityMode(true);
        var received=new KeyCounter();
        h.runAtTickTime(80,()->{
            var expected=TimeCropProduction.products(h.getLevel(),pos,h.getLevel().getBlockState(pos));
            part.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Partial infinity tree");}
                public void getAvailableStacks(KeyCounter out){out.addAll(received);}
                public long insert(AEKey key,long n,Actionable action,appeng.api.networking.security.IActionSource s){
                    if(!expected.contains(key))return 0;long accepted=Math.min(n,50-received.get(key));accepted=Math.min(accepted,25);if(action==Actionable.MODULATE)received.add(key,accepted);return accepted;
                }
            }));
            long time=TimeInfinityOreProduction.TIME_THRESHOLD_MB+1;fund(part,time);
            cycle(h,()->{
                part.attachedProduction().tick();
                for(var key:expected)h.assertTrue(received.get(key)==25,"Each actual tree product partially accepted once");
                h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos)&&balance(part)==time&&part.getReturnInventory().isEmpty(),"Partial acceptance freezes without fee, debt or finite buffers");
                h.runAfterDelay(20,()->{
                    for(var key:expected)h.assertTrue(received.get(key)==50,"Each product saturates sink without overflow");
                    h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"Full sink releases tree");
                    received.clear();h.runAfterDelay(10,()->{
                        h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"New sink space renews tree lease");
                        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.north(2));drive.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);
                        h.runAfterDelay(2,()->{h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"Lost infinity threshold immediately releases tree");h.succeed();});
                    });
                });
            });
        });
    }
    @GameTest(template="part_crop_empty",timeoutTicks=220)
    public static void infinityThresholdLongCountsAndRelease(GameTestHelper h){
        var part=setup(h,2,Direction.DOWN,Blocks.HAY_BLOCK);part.setInfinityMode(true);
        // A solid tagged plant above a complete column must suppress dimension-ore fallback.
        var pos=h.absolutePos(POS.below());for(int y=pos.getY()-1;y>=h.getLevel().getMinBuildHeight();y--)h.getLevel().setBlock(pos.atY(y),Blocks.STONE.defaultBlockState(),2);
        var counts=new KeyCounter();
        h.runAtTickTime(80,()->{
            part.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Mounted crop output");}
                public void getAvailableStacks(KeyCounter out){out.addAll(counts);}
                public long insert(AEKey key,long n,Actionable action,appeng.api.networking.security.IActionSource source){if(!(key instanceof AEItemKey))return 0;long accepted=Math.min(n,Long.MAX_VALUE-counts.get(key));if(action==Actionable.MODULATE)counts.add(key,accepted);return accepted;}
            }));
            long threshold=TimeInfinityOreProduction.TIME_THRESHOLD_MB;fund(part,threshold);
            cycle(h,()->{
                part.attachedProduction().tick();part.infinityProduction().tick();
                h.assertTrue(counts.isEmpty()&&balance(part)==threshold&&!TimeCropProduction.frozen(h.getLevel(),pos),"Strict threshold has no finite fallback or charge");fund(part,1);
                h.runAfterDelay(10,()->{
                    part.attachedProduction().tick();part.infinityProduction().tick();
                    var hay=AEItemKey.of(Items.HAY_BLOCK);
                    h.assertTrue(counts.size()==1&&counts.get(hay)==Long.MAX_VALUE&&balance(part)==threshold+1&&part.getReturnInventory().isEmpty(),"Long MAX hay only; no ore fallback, fee or finite buffer");
                    h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"Accepted infinity output freezes");
                    h.runAfterDelay(10,()->{
                        h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"Full network releases growth");
                        counts.set(hay,0);h.runAfterDelay(10,()->{
                            h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"New room renews lease");part.setInfinityMode(false);
                            h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"Mode change immediately releases old lease");
                            counts.set(hay,0);part.setInfinityMode(true);h.runAfterDelay(10,()->{
                                h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"Renew for removal check");
                                PartHelper.getPartHost(h.getLevel(),h.absolutePos(POS)).removePartFromSide(Direction.DOWN);
                                h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"Removed part cannot hold lease");h.succeed();
                            });
                        });
                    });
                });
            });
        });
    }
}
