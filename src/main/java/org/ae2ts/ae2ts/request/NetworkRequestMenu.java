package org.ae2ts.ae2ts.request;

import appeng.api.stacks.*;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.slot.FakeSlot;
import appeng.util.inv.AppEngInternalInventory;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpatialAccess;
import java.util.*;

public final class NetworkRequestMenu extends AEBaseMenu {
    public static final appeng.menu.SlotSemantic INPUT_MARK=SlotSemantics.register("AE2TS_REQUEST_INPUT",false);
    public static final appeng.menu.SlotSemantic OUTPUT_MARK=SlotSemantics.register("AE2TS_REQUEST_OUTPUT",false);
    public static final appeng.menu.SlotSemantic CACHE_MARK=SlotSemantics.register("AE2TS_REQUEST_CACHE",false);
    public static final int CACHE_ROWS=6;
    private final NetworkRequestBlockEntity host;
    private final AppEngInternalInventory cacheIcons=new AppEngInternalInventory(null,CACHE_ROWS,1);
    private final Map<Integer,AEKey> cacheActions=new HashMap<>();
    private int nextToken;
    @GuiSync(0) public String ruleData="";
    @GuiSync(1) public String cacheData="";
    @GuiSync(2) public String cached="0";
    @GuiSync(3) public int clearSeconds=120;
    @GuiSync(4) public boolean online;
    @GuiSync(5) public boolean cacheView;
    @GuiSync(6) public int cacheOffset;
    @GuiSync(7) public int cacheSize;
    public NetworkRequestMenu(int id,Inventory inv,NetworkRequestBlockEntity host){
        super(NetworkRequestRegistration.MENU.get(),id,inv,host);this.host=host;
        var inventory=isClientSide()?new AppEngInternalInventory(null,NetworkRequestBlockEntity.RULE_COUNT,1):host.markers;
        for(int i=0;i<NetworkRequestBlockEntity.RULE_COUNT;i++)addSlot(new FakeSlot(inventory,i){
            @Override public void set(ItemStack stack){if(isClientSide()||editable())super.set(stack.isEmpty()?ItemStack.EMPTY:stack.copyWithCount(1));}
            @Override public void increase(ItemStack stack){set(stack);}
            @Override public void decrease(ItemStack stack){set(ItemStack.EMPTY);}
        },i%2==0?INPUT_MARK:OUTPUT_MARK);
        for(int i=0;i<CACHE_ROWS;i++){
            final int row=i;
            addSlot(new FakeSlot(cacheIcons,i){
            @Override public boolean canSetFilterTo(ItemStack stack){return false;}
            @Override public void set(ItemStack stack){if(isClientSide())cacheIcons.setItemDirect(row,stack);}
            @Override public void increase(ItemStack stack){}
            @Override public void decrease(ItemStack stack){}
        },CACHE_MARK);
        }
        createPlayerInventorySlots(inv);
        registerClientAction("requestRule",String.class,this::configure);
        registerClientAction("requestView",String.class,this::view);
        registerClientAction("requestCache",String.class,this::cacheAction);
        registerClientAction("requestToggle",Integer.class,this::toggle);
    }
    private boolean editable(){return getPlayer().containerMenu==this&&stillValid(getPlayer());}
    public void toggle(int index){
        if(index<0||index>=NetworkRequestBlockEntity.RULE_COUNT)return;
        if(isClientSide()){sendClientAction("requestToggle",index);return;}
        if(editable()){host.toggle(index);broadcastChanges();}
    }
    public void configure(String value){
        if(isClientSide()){if(value!=null&&value.length()<=64)sendClientAction("requestRule",value);return;}
        if(!editable()||value==null||value.length()>64)return;
        try{var p=value.split(":");if(p.length!=3)return;host.configure(Integer.parseInt(p[0]),Integer.parseInt(p[1]),Long.parseLong(p[2]));broadcastChanges();}catch(RuntimeException ignored){}
    }
    public void view(String value){
        if(isClientSide()){if(value!=null&&value.length()<=32)sendClientAction("requestView",value);return;}
        if(!editable()||value==null||value.length()>32)return;
        try{var p=value.split(":");if(p.length!=2)return;cacheView=Integer.parseInt(p[0])==1;cacheOffset=Math.clamp(Integer.parseInt(p[1]),0,Math.max(0,host.cacheEntries().size()-CACHE_ROWS));broadcastChanges();}catch(RuntimeException ignored){}
    }
    public void cacheAction(String value){
        if(isClientSide()){if(value!=null&&value.length()<=32)sendClientAction("requestCache",value);return;}
        if(!editable()||!cacheView||value==null||value.length()>32)return;
        try{var p=value.split(":");if(p.length!=2)return;var key=cacheActions.get(Integer.parseInt(p[1]));if(key==null)return;
            if(p[0].equals("allow"))host.admitCache(key);else if(p[0].equals("delete"))host.clearCache(key);broadcastChanges();
        }catch(RuntimeException ignored){}
    }
    public NetworkRequestRule rule(int index){return NetworkRequestRule.at(Integer.parseInt(row(ruleData,index,0,"2")));}
    public String target(int index){return row(ruleData,index,1,"0");}
    public boolean enabled(int index){return row(ruleData,index,2,"1").equals("1");}
    public String cacheAmount(int row){return row(cacheData,row,1,"");}
    public String cacheToken(int row){return row(cacheData,row,0,"-1");}
    private static String row(String value,int index,int column,String fallback){
        var rows=value.split(";",-1);if(index<0||index>=rows.length)return fallback;var parts=rows[index].split(":",-1);return column<parts.length&&!parts[column].isEmpty()?parts[column]:fallback;
    }
    @Override public void broadcastChanges(){
        if(isServerSide()&&stillValid(getPlayer())){
            var config=new StringBuilder();for(int i=0;i<NetworkRequestBlockEntity.RULE_COUNT;i++)config.append(host.rule(i).ordinal()).append(':').append(host.target(i)).append(':').append(host.enabled(i)?1:0).append(';');ruleData=config.toString();
            cached=host.cacheTotal().toString();clearSeconds=(host.clearRemaining()+19)/20;online=host.node.isActive();
            cacheSize=host.cacheEntries().size();cacheOffset=Math.min(cacheOffset,Math.max(0,cacheSize-CACHE_ROWS));
            if(cacheView){
                var entries=new ArrayList<>(host.cacheEntries().entrySet());var data=new StringBuilder();
                var previous=new HashMap<AEKey,Integer>();cacheActions.forEach((token,key)->previous.put(key,token));cacheActions.clear();
                for(int row=0;row<CACHE_ROWS;row++){
                    int index=cacheOffset+row;ItemStack icon=ItemStack.EMPTY;
                    if(index<entries.size()){
                        var entry=entries.get(index);int token=previous.computeIfAbsent(entry.getKey(),key->++nextToken);cacheActions.put(token,entry.getKey());
                        icon=entry.getKey() instanceof AEItemKey item?item.toStack(1):GenericStack.wrapInItemStack(entry.getKey(),0);
                        data.append(token).append(':').append(entry.getValue());
                    }data.append(';');cacheIcons.setItemDirect(row,icon);
                }cacheData=data.toString();
            }else{cacheActions.clear();cacheData="";for(int i=0;i<CACHE_ROWS;i++)cacheIcons.setItemDirect(i,ItemStack.EMPTY);}
        }super.broadcastChanges();
    }
    @Override public boolean stillValid(Player player){return super.stillValid(player)&&!host.isRemoved()
            &&player.level()==host.getLevel()&&player.level().getBlockEntity(host.getBlockPos())==host
            &&player.distanceToSqr(host.getBlockPos().getCenter())<=64&&SpatialAccess.mayEdit(player,host.getBlockPos());}
    @Override public void clicked(int slot,int button,ClickType type,Player player){if(isClientSide()||editable())super.clicked(slot,button,type,player);}
    @Override public ItemStack quickMoveStack(Player player,int slot){
        if(slot>=NetworkRequestBlockEntity.RULE_COUNT+CACHE_ROWS&&slot<slots.size()&&editable()){
            for(int i=0;i<NetworkRequestBlockEntity.RULE_COUNT;i++)if(!slots.get(i).hasItem()){slots.get(i).set(slots.get(slot).getItem());break;}
        }return ItemStack.EMPTY;
    }
}
