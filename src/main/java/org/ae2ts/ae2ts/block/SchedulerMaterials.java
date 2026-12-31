package org.ae2ts.ae2ts.block;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;

public final class SchedulerMaterials implements AutoCloseable {
    private final ServerPlayer player;
    private final MEStorage storage;
    private final IActionSource source;
    private final boolean creative;
    private final Map<Item,List<ItemStack>> held=new LinkedHashMap<>();
    private final Map<Item,Integer> consumed=new HashMap<>();
    private final Map<Item,Integer> reserved=new HashMap<>();
    private final Set<ItemStack> inventoryStacks=Collections.newSetFromMap(new IdentityHashMap<>());
    private SchedulerMaterials(ServerPlayer player,IGrid grid,WirelessAccessPointBlockEntity access){
        this.player=player;creative=player.getAbilities().instabuild;storage=grid==null?null:grid.getStorageService().getInventory();source=IActionSource.ofPlayer(player,access);
    }
    public static ItemStack heldScheduler(ServerPlayer p){
        if(p.getMainHandItem().getItem() instanceof StructureSchedulerItem)return p.getMainHandItem();
        return p.getOffhandItem().getItem() instanceof StructureSchedulerItem?p.getOffhandItem():ItemStack.EMPTY;
    }
    public static SchedulerMaterials reserve(ServerPlayer p,Map<Item,Integer> needs,boolean partial){
        return reserve(p,needs,partial,false);
    }
    public static SchedulerMaterials reserveInventory(ServerPlayer p,Map<Item,Integer> needs){
        return reserve(p,needs,false,true);
    }
    private static boolean usable(ItemStack stack,Item item){
        // The scheduler places a default block state and cannot restore a port's carried stock.
        return stack.is(item) && !(item==AccessPortRegistration.TIME_CUBE.item().get()
                && stack.has(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA));
    }
    private static SchedulerMaterials reserve(ServerPlayer p,Map<Item,Integer> needs,boolean partial,boolean inventoryOnly){
        IGrid grid=null;WirelessAccessPointBlockEntity access=null;
        var link=inventoryOnly?null:StructureSchedulerItem.connection(heldScheduler(p));
        if(!p.getAbilities().instabuild&&!needs.isEmpty()&&link!=null){
            var level=p.server.getLevel(link.dimension());
            if(level==null||!level.hasChunkAt(link.pos())||!(level.getBlockEntity(link.pos()) instanceof WirelessAccessPointBlockEntity bound)||bound.isRemoved()||!bound.isActive()||(grid=bound.getGrid())==null){grid=null;}
            // Binding grants remote material access through this live anchor;
            // the builder's position and dimension do not affect connectivity.
            if(grid!=null)access=(WirelessAccessPointBlockEntity)level.getBlockEntity(link.pos());
        }
        var reservation=new SchedulerMaterials(p,grid,access);
        if(reservation.creative||needs.isEmpty())return reservation;
        var wanted=new LinkedHashMap<Item,Integer>();
        for(var need:needs.entrySet()){
            int inBag=(int)Math.min(need.getValue(),p.getInventory().items.stream().filter(s->usable(s,need.getKey())).mapToLong(ItemStack::getCount).sum());
            int n=inBag;
            if(grid!=null&&n<need.getValue())n+=(int)Math.min(need.getValue()-n,reservation.storage.extract(AEItemKey.of(need.getKey()),need.getValue()-n,Actionable.SIMULATE,reservation.source));
            if(!partial && n<need.getValue()){
                shortage(p,need.getKey(),need.getValue()-n);
                return null;
            }
            wanted.put(need.getKey(),n);
        }
        if(partial&&wanted.values().stream().noneMatch(n->n>0)){
            var first=needs.entrySet().iterator().next();
            shortage(p,first.getKey(),first.getValue());
            return null;
        }
        try{
            for(var need:wanted.entrySet()){
                int left=need.getValue();var stacks=new ArrayList<ItemStack>();reservation.held.put(need.getKey(),stacks);
                for(var stack:p.getInventory().items)if(left>0&&usable(stack,need.getKey())){int n=Math.min(left,stack.getCount());var extracted=stack.split(n);stacks.add(extracted);reservation.inventoryStacks.add(extracted);left-=n;}
                if(grid!=null&&left>0){
                    long got=reservation.storage.extract(AEItemKey.of(need.getKey()),left,Actionable.MODULATE,reservation.source);
                    while(got>0){int n=(int)Math.min(64,got);stacks.add(new ItemStack(need.getKey(),n));got-=n;left-=n;}
                }
                if(left>0){reservation.close();shortage(p,need.getKey(),left);return null;}
                reservation.reserved.put(need.getKey(),need.getValue());
            }
            p.getInventory().setChanged();return reservation;
        }catch(RuntimeException e){reservation.close();throw e;}
    }
    private static void shortage(ServerPlayer p,Item item,int missing){
        p.displayClientMessage(Component.literal("还缺 ").append(item.getDescription()).append(" × "+missing)
                .withStyle(net.minecraft.ChatFormatting.RED),true);
    }
    public int available(Item item){return creative?Integer.MAX_VALUE:reserved.getOrDefault(item,0)-consumed.getOrDefault(item,0);}
    public void placed(Item item){if(!creative)consumed.merge(item,1,Integer::sum);}
    @Override public void close(){
        for(var entry:held.entrySet()){
            int spent=consumed.getOrDefault(entry.getKey(),0);
            for(var stack:entry.getValue()){
                int used=Math.min(spent,stack.getCount());stack.shrink(used);spent-=used;
                if(stack.isEmpty())continue;
                if(storage!=null&&!inventoryStacks.contains(stack)){long inserted=storage.insert(AEItemKey.of(stack),stack.getCount(),Actionable.MODULATE,source);stack.shrink((int)inserted);}
                if(!stack.isEmpty()&&!player.getInventory().add(stack))player.drop(stack,false);
            }
        }
        held.clear();reserved.clear();consumed.clear();inventoryStacks.clear();player.getInventory().setChanged();
    }
}


