package org.ae2ts.ae2ts.spatial;

import appeng.util.inv.AppEngInternalInventory;
import appeng.api.inventories.InternalInventory;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class SpatialPatternMenu extends AbstractContainerMenu {
    public static final int VISIBLE=36;
    private String query="";
    private boolean hideEmpty;
    private java.util.Set<net.minecraft.resources.ResourceLocation> localizedItems=java.util.Set.of();
    private int[] mapping=new int[0];
    private long[] revisions=new long[0];
    private final SpatialModuleBlockEntity host;
    private final InternalInventory inventory;
    private final SpatialPatternGroup group;
    private final ContainerData data;
    private final boolean client;
    public SpatialPatternMenu(int id,Inventory player,RegistryFriendlyByteBuf buf){this(id,player,player.player.level().getBlockEntity(buf.readBlockPos()) instanceof SpatialModuleBlockEntity be?be:null);}
    public SpatialPatternMenu(int id,Inventory player,SpatialModuleBlockEntity host){
        super(SpatialRegistration.PATTERNS.get(),id);this.host=host;
        client=player.player.level().isClientSide;
        group=!client&&host!=null?SpatialPatternGroup.find(host):null;
        inventory=group!=null&&group.controller()!=null?group.inventory():new AppEngInternalInventory(null,client?VISIBLE:0,1);
        data=new SimpleContainerData(8);
        if(!client){data.set(1,inventory.size());data.set(2,group==null||group.controller()==null?0:group.modules().size());rebuildView();}
        addDataSlots(data);
        var container=inventory.toContainer();
        for(int i=0;i<VISIBLE;i++){
            final int visible=i;
            addSlot(new Slot(container,i,8+i%9*18,31+i/9*18){
                private int actual(){return client?visible:mapping[data.get(0)*9+visible];}
                @Override public boolean isActive(){return data.get(0)*9+visible<matchedSlots();}
                @Override public ItemStack getItem(){return isActive()?inventory.getStackInSlot(actual()):ItemStack.EMPTY;}
                @Override public void set(ItemStack stack){if(client||isActive())inventory.setItemDirect(actual(),stack);setChanged();}
                @Override public ItemStack remove(int amount){return isActive()?inventory.extractItem(actual(),amount,false):ItemStack.EMPTY;}
                @Override public boolean mayPlace(ItemStack stack){return isActive()&&SpatialPatternRules.accepts(stack);}
                @Override public boolean mayPickup(Player player){return isActive()&&stillValid(player);}
                @Override public int getMaxStackSize(){return 1;}
                @Override public void setChanged(){if(group!=null&&isActive())group.modules().get(actual()/512).inventoryChanged();}
            });
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(player,9+row*9+col,8+col*18,117+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(player,col,8+col*18,175));
    }
    public int page(){return data.get(0);}
    public int matchedSlots(){return data.get(3)&65535;}
    public int maxRow(){return Math.max(0,(matchedSlots()+8)/9-4);}
    public long active(){long value=0;for(int i=0;i<4;i++)value|=(long)(data.get(4+i)&65535)<<(16*i);return value;}
    public void setView(Player player,String text,boolean hide){
        setView(player,text,hide,java.util.Set.of());
    }
    public void setView(Player player,String text,boolean hide,java.util.Set<net.minecraft.resources.ResourceLocation> localized){
        if(client||!stillValid(player)||text.length()>128)return;
        query=text.strip().toLowerCase(java.util.Locale.ROOT);hideEmpty=hide;localizedItems=java.util.Set.copyOf(localized);data.set(0,0);rebuildView();broadcastChanges();
    }
    private void rebuildView(){
        if(client)return;
        var found=new java.util.ArrayList<Integer>();
        for(int i=0;i<inventory.size();i++){
            var stack=inventory.getStackInSlot(i);
            if(stack.isEmpty()){if(!hideEmpty&&query.isEmpty())found.add(i);continue;}
            boolean match=query.isEmpty();
            if(!match){
                var details=appeng.api.crafting.PatternDetailsHelper.decodePattern(stack,host.getLevel());
                if(details!=null)for(var output:details.getOutputs())if(output.what() instanceof appeng.api.stacks.AEItemKey item){
                    var result=item.toStack();
                    if(result.getHoverName().getString().toLowerCase(java.util.Locale.ROOT).contains(query)
                        ||net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem()).toString().contains(query)
                        ||localizedItems.contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem())))match=true;
                }
            }
            if(match)found.add(i);
        }
        mapping=found.stream().mapToInt(Integer::intValue).toArray();data.set(3,mapping.length);data.set(0,Math.clamp(page(),0,maxRow()));
        revisions=group==null?new long[0]:group.modules().stream().mapToLong(SpatialModuleBlockEntity::revision).toArray();
    }
    @Override public void broadcastChanges(){
        if(!client){
            boolean changed=group!=null&&group.modules().size()!=revisions.length;
            if(group!=null)for(int i=0;!changed&&i<revisions.length;i++)changed=revisions[i]!=group.modules().get(i).revision();
            if(changed&&(!query.isEmpty()||hideEmpty))rebuildView();
            if(group!=null&&group.controller()!=null){long n=group.controller().spatial().activeCrafts();for(int i=0;i<4;i++)data.set(4+i,(int)(n>>>(i*16))&65535);}
        }
        super.broadcastChanges();
    }
    public int totalSlots(){return data.get(1)&65535;}
    public int moduleCount(){return data.get(2);}
    public int pages(){return maxRow()+1;}
    @Override public boolean clickMenuButton(Player player,int id){
        if(!stillValid(player)||client)return false;
        int target=switch(id){case 0->page()-1;case 1->page()+1;case 2->0;case 3->maxRow();default->id>=1000?id-1000:-1;};
        if(target<0||target>maxRow())return false;
        data.set(0,target);broadcastChanges();return true;
    }
    @Override public boolean stillValid(Player player){
        if(host==null||!host.isPattern()||host.isRemoved()||player.level()!=host.getLevel()||!player.level().hasChunkAt(host.getBlockPos())||player.level().getBlockEntity(host.getBlockPos())!=host||player.distanceToSqr(host.getBlockPos().getCenter())>64||!SpatialAccess.mayEdit(player,host.getBlockPos()))return false;
        if(client)return true;
        if(group==null||!group.intact())return false;
        if(group.controller()!=null&&!SpatialAccess.mayEdit(player,group.controller().getBlockPos()))return false;
        return group.modules().stream().allMatch(m->!m.isRemoved()&&player.level().hasChunkAt(m.getBlockPos())&&player.level().getBlockEntity(m.getBlockPos())==m&&SpatialAccess.mayEdit(player,m.getBlockPos()));
    }
    @Override public void clicked(int slot,int button,ClickType type,Player player){if(player.level().isClientSide||stillValid(player))super.clicked(slot,button,type,player);}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size()||!stillValid(player))return ItemStack.EMPTY;
        var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;
        var stack=slot.getItem();var original=stack.copy();
        if(index<VISIBLE){if(!moveItemStackTo(stack,VISIBLE,slots.size(),true))return ItemStack.EMPTY;}
        else {
            if(!SpatialPatternRules.accepts(stack))return ItemStack.EMPTY;
            var remainder=inventory.addItems(stack);
            if(remainder.getCount()==stack.getCount())return ItemStack.EMPTY;
            stack.setCount(remainder.getCount());
        }
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return original;
    }
}
