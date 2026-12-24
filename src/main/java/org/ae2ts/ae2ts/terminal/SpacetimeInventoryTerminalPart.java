package org.ae2ts.ae2ts.terminal;

import appeng.api.parts.IPartItem;
import appeng.api.parts.IPartModel;
import appeng.items.parts.PartModels;
import appeng.parts.PartModel;
import appeng.parts.reporting.ItemTerminalPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;

public final class SpacetimeInventoryTerminalPart extends ItemTerminalPart {
    private final appeng.util.inv.AppEngInternalInventory marker=new appeng.util.inv.AppEngInternalInventory(this,1,1);
    private TerminalFlowTracker.Ledger ledger=new TerminalFlowTracker.Ledger();
    private appeng.me.storage.NetworkStorage tracked;
    private boolean loading;
    private appeng.api.stacks.AEKey selectedKey;
    private boolean flowDirty;
    private TerminalFlowDisplay faceDisplay=TerminalFlowDisplay.EMPTY;
    public TerminalFlowDisplay faceDisplay(){return faceDisplay;}
    private TerminalFlowDisplay currentDisplay(){
        var grid=getMainNode().getGrid();
        long stock=selectedKey!=null&&getMainNode().isActive()&&grid!=null
                ?grid.getStorageService().getCachedInventory().get(selectedKey):0;
        return TerminalFlowDisplay.of(selectedKey,ledger,getLevel().getGameTime(),stock,getMainNode().isActive()&&grid!=null);
    }
    private void publishDisplay(){
        if(getHost()==null||isClientSide()||loading)return;
        var next=currentDisplay();
        if(!next.equals(faceDisplay)){faceDisplay=next;getHost().markForUpdate();}
    }
    public void markFlowDirty(){if(!flowDirty){saveChanges();flowDirty=true;}}
    public appeng.api.inventories.InternalInventory marker(){return marker;}
    public TerminalFlowTracker.Ledger flows(){return ledger;}
    public void monitor(TerminalFlowTracker.ItemFlow flow){
        if(flow.key.equals(selectedKey))return;
        marker.setItemDirect(0,flow.key.toStack(1));ledger=flow.ledger.copy();saveChanges();publishDisplay();
    }
    public boolean matchesFlowKey(appeng.api.stacks.AEKey key){
        return key!=null&&key.equals(selectedKey);
    }
    private void refreshTracking(){
        if(marker==null||getHost()==null||isClientSide())return;
        var grid=getMainNode().getGrid();
        var storage=getMainNode().isActive()&&grid!=null
                &&grid.getStorageService().getInventory() instanceof appeng.me.storage.NetworkStorage n?n:null;
        if(tracked!=storage){TerminalFlowTracker.detach(this);tracked=storage;if(storage!=null)TerminalFlowTracker.attach(this,storage);}
    }
    @PartModels
    public static final ResourceLocation OFF = model("off");
    @PartModels
    public static final ResourceLocation ON = model("on");
    @PartModels
    public static final ResourceLocation BASE = model("base");
    @PartModels
    public static final ResourceLocation MARKED = model("marked");
    private static final IPartModel UNPOWERED = new PartModel(BASE, OFF);
    private static final IPartModel POWERED = new PartModel(BASE, ON);
    private static final IPartModel MARKED_POWERED = new PartModel(BASE, MARKED);

    private static ResourceLocation model(String state) {
        return ResourceLocation.fromNamespaceAndPath("ae2ts", "part/spacetime_inventory_terminal_" + state);
    }

    public SpacetimeInventoryTerminalPart(IPartItem<?> item) {
        super(item);
        getMainNode().addService(appeng.api.networking.ticking.IGridTickable.class,new appeng.api.networking.ticking.IGridTickable(){
            public appeng.api.networking.ticking.TickingRequest getTickingRequest(appeng.api.networking.IGridNode node){
                return new appeng.api.networking.ticking.TickingRequest(2,2,false);
            }
            public appeng.api.networking.ticking.TickRateModulation tickingRequest(appeng.api.networking.IGridNode node,int elapsed){
                refreshTracking();
                publishDisplay();
                flowDirty=false;
                return appeng.api.networking.ticking.TickRateModulation.SAME;
            }
        });
    }

    @Override protected void onMainNodeStateChanged(appeng.api.networking.IGridNodeListener.State state){
        super.onMainNodeStateChanged(state);refreshTracking();
    }
    @Override public void removeFromWorld(){TerminalFlowTracker.detach(this);tracked=null;super.removeFromWorld();}
    public boolean tracks(appeng.me.storage.NetworkStorage storage){
        var grid=getMainNode().getGrid();
        return getHost()!=null&&getMainNode().isActive()&&grid!=null&&grid.getStorageService().getInventory()==storage;
    }
    @Override public void onChangeInventory(appeng.util.inv.AppEngInternalInventory inv,int slot){
        super.onChangeInventory(inv,slot);
        if(inv==marker&&!loading){
            var key=TerminalFlowDisplay.markerKey(marker.getStackInSlot(0));
            if(!java.util.Objects.equals(selectedKey,key)){selectedKey=key;ledger=new TerminalFlowTracker.Ledger();}
            refreshTracking();
            publishDisplay();
        }
    }
    @Override public void writeToNBT(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){
        super.writeToNBT(tag,registries);marker.writeToNBT(tag,"FlowMarker",registries);tag.put("FlowLedger",ledger.save());
    }
    @Override public void readFromNBT(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){
        super.readFromNBT(tag,registries);loading=true;
        try{marker.readFromNBT(tag,"FlowMarker",registries);ledger=new TerminalFlowTracker.Ledger();ledger.load(tag.getCompound("FlowLedger"));}
        finally{loading=false;}selectedKey=TerminalFlowDisplay.markerKey(marker.getStackInSlot(0));refreshTracking();
    }

    @Override public IPartModel getStaticModels() {
        boolean marked=isClientSide()?faceDisplay.item()!=null:selectedKey!=null;
        return isPowered() ? (marked?MARKED_POWERED:POWERED) : UNPOWERED;
    }

    @Override public void writeToStream(net.minecraft.network.RegistryFriendlyByteBuf data){
        super.writeToStream(data);
        var state=currentDisplay();
        data.writeBoolean(state.item()!=null);
        if(state.item()!=null){
            appeng.api.stacks.AEKey.writeKey(data,state.item());
            data.writeUtf(state.input(),64);data.writeUtf(state.output(),64);
            data.writeUtf(state.inputRate(),64);data.writeUtf(state.outputRate(),64);
            data.writeUtf(state.stock(),64);data.writeUtf(state.netRate(),64);
        }
    }
    @Override public boolean readFromStream(net.minecraft.network.RegistryFriendlyByteBuf data){
        boolean redraw=super.readFromStream(data),hadMarker=faceDisplay.item()!=null;
        if(data.readBoolean()){
            var key=appeng.api.stacks.AEKey.readKey(data);
            var next=new TerminalFlowDisplay(key,
                    data.readUtf(64),data.readUtf(64),data.readUtf(64),data.readUtf(64),data.readUtf(64),data.readUtf(64));
            faceDisplay=next;
        }else faceDisplay=TerminalFlowDisplay.EMPTY;
        return redraw||hadMarker!=(faceDisplay.item()!=null);
    }
    @Override public boolean requireDynamicRender(){return true;}
    @Override @net.neoforged.api.distmarker.OnlyIn(net.neoforged.api.distmarker.Dist.CLIENT)
    public void renderDynamic(float partialTicks,com.mojang.blaze3d.vertex.PoseStack poses,
            net.minecraft.client.renderer.MultiBufferSource buffers,int light,int overlay){
        TerminalFlowFaceRenderer.render(this,poses,buffers);
    }

    @Override public boolean isLightSource() {
        return true;
    }

    @Override public MenuType<?> getMenuType(Player player) {
        return SpacetimeInventoryTerminalRegistration.MENU.get();
    }
}
