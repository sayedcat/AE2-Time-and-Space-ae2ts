package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeAttachedProductionGameTests {
    @GameTest(template="empty",timeoutTicks=220)
    public static void condenserInfinityThresholdModesAndRejection(GameTestHelper h){
        var part=setup(h,2,false);rejectBoth(part);part.setInfinityMode(true);
        h.setBlock(TARGET,AEBlocks.CONDENSER.block());
        var condenser=(appeng.blockentity.misc.CondenserBlockEntity)h.getBlockEntity(TARGET);
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        var received=new KeyCounter();boolean[] accepts={true};
        h.runAtTickTime(80,()->{
            var ball=AEItemKey.of(AEItems.MATTER_BALL);var singularity=AEItemKey.of(AEItems.SINGULARITY);
            part.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Infinity condenser output");}
                public void getAvailableStacks(KeyCounter out){out.addAll(received);}
                public long insert(AEKey key,long n,Actionable mode,appeng.api.networking.security.IActionSource source){
                    if(!accepts[0]||!key.equals(ball)&&!key.equals(singularity))return 0;
                    long accepted=Math.min(n,Long.MAX_VALUE-received.get(key));if(mode==Actionable.MODULATE)received.add(key,accepted);return accepted;
                }
            }));
            condenser.getConfigManager().putSetting(appeng.api.config.Settings.CONDENSER_OUTPUT,appeng.api.config.CondenserOutput.MATTER_BALLS);
            long threshold=TimeInfinityOreProduction.TIME_THRESHOLD_MB;fund(part,threshold);
            cycle(h,()->{
                h.assertTrue(received.isEmpty()&&balance(part)==threshold,"Exact threshold produces nothing and charges nothing");fund(part,1);
                cycle(h,()->{
                    h.assertTrue(received.get(ball)==Long.MAX_VALUE&&balance(part)==threshold+1,"Above threshold fills balls without time charge");
                    received.set(ball,7);accepts[0]=false;
                    condenser.getConfigManager().putSetting(appeng.api.config.Settings.CONDENSER_OUTPUT,appeng.api.config.CondenserOutput.SINGULARITY);
                    cycle(h,()->{
                        h.assertTrue(received.get(singularity)==0&&part.getReturnInventory().isEmpty()&&balance(part)==threshold+1,"Rejected output creates no buffers or debt");accepts[0]=true;
                        cycle(h,()->{
                            h.assertTrue(received.get(singularity)==Long.MAX_VALUE&&received.get(ball)==7,"Live mode switch fills only singularities");
                            condenser.getConfigManager().putSetting(appeng.api.config.Settings.CONDENSER_OUTPUT,appeng.api.config.CondenserOutput.TRASH);received.set(singularity,5);
                            cycle(h,()->{h.assertTrue(received.get(singularity)==5&&received.get(ball)==7&&balance(part)==threshold+1,"Trash mode produces nothing and time remains unchanged");h.succeed();});
                        });
                    });
                });
            });
        });
    }
    private static final BlockPos POS = new BlockPos(2,1,1), TARGET = POS.above();
    static TimeTechInterfacePart setup(GameTestHelper h, int tier, boolean itemCell) {
        h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING).set(0,h.getLevel().getServer());
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        PartHelper.setPart(h.getLevel(),h.absolutePos(POS),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var item = tier==0?TimeTechInterfaceRegistration.TIME_PART.get():tier==1?TimeTechInterfaceRegistration.CATCHUP_PART.get():TimeTechInterfaceRegistration.SURPASS_PART.get();
        var part = PartHelper.setPart(h.getLevel(),h.absolutePos(POS),Direction.UP,null,item);
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        var drive = (appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        if(itemCell)drive.getInternalInventory().setItemDirect(1,AEItems.ITEM_CELL_64K.stack());
        return part;
    }
    static SpawnerBlockEntity spawner(GameTestHelper h, EntityType<?> type) {
        h.setBlock(TARGET,Blocks.SPAWNER);
        var be = (SpawnerBlockEntity)h.getBlockEntity(TARGET);
        be.getSpawner().setEntityId(type,h.getLevel(),h.getLevel().random,h.absolutePos(TARGET));
        return be;
    }
    static void cycle(GameTestHelper h, Runnable r) {
        long delay = Math.floorMod(-h.getLevel().getGameTime(),10);
        // Funding can happen after AE already ticked on a boundary. Wait for the next
        // full boundary before asserting, rather than only one tick in that case.
        h.runAfterDelay(1+(delay==0?10:delay),r);
    }
    static appeng.api.storage.MEStorage network(TimeTechInterfacePart part) { return part.timeLogic().grid().getStorageService().getInventory(); }
    static long balance(TimeTechInterfacePart part) { return network(part).extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source()); }
    static void fund(TimeTechInterfacePart part,long amount) { network(part).insert(TimeKey.INSTANCE,amount,Actionable.MODULATE,part.timeLogic().source()); }
    private static long amount(TimeTechInterfacePart part,Item item) {
        long n=0; for(int i=0;i<9;i++)if(AEItemKey.of(item).equals(part.getReturnInventory().getKey(i)))n+=part.getReturnInventory().getAmount(i);return n;
    }
    static void rejectBoth(TimeTechInterfacePart part) {
        for(boolean out:new boolean[]{false,true})while(part.resourceMode(out)!=org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT)part.cycleMode(out);
    }
    @GameTest(template="empty",timeoutTicks=240)
    public static void timeCondenser150B10k(GameTestHelper h) { condenserProduction(h,0,10_000); }
    @GameTest(template="empty",timeoutTicks=240)
    public static void catchupCondenser150B1M(GameTestHelper h) { condenserProduction(h,1,1_000_000); }
    @GameTest(template="empty",timeoutTicks=240)
    public static void surpassCondenser150B100M(GameTestHelper h) { condenserProduction(h,2,100_000_000); }
    private static void condenserProduction(GameTestHelper h,int tier,int yield) {
        var part=setup(h,tier,false);rejectBoth(part);
        h.setBlock(TARGET,AEBlocks.CONDENSER.block());
        var condenser=(appeng.blockentity.misc.CondenserBlockEntity)h.getBlockEntity(TARGET);
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        h.runAtTickTime(80,()->{
            long cost=150_000L;
            fund(part,cost-1);
            condenser.getConfigManager().putSetting(appeng.api.config.Settings.CONDENSER_OUTPUT,appeng.api.config.CondenserOutput.MATTER_BALLS);
            cycle(h,()->{
                h.assertTrue(balance(part)==cost-1&&part.getReturnInventory().isEmpty(),"Cost of 150 B is precise; short 1 mB never charged");
                fund(part,1);
                condenser.getConfigManager().putSetting(appeng.api.config.Settings.CONDENSER_OUTPUT,appeng.api.config.CondenserOutput.TRASH);
                h.runAfterDelay(10,()->{
                    h.assertTrue(balance(part)==cost&&part.getReturnInventory().isEmpty(),"Trash mode neither produces nor charges");
                    condenser.getConfigManager().putSetting(appeng.api.config.Settings.CONDENSER_OUTPUT,appeng.api.config.CondenserOutput.MATTER_BALLS);
                    for(int i=0;i<9;i++)part.getReturnInventory().setStack(i,new GenericStack(AEItemKey.of(Items.COBBLESTONE),Integer.MAX_VALUE));
                    part.getReturnInventory().setStack(0,new GenericStack(AEItemKey.of(AEItems.MATTER_BALL),Integer.MAX_VALUE-yield+1));
                    h.runAfterDelay(10,()->{
                        h.assertTrue(balance(part)==cost,"Space short of full batch by one item refuses charge");
                        part.getReturnInventory().clear();
                        h.runAfterDelay(10,()->{
                            part.attachedProduction().tick();part.attachedProduction().tick();
                            h.assertTrue(balance(part)==0&&amount(part,AEItems.MATTER_BALL.asItem())==yield,"Selected matter balls exactly match tier yield and one 150 B fee");
                            h.assertTrue(condenser.getStoredPower()==0&&condenser.getStorage()==0&&condenser.getInternalInventory().isEmpty(),"Condenser inventory, energy and component not mutated or consumed");
                            condenser.getConfigManager().putSetting(appeng.api.config.Settings.CONDENSER_OUTPUT,appeng.api.config.CondenserOutput.SINGULARITY);
                            fund(part,cost);
                            h.runAfterDelay(10,()->{
                                h.assertTrue(balance(part)==0&&amount(part,AEItems.SINGULARITY.asItem())==yield&&amount(part,AEItems.MATTER_BALL.asItem())==yield,"Mode switch follows live selection, preserves prior products");
                                var drops=new java.util.ArrayList<ItemStack>();part.addPartDrop(drops,true);
                                h.assertTrue(drops.size()==1,"Large batch dismantles into one packed interface");
                                part.getReturnInventory().clear();part.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM,drops.getFirst().getComponents(),null);
                                h.assertTrue(amount(part,AEItems.SINGULARITY.asItem())==yield&&amount(part,AEItems.MATTER_BALL.asItem())==yield,"All paid products survive dismantle import");
                                drive.getInternalInventory().setItemDirect(1,AEItems.ITEM_CELL_1K.stack());part.returnItemsToNetwork();
                                long stored=network(part).extract(AEItemKey.of(AEItems.MATTER_BALL),Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source());
                                long storedSingularity=network(part).extract(AEItemKey.of(AEItems.SINGULARITY),Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source());
                                h.assertTrue(stored+storedSingularity>0&&stored+amount(part,AEItems.MATTER_BALL.asItem())==yield&&storedSingularity+amount(part,AEItems.SINGULARITY.asItem())==yield,"Real finite item cell receives partial output, all rejected paid output retained");
                                h.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=180)
    public static void condenserTargetChangeWakesThenOfflineStops(GameTestHelper h) {
        var part=setup(h,0,false);rejectBoth(part);h.setBlock(TARGET,Blocks.STONE);
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        h.runAtTickTime(80,()->{
            fund(part,300_000L);
            h.runAfterDelay(3,()->{
                h.setBlock(TARGET,AEBlocks.CONDENSER.block());
                var condenser=(appeng.blockentity.misc.CondenserBlockEntity)h.getBlockEntity(TARGET);
                condenser.getConfigManager().putSetting(appeng.api.config.Settings.CONDENSER_OUTPUT,appeng.api.config.CondenserOutput.SINGULARITY);
                cycle(h,()->{
                    h.assertTrue(balance(part)==150_000L&&amount(part,AEItems.SINGULARITY.asItem())==10_000,"New condenser wakes sleeping double-reject interface");
                    h.setBlock(TARGET,Blocks.STONE);
                    h.runAfterDelay(12,()->{
                        h.assertTrue(balance(part)==150_000L&&amount(part,AEItems.SINGULARITY.asItem())==10_000,"Changing target stops production without catch-up");
                        h.setBlock(1,1,1,Blocks.AIR);
                        h.runAfterDelay(3,()->{
                            h.setBlock(TARGET,AEBlocks.CONDENSER.block());
                            var next=(appeng.blockentity.misc.CondenserBlockEntity)h.getBlockEntity(TARGET);
                            next.getConfigManager().putSetting(appeng.api.config.Settings.CONDENSER_OUTPUT,appeng.api.config.CondenserOutput.MATTER_BALLS);
                            h.runAfterDelay(12,()->{
                                h.assertTrue(!part.getMainNode().isActive()&&amount(part,AEItems.MATTER_BALL.asItem())==0,"Offline interface cannot produce condenser batches");h.succeed();
                            });
                        });
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void spawnerRareLootPaidFreezeAndResume(GameTestHelper h) {
        var part=setup(h,0,false);var sp=spawner(h,EntityType.ZOMBIE);rejectBoth(part);
        var player=GameTestPlayers.create(h);player.setPos(h.absolutePos(TARGET).getCenter());
        h.runAtTickTime(80,()->{
            fund(part,30_000);
            cycle(h,()->{
                part.attachedProduction().tick();part.attachedProduction().tick();
                h.assertTrue(balance(part)==0,"One batch consumes exactly 30 B directly without time config");
                for(var item:new Item[]{Items.ROTTEN_FLESH,Items.IRON_INGOT,Items.CARROT,Items.POTATO})h.assertTrue(amount(part,item)==1000,"Normal and rare zombie loot: "+item+" = "+amount(part,item));
                h.assertTrue(TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Vertical face-mounted paid spawner is frozen");
                short before=sp.getSpawner().save(new CompoundTag()).getShort("Delay");
                sp.getSpawner().serverTick(h.getLevel(),h.absolutePos(TARGET));
                h.assertTrue(sp.getSpawner().save(new CompoundTag()).getShort("Delay")==before,"Mixin cancels real spawner tick including countdown");
                h.runAfterDelay(10,()->{
                    part.attachedProduction().tick();
                    h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"No next payment restores spawner");
                    var tag=sp.getSpawner().save(new CompoundTag());tag.putShort("Delay",(short)20);sp.getSpawner().load(h.getLevel(),h.absolutePos(TARGET),tag);
                    sp.getSpawner().serverTick(h.getLevel(),h.absolutePos(TARGET));
                    h.assertTrue(sp.getSpawner().save(new CompoundTag()).getShort("Delay")==19,"Real countdown resumes without changing spawner configuration");
                    player.getServer().getPlayerList().remove(player);h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void spawnerBoundaryPaymentAndReplacement(GameTestHelper h) {
        var part=setup(h,0,false);var sp=spawner(h,EntityType.SKELETON);rejectBoth(part);
        h.runAtTickTime(80,()->{
            // Run at an exact payment boundary, after clearing the grid's possible earlier tick.
            long delay=Math.floorMod(-h.getLevel().getGameTime(),10);
            h.runAfterDelay(delay==0?10:delay,()->{
                part.attachedProduction().clear();fund(part,30_000);
                var tag=sp.getSpawner().save(new CompoundTag());tag.putShort("Delay",(short)20);
                sp.getSpawner().load(h.getLevel(),h.absolutePos(TARGET),tag);
                sp.getSpawner().serverTick(h.getLevel(),h.absolutePos(TARGET));
                h.assertTrue(balance(part)==0&&TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Native spawner tick renews funded interval before grid tick");
                h.assertTrue(sp.getSpawner().save(new CompoundTag()).getShort("Delay")==20,"Boundary does not leak a native countdown tick");
                part.attachedProduction().tick();
                h.assertTrue(amount(part,Items.BONE)==1000,"Grid/native tick order cannot double the production batch");
                h.setBlock(TARGET,Blocks.AIR);spawner(h,EntityType.ZOMBIE);
                h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Replacement spawner cannot inherit old block entity's paid freeze");
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void returnSpaceReservesCompleteLootAndPersists(GameTestHelper h) {
        var part=setup(h,0,false);var sp=spawner(h,EntityType.SKELETON);rejectBoth(part);
        h.runAtTickTime(80,()->{
            var loot=TimePartAttachedProduction.spawnerProducts(h.getLevel(),h.absolutePos(TARGET),sp);
            h.assertTrue(loot.contains(AEItemKey.of(Items.BONE))&&loot.contains(AEItemKey.of(Items.ARROW)),"Skeleton bones and arrows recognized");
            for(var item:new Item[]{Items.BOW,Items.CROSSBOW,Items.IRON_SWORD,Items.IRON_AXE,Items.TRIDENT,Items.MACE,Items.LEATHER_HELMET,Items.DIAMOND_CHESTPLATE})h.assertTrue(TimePartAttachedProduction.equipment(new ItemStack(item)),"Weapon/armor excluded: "+item);
            h.assertTrue(!TimePartAttachedProduction.equipment(new ItemStack(Items.ARROW)),"Ammunition is retained as material loot");
            for(int i=0;i<8;i++)part.getReturnInventory().setStack(i,new GenericStack(AEItemKey.of(Items.COBBLESTONE),Integer.MAX_VALUE));
            fund(part,30_000);
            cycle(h,()->{
                part.attachedProduction().tick();
                h.assertTrue(balance(part)==30_000&&!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Only one free slot cannot hold both products: no payment/freeze");
                part.getReturnInventory().clear();
                h.runAfterDelay(10,()->{
                    part.attachedProduction().tick();
                    h.assertTrue(balance(part)==0&&amount(part,Items.BONE)==1000&&amount(part,Items.ARROW)==1000,"Both products in real return buffer");
                    var saved=new CompoundTag();part.writeToNBT(saved,h.getLevel().registryAccess());part.getReturnInventory().clear();part.readFromNBT(saved,h.getLevel().registryAccess());
                    h.assertTrue(amount(part,Items.BONE)==1000&&amount(part,Items.ARROW)==1000,"Queued products persist exactly");h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void motherRocksNaturalGrowthAndRealNetwork(GameTestHelper h) {
        var part=setup(h,0,true);h.setBlock(TARGET,Blocks.BUDDING_AMETHYST);rejectBoth(part);
        h.runAtTickTime(80,()->{
            fund(part,30_000);
            cycle(h,()->{
                part.attachedProduction().tick();part.returnItemsToNetwork();
                h.assertTrue(balance(part)==0,"Mother rock batch costs 300 B");
                h.assertTrue(network(part).extract(AEItemKey.of(Items.AMETHYST_SHARD),Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source())==1000,"Real ME item cell receives 1000 amethyst shards");
                var abs=h.absolutePos(TARGET);h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),abs),"Mother rock never frozen");
                var growthRandom=net.minecraft.util.RandomSource.create(12345);
                for(int i=0;i<100;i++)h.getLevel().getBlockState(abs).randomTick(h.getLevel(),abs,growthRandom);
                h.assertTrue(java.util.Arrays.stream(Direction.values()).anyMatch(d->h.getLevel().getBlockState(abs.relative(d)).getBlock() instanceof AmethystClusterBlock),"Original natural growth still works at every crystal growth stage");
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void sleepingPartWakesForNewMotherRock(GameTestHelper h) {
        var part=setup(h,0,false);h.setBlock(TARGET,Blocks.STONE);rejectBoth(part);
        h.runAtTickTime(80,()->{
            fund(part,30_000);
            h.runAfterDelay(3,()->{
                h.setBlock(TARGET,Blocks.BUDDING_AMETHYST);
                h.runAfterDelay(12,()->{
                    h.assertTrue(balance(part)==0&&amount(part,Items.AMETHYST_SHARD)==1000,"Replacing idle target wakes real production ticker even with both transfer directions rejected");
                    h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void knownMotherProductsAndUnsupportedTarget(GameTestHelper h) {
        var part=setup(h,0,false);h.setBlock(TARGET,Blocks.STONE);
        h.runAtTickTime(80,()->{
            var rocks=java.util.Map.of(Blocks.BUDDING_AMETHYST,Items.AMETHYST_SHARD,
                AEBlocks.FLAWLESS_BUDDING_QUARTZ.block(),AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(),
                org.ae2ts.ae2ts.motherrock.TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get(),ModItem.Time_Crystal.get(),
                org.ae2ts.ae2ts.motherrock.LuxMotherRockRegistration.SPARKLING.block().get(),ModItem.LUX_CRYSTAL.get(),
                org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.MOTHER_ROCK.get(),org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration.CRYSTAL.get());
            for(var e:rocks.entrySet())h.assertTrue(AEItemKey.of(e.getValue()).equals(TimePartAttachedProduction.motherProduct(h.getLevel(),e.getKey().defaultBlockState())),"Explicit correct product for "+e.getKey());
            fund(part,30_000);
            cycle(h,()->{
                part.attachedProduction().tick();
                h.assertTrue(balance(part)==30_000&&part.getReturnInventory().isEmpty(),"Unknown block is not a mother rock and never charged");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void catchupSpawner3000B100kReservationAndResume(GameTestHelper h) {
        productionSpawner(h,1,300_000,100_000);
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void surpassSpawner10kB5MReservationAndResume(GameTestHelper h) {
        productionSpawner(h,2,1_000_000,5_000_000);
    }
    private static void productionSpawner(GameTestHelper h,int tier,long cost,int yield) {
        var part=setup(h,tier,false);spawner(h,EntityType.SKELETON);rejectBoth(part);
        h.runAtTickTime(80,()->{
            fund(part,cost-1);
            cycle(h,()->{
                part.attachedProduction().tick();
                h.assertTrue(balance(part)==cost-1&&part.getReturnInventory().isEmpty()&&!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Shortage neither charges nor stops spawning");
                fund(part,1);
                for(int i=0;i<9;i++)part.getReturnInventory().setStack(i,new GenericStack(AEItemKey.of(Items.COBBLESTONE),Integer.MAX_VALUE));
                part.getReturnInventory().setStack(0,new GenericStack(AEItemKey.of(Items.BONE),Integer.MAX_VALUE-yield/2));
                part.getReturnInventory().setStack(1,new GenericStack(AEItemKey.of(Items.ARROW),Integer.MAX_VALUE-yield/2));
                h.runAfterDelay(10,()->{
                    part.attachedProduction().tick();
                    h.assertTrue(balance(part)==cost&&!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Space for only half the batch cannot justify charging or freezing");
                    part.getReturnInventory().clear();
                    h.runAfterDelay(10,()->{
                        part.attachedProduction().tick();part.attachedProduction().tick();
                        h.assertTrue(balance(part)==0&&amount(part,Items.BONE)==yield&&amount(part,Items.ARROW)==yield,"Exactly one per-target payment supplies exactly one batch of every spawner product");
                        h.assertTrue(TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Funded part stops spawner");
                        var saved=new CompoundTag();part.writeToNBT(saved,h.getLevel().registryAccess());
                        part.getReturnInventory().clear();part.readFromNBT(saved,h.getLevel().registryAccess());
                        h.assertTrue(amount(part,Items.BONE)==yield&&amount(part,Items.ARROW)==yield&&part.packReturnsInItem(),"Large returns persist and pack into dismantled part");
                        h.runAfterDelay(10,()->{
                            h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET))&&amount(part,Items.BONE)==yield,"Unfunded next interval restores spawning without more production");h.succeed();
                        });
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void catchupMother3000B100kRealReturn(GameTestHelper h) {
        productionMother(h,1,300_000,100_000);
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void surpassMother10kB5MRealPartialReturn(GameTestHelper h) {
        productionMother(h,2,1_000_000,5_000_000);
    }
    private static void productionMother(GameTestHelper h,int tier,long cost,int yield) {
        var part=setup(h,tier,true);h.setBlock(TARGET,Blocks.BUDDING_AMETHYST);rejectBoth(part);
        h.runAtTickTime(80,()->{
            fund(part,cost);
            cycle(h,()->{
                part.attachedProduction().tick();part.returnItemsToNetwork();
                long stored=network(part).extract(AEItemKey.of(Items.AMETHYST_SHARD),Long.MAX_VALUE,Actionable.SIMULATE,part.timeLogic().source());
                h.assertTrue(balance(part)==0&&stored>0&&stored+amount(part,Items.AMETHYST_SHARD)==yield,"Mother rock pays once, actual inserted amount plus buffered remainder equals the full production batch");
                if(tier==2)h.assertTrue(stored<yield&&part.packReturnsInItem(),"5M batch overflow remains in packed real returns when item cell fills");
                h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Mother rock retains natural growth");h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void creativeSupplyOfflineAndRemoval(GameTestHelper h) {
        var part=setup(h,0,false);spawner(h,EntityType.SKELETON);
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
        drive.getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
        h.runAtTickTime(80,()->cycle(h,()->{
            part.attachedProduction().tick();
            h.assertTrue(balance(part)==Long.MAX_VALUE&&amount(part,Items.BONE)>0&&TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Creative time provides production without balance loss");
            h.setBlock(1,1,1,Blocks.AIR);h.setBlock(3,1,1,Blocks.AIR);
            h.runAfterDelay(3,()->{
                h.assertTrue(!part.getMainNode().isActive()&&!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Offline paid part immediately releases spawner");
                PartHelper.getPartHost(h.getLevel(),h.absolutePos(POS)).removePartFromSide(Direction.UP);
                h.assertTrue(!TimePartAttachedProduction.frozen(h.getLevel(),h.absolutePos(TARGET)),"Removed part cannot keep spawner frozen");h.succeed();
            });
        }));
    }
}
