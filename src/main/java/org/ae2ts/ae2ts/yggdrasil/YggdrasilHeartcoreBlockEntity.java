package org.ae2ts.ae2ts.yggdrasil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class YggdrasilHeartcoreBlockEntity extends BlockEntity implements appeng.api.networking.IInWorldGridNodeHost,appeng.api.networking.security.IActionHost {
    private boolean growing,formed;
    private int visualBlueprint=YggdrasilBlueprint.VERSION;
    private long clientVisualStart=-1;
    /** Client-only clock; repeated status packets never restart a running orbit. */
    public double animationSeconds(float partial){
        if(level==null||!formed)return 0;
        if(clientVisualStart<0)clientVisualStart=level.getGameTime();
        return Math.max(0,(level.getGameTime()-clientVisualStart+partial)/20.0);
    }
    public float visualScale(){return visualBlueprint==26?3:1;}
    private boolean networkConnected;
    private final YggdrasilProduction production=new YggdrasilProduction(this);
    private appeng.api.networking.IManagedGridNode mainNode=createNode();
    private net.minecraft.nbt.CompoundTag nodeSnapshot;
    private appeng.api.networking.IManagedGridNode createNode(){
        return appeng.api.networking.GridHelper.createManagedNode(this,new appeng.api.networking.IGridNodeListener<YggdrasilHeartcoreBlockEntity>(){
            @Override public void onSaveChanges(YggdrasilHeartcoreBlockEntity host,appeng.api.networking.IGridNode node){host.setChanged();}
            @Override public void onInWorldConnectionChanged(YggdrasilHeartcoreBlockEntity host,appeng.api.networking.IGridNode node){host.refreshNetworkStatus();}
            @Override public void onStateChanged(YggdrasilHeartcoreBlockEntity host,appeng.api.networking.IGridNode node,State state){host.refreshNetworkStatus();}
        }).setInWorldNode(true).setFlags().setIdlePowerUsage(0)
                .setExposedOnSides(java.util.EnumSet.allOf(net.minecraft.core.Direction.class))
                .addService(appeng.api.networking.ticking.IGridTickable.class,production);
    }
    public YggdrasilHeartcoreBlockEntity(BlockPos pos,BlockState state){super(YggdrasilRegistration.HEART_ENTITY.get(),pos,state);}
    public appeng.api.networking.IManagedGridNode getMainNode(){return mainNode;}
    public YggdrasilProduction production(){return production;}
    @Override public appeng.api.networking.IGridNode getActionableNode(){return mainNode.getNode();}
    @Override public appeng.api.networking.IGridNode getGridNode(net.minecraft.core.Direction side){return mainNode.getNode();}
    @Override public appeng.api.util.AECableType getCableConnectionType(net.minecraft.core.Direction side){return appeng.api.util.AECableType.COVERED;}
    public boolean networkConnected(){
        if(level!=null&&!level.isClientSide()){
            var node=mainNode.getNode();
            return !isRemoved()&&node!=null&&!node.getConnections().isEmpty();
        }
        return networkConnected;
    }
    private void refreshNetworkStatus(){
        if(level==null||level.isClientSide())return;
        boolean connected=networkConnected();
        if(networkConnected!=connected){networkConnected=connected;level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}
    }
    public boolean growing(){return growing;}
    public boolean formed(){return formed;}
    @Override public void onLoad(){
        super.onLoad();
        if(level!=null&&!level.isClientSide())appeng.api.networking.GridHelper.onFirstTick(this,heart->{
            if(heart.isRemoved()||heart.getLevel()==null||heart.mainNode.isReady())return;
            heart.mainNode.setVisualRepresentation(YggdrasilRegistration.HEARTCORE_ITEM.get());
            heart.mainNode.create(heart.getLevel(),heart.getBlockPos());heart.refreshNetworkStatus();
        });
        if(level instanceof net.minecraft.server.level.ServerLevel server){var tree=YggdrasilGrowth.get(server).forHeart(worldPosition);if(tree!=null)refreshStatus(tree);}
    }
    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);
        production.save(tag);
        if(nodeSnapshot!=null)tag.merge(nodeSnapshot);else mainNode.saveToNBT(tag);
    }
    @Override protected void loadAdditional(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);production.load(tag);if(!mainNode.isReady())mainNode.loadFromNBT(tag);
    }
    private void stopNetwork(){
        if(nodeSnapshot==null){nodeSnapshot=new net.minecraft.nbt.CompoundTag();mainNode.saveToNBT(nodeSnapshot);}
        mainNode.destroy();networkConnected=false;
    }
    @Override public void setRemoved(){stopNetwork();super.setRemoved();}
    @Override public void onChunkUnloaded(){stopNetwork();super.onChunkUnloaded();}
    @Override public void clearRemoved(){
        super.clearRemoved();
        if(nodeSnapshot!=null){mainNode=createNode();mainNode.loadFromNBT(nodeSnapshot);nodeSnapshot=null;}
    }
    public void refreshStatus(YggdrasilGrowth.Tree tree){
        boolean g=tree.growing(),f=tree.stage!=YggdrasilGrowth.GROW&&tree.stage!=YggdrasilGrowth.REPAIR;
        if(growing!=g||formed!=f||visualBlueprint!=tree.blueprintVersion){growing=g;formed=f;visualBlueprint=tree.blueprintVersion;if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);}
    }
    @Override public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries){
        var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("Growing",growing);tag.putBoolean("Formed",formed);tag.putBoolean("NetworkConnected",networkConnected());tag.putInt("VisualBlueprint",visualBlueprint);return tag;
    }
    @Override public void handleUpdateTag(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){
        boolean next=tag.getBoolean("Formed");
        if(next!=formed)clientVisualStart=next&&level!=null?level.getGameTime():-1;
        growing=tag.getBoolean("Growing");formed=next;networkConnected=tag.getBoolean("NetworkConnected");
        visualBlueprint=tag.getInt("VisualBlueprint")==26?26:YggdrasilBlueprint.VERSION;
    }
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet,net.minecraft.core.HolderLookup.Provider registries){handleUpdateTag(packet.getTag(),registries);}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
}
