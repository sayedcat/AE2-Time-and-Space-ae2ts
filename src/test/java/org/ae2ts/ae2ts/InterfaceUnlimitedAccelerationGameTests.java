package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.util.AEColor;
import appeng.core.definitions.*;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.vector.VectorResourceMode;
import org.ae2ts.ae2ts.vector.work.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class InterfaceUnlimitedAccelerationGameTests {
    private static TimeTechInterfaceHost place(GameTestHelper h, boolean part, int type) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        if (!part) {
            h.setBlock(2,1,1,switch(type) {
                case 0 -> TimeTechInterfaceRegistration.TIME_BLOCK.get();
                case 1 -> TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();
                default -> TimeTechInterfaceRegistration.SURPASS_BLOCK.get();
            });
            return (TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
        }
        var pos=h.absolutePos(new BlockPos(2,1,1));
        PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        return PartHelper.setPart(h.getLevel(),pos,Direction.UP,null,switch(type) {
            case 0 -> TimeTechInterfaceRegistration.TIME_PART.get();
            case 1 -> TimeTechInterfaceRegistration.CATCHUP_PART.get();
            default -> TimeTechInterfaceRegistration.SURPASS_PART.get();
        });
    }
    private static long configured(TimeTechInterfaceHost host) {
        return host instanceof TimeTechInterfacePart p ? p.configuredTime()
                : ((TimeTechInterfaceBlockEntity)host).vectorConnections().configuredTime();
    }
    private static boolean allowed(TimeTechInterfaceHost host,int tier) {
        return host instanceof TimeTechInterfacePart p ? p.canAccelerate(tier)
                : ((TimeTechInterfaceBlockEntity)host).vectorConnections().canAccelerate(tier);
    }
    private static void configuration(GameTestHelper h,boolean part,int type) {
        var host=place(h,part,type);
        h.runAtTickTime(80,()->{
            var logic=host.timeLogic();var config=logic.getConfig();
            var player=GameTestPlayers.create(h);
            player.setPos(host.getBlockEntity().getBlockPos().getCenter());
            if(host instanceof TimeTechInterfacePart p)p.openMenu(player,MenuLocators.forPart(p));
            else ((TimeTechInterfaceBlockEntity)host).openMenu(player,MenuLocators.forBlockEntity(host.getBlockEntity()));
            var menu=(TimeTechInterfaceMenu)player.containerMenu;
            try {
                config.setStack(0,new GenericStack(TimeKey.INSTANCE,1000));
                h.assertTrue(allowed(host,3)==(type==2),"1024x requires interface support only");
                menu.toggleUnlimited(0);
                h.assertTrue(configured(host)==(type==0?1000:Long.MAX_VALUE),
                        "Unlimited time must replace finite config threshold on block and part");
                for(int tier=0;tier<4;tier++)h.assertTrue(allowed(host,tier)==(type==2||type==1&&tier<3||type==0&&tier==0),
                        "Unlimited config respects supported multipliers");
                menu.broadcastChanges();
                h.assertTrue(menu.vectorConfiguredTime==configured(host),"Server sync sends effective time configuration");
                var label=(net.minecraft.network.chat.contents.TranslatableContents)menu.configuredTimeLabel().getContents();
                h.assertTrue(label.getArgs()[0].equals(type==0?"1":"∞"),"Panels display infinity for unlimited time and finite buckets otherwise");
                if(type>0) {
                    h.assertTrue(logic.isUnlimited(0)&&menu.isUnlimited(0),"Real menu action sets unlimited bit");
                    var saved=new CompoundTag();logic.writeToNBT(saved,h.getLevel().registryAccess());
                    logic.setUnlimited(0,false);logic.readFromNBT(saved,h.getLevel().registryAccess());
                    h.assertTrue(configured(host)==Long.MAX_VALUE,"Reload keeps effective unlimited time");
                    menu.toggleUnlimited(0);
                    h.assertTrue(configured(host)==1000&&allowed(host,0),"Turning unlimited off restores finite amount");
                    config.setStack(1,new GenericStack(AEItemKey.of(Items.DIAMOND),1));
                    menu.toggleUnlimited(1);
                    h.assertTrue(configured(host)==1000&&allowed(host,0),"Unlimited non-time slot does not unlock time");
                    menu.toggleUnlimited(0);config.setStack(0,new GenericStack(AEItemKey.of(Items.IRON_INGOT),1));
                    h.assertTrue(configured(host)==0&&allowed(host,0),"Replacing time key removes unlimited eligibility");
                    config.setStack(2,new GenericStack(TimeKey.INSTANCE,1));menu.toggleUnlimited(2);
                    config.setStack(3,new GenericStack(TimeKey.INSTANCE,1));menu.toggleUnlimited(3);
                    h.assertTrue(configured(host)==Long.MAX_VALUE,"Duplicate unlimited time slots saturate without overflow");
                    config.clear();h.assertTrue(configured(host)==0&&allowed(host,0),"Clearing config revokes eligibility");
                }
            } finally {player.closeContainer();player.getServer().getPlayerList().remove(player);}
            h.succeed();
        });
    }
    private static int progress(FurnaceBlockEntity furnace,GameTestHelper h) {
        return furnace.getItem(2).getCount()*200+furnace.saveWithoutMetadata(h.getLevel().registryAccess()).getShort("CookTime");
    }
    private static void paid(GameTestHelper h,boolean part) {
        var host=place(h,part,2);
        var target=part?new BlockPos(2,2,1):new BlockPos(4,1,1);
        h.setBlock(target,Blocks.FURNACE);
        var furnace=(FurnaceBlockEntity)h.getBlockEntity(target);
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        ((appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1)))
                .getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        if(host instanceof TimeTechInterfaceBlockEntity b) {
            int port=b.vectorConnections().reserve(Direction.EAST);
            h.assertTrue(b.vectorConnections().connect(port,h.absolutePos(target),Direction.UP),"Connect actual furnace");
        }
        h.runAtTickTime(80,()->{
            h.assertTrue(host.timeLogic().online(),"Real powered grid is online");
            var logic=host.timeLogic();logic.getConfig().clear();
            if(host instanceof TimeTechInterfacePart p) {
                while(p.resourceMode(false)!=VectorResourceMode.ITEMS)p.cycleMode(false);
                h.assertTrue(p.toggleAcceleration(3),"Unlimited 1 mB time config selects 1024x part");
            } else {
                var links=((TimeTechInterfaceBlockEntity)host).vectorConnections();
                while(links.inputMode()!=VectorResourceMode.ITEMS)links.cycleMode(false);
                h.assertTrue(links.togglePortAcceleration(1,3),"Unlimited 1 mB time config selects 1024x block");
            }
            WorkTimeCollection.refresh(host);
            var inv=logic.grid().getStorageService().getInventory();var source=logic.source();
            long cost=4_000;
            h.assertTrue(inv.insert(TimeKey.INSTANCE,cost-1,Actionable.MODULATE,source)==cost-1,"Store real finite time");
            furnace.setItem(0,new ItemStack(Items.IRON_ORE,64));furnace.setItem(1,new ItemStack(Items.COAL,64));
            Runnable tick=()->AbstractFurnaceBlockEntity.serverTick(furnace.getLevel(),furnace.getBlockPos(),furnace.getBlockState(),furnace);
            int initial=progress(furnace,h);WorkTimeAcceleration.tick(furnace,tick);
            h.assertTrue(progress(furnace,h)-initial==1,"Insufficient real time runs only native tick");
            h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==cost-1,"Failed payment consumes no time");
            inv.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,source);
            initial=progress(furnace,h);WorkTimeAcceleration.tick(furnace,tick);
            h.assertTrue(progress(furnace,h)-initial==1024,"Real furnace receives exact 1024 native ticks");
            h.assertTrue(inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,source)==0,"Exactly 4 B paid once");
            initial=progress(furnace,h);WorkTimeAcceleration.tick(furnace,tick);
            h.assertTrue(progress(furnace,h)-initial==1,"No repeat acceleration or free time after depletion");
            logic.setUnlimited(0,false);
            h.assertTrue(host.timeAccelerationTier(furnace.getBlockPos())==3,"Empty configuration remains eligible after payment; actual balance still required");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180) public static void timeBlockFiniteScope(GameTestHelper h){configuration(h,false,0);}
    @GameTest(template="empty",timeoutTicks=180) public static void catchupBlockUnlimitedConfig(GameTestHelper h){configuration(h,false,1);}
    @GameTest(template="empty",timeoutTicks=180) public static void surpassBlockUnlimitedConfig(GameTestHelper h){configuration(h,false,2);}
    @GameTest(template="empty",timeoutTicks=180) public static void timePartFiniteScope(GameTestHelper h){configuration(h,true,0);}
    @GameTest(template="empty",timeoutTicks=180) public static void catchupPartUnlimitedConfig(GameTestHelper h){configuration(h,true,1);}
    @GameTest(template="empty",timeoutTicks=180) public static void surpassPartUnlimitedConfig(GameTestHelper h){configuration(h,true,2);}
    @GameTest(template="empty",timeoutTicks=180) public static void surpassBlock1024RealPayment(GameTestHelper h){paid(h,false);}
    @GameTest(template="empty",timeoutTicks=180) public static void surpassPart1024RealPayment(GameTestHelper h){paid(h,true);}
}
