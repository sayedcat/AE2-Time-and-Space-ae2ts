package org.ae2ts.ae2ts.terminal;

import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.slot.FakeSlot;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import java.util.*;

public final class SpacetimeInventoryMenu extends AEBaseMenu {
    public static final int PAGE_SIZE=3;
    private static final com.google.gson.Gson JSON=new com.google.gson.Gson();
    private final SpacetimeInventoryTerminalPart host;
    @GuiSync(0) public String rows="[]";
    @GuiSync(1) public String inputTotal="0";
    @GuiSync(2) public String outputTotal="0";
    @GuiSync(3) public String inputRate="0";
    @GuiSync(4) public String outputRate="0";
    @GuiSync(5) public int inputPage;
    @GuiSync(6) public int outputPage;
    @GuiSync(7) public int inputPages=1;
    @GuiSync(8) public int outputPages=1;
    @GuiSync(9) public boolean online;
    @GuiSync(10) public boolean storageView;
    @GuiSync(11) public String storageRows="[]";
    @GuiSync(12) public int storagePage;
    @GuiSync(13) public int storagePages=1;
    @GuiSync(14) public String activityRows="[]";
    @GuiSync(15) public int activityInputPage;
    @GuiSync(16) public int activityOutputPage;
    @GuiSync(17) public int activityInputPages=1;
    @GuiSync(18) public int activityOutputPages=1;
    @GuiSync(19) public boolean focused;
    private ItemStack lastMarker=ItemStack.EMPTY;
    public static final int STORAGE_PAGE_SIZE=6,ACTIVITY_PAGE_SIZE=4;
    public record ActivityRow(boolean input,String token,String name,String mod,String icon,String total,String rate,String stock){}
    private final Map<appeng.api.stacks.AEItemKey,String> activityTokens=new HashMap<>();
    private final Map<String,TerminalFlowTracker.ItemFlow> visibleActivity=new HashMap<>();
    private long nextToken;
    private String decodedActivity;
    private List<ActivityRow> activity=List.of();
    public List<ActivityRow> activityRows(){
        if(!Objects.equals(decodedActivity,activityRows)){decodedActivity=activityRows;try{activity=List.of(JSON.fromJson(activityRows,ActivityRow[].class));}catch(RuntimeException e){activity=List.of();}}
        return activity;
    }
    private final TerminalAssociatedStorage associated=new TerminalAssociatedStorage();
    private String decodedStorage;
    private List<TerminalAssociatedStorage.Row> decodedStorageRows=List.of();
    private long refresh=Long.MIN_VALUE;
    private String decodedRows;
    private List<DisplayRow> decoded=List.of();

    public SpacetimeInventoryMenu(int id,Inventory inventory,SpacetimeInventoryTerminalPart host){
        super(SpacetimeInventoryTerminalRegistration.MENU.get(),id,inventory,host);this.host=host;
        var filter=new FakeSlot(host.marker(),0){
            @Override public void set(ItemStack stack){
                if(isClientSide()||canEdit())super.set(stack.isEmpty()?ItemStack.EMPTY:stack.copyWithCount(1));
            }
            @Override public void increase(ItemStack stack){set(stack);}
            @Override public void decrease(ItemStack stack){set(ItemStack.EMPTY);}
        };
        addSlot(filter,SlotSemantics.CONFIG);
        registerClientAction("flowPage",String.class,this::setPage);
        registerClientAction("flowLocate",String.class,this::locate);
        registerClientAction("storageView",Boolean.class,this::setStorageView);
        registerClientAction("storagePage",Integer.class,this::storagePage);
        registerClientAction("storageLocate",String.class,this::locateStorage);
        registerClientAction("activitySelect",String.class,this::selectActivity);
        registerClientAction("flowOverview",this::showOverview);
    }
    public void showOverview(){
        if(isClientSide()){sendClientAction("flowOverview");return;}
        if(!canEdit())return;focused=false;storageView=false;refresh=Long.MIN_VALUE;broadcastChanges();
    }
    private boolean canEdit(){return getPlayer().containerMenu==this&&stillValid(getPlayer());}
    public void selectActivity(String token){
        if(isClientSide()){sendClientAction("activitySelect",token);return;}
        if(!canEdit()||token==null||token.length()>32)return;
        var selected=visibleActivity.get(token);
        if(selected==null||TerminalFlowTracker.recent(host).stream().noneMatch(r->r==selected))return;
        host.monitor(selected);focused=true;storageView=false;inputPage=outputPage=storagePage=0;associated.clear();refresh=Long.MIN_VALUE;broadcastChanges();
    }
    public void setPage(String value){
        if(isClientSide()){sendClientAction("flowPage",value);return;}
        if(!canEdit()||value==null||value.length()>20)return;
        try{var p=value.split(":");int direction=Integer.parseInt(p[1]);
            if(p[0].equals("in"))inputPage=Math.clamp(inputPage+Integer.signum(direction),0,inputPages-1);
            else if(p[0].equals("out"))outputPage=Math.clamp(outputPage+Integer.signum(direction),0,outputPages-1);
            else if(p[0].equals("ain"))activityInputPage=Math.clamp(activityInputPage+Integer.signum(direction),0,activityInputPages-1);
            else if(p[0].equals("aout"))activityOutputPage=Math.clamp(activityOutputPage+Integer.signum(direction),0,activityOutputPages-1);
        }catch(RuntimeException ignored){return;}
        refresh=Long.MIN_VALUE;broadcastChanges();
    }
    public void setStorageView(boolean value){
        if(isClientSide()){sendClientAction("storageView",value);return;}
        if(!canEdit())return;storageView=value;storagePage=0;associated.clear();storageRows="[]";storagePages=1;refresh=Long.MIN_VALUE;broadcastChanges();
    }
    public void storagePage(int delta){
        if(isClientSide()){sendClientAction("storagePage",delta);return;}
        if(!canEdit()||!storageView)return;storagePage=Math.clamp(storagePage+Integer.signum(delta),0,storagePages-1);publishStorage();broadcastChanges();
    }
    public List<TerminalAssociatedStorage.Row> associatedRows(){
        if(!Objects.equals(decodedStorage,storageRows)){decodedStorage=storageRows;try{decodedStorageRows=List.of(JSON.fromJson(storageRows,TerminalAssociatedStorage.Row[].class));}catch(RuntimeException ex){decodedStorageRows=List.of();}}return decodedStorageRows;
    }
    private void publishStorage(){var all=associated.rows();storagePages=Math.max(1,(all.size()+STORAGE_PAGE_SIZE-1)/STORAGE_PAGE_SIZE);storagePage=Math.clamp(storagePage,0,storagePages-1);
        int start=storagePage*STORAGE_PAGE_SIZE;storageRows=JSON.toJson(all.subList(start,Math.min(all.size(),start+STORAGE_PAGE_SIZE)));}
    public TerminalFlowLocation storageLocationRequest(String token){
        if(isClientSide()||!canEdit()||!storageView||token==null||token.length()>64||associatedRows().stream().noneMatch(r->r.locatable()&&r.token().equals(token)))return null;
        return associated.locate(host,token);
    }
    public void locateStorage(String token){
        if(isClientSide()){sendClientAction("storageLocate",token);return;}
        var target=storageLocationRequest(token);if(target==null)return;
        var row=associatedRows().stream().filter(r->r.token().equals(token)).findFirst().orElseThrow();
        if(getPlayer() instanceof net.minecraft.server.level.ServerPlayer player)net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,new TerminalFlowLocatorNetwork.Update(target.dimension(),target.pos(),target.side()==null?-1:target.side().get3DDataValue(),row.icon()));
    }
    public record DisplayRow(boolean input,String name,String location,String total,String rate,String icon,String status,
                             String sourceId,boolean locatable){}
    private record LocateRequest(String id,String icon){}
    public void locate(DisplayRow row){locate(JSON.toJson(new LocateRequest(row.sourceId(),row.icon())));}
    private void locate(String request){
        if(isClientSide()){sendClientAction("flowLocate",request);return;}
        var target=locationRequest(request);
        if(target!=null&&getPlayer() instanceof net.minecraft.server.level.ServerPlayer player){
            var r=JSON.fromJson(request,LocateRequest.class);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,new TerminalFlowLocatorNetwork.Update(
                    target.dimension(),target.pos(),target.side()==null?-1:target.side().get3DDataValue(),r.icon()));
        }
    }
    public TerminalFlowLocation locationRequest(String request){
        if(isClientSide()||!canEdit()||request==null||request.length()>1024)return null;
        try{
            var r=JSON.fromJson(request,LocateRequest.class);
            if(r==null||r.id()==null||r.icon()==null||r.icon().isEmpty())return null;
            if(displayRows().stream().noneMatch(row->row.locatable()&&r.id().equals(row.sourceId())&&r.icon().equals(row.icon())))return null;
            var actual=host.flows().rows.get(r.id());
            if(actual==null||!r.icon().equals(actual.source.icon()))return null;
            var target=TerminalFlowLocation.parse(actual.source.location());
            return target!=null&&target.matches(host.getLevel(),actual.source.icon())?target:null;
        }catch(RuntimeException ignored){return null;}
    }
    private String sourceStatus(TerminalFlowTracker.Source source,boolean flowing){
        var target=TerminalFlowLocation.parse(source.location());
        if(target!=null){
            var level=host.getLevel();
            if(!target.loaded(level))return "unloaded";
            if(!target.matches(level,source.icon()))return "removed";
        }
        return online&&flowing?"active":"history";
    }
    public List<DisplayRow> displayRows(){
        if(!Objects.equals(decodedRows,rows)){
            decodedRows=rows;
            try{decoded=List.of(JSON.fromJson(rows,DisplayRow[].class));}catch(RuntimeException e){decoded=List.of();}
        }return decoded;
    }
    private void update(){
        online=host.getMainNode().isActive();long now=host.getLevel().getGameTime();
        var marker=host.marker().getStackInSlot(0);
        if(!ItemStack.isSameItemSameComponents(marker,lastMarker)){lastMarker=marker.copy();focused=!marker.isEmpty();inputPage=outputPage=storagePage=0;associated.clear();storageRows="[]";storagePages=1;}
        publishActivity(now);
        var ledger=host.flows();inputTotal=ledger.input.total.toString();outputTotal=ledger.output.total.toString();
        inputRate=online?ledger.input.rate(now).toString():"0";outputRate=online?ledger.output.rate(now).toString():"0";
        if(storageView){associated.update(host);publishStorage();}
        // Filter before pagination so removed devices leave neither stale rows nor empty pages.
        var present=ledger.rows.values().stream().filter(r->!sourceStatus(r.source,false).equals("removed")).toList();
        var in=present.stream().filter(r->r.input.total.signum()>0).toList();
        var out=present.stream().filter(r->r.output.total.signum()>0).toList();
        inputPages=Math.max(1,(in.size()+PAGE_SIZE-1)/PAGE_SIZE);outputPages=Math.max(1,(out.size()+PAGE_SIZE-1)/PAGE_SIZE);
        inputPage=Math.clamp(inputPage,0,inputPages-1);outputPage=Math.clamp(outputPage,0,outputPages-1);
        var visible=new ArrayList<DisplayRow>();
        for(boolean input:new boolean[]{true,false}){
            var source=input?in:out;int start=(input?inputPage:outputPage)*PAGE_SIZE;
            for(int i=start;i<Math.min(source.size(),start+PAGE_SIZE);i++){
                var r=source.get(i);var counter=input?r.input:r.output;
                String rate=online?counter.rate(now).toString():"0";
                String status=sourceStatus(r.source,!rate.equals("0"));
                visible.add(new DisplayRow(input,r.source.name(),r.source.location(),counter.total.toString(),rate,r.source.icon(),status,
                        r.source.id(),!r.source.icon().isEmpty()&&!status.equals("unloaded")&&TerminalFlowLocation.parse(r.source.location())!=null));
            }
        }rows=JSON.toJson(visible);
    }
    private void publishActivity(long now){
        var all=TerminalFlowTracker.recent(host);
        activityTokens.keySet().retainAll(all.stream().map(r->r.key).toList());visibleActivity.clear();
        var sorted=all.stream().sorted(Comparator.comparing((TerminalFlowTracker.ItemFlow r)->modName(r.key),String.CASE_INSENSITIVE_ORDER)
                .thenComparing(r->net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(r.key.getItem()).toString()).thenComparing(r->r.key.getDisplayName().getString())).toList();
        var result=new ArrayList<ActivityRow>();
        for(boolean input:new boolean[]{true,false}){
            var entries=sorted.stream().filter(r->(input?r.ledger.input:r.ledger.output).total.signum()>0).toList();
            int pages=Math.max(1,(entries.size()+ACTIVITY_PAGE_SIZE-1)/ACTIVITY_PAGE_SIZE);
            if(input){activityInputPages=pages;activityInputPage=Math.clamp(activityInputPage,0,pages-1);}else{activityOutputPages=pages;activityOutputPage=Math.clamp(activityOutputPage,0,pages-1);}
            int start=(input?activityInputPage:activityOutputPage)*ACTIVITY_PAGE_SIZE;
            for(int i=start;i<Math.min(entries.size(),start+ACTIVITY_PAGE_SIZE);i++){
                var r=entries.get(i);String token=activityTokens.computeIfAbsent(r.key,k->Long.toString(++nextToken));visibleActivity.put(token,r);
                var counter=input?r.ledger.input:r.ledger.output;
                long stock=host.getMainNode().getGrid().getStorageService().getCachedInventory().get(r.key);
                result.add(new ActivityRow(input,token,r.key.getDisplayName().getString(),modName(r.key),net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(r.key.getItem()).toString(),counter.total.toString(),counter.rate(now).toString(),Long.toString(stock)));
            }
        }activityRows=JSON.toJson(result);
    }
    private static String modName(appeng.api.stacks.AEItemKey key){
        String id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(key.getItem()).getNamespace();
        return net.neoforged.fml.ModList.get().getModContainerById(id).map(c->c.getModInfo().getDisplayName()).orElse(id);
    }
    @Override public void broadcastChanges(){
        if(isServerSide()&&stillValid(getPlayer())){
            long now=host.getLevel().getGameTime();if(refresh==Long.MIN_VALUE||now!=refresh){refresh=now;update();}
        }super.broadcastChanges();
    }
    @Override public boolean stillValid(Player player){
        return super.stillValid(player)&&player.level()==host.getLevel()&&host.getHost()!=null
                &&host.getHost().getPart(host.getSide())==host&&player.distanceToSqr(host.getBlockEntity().getBlockPos().getCenter())<=64
                &&player.level().mayInteract(player,host.getBlockEntity().getBlockPos());
    }
    @Override public ItemStack quickMoveStack(Player player,int index){
        return ItemStack.EMPTY;
    }
    @Override public void clicked(int slot,int button,ClickType type,Player player){
        if(isClientSide()||canEdit()){super.clicked(slot,button,type,player);refresh=Long.MIN_VALUE;}
    }
}
