package org.ae2ts.ae2ts.storage;

import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import appeng.me.storage.DriveWatcher;

public final class TimeNetworkAccess {
    private TimeNetworkAccess() {}
    /** The tree may deposit generated time, but receives no permission to withdraw it. */
    public static boolean insertSource(IActionSource source) {
        if(interfaceSource(source))return true;
        if(source==null||source.player().isPresent())return false;
        return source.machine().map(host->host instanceof org.ae2ts.ae2ts.yggdrasil.YggdrasilHeartcoreBlockEntity heart
                && !heart.isRemoved()&&heart.formed()&&!heart.growing()
                &&heart.networkConnected()&&heart.getMainNode().isActive()).orElse(false);
    }
    public static boolean interfaceSource(IActionSource source) {
        if(TimeCraftingAccess.permits(source))return true;
        if(org.ae2ts.ae2ts.crafting.InternalCpuSettlement.paying(source))return true;
        if (source==null || source.player().isPresent()) return false;
        return source.machine().map(host -> {
            var node=host.getActionableNode();
            if(node==null||!node.isActive())return false;
            // Cell transfer is a machine transaction in both native and spacetime IO ports.
            if(host instanceof appeng.blockentity.storage.IOPortBlockEntity)return true;
            if(node.getOwner() instanceof org.ae2ts.ae2ts.meinterface.TimeTechInterfaceHost)return true;
            if(node.getOwner() instanceof org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity eye)return eye.formed();
            if(org.ae2ts.ae2ts.compat.TimeWorkstationCard.consumer(node.getOwner()))return true;
            // Explicit recipe consumers only; time still comes exclusively from approved time cells.
            if(node.getOwner() instanceof org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity
                    ||node.getOwner() instanceof org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity
                    ||node.getOwner() instanceof org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity)return true;
            if(node.getOwner() instanceof appeng.blockentity.crafting.PatternProviderBlockEntity provider)
                return org.ae2ts.ae2ts.factory.FactoryStructure.owner(provider)!=null
                        ||org.ae2ts.ae2ts.hollow.HollowStructure.owner(provider)!=null;
            return false;
        }).orElse(false);
    }
    public static boolean timeCell(MEStorage storage) {
        return storage instanceof TimeStorageCellInventory
                || storage instanceof org.ae2ts.ae2ts.storage.cosmic.CosmicCellInventory
                || storage instanceof DriveWatcher drive && (drive.getCell() instanceof TimeStorageCellInventory
                || drive.getCell() instanceof org.ae2ts.ae2ts.storage.cosmic.CosmicCellInventory);
    }
    public static boolean creativeTimeCell(MEStorage storage) {
        return storage instanceof TimeStorageCellInventory cell && cell.creative()
                || storage instanceof DriveWatcher drive && drive.getCell() instanceof TimeStorageCellInventory mounted && mounted.creative();
    }
}
