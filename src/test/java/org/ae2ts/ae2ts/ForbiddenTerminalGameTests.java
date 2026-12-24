package org.ae2ts.ae2ts;

import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.core.definitions.AEParts;
import appeng.parts.reporting.CraftingTerminalPart;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.faa.EssenceKeyType;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ForbiddenTerminalGameTests {
    private static final String MARKER="Ae2tsEssenceTypeKnown";
    private static CraftingTerminalPart terminal(GameTestHelper h) {
        var pos=h.absolutePos(new BlockPos(2,1,1));
        PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        return PartHelper.setPart(h.getLevel(),pos,Direction.NORTH,null,AEParts.CRAFTING_TERMINAL.get());
    }
    private static CompoundTag legacy(CraftingTerminalPart part,GameTestHelper h) {
        var tag=new CompoundTag();part.writeToNBT(tag,h.getLevel().registryAccess());tag.remove(MARKER);
        var enabled=new ListTag();enabled.add(StringTag.valueOf("ae2:i"));tag.put("enabledKeyTypes",enabled);return tag;
    }
    @GameTest(template="empty",timeoutTicks=20) public static void oldTerminalAddsNewEssenceWithoutEnablingOtherHiddenTypes(GameTestHelper h) {
        var part=terminal(h);part.readFromNBT(legacy(part,h),h.getLevel().registryAccess());
        var selection=part.getKeyTypeSelection();
        h.assertTrue(selection.isEnabled(EssenceKeyType.INSTANCE),"Legacy terminal reveals newly added essence type");
        h.assertTrue(selection.isEnabled(AEKeyType.items())&&!selection.isEnabled(AEKeyType.fluids()),"Existing item/fluid choice preserved");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=20) public static void explicitEssenceHiddenChoicePersistsAfterMigration(GameTestHelper h) {
        var part=terminal(h);part.readFromNBT(legacy(part,h),h.getLevel().registryAccess());
        part.getKeyTypeSelection().setEnabled(EssenceKeyType.INSTANCE,false);
        var tag=new CompoundTag();part.writeToNBT(tag,h.getLevel().registryAccess());
        h.assertTrue(tag.getBoolean(MARKER),"Migration marker saved");
        part.getKeyTypeSelection().setEnabled(EssenceKeyType.INSTANCE,true);
        part.readFromNBT(tag,h.getLevel().registryAccess());
        h.assertTrue(!part.getKeyTypeSelection().isEnabled(EssenceKeyType.INSTANCE),"Intentional hide survives subsequent load");h.succeed();
    }
}
