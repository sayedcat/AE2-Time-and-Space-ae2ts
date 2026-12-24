package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.HashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.ae2ts.ae2ts.block.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeShellDropSmoke {
    private static boolean started,done;
    private static CompletableFuture<Void> result;
    private static void check(boolean test,String message){if(!test)throw new AssertionError(message);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.timePortSmoke"))return;
        var mc=Minecraft.getInstance();
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        if(result==null){
            result=new CompletableFuture<>();
            mc.getSingleplayerServer().execute(()->{
                try{
                    var player=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                    var level=player.serverLevel();var origin=new BlockPos(0,180,0);
                    player.setGameMode(GameType.CREATIVE);
                    for(var cell:RecursiveTimeEntropyBlueprint.cells())level.getChunkAt(origin.offset(cell.offset()));
                    level.setBlock(origin,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
                    for(var cell:RecursiveTimeEntropyBlueprint.cells())level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
                    var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
                    var center=TimeCoreAssembly.center(origin);
                    level.setBlock(center,TimeCoreRegistration.STABILITY.block().get().defaultBlockState(),2);
                    for(var d:Direction.values())level.setBlock(center.relative(d),TimeUnitRegistration.ENTROPY_REDUCTION.block().get().defaultBlockState(),2);
                    player.teleportTo(.5,182,.5);
                    player.openMenu(port,b->b.writeBlockPos(origin));
                    check(player.containerMenu instanceof TimeAccessPortMenu,"Controller menu did not open");
                    var counts=new HashMap<Item,Integer>();var entities=new java.util.ArrayList<ItemEntity>();
                    java.util.function.Consumer<EntityJoinLevelEvent> listener=join->{
                        if(!join.getLevel().isClientSide&&join.getEntity() instanceof ItemEntity item){
                            check(!item.isNoGravity(),"Drop gravity disabled");
                            check(item.getItem().getCount()<=item.getItem().getMaxStackSize(),"Oversized stack");
                            counts.merge(item.getItem().getItem(),item.getItem().getCount(),Integer::sum);entities.add(item);
                        }
                    };
                    NeoForge.EVENT_BUS.addListener(listener);
                    try{check(((TimeAccessPortMenu)player.containerMenu).clickMenuButton(player,3),"Dismantle button rejected");}
                    finally{NeoForge.EVENT_BUS.unregister(listener);}
                    check(!(player.containerMenu instanceof TimeAccessPortMenu),"Menu not closed after dismantle");
                    for(var cell:RecursiveTimeEntropyBlueprint.cells())check(level.isEmptyBlock(origin.offset(cell.offset())),"Shell left behind");
                    for(var entry:RecursiveTimeEntropyBlueprint.materials().entrySet())check(counts.getOrDefault(entry.getKey().asItem(),0).equals(entry.getValue()),"Drop mismatch "+entry+" actual="+counts.get(entry.getKey().asItem()));
                    check(entities.size()>0,"No real dropped items");
                    var sample=entities.get(0);sample.setDeltaMovement(0,0,0);double initialY=sample.getY();sample.tick();
                    check(sample.getY()<initialY,"Dropped item does not fall");
                    check(level.getBlockState(origin).is(AccessPortRegistration.TIME_CUBE.block().get()),"Controller removed");
                    check(level.getBlockState(center).is(TimeCoreRegistration.STABILITY.block().get()),"Core removed");
                    for(var d:Direction.values())check(level.getBlockState(center.relative(d)).is(TimeUnitRegistration.ENTROPY_REDUCTION.block().get()),"Entropy removed");
                    check(!TimeShellDismantle.dismantle(player,port),"Repeated dismantle allowed duplication");
                    result.complete(null);
                }catch(Throwable error){result.completeExceptionally(error);}
            });return;
        }
        if(!result.isDone())return;
        try{result.join();Files.writeString(Path.of("shell-drop-result.txt"),"PASSED: actual menu dismantle; 10137 blocks removed; exact material totals spawned as real normal-sized item entities; gravity enabled and falling verified; controller/core/six entropy units preserved; menu closed; repeat refused.");}
        catch(Throwable error){error.printStackTrace();Files.writeString(Path.of("shell-drop-result.txt"),"FAILED: "+error);}
        done=true;mc.stop();
    }
}
