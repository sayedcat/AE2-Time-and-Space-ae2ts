package org.ae2ts.ae2ts.block;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Stored in the controller, never in the decorative shell. */
public final class TimeArrayModules extends SimpleContainer {
    private final AccessPortBlockEntity owner;
    private boolean loading;
    public void load(net.minecraft.nbt.ListTag tag,net.minecraft.core.HolderLookup.Provider registries){loading=true;try{super.fromTag(tag,registries);}finally{loading=false;}}
    public TimeArrayModules(AccessPortBlockEntity owner){super(4);this.owner=owner;}
    public static Item item(int slot){return switch(slot){
        case 0->TimeUnitRegistration.MEMORY.item().get();
        case 1->TimeUnitRegistration.PARALLEL.item().get();
        case 2->AeUnitRegistration.INSTANT_EXECUTION.item().get();
        default->TimeUnitRegistration.ENTROPY_REDUCTION.item().get();};}
    public int limit(int slot){if(slot==3)return 50;int used=0;for(int i=0;i<3;i++)if(i!=slot)used+=getItem(i).getCount();return Math.max(0,Math.min(slot==2?4:26,26-used));}
    @Override public boolean canPlaceItem(int slot,ItemStack stack){return stack.is(item(slot));}
    @Override public void setChanged(){super.setChanged();owner.setChanged();if(!loading&&owner.getLevel()!=null&&!owner.getLevel().isClientSide)owner.modulesChanged();}
}
