package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class GravityComponentGameTests {
    @GameTest(template="empty",batch="gravity_components",timeoutTicks=200)
    public static void allTenFiniteCellsKeepActualComponentAndNonemptyProtection(GameTestHelper h)throws Exception{
        var p=GameTestPlayers.create(h);int checked=0;
        try{
            for(var family:List.of("graviton","fe"))for(var tier:List.of("1k","4k","16k","64k","256k"))for(boolean time:List.of(false,true)){
                var id=net.minecraft.resources.ResourceLocation.parse("ae2_gvt:"+family+"_cells/"+family+"_storage_cell_"+tier);
                @SuppressWarnings("unchecked") var holder=(RecipeHolder<CraftingRecipe>)(Object)h.getLevel().getRecipeManager().byKey(id).orElseThrow();
                var crafted=DiskRefundAuditGameTests.craft(holder,h.getLevel(),time);h.assertTrue(crafted!=null,"Real storage cell component input");
                var disk=crafted.result();var inventory=StorageCells.getCellInventory(disk,null);
                var cls=Class.forName(family.equals("fe")?"com.lumina.ae2_gvt.storage.FeKey":"com.lumina.ae2_gvt.graviton.GravitonKey");
                var key=(AEKey)cls.getField(family.equals("fe")?"INSTANCE":"GRAVITON").get(null);
                h.assertTrue(inventory.insert(key,37,Actionable.MODULATE,IActionSource.empty())==37,"Actual cell stores 37 native resource units");
                p.getInventory().clearContent();p.getInventory().selected=0;p.setShiftKeyDown(true);p.setItemInHand(InteractionHand.MAIN_HAND,disk);
                disk.use(h.getLevel(),p,InteractionHand.MAIN_HAND);
                h.assertTrue(p.getMainHandItem().is(disk.getItem())&&inventory.getAvailableStacks().get(key)==37,"Nonempty gravity cell refuses disassembly");
                var restored=ItemStack.parse(h.getLevel().registryAccess(),disk.save(h.getLevel().registryAccess())).orElseThrow();
                h.assertTrue(ItemStack.matches(disk,restored),"Native contents and time provenance survive NBT");
                var savedInventory=StorageCells.getCellInventory(restored,null);h.assertTrue(savedInventory.extract(key,37,Actionable.MODULATE,IActionSource.empty())==37,"Reloaded resource withdraws exactly");
                var disassembly=appeng.recipes.game.StorageCellDisassemblyRecipe.getDisassemblyResult(h.getLevel(),restored.getItem());
                h.assertTrue(disassembly!=null&&!disassembly.isEmpty(),"Real cell has a disassembly recipe");
                var expected=disassembly.stream().map(s->{var replacement=org.ae2ts.ae2ts.compat.TimeComponentRecipes.replacement(DiskRefundAuditGameTests.id(s));return time&&replacement!=null?DiskRefundAuditGameTests.item(replacement).copyWithCount(s.getCount()):s.copy();}).toList();
                h.assertTrue(Boolean.TRUE.equals(DiskRefundAuditGameTests.dismantle(h.getLevel(),p,restored,expected).get("pass")),"Actual original/time component and all auxiliary materials returned: "+family+" "+tier+" "+time);checked++;
            }
            h.assertTrue(checked==20,"All ten finite cells covered for original and time inputs");System.out.println("GRAVITY_COMPONENT_CELLS checks="+checked);h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(p);}
    }
}
