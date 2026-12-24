package org.ae2ts.ae2ts.storage.cosmic;

import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.*;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class CosmicCellRegistration {
    public static final DeferredItem<CosmicCellItem> ITEM=Ae2ts.ITEMS.register("cosmic_singularity_disc",()->new CosmicCellItem(new Item.Properties()));
    private static final ICellHandler HANDLER=new ICellHandler(){
        @Override public boolean isCell(ItemStack stack){return stack.getItem() instanceof CosmicCellItem;}
        @Override public StorageCell getCellInventory(ItemStack stack,ISaveProvider host){
            if(!isCell(stack))return null;
            return net.neoforged.fml.ModList.get().isLoaded("thunderbolt")?new CosmicThunderboltInventory(stack,host):new CosmicCellInventory(stack,host);
        }
    };
    public static void register(IEventBus bus){bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(()->StorageCells.addCellHandler(HANDLER)));}
    private CosmicCellRegistration(){}
}
