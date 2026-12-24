package org.ae2ts.ae2ts.crafting;

import appeng.api.networking.crafting.ICraftingProvider;
import appeng.blockentity.grid.AENetworkedBlockEntity;

final class TimeArrayMatrixCrafting {
    private TimeArrayMatrixCrafting(){}
    static boolean available(ICraftingProvider provider){
        if(!(provider instanceof AENetworkedBlockEntity host)||host.isRemoved()
                ||host.getMainNode().getNode()==null||!host.getMainNode().isActive())return false;
        boolean patternMatrix=false,superMatrix=false;
        for(Class<?> c=provider.getClass();c!=null;c=c.getSuperclass()){
            if(c.getName().equals("com.glodblock.github.extendedae.common.tileentities.matrix.TileAssemblerMatrixPattern"))patternMatrix=true;
            if(c.getName().equals("com.extendedae_plus.content.matrix.supermatrix.SuperAssemblerMatrixBlockEntity"))superMatrix=true;
        }
        if(!patternMatrix&&!superMatrix)return false;
        try{
            Object cluster=null;
            if(provider instanceof net.minecraft.world.level.block.entity.BlockEntity block
                    && net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block.getBlockState().getBlock()).getNamespace().equals("extendedae_plus"))
                cluster=MachineReflection.call(provider,"eap$getSuperMatrixCluster");
            if(cluster==null&&patternMatrix)cluster=MachineReflection.call(provider,"getCluster");
            return cluster!=null&&!(boolean)MachineReflection.call(cluster,"isDestroyed")&&!provider.isBusy();
        }catch(IllegalStateException unsupported){return false;}
    }
}
