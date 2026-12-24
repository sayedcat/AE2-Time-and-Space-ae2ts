package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.entity.LargeDrop;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LargeDropGameTests {
    @GameTest(template="empty",timeoutTicks=40)
    public static void pickupPreWritebackConservesEveryWindow(GameTestHelper h){
        var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        final ItemEntity[] selected={null};final int[] bag={0},take={0};
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Pre> listener=e->{
            if(e.getItemEntity()!=selected[0])return;
            var entity=e.getItemEntity();var stack=entity.getItem();
            int n=Math.min(take[0],stack.getCount());stack.shrink(n);bag[0]+=n;
            entity.setItem(entity.getItem());
        };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(listener);
        try{
            for(int total:new int[]{64,65,80,128})for(int mode=0;mode<4;mode++){
                player.getInventory().clearContent();bag[0]=0;take[0]=mode==3?13:0;
                if(mode==1||mode==2){for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));if(mode==1)player.getInventory().setItem(0,ItemStack.EMPTY);}
                var entity=new ItemEntity(h.getLevel(),0,200,0,new ItemStack(Items.DIRT,Math.min(64,total)));
                ((LargeDrop)entity).ae2ts$count(total);entity.setNoPickUpDelay();selected[0]=entity;
                var reference=entity.getItem();entity.setItem(reference);
                h.assertTrue(entity.getItem()==reference,"Same-reference writeback preserves identity");
                for(int attempt=0;attempt<5&&!entity.isRemoved();attempt++){
                    entity.playerTouch(player);
                    long inventory=0;for(int i=0;i<player.getInventory().getContainerSize();i++)if(player.getInventory().getItem(i).is(Items.DIRT))inventory+=player.getInventory().getItem(i).getCount();
                    long ground=entity.isRemoved()?0:((LargeDrop)entity).ae2ts$count();
                    h.assertTrue(inventory+bag[0]+ground==total,"Inventory+bag+ground conserved total="+total+" mode="+mode+" attempt="+attempt+" inventory="+inventory+" bag="+bag[0]+" ground="+ground+" removed="+entity.isRemoved());
                }
                if(!entity.isRemoved())entity.kill();
            }
        }finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(listener);player.getServer().getPlayerList().remove(player);}
        h.succeed();
    }    @GameTest(template="empty",timeoutTicks=80)
    public static void mergesBeyondStackLimitAndConserves(GameTestHelper h){
        var p=h.absolutePos(new net.minecraft.core.BlockPos(2,3,2));
        var a=new ItemEntity(h.getLevel(),p.getX(),p.getY(),p.getZ(),new ItemStack(Items.IRON_INGOT,64));
        var b=new ItemEntity(h.getLevel(),p.getX(),p.getY(),p.getZ(),new ItemStack(Items.IRON_INGOT,64));
        a.setNoGravity(true);b.setNoGravity(true);a.setDeltaMovement(0,0,0);b.setDeltaMovement(0,0,0);
        h.getLevel().addFreshEntity(a);h.getLevel().addFreshEntity(b);
        h.runAfterDelay(45,()->{
            h.assertTrue(a.isRemoved()!=b.isRemoved(),"Full stacks merge into one entity");
            var kept=a.isRemoved()?b:a;var drop=(LargeDrop)kept;
            h.assertTrue(drop.ae2ts$count()==128,"Merge count conserved");
            drop.ae2ts$count(Long.MAX_VALUE);
            var saved=kept.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            var restored=new ItemEntity(net.minecraft.world.entity.EntityType.ITEM,h.getLevel());restored.load(saved);
            h.assertTrue(((LargeDrop)restored).ae2ts$count()==Long.MAX_VALUE,"Long quantity saved exactly");
            h.assertTrue(((LargeDrop)kept.copy()).ae2ts$count()==Long.MAX_VALUE,"Copy retains reserve");
            restored.getItem().shrink(3);
            h.assertTrue(((LargeDrop)restored).ae2ts$count()==Long.MAX_VALUE-3,"Partial consumption debits real quantity");
            var again=restored.saveWithoutId(new net.minecraft.nbt.CompoundTag());restored.load(again);
            h.assertTrue(((LargeDrop)restored).ae2ts$count()==Long.MAX_VALUE-3,"Reload existing object does not double reserve");
            var inventory=new SimpleContainer(1);
            HopperBlockEntity.addItem(inventory,kept);
            h.assertTrue(!kept.isRemoved()&&drop.ae2ts$count()==Long.MAX_VALUE-64&&inventory.getItem(0).getCount()==64,"Hopper withdraws one ordinary stack and retains reserve");
            kept.getItem().shrink(64);kept.discard();
            h.assertTrue(!kept.isRemoved()&&drop.ae2ts$count()==Long.MAX_VALUE-128,"In-place recipe consumption retains remaining quantity");
            var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(p.getCenter());kept.setNoPickUpDelay();
            long before=drop.ae2ts$count();kept.playerTouch(player);
            h.assertTrue(drop.ae2ts$count()==before-64&&!kept.isRemoved(),"Player pickup withdraws actual amount");
            kept.kill();h.assertTrue(kept.isRemoved(),"Destruction removes entire remaining pile");
            h.succeed();
        });
    }
}



