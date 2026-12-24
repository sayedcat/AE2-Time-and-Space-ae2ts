package org.ae2ts.ae2ts.upgrade;

import Item.ModItem;
import appeng.api.upgrades.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.items.ItemStackHandler;
import java.util.*;

public final class HyperspacetimeCard extends appeng.items.materials.UpgradeCardItem {
    public HyperspacetimeCard(){super(new Item.Properties());}
    public static final Set<String> MACHINES=Set.of("ae2:inscriber","extendedae:crystal_assembler","extendedae:circuit_cutter","extendedae:ex_inscriber",
        "extendedae_plus:crystal_assembler_plus","extendedae_plus:circuit_cutter_plus","advanced_ae:reaction_chamber",
        "ae2lt:lightning_simulation_room","ae2lt:lightning_assembly_chamber","ae2lt:overload_processing_factory",
        "ae2cs:circuit_etcher","ae2cs:crystal_growth_chamber","ae2cs:crystal_aggregator","ae2cs:crystal_pulverizer","ae2cs:entropy_variation_reaction_chamber",
        "neoecoae:integrated_working_station","ae2_gvt:gravity_processing_factory","ae2ts:time_injector","ae2ts:time_engraver","ae2ts:spacetime_assembly_unit");
    public static boolean card(ItemStack stack){return stack.is(ModItem.HYPERSPACETIME_ACCELERATION_CARD.get());}
    public static boolean installed(Object machine){return machine instanceof IUpgradeableObject u&&u.getUpgrades().isInstalled(ModItem.HYPERSPACETIME_ACCELERATION_CARD.get());}
    public static void register(){for(String id:MACHINES){var key=ResourceLocation.parse(id);if(BuiltInRegistries.ITEM.containsKey(key))Upgrades.add(ModItem.HYPERSPACETIME_ACCELERATION_CARD.get(),BuiltInRegistries.ITEM.get(key),1);}}
    public static boolean localInstalled(ItemStackHandler inv,int first){for(int i=first;i<first+4;i++)if(card(inv.getStackInSlot(i)))return true;return false;}
    public static boolean localAccepts(ItemStackHandler inv,int slot,int first,ItemStack stack){
        if(stack.is(appeng.core.definitions.AEItems.SPEED_CARD.asItem()))return true;
        if(!card(stack))return false;
        for(int i=first;i<first+4;i++)if(i!=slot&&card(inv.getStackInSlot(i)))return false;
        return true;
    }
    public static List<Component> localTooltip(){return List.of(appeng.core.localization.GuiText.CompatibleUpgrades.text(),
        appeng.core.localization.GuiText.CompatibleUpgrade.text(appeng.core.definitions.AEItems.SPEED_CARD.asItem().getDescription(),4).withStyle(net.minecraft.ChatFormatting.GRAY),
        appeng.core.localization.GuiText.CompatibleUpgrade.text(ModItem.HYPERSPACETIME_ACCELERATION_CARD.get().getDescription(),1).withStyle(net.minecraft.ChatFormatting.GRAY));}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        super.appendHoverText(stack,context,lines,flag);
        // AE2 omits single-card counts; keep this card's limit explicit in the same native style.
        int machines=Upgrades.getTooltipLinesForCard(this).size();
        for(int i=lines.size()-machines;i<lines.size();i++){
            lines.set(i,appeng.core.localization.Tooltips.of(lines.get(i),
                appeng.core.localization.Tooltips.of(" ("),appeng.core.localization.Tooltips.ofUnformattedNumber(1),
                appeng.core.localization.Tooltips.of(")")));
        }
    }
}
