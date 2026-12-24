package org.ae2ts.ae2ts.vector.work;

import java.util.Locale;
import java.util.Set;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class MolecularAssemblyPolicy {
    private MolecularAssemblyPolicy() {}
    private static final Set<String> TYPES=Set.of(
            "appeng.blockentity.crafting.MolecularAssemblerBlockEntity",
            "com.glodblock.github.extendedae.common.tileentities.TileExMolecularAssembler",
            "com.glodblock.github.extendedae.common.tileentities.matrix.TileAssemblerMatrixBase",
            "com.extendedae_plus.content.matrix.supermatrix.SuperAssemblerMatrixBlockEntity",
            "net.pedroksl.advanced_ae.common.entities.QuantumCrafterEntity",
            "io.github.lounode.ae2cs.common.block.entity.MeteoritePatternProviderBlockEntity");
    private static final ClassValue<Boolean> EXCLUDED=new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> type) {
            for(var c=type;c!=null;c=c.getSuperclass()) {
                if(TYPES.contains(c.getName()))return true;
                String name=c.getName().toLowerCase(Locale.ROOT);
                if(name.contains("molecularassembler")||name.contains("molecular_assembler")
                        ||name.contains("assemblermatrix")||name.contains("assembler_matrix"))return true;
            }
            return false;
        }
    };
    public static boolean excluded(BlockEntity machine) {
        return machine!=null&&EXCLUDED.get(machine.getClass());
    }
}
