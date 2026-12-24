package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.yggdrasil.*;
import java.util.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class YggdrasilChemicalGameTests {
    private static final ResourceLocation TYPE=ResourceLocation.parse("appmek:chemical");
    private static final BlockPos POS=new BlockPos(3,2,3);
    private static List<AEKey> chemicals(GameTestHelper h){
        return YggdrasilProducts.resources(h.getLevel().registryAccess()).stream()
                .filter(key->key.getType().getId().equals(TYPE)).toList();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void registeredChemicalsIncludeGasInfusionSlurryAndPigment(GameTestHelper h){
        var catalog=YggdrasilProducts.resources(h.getLevel().registryAccess());
        var keys=chemicals(h);
        boolean installed=net.neoforged.fml.ModList.get().isLoaded("appmek");
        h.assertTrue(installed==Boolean.getBoolean("ae2ts.expectTreeChemicals"),"Expected optional mod installation");
        if(!installed){
            h.assertTrue(keys.isEmpty()&&catalog.contains(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)
                    &&catalog.contains(AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT)),
                    "Without integration ordinary tree resources still build");
            h.succeed();return;
        }
        var registry=h.getLevel().registryAccess().lookupOrThrow(
                ResourceKey.<Object>createRegistryKey(ResourceLocation.parse("mekanism:chemical")));
        var expected=registry.listElementIds().map(ResourceKey::location)
                .filter(id->!id.equals(ResourceLocation.parse("mekanism:empty"))).collect(java.util.stream.Collectors.toSet());
        h.assertTrue(keys.stream().map(AEKey::getId).collect(java.util.stream.Collectors.toSet()).equals(expected),
                "Exactly all nonempty registered chemicals, no omission or duplicate");
        for(var id:List.of("oxygen","hydrogen","redstone","dirty_iron","clean_iron","white","nuclear_waste","spent_nuclear_waste"))
            h.assertTrue(keys.stream().anyMatch(key->key.getId().equals(ResourceLocation.parse("mekanism:"+id))),
                    "Included chemical "+id);
        h.assertTrue(catalog.size()==new HashSet<>(catalog).size()&&catalog==YggdrasilProducts.resources(h.getLevel().registryAccess()),
                "Gas and chemical overlap is deduplicated and catalog is cached");
        System.out.println("YGG_CHEMICAL_CATALOG count="+keys.size());
        h.succeed();
    }
    private static YggdrasilHeartcoreBlockEntity setup(GameTestHelper h){
        h.setBlock(POS,YggdrasilRegistration.HEARTCORE.get());
        h.setBlock(POS.west(),AEBlocks.CREATIVE_ENERGY_CELL.block());
        return (YggdrasilHeartcoreBlockEntity)h.getBlockEntity(POS);
    }
    private static void formed(GameTestHelper h,YggdrasilHeartcoreBlockEntity heart){
        var data=YggdrasilGrowth.get(h.getLevel());var origin=heart.getBlockPos().offset(2,-32,0);
        data.plant(h.getLevel(),origin);var tree=data.at(origin);
        tree.stage=YggdrasilGrowth.FORMED;tree.next=Long.MAX_VALUE;heart.refreshStatus(tree);
    }
    private static final class Sink implements MEStorage {
        final KeyCounter counts=new KeyCounter();
        final Map<AEKey,Integer> calls=new HashMap<>();
        long limit=17;
        public Component getDescription(){return Component.literal("Chemical partial-acceptance sink");}
        public long insert(AEKey key,long amount,Actionable mode,IActionSource source){
            if(!key.getType().getId().equals(TYPE))return 0;
            long accepted=Math.min(amount,limit);
            if(mode==Actionable.MODULATE){counts.add(key,accepted);calls.merge(key,1,Integer::sum);}
            return accepted;
        }
        public void getAvailableStacks(KeyCounter out){out.addAll(counts);}
    }
    @GameTest(template="empty",timeoutTicks=160)
    public static void partialAcceptanceCadenceAndRejection(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("appmek")){h.succeed();return;}
        var heart=setup(h);
        h.runAtTickTime(50,()->{
            h.assertTrue(heart.networkConnected()&&heart.getMainNode().isActive(),"Real powered AE grid");
            formed(h,heart);var sink=new Sink();
            heart.getMainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(sink));
            heart.production().attempt();heart.production().attempt();
            for(var key:chemicals(h))h.assertTrue(sink.counts.get(key)==17&&sink.calls.get(key)==1,"One partial request per distinct chemical");
            sink.limit=0;
            h.runAfterDelay(21,()->{
                for(var key:chemicals(h))h.assertTrue(sink.counts.get(key)==17,"Rejected cycle adds no stock");
                sink.limit=Long.MAX_VALUE;
            });
            h.runAfterDelay(41,()->{
                for(var key:chemicals(h))h.assertTrue(sink.counts.get(key)==1_000_000_017L,"Next cycle adds exactly one batch, no backlog");
                h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=130)
    public static void nativeCosmicDriveStoresChemicalBatchAndPersists(GameTestHelper h){
        if(!net.neoforged.fml.ModList.get().isLoaded("appmek")){h.succeed();return;}
        var heart=setup(h);h.setBlock(POS.east(),AEBlocks.DRIVE.block());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.east());
        var disc=org.ae2ts.ae2ts.storage.cosmic.CosmicCellRegistration.ITEM.toStack();
        drive.getInternalInventory().setItemDirect(0,disc);
        h.runAtTickTime(50,()->{
            formed(h,heart);heart.production().attempt();
            var grid=heart.getMainNode().getGrid().getStorageService().getInventory();
            for(var key:chemicals(h))
                h.assertTrue(grid.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,IActionSource.ofMachine(heart))==1_000_000_000L,
                        "Actual AE drive holds one billion mB of "+key.getId());
            var saved=disc.save(h.getLevel().registryAccess());
            var restored=net.minecraft.world.item.ItemStack.parseOptional(h.getLevel().registryAccess(),(net.minecraft.nbt.CompoundTag)saved);
            var inventory=appeng.api.storage.StorageCells.getCellInventory(restored,null);
            for(var key:chemicals(h))h.assertTrue(inventory.getAvailableStacks().get(key)==1_000_000_000L,"Chemical key/count survive cell NBT");
            h.succeed();
        });
    }
}
