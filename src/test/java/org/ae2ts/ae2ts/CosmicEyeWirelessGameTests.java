package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.IActionSource;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.cosmiceye.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CosmicEyeWirelessGameTests {
    private static void pulse(CosmicEyeBlockEntity eye){
        try{var f=CosmicEyeBlockEntity.class.getDeclaredField("lastPulse");f.setAccessible(true);f.setLong(eye,eye.getLevel().getGameTime()-20);eye.tick();}catch(Exception e){throw new RuntimeException(e);}
    }
    @GameTest(template="empty",timeoutTicks=360)
    public static void realBlueprintSchedulerNetworkAndDismantle(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(512,30,512));
        for(int x=(origin.getX()-31)>>4;x<=(origin.getX()+31)>>4;x++)for(int z=(origin.getZ()-31)>>4;z<=(origin.getZ()+31)>>4;z++){level.getChunk(x,z);level.setChunkForced(x,z,true);}
        level.setBlock(origin,CosmicEyeRegistration.BLOCK.get().defaultBlockState().setValue(CosmicEyeBlock.FACING,Direction.UP),3);
        var eye=(CosmicEyeBlockEntity)level.getBlockEntity(origin);var player=GameTestPlayers.create(h);player.setPos(origin.getCenter());player.getAbilities().instabuild=true;
        h.assertTrue(CosmicEyeStructure.cells().size()==10573&&CosmicEyeStructure.materials().size()==8,"Exact approved blueprint and eight materials");
        var blocked=CosmicEyeStructure.cells().getFirst().at(origin);level.setBlock(blocked,Blocks.BEDROCK.defaultBlockState(),3);
        h.assertFalse(CosmicEyeOperations.build(player,eye),"Obstruction refuses build");level.removeBlock(blocked,false);
        player.getAbilities().instabuild=false;h.assertFalse(CosmicEyeOperations.build(player,eye),"Missing materials refuse build");
        player.getInventory().setItem(0,new net.minecraft.world.item.ItemStack(CosmicEyeStructure.cells().getFirst().block(),1));
        h.assertTrue(CosmicEyeOperations.build(player,eye)&&player.getInventory().getItem(0).isEmpty()&&level.getBlockState(blocked).is(CosmicEyeStructure.cells().getFirst().block()),"Survival partial build spends exactly one available material");
        player.getAbilities().instabuild=true;h.assertTrue(CosmicEyeOperations.build(player,eye),"Scheduler builds approved structure");
        h.assertTrue(CosmicEyeStructure.matches(level,origin),"All blueprint members formed");
        var air=origin.below(5);h.assertTrue(level.isEmptyBlock(air),"No central neck added");
        var receiverPos=origin.above();var senderPos=origin.offset(80,0,0);
        level.getChunkAt(senderPos);level.setChunkForced(senderPos.getX()>>4,senderPos.getZ()>>4,true);
        var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("extendedae_plus:wireless_transceiver"));
        h.assertTrue(block!=Blocks.AIR,"Real EAEP transceiver installed");
        level.setBlock(receiverPos,block.defaultBlockState(),3);level.setBlock(senderPos,block.defaultBlockState(),3);
        level.setBlock(senderPos.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(5,()->{try{
            var sender=level.getBlockEntity(senderPos);var receiver=level.getBlockEntity(receiverPos);
            var cls=sender.getClass();var master=cls.getDeclaredMethod("setMasterMode",boolean.class);master.setAccessible(true);master.invoke(sender,true);
            cls.getMethod("setPlacerId",java.util.UUID.class).invoke(sender,player.getUUID());cls.getMethod("setPlacerId",java.util.UUID.class).invoke(receiver,player.getUUID());
            cls.getMethod("setFrequencyForced",long.class).invoke(sender,987654L);cls.getMethod("setFrequencyForced",long.class).invoke(receiver,987654L);
            h.assertTrue(level.getCapability(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,origin)!=null,"Eye discoverable via AE capability");
        }catch(ReflectiveOperationException e){throw new RuntimeException(e);}});
        h.runAtTickTime(100,()->{
            try{var sender=level.getBlockEntity(senderPos);var n=(appeng.api.networking.IGridNode)sender.getClass().getMethod("getGridNode").invoke(sender);
                h.assertTrue(n.getGrid()==eye.mainNode().getGrid(),"Eye shares actual EAEP wireless sender network");
            }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
            h.assertTrue(eye.mainNode().isActive()&&eye.formed(),"Actual active wireless AE node and full structure");
            var tag=new net.minecraft.nbt.CompoundTag();
            org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.cosmicEyeData(tag,eye);
            h.assertTrue(tag.getInt("ae2ts:cosmic_eye_formed")==1&&tag.getBoolean("ae2ts:cosmic_eye_online"),"Jade server data formed and online");
            h.assertTrue(org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.cosmicEyeStatusLines(tag).size()==2,"Jade exactly two status lines");
            var stock=new KeyCounter();boolean[] reject={false};long[] cap={Long.MAX_VALUE};
            eye.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Particle capacity");}
                public long insert(AEKey k,long n,Actionable a,IActionSource source){if(reject[0])return 0;long accepted=Math.min(n,cap[0]);if(a==Actionable.MODULATE)stock.add(k,accepted);return accepted;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            var time=new org.ae2ts.ae2ts.storage.TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1K.toStack(),null);
            eye.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(time));
            var alpha=AEItemKey.of(ModItem.ALPHA_POSITIVE_PARTICLE.get());var beta=AEItemKey.of(ModItem.BETA_NEGATIVE_PARTICLE.get());
            level.setDayTime(1000);pulse(eye);
            h.assertTrue(stock.get(alpha)==1024&&stock.get(beta)==0&&time.amountMilliBuckets().longValueExact()==512000,"Day: exact 1024 alpha and 512 B into real time cell");
            for(int i=0;i<1000;i++)eye.tick();h.assertTrue(stock.get(alpha)==1024,"Repeated same-tick calls do not multiply output");
            level.setDayTime(13000);pulse(eye);
            h.assertTrue(stock.get(beta)==1024&&time.amountMilliBuckets().longValueExact()==1024000,"Night: exact beta and time");
            reject[0]=true;time.insert(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,IActionSource.empty());long full=time.amountMilliBuckets().longValueExact();pulse(eye);
            h.assertTrue(stock.get(beta)==1024&&time.amountMilliBuckets().longValueExact()==full,"Full network creates no overflow");
            reject[0]=false;cap[0]=37;pulse(eye);h.assertTrue(stock.get(beta)==1061,"Partial capacity accepts exactly 37");cap[0]=Long.MAX_VALUE;
            var cell=CosmicEyeStructure.cells().getFirst();var damaged=cell.at(origin);level.removeBlock(damaged,false);pulse(eye);
            h.assertFalse(eye.formed(),"Remote shell damage immediately stops production");h.assertTrue(stock.get(beta)==1061,"Damage blocks further particles");
            level.setBlock(damaged,cell.state(),3);
            h.runAfterDelay(21,()->{
                h.assertTrue(eye.formed(),"Repaired structure forms again");
                var before=stock.get(beta);pulse(eye);h.assertTrue(stock.get(beta)==before+1024,"Repair resumes one pulse without backlog");
                var saved=eye.saveWithoutMetadata(level.registryAccess());h.assertFalse(saved.contains("StoredItems")||saved.contains("Time"),"No generated inventory or offline debt in NBT");
                var menu=new CosmicEyeMenu(123,player.getInventory(),eye);h.assertTrue(menu.stillValid(player)&&menu.value(0)==1&&menu.value(1)==1,"Real menu status and access");
                player.setPos(origin.offset(20,0,0).getCenter());h.assertFalse(menu.clickMenuButton(player,0),"Forged distant dismantle rejected");player.setPos(origin.getCenter());
                var foreign=CosmicEyeStructure.cells().get(1).at(origin);level.setBlock(foreign,Blocks.BEDROCK.defaultBlockState(),3);
                h.assertTrue(menu.clickMenuButton(player,0),"Menu dismantles remaining shell");
                h.assertTrue(level.getBlockEntity(origin)==eye&&level.getBlockState(foreign).is(Blocks.BEDROCK),"Core and foreign replacements survive");
                for(var c:CosmicEyeStructure.cells())if(!c.core()&&!c.at(origin).equals(foreign))h.assertTrue(level.isEmptyBlock(c.at(origin)),"Every shell member destroyed");
                h.assertFalse(eye.formed(),"Dismantled core stops producing");
                level.removeBlock(origin,false);level.removeBlock(origin.above(),false);level.removeBlock(foreign,false);
                for(var entity:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(origin).inflate(64)))entity.discard();
                for(int x=(origin.getX()-31)>>4;x<=(origin.getX()+31)>>4;x++)for(int z=(origin.getZ()-31)>>4;z<=(origin.getZ()+31)>>4;z++)level.setChunkForced(x,z,false);
                level.getServer().getPlayerList().remove(player);h.succeed();
            });
        });
    }
}
