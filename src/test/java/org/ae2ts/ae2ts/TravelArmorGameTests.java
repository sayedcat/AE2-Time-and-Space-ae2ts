package org.ae2ts.ae2ts;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.equipment.travel.TravelArmorRegistration;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TravelArmorGameTests {
    @GameTest(template="empty")
    public static void nativeRightClickSwapAndStats(GameTestHelper h) {
        var p=GameTestPlayers.create(h);p.setGameMode(GameType.SURVIVAL);
        var item=TravelArmorRegistration.CHESTPLATE.get();var stack=item.getDefaultInstance();
        p.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var result=item.use(h.getLevel(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(result.getResult().consumesAction()&&result.getObject().isEmpty()
                &&p.getItemBySlot(EquipmentSlot.CHEST).is(item),"Native survival right click equips one chestplate");
        h.runAfterDelay(3,()->{
            h.assertTrue(p.getArmorValue()==0&&p.getAttributeValue(Attributes.ARMOR_TOUGHNESS)==0
                    &&p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)==0,"No pending combat statistics applied");
            var iron=new ItemStack(Items.IRON_CHESTPLATE);p.setItemInHand(InteractionHand.MAIN_HAND,iron);
            var swapped=Items.IRON_CHESTPLATE.use(h.getLevel(),p,InteractionHand.MAIN_HAND);
            p.setItemInHand(InteractionHand.MAIN_HAND,swapped.getObject());
            h.assertTrue(p.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)
                    &&p.getMainHandItem().is(item),"Replacing returns original chestplate to hand");
            var back=item.use(h.getLevel(),p,InteractionHand.MAIN_HAND);
            h.assertTrue(back.getObject().is(Items.IRON_CHESTPLATE)&&p.getItemBySlot(EquipmentSlot.CHEST).is(item),
                    "Native swap returns displaced armor without duplication");
            p.discard();h.succeed();
        });
    }

    @GameTest(template="empty")
    public static void inventoryShiftClickAndEquipmentNbt(GameTestHelper h) {
        var p=GameTestPlayers.create(h);p.setGameMode(GameType.SURVIVAL);
        var stack=TravelArmorRegistration.CHESTPLATE.toStack();var menu=p.inventoryMenu;
        h.assertTrue(menu.getSlot(6).mayPlace(stack)&&!menu.getSlot(5).mayPlace(stack)
                &&!menu.getSlot(7).mayPlace(stack)&&!menu.getSlot(8).mayPlace(stack),"Only chest armor slot accepts equipment");
        stack.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("travel-save"));
        p.getInventory().setItem(9,stack);menu.quickMoveStack(p,9);
        h.assertTrue(p.getItemBySlot(EquipmentSlot.CHEST).is(TravelArmorRegistration.CHESTPLATE.get())
                &&p.getInventory().getItem(9).isEmpty(),"Actual inventory shift click equips");
        var saved=new net.minecraft.nbt.CompoundTag();p.saveWithoutId(saved);p.getInventory().clearContent();p.load(saved);
        var restored=p.getItemBySlot(EquipmentSlot.CHEST);
        h.assertTrue(restored.is(TravelArmorRegistration.CHESTPLATE.get())&&restored.getHoverName().getString().equals("travel-save"),
                "Player equipment and item components survive native player NBT");
        h.assertTrue(restored.getMaxStackSize()==1&&!restored.has(DataComponents.MAX_DAMAGE)
                &&restored.getAttributeModifiers().modifiers().stream().allMatch(e->e.modifier().amount()==0),
                "Single equipment with no pending durability or nonzero attribute bonuses");
        menu.quickMoveStack(p,6);
        h.assertTrue(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                &&p.getInventory().items.stream().filter(s->s.is(TravelArmorRegistration.CHESTPLATE.get())).mapToInt(ItemStack::getCount).sum()==1,
                "Actual shift click unequips exactly one");
        p.discard();h.succeed();
    }
}
