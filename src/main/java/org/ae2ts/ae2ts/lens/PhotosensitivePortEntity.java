package org.ae2ts.ae2ts.lens;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class PhotosensitivePortEntity extends PrismBlockEntity {
    public static final int CAPACITY=10;
    public int stored(){int n=0;for(int i=0;i<10;i++)n+=items.getStackInSlot(i).getCount();return n;}
    private final net.neoforged.neoforge.items.ItemStackHandler items=new net.neoforged.neoforge.items.ItemStackHandler(10){
        @Override public int getSlotLimit(int slot){return 1;}
        @Override protected void onContentsChanged(int slot){setChanged();}
    };
    public net.neoforged.neoforge.items.IItemHandler handler(net.minecraft.core.Direction side){return new net.neoforged.neoforge.items.IItemHandler(){
        public int getSlots(){return 10;}
        public net.minecraft.world.item.ItemStack getStackInSlot(int slot){return items.getStackInSlot(slot).copy();}
        public int getSlotLimit(int slot){return 1;}
        public boolean isItemValid(int slot,net.minecraft.world.item.ItemStack s){return mode()!=org.ae2ts.ae2ts.block.PhotosensitivePortBlock.Mode.PHOTOSENSITIVE;}
        public net.minecraft.world.item.ItemStack insertItem(int slot,net.minecraft.world.item.ItemStack s,boolean simulate){return isItemValid(slot,s)?items.insertItem(slot,s,simulate):s;}
        public net.minecraft.world.item.ItemStack extractItem(int slot,int n,boolean simulate){return net.minecraft.world.item.ItemStack.EMPTY;}
    };}
    private org.ae2ts.ae2ts.block.PhotosensitivePortBlock.Mode mode(){return getBlockState().getValue(org.ae2ts.ae2ts.block.PhotosensitivePortBlock.MODE);}
    public void tickItems(){
        if(level==null||level.isClientSide||level.getGameTime()%5!=0||mode()==org.ae2ts.ae2ts.block.PhotosensitivePortBlock.Mode.PHOTOSENSITIVE)return;
        var back=getBlockState().getValue(org.ae2ts.ae2ts.block.PhotosensitivePortBlock.FACING).getOpposite();
        for(var side:net.minecraft.core.Direction.values())if(mode()==org.ae2ts.ae2ts.block.PhotosensitivePortBlock.Mode.OUTPUT||side==back)send(side);
        if(mode()==org.ae2ts.ae2ts.block.PhotosensitivePortBlock.Mode.INPUT)for(var side:net.minecraft.core.Direction.values())if(side!=back)pull(side);
        receiveBelt();
    }
    private void pull(net.minecraft.core.Direction side){
        if(stored()>=10)return;var p=worldPosition.relative(side);if(!level.hasChunkAt(p))return;
        var source=level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,p,side.getOpposite());if(source==null)return;
        for(int i=0;i<source.getSlots();i++){
            var peek=source.extractItem(i,1,true);if(peek.isEmpty())continue;
            var got=source.extractItem(i,1,false);if(got.isEmpty())continue;
            var remainder=net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(items,got,false);
            if(!remainder.isEmpty())net.minecraft.world.level.block.Block.popResource(level,worldPosition,remainder);return;
        }
    }
    private void send(net.minecraft.core.Direction side){
        var p=worldPosition.relative(side);if(!level.hasChunkAt(p))return;
        int slot=-1;for(int i=0;i<10;i++)if(!items.getStackInSlot(i).isEmpty()){slot=i;break;}if(slot<0)return;
        var target=level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,p,side.getOpposite());
        if(target!=null){var remainder=net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(target,items.getStackInSlot(slot).copy(),false);if(remainder.isEmpty())items.extractItem(slot,1,false);return;}
        var belt=level.getBlockState(p).is(org.ae2ts.ae2ts.Ae2ts.CONVEYOR_BELT.get())?p:p.below();
        if(!level.hasChunkAt(belt)||!level.getBlockState(belt).is(org.ae2ts.ae2ts.Ae2ts.CONVEYOR_BELT.get()))return;
        // Incoming belts deliver to the port; never launch an item straight back into it.
        var direction=level.getBlockState(belt).getValue(org.ae2ts.ae2ts.block.ConveyorBeltBlock.FACING);
        if(!canLaunchToBelt(worldPosition,belt,direction))return;
        if(!level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(belt).inflate(.01)).isEmpty())return;
        var drop=new net.minecraft.world.entity.item.ItemEntity(level,belt.getX()+.5,belt.getY()+1.8/14.,belt.getZ()+.5,items.getStackInSlot(slot).copy());drop.setDeltaMovement(0,0,0);
        drop.getPersistentData().putLong("Ae2tsPortLaunched",level.getGameTime());
        if(level.addFreshEntity(drop))items.extractItem(slot,1,false);
    }
    public static boolean canLaunchToBelt(BlockPos port,BlockPos belt,net.minecraft.core.Direction direction){
        var next=belt.relative(direction);
        return !next.equals(port)&&!next.above().equals(port)
            &&next.getCenter().distanceToSqr(port.getCenter())>belt.getCenter().distanceToSqr(port.getCenter());
    }
    private void receiveBelt(){
        if(stored()>=10)return;
        for(var drop:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(worldPosition).inflate(.65))){
            if(drop.getPersistentData().contains("Ae2tsPortLaunched")&&level.getGameTime()-drop.getPersistentData().getLong("Ae2tsPortLaunched")<10)continue;
            var dir=org.ae2ts.ae2ts.block.ConveyorTransport.contact(drop);if(dir==null)continue;
            var belt=BlockPos.containing(drop.getX(),drop.getY()-.02,drop.getZ());
            if(!belt.relative(dir).equals(worldPosition)&&!belt.relative(dir).above().equals(worldPosition))continue;
            if(org.ae2ts.ae2ts.block.LaserConveyorProcessing.awaitingExposure(drop,belt))continue;
            long count=org.ae2ts.ae2ts.block.ConveyorTransport.count(drop);if(count<=0)continue;
            if(net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(items,drop.getItem().copyWithCount(1),false).isEmpty()){
                if(count==1)drop.discard();else ((org.ae2ts.ae2ts.entity.LargeDrop)drop).ae2ts$count(count-1);return;
            }
        }
    }
    public void dropItems(){for(int i=0;i<10;i++)if(!items.getStackInSlot(i).isEmpty())net.minecraft.world.level.block.Block.popResource(level,worldPosition,items.extractItem(i,1,false));}
    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag t,net.minecraft.core.HolderLookup.Provider r){super.saveAdditional(t,r);t.put("PortItems",items.serializeNBT(r));}
    @Override protected void loadAdditional(net.minecraft.nbt.CompoundTag t,net.minecraft.core.HolderLookup.Provider r){super.loadAdditional(t,r);items.deserializeNBT(r,t.getCompound("PortItems"));}
    private SpectrumNetwork.Combined received;
    public SpectrumNetwork.Combined received(){return received;}
    public void received(SpectrumNetwork.Combined value){received=value;}
    public PhotosensitivePortEntity(BlockPos p,BlockState s){super(LensRegistration.PORT_ENTITY.get(),p,s);}
}
