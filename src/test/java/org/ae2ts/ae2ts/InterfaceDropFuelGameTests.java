package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.util.SettingsFrom;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class InterfaceDropFuelGameTests {
    @GameTest(template="empty") public static void oldDefaultItemsNormalizeWithoutRemovingPackedOrCustomData(GameTestHelper h){
        var plain=TimeTechInterfaceRegistration.SURPASS_ITEM.get().getDefaultInstance();var old=plain.copy();
        var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("Ae2tsPartInfinityMode",false);
        old.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        InterfaceItemDefaults.normalize(old);h.assertTrue(ItemStack.isSameItemSameComponents(old,plain),"Legacy false default becomes fresh stackable interface");
        tag.putLong("PreservedResource",123);old.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        InterfaceItemDefaults.normalize(old);h.assertTrue(old.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getLong("PreservedResource")==123,"Unknown and real packed custom data survives normalization");
        tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("Ae2tsPartInfinityMode",true);old.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
        InterfaceItemDefaults.normalize(old);h.assertTrue(old.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getBoolean("Ae2tsPartInfinityMode"),"Enabled setting is not normalized away");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100) public static void timeCreativeBreakAndEmptyStack(GameTestHelper h){creative(h,0);}
    @GameTest(template="empty",timeoutTicks=100) public static void catchupCreativeBreakAndEmptyStack(GameTestHelper h){creative(h,1);}
    @GameTest(template="empty",timeoutTicks=100) public static void surpassCreativeBreakAndEmptyStack(GameTestHelper h){creative(h,2);}
    private static void creative(GameTestHelper h,int tier){
        var host=VectorEnergyGameTests.host(h,tier);var player=GameTestPlayers.create(h);player.setGameMode(GameType.CREATIVE);
        h.runAtTickTime(5,()->{
            var plain=host.getBlockState().getBlock().asItem().getDefaultInstance();var exported=plain.copy();
            exported.applyComponents(host.exportSettings(SettingsFrom.DISMANTLE_ITEM,null));
            h.assertTrue(ItemStack.isSameItemSameComponents(plain,exported)&&exported.getMaxStackSize()==64,"Empty default interface stacks with fresh item without redundant default custom data");
            var drops=Block.getDrops(host.getBlockState(),h.getLevel(),host.getBlockPos(),host,player,new ItemStack(Items.NETHERITE_PICKAXE));
            h.assertTrue(drops.size()==1&&ItemStack.isSameItemSameComponents(plain,drops.getFirst()),"Actual normal empty block loot stacks with fresh item");
            host.getReturnInventory().setStack(0,new GenericStack(AEFluidKey.of(Fluids.LAVA),16000));
            host.getStorage().setStack(0,new GenericStack(AEItemKey.of(Items.DIAMOND),99));
            player.setPos(host.getBlockPos().getCenter());
            h.assertTrue(player.gameMode.destroyBlock(host.getBlockPos()),"Actual creative player destroys interface");
            h.runAfterDelay(3,()->{
                h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(host.getBlockPos()).inflate(2)).isEmpty(),"Creative break produces no packed interface or inventory drops");
                player.getServer().getPlayerList().remove(player);h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void survivalPackedFluidStillDropsExactlyOnce(GameTestHelper h){
        var host=VectorEnergyGameTests.host(h,2);host.getReturnInventory().setStack(8,new GenericStack(AEFluidKey.of(Fluids.LAVA),16000));
        h.runAtTickTime(5,()->{
            var player=GameTestPlayers.create(h);player.setGameMode(GameType.SURVIVAL);player.setPos(host.getBlockPos().getCenter());
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.NETHERITE_PICKAXE));
            h.assertTrue(player.gameMode.destroyBlock(host.getBlockPos()),"Actual survival mining succeeds");
            var drops=h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(host.getBlockPos()).inflate(2));
            h.assertTrue(drops.size()==1&&drops.getFirst().getItem().is(TimeTechInterfaceRegistration.SURPASS_ITEM.get()),"Survival produces exactly one actual packed interface");
            h.setBlock(1,1,1,TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
            var restored=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(1,1,1));
            restored.importSettings(SettingsFrom.DISMANTLE_ITEM,drops.getFirst().getItem().getComponents(),player);
            h.assertTrue(restored.getReturnInventory().getAmount(8)==16000,"Packed survival drop retains all lava");
            player.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void emptyPartStacksButNonDefaultSettingsPersist(GameTestHelper h){
        var pos=new BlockPos(3,1,1);
        appeng.api.parts.PartHelper.setPart(h.getLevel(),h.absolutePos(pos),null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var part=appeng.api.parts.PartHelper.setPart(h.getLevel(),h.absolutePos(pos),Direction.UP,null,TimeTechInterfaceRegistration.SURPASS_PART.get());
        h.runAtTickTime(5,()->{
            var plain=TimeTechInterfaceRegistration.SURPASS_PART.get().getDefaultInstance();var drop=plain.copy();drop.applyComponents(part.exportSettings(SettingsFrom.DISMANTLE_ITEM));
            h.assertTrue(ItemStack.isSameItemSameComponents(plain,drop),"Default empty part stacks with fresh part");
            part.setInfinityMode(true);drop=plain.copy();drop.applyComponents(part.exportSettings(SettingsFrom.DISMANTLE_ITEM));
            part.setInfinityMode(false);part.importSettings(SettingsFrom.DISMANTLE_ITEM,drop.getComponents(),null);
            h.assertTrue(part.infinityMode(),"Nondefault part setting remains persistent");h.succeed();
        });
    }
}
