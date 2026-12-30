package org.ae2ts.ae2ts;

import appeng.parts.automation.ItemPickupStrategy;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.entity.LargeDrop;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LargeDropGameTests {
    static ItemEntity drop(GameTestHelper h, BlockPos p, Item item, long amount) {
        var e = new ItemEntity(h.getLevel(),p.getX()+.5,p.getY()+.5,p.getZ()+.5,
                new ItemStack(item, (int)Math.min(64,amount)),0,0,0);
        e.setNoGravity(true);
        e.setNoPickUpDelay();
        if (amount != e.getItem().getCount()) ((LargeDrop)e).ae2ts$count(amount);
        h.assertTrue(h.getLevel().addFreshEntity(e),"Spawn test item");
        return e;
    }

    static List<ItemEntity> near(GameTestHelper h, BlockPos p) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(p),ItemEntity::isAlive);
    }

    static long count(ItemEntity e) { return ((LargeDrop)e).ae2ts$count(); }

    static long total(GameTestHelper h, BlockPos p, Item item) {
        return near(h,p).stream().filter(e->e.getItem().is(item)).mapToLong(LargeDropGameTests::count).sum();
    }

    static void clean(GameTestHelper h, BlockPos p) {
        for (var e:near(h,p)) e.kill();
    }

    private static void vanilla(GameTestHelper h, BlockPos p, long amount, int size) {
        h.assertTrue(near(h,p).size()==size,"Expected "+size+" vanilla entities for "+amount+" got "+near(h,p).size());
        long sum=0;
        for (var e:near(h,p)) {
            h.assertFalse(((LargeDrop)e).ae2ts$hasReserve(),"No hidden items below threshold");
            h.assertFalse(e.saveWithoutId(new CompoundTag()).contains("Ae2tsGroundCount"),"Ordinary saves stay vanilla");
            h.assertTrue(e.getItem().getCount()<=e.getItem().getMaxStackSize(),"Legal stack size");
            sum+=e.getItem().getCount();
        }
        h.assertTrue(sum==amount,"Expected "+amount+" visible items but got "+sum);
    }

    @GameTest(template="empty", timeoutTicks=100)
    public static void thresholdAndVanillaMerging(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,12,1));
        boolean forced=h.getLevel().setChunkForced(p.getX()>>4,p.getZ()>>4,true);
        for (int n:new int[]{255,256,257}) {
            var q=p.above(2*(n-255));
            for(int left=n;left>0;left-=64)drop(h,q,Items.IRON_INGOT,Math.min(64,left));
        }
        var q=p.above(6);
        drop(h,q,Items.DIRT,13);drop(h,q,Items.DIRT,32);
        for (int i=0;i<4;i++)drop(h,p.above(8),Items.GOLD_INGOT,64);
        drop(h,p.above(8),Items.GOLD_INGOT,1).setTarget(UUID.randomUUID());
        drop(h,p.above(8),Items.GOLD_INGOT,1).getItem().set(DataComponents.CUSTOM_NAME,Component.literal("different"));
        drop(h,p.above(8),Items.GOLD_INGOT,1).setNeverPickUp();
        for(int i=0;i<16;i++)drop(h,p.above(10),Items.ENDER_PEARL,16);
        h.runAfterDelay(48,()->{
            vanilla(h,p,255,4);
            vanilla(h,p.above(2),256,4);
            var large=near(h,p.above(4));
            h.assertTrue(large.size()==1 && count(large.getFirst())==257,"Four full stacks plus one compact at 257");
            vanilla(h,q,45,1);
            vanilla(h,p.above(8),259,7);
            vanilla(h,p.above(10),256,16);
            var e=large.getFirst();
            var owner=UUID.randomUUID();
            e.setTarget(owner);e.setPickUpDelay(25);
            e.getItem().shrink(1);e.tick();
            vanilla(h,p.above(4),256,4);
            for (var child:near(h,p.above(4))) h.assertTrue(owner.equals(child.getTarget()) && child.hasPickUpDelay(),"Owner and pickup delay preserved");
            for (int i=0;i<=10;i+=2)clean(h,p.above(i));
            if(forced)h.getLevel().setChunkForced(p.getX()>>4,p.getZ()>>4,false);
            h.succeed();
        });
    }

    @GameTest(template="empty")
    public static void pickupPreWritebackConservesEveryWindow(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,25,1));
        var player=GameTestPlayers.create(h);
        player.setGameMode(GameType.SURVIVAL);
        int[] bag={0},mode={0};
        java.util.function.Consumer<ItemEntityPickupEvent.Pre> listener=event->{
            if(event.getPlayer()!=player)return;
            var e=event.getItemEntity();var stack=e.getItem();
            int n=Math.min(mode[0]>=5?64:mode[0]>=3?13:0,stack.getCount());
            bag[0]+=n;
            if(mode[0]==6) e.discard();
            else if(mode[0]==4) e.setItem(stack.copyWithCount(stack.getCount()-n));
            else {stack.shrink(n);e.setItem(stack);}
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            for(int amount:new int[]{64,65,80,128,255,256,257,320,321,1025})for(mode[0]=0;mode[0]<7;mode[0]++){
                player.getInventory().clearContent();bag[0]=0;
                if(mode[0]==1||mode[0]==2){
                    for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
                    if(mode[0]==1)player.getInventory().setItem(0,new ItemStack(Items.DIRT,63));
                }
                if(amount<=256){
                    for(int left=amount;left>0;left-=64)drop(h,p,Items.DIRT,Math.min(64,left));
                }else drop(h,p,Items.DIRT,amount);
                for(int i=0;i<100 && !near(h,p).isEmpty();i++){
                    var e=near(h,p).getFirst();
                    var old=e.getItem();e.setItem(old);
                    h.assertTrue(e.getItem()==old,"Same-reference writeback retains identity");
                    e.playerTouch(player);
                    int picked=player.getInventory().countItem(Items.DIRT)-(mode[0]==1?63:0);
                    long ground=total(h,p,Items.DIRT);
                    h.assertTrue(picked+bag[0]+ground==amount,"Pickup total="+amount+" mode="+mode[0]+" picked="+picked+" bag="+bag[0]+" ground="+ground);
                    if(mode[0]==1||mode[0]==2){
                        h.assertTrue(picked==(mode[0]==1?1:0),"Partial/full inventory changed wrong amount");
                        if(amount==257 && mode[0]==1)vanilla(h,p,256,4);
                        break;
                    }
                }
                if(mode[0]!=1 && mode[0]!=2)h.assertTrue(near(h,p).isEmpty(),"Inaccessible remainder: amount="+amount+" mode="+mode[0]+" ground="+total(h,p,Items.DIRT)+" bag="+bag[0]);
                clean(h,p);
            }
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
            player.getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void hopperPlaneAndInPlaceConsumption(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,28,1));
        var e=drop(h,p,Items.IRON_INGOT,321);
        var inventory=new SimpleContainer(1);
        inventory.setItem(0,new ItemStack(Items.IRON_INGOT,63));
        HopperBlockEntity.addItem(inventory,e);
        h.assertTrue(count(e)==320 && inventory.getItem(0).getCount()==64,"Partial hopper");
        HopperBlockEntity.addItem(inventory,e);
        h.assertTrue(count(e)==320,"Blocked hopper");
        inventory.clearContent();HopperBlockEntity.addItem(inventory,e);
        h.assertTrue(inventory.getItem(0).getCount()==64,"Full hopper transfer");
        vanilla(h,p,256,4);clean(h,p);
        var plane=new ItemPickupStrategy(h.getLevel(),p,Direction.DOWN,null,ItemEnchantments.EMPTY,null);
        e=drop(h,p,Items.IRON_INGOT,321);
        plane.pickUpEntity(null,(key,n,action)->1,e);
        h.assertTrue(count(e)==320,"Partial AE2 transfer");
        plane.reset();
        plane.pickUpEntity(null,(key,n,action)->n,e);
        vanilla(h,p,256,4);clean(h,p);
        e=drop(h,p,Items.IRON_INGOT,320);e.getItem().shrink(64);e.discard();
        vanilla(h,p,256,4);clean(h,p);
        e=drop(h,p,Items.ENDER_PEARL,272);e.getItem().shrink(16);e.discard();
        vanilla(h,p,256,16);clean(h,p);
        h.succeed();
    }

    @GameTest(template="empty")
    public static void legacyLoadCopyAndOverflow(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,30,1));
        var e=drop(h,p,Items.DIRT,Long.MAX_VALUE);
        var tag=e.saveWithoutId(new CompoundTag());
        var restored=new ItemEntity(EntityType.ITEM,h.getLevel());restored.load(tag);
        h.assertTrue(count(restored)==Long.MAX_VALUE && count(e.copy())==Long.MAX_VALUE,"Long.MAX_VALUE load/copy");
        restored.getItem().shrink(3);
        var again=restored.saveWithoutId(new CompoundTag());restored.load(again);
        h.assertTrue(count(restored)==Long.MAX_VALUE-3,"Repeated load does not duplicate reserve");
        var inv=new SimpleContainer(1);
        HopperBlockEntity.addItem(inv,e);
        h.assertTrue(count(e)==Long.MAX_VALUE-64 && inv.getItem(0).getCount()==64,"Maximum pile hopper");
        e.getItem().shrink(64);e.discard();
        h.assertTrue(!e.isRemoved()&&count(e)==Long.MAX_VALUE-128,"Empty window gets refilled");
        e.kill();h.assertTrue(e.isRemoved(),"Whole pile destruction");
        tag.putLong("Ae2tsGroundCount",193);restored.load(tag);
        h.assertTrue(near(h,p).isEmpty() && count(restored)==193,"No world writes from deserialization");
        h.assertTrue(h.getLevel().addFreshEntity(restored),"Load old save");
        restored.tick();vanilla(h,p,193,4);clean(h,p);
        e=drop(h,p,Items.DIRT,Long.MAX_VALUE-5);var extra=drop(h,p,Items.DIRT,11);
        e.tickCount=40;e.tick();
        h.assertTrue(count(e)==Long.MAX_VALUE && count(extra)==6,"Overflow remains separate");
        clean(h,p);h.succeed();
    }

    @GameTest(template="empty")
    public static void ae2FluixConversion(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,37,1));
        var charged=appeng.core.definitions.AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED.asItem();
        var fluix=appeng.core.definitions.AEItems.FLUIX_CRYSTAL.asItem();
        for(var item:new Item[]{charged,Items.REDSTONE,Items.QUARTZ})drop(h,p,item,321);
        for(int i=1;i<=321;i++) {
            var input=near(h,p).stream().filter(e->e.getItem().is(charged)).findFirst().orElseThrow();
            h.assertTrue(appeng.recipes.transform.TransformLogic.tryTransform(input,
                    c->c.isFluid(net.minecraft.world.level.material.Fluids.WATER)),"AE2 recipe accepted");
            if(i%64==0 || i==321){
                h.assertTrue(total(h,p,charged)==321-i && total(h,p,Items.REDSTONE)==321-i
                        && total(h,p,Items.QUARTZ)==321-i && total(h,p,fluix)==2L*i,"AE2 transformation at "+i);
            }
        }
        clean(h,p);h.succeed();
    }

    @GameTest(template="empty")
    public static void replacementConservesUnprocessedItems(GameTestHelper h) {
        var p=h.absolutePos(new BlockPos(1,35,1));
        var e=drop(h,p,Items.RAW_IRON,513);
        e.setTarget(UUID.randomUUID());e.setPickUpDelay(10);
        e.setItem(new ItemStack(Items.IRON_INGOT,64));
        h.assertTrue(total(h,p,Items.RAW_IRON)==449 && total(h,p,Items.IRON_INGOT)==64,"External replacement only converts the exposed stack");
        for(var child:near(h,p))h.assertTrue(e.getTarget().equals(child.getTarget()) && child.hasPickUpDelay(),"Split permissions");
        clean(h,p);
        e=drop(h,p,Items.PAPER,257);
        e.getItem().set(DataComponents.CUSTOM_NAME,Component.literal("processed"));
        e.tick();
        h.assertTrue(total(h,p,Items.PAPER)==257 && count(e)==64
                && near(h,p).stream().filter(d->d.getItem().has(DataComponents.CUSTOM_NAME)).count()==1,
                "Component writes affect one exposed stack only");
        clean(h,p);h.succeed();
    }
}
