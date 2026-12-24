package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.*;
import org.ae2ts.ae2ts.hollow.*;

/** Real formed structures with the user's rendering-mod versions and configuration. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class PackRenderClientSmoke {
    private static final BlockPos T=new BlockPos(0,100,0),H=new BlockPos(120,100,0);
    private static boolean opened,done;private static int stage;private static long deadline,next;
    private static CompletableFuture<Void> work;
    private static java.util.concurrent.Future<org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlan> plan;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);System.out.println("PACK_RENDER "+message);}
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static void camera(net.minecraft.server.level.ServerPlayer p,double x,double y,double z,BlockPos target){
        var d=target.getCenter().subtract(x,y+1.62,z).normalize();
        p.connection.teleport(x,y,z,(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.asin(d.y)));
    }
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.packRenderSmoke"))return;var mc=Minecraft.getInstance();if(mc.getOverlay()!=null)return;
        try{
            mc.options.pauseOnLostFocus=false;
            if(!opened){opened=true;deadline=System.nanoTime()+600_000_000_000L;mc.options.renderDistance().set(12);mc.createWorldOpenFlows().openWorld(Boolean.getBoolean("ae2ts.actualPack")?"PackCopy":"VectorSmoke",mc::stop);return;}
            checkTime();if(mc.player==null||mc.level==null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+8_000_000_000L;}
            if(System.nanoTime()<next)return;mc.setScreen(null);mc.options.hideGui=true;mc.getToasts().clear();
            if(Boolean.getBoolean("ae2ts.actualPack")){
                if(stage==0){server(p->{var l=p.server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,net.minecraft.resources.ResourceLocation.parse("allthemodium:mining")));check(l!=null,"Original mining dimension exists");
                    for(int x=10;x<=25;x++)for(int z=3;z<=12;z++)l.getChunk(x,z);
                    p.teleportTo(l,248,273,124,java.util.Set.of(),90,0);p.setNoGravity(true);p.setInvulnerable(true);p.getAbilities().flying=true;p.getAbilities().mayfly=true;p.onUpdateAbilities();
                    camera(p,248,273,124,new BlockPos(200,280,88));
                });stage=1;return;}
                if(stage==1){capture("original-time");server(p->{var port=(AccessPortBlockEntity)p.level().getBlockEntity(new BlockPos(200,254,88));check(port!=null&&port.deviceOnline(),"Original time array online");
                    var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("ae2_gvt:black_hole_storage_cell"));
                    var snap=org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlanner.snapshot(port.mainNode().getGrid(),new appeng.me.helpers.PlayerSource(p,port),p.level(),appeng.api.stacks.AEItemKey.of(item),true);
                    while(!snap.step()){}
                    var data=new com.google.gson.JsonObject();var recipes=new com.google.gson.JsonArray();var keys=new java.util.LinkedHashSet<appeng.api.stacks.AEKey>();
                    for(var recipe:snap.allPatterns()){var r=new com.google.gson.JsonObject();var ins=new com.google.gson.JsonArray();for(var input:recipe.getInputs()){var in=new com.google.gson.JsonObject();in.addProperty("multiplier",input.getMultiplier());var candidates=new com.google.gson.JsonArray();for(var s:snap.templates(input)){var c=new com.google.gson.JsonObject();c.addProperty("key",s.what().toString());c.addProperty("amount",s.amount());c.addProperty("valid",snap.isValid(input,s.what()));var rem=snap.remaining(input,s.what());if(rem!=null){c.addProperty("return",rem.toString());keys.add(rem);}candidates.add(c);keys.add(s.what());}in.add("candidates",candidates);ins.add(in);}var outs=new com.google.gson.JsonArray();for(var s:recipe.getOutputs()){var o=new com.google.gson.JsonObject();o.addProperty("key",s.what().toString());o.addProperty("amount",s.amount());outs.add(o);keys.add(s.what());}r.add("inputs",ins);r.add("outputs",outs);recipes.add(r);}var stocks=new com.google.gson.JsonObject();var emitted=new com.google.gson.JsonArray();for(var key:keys){stocks.addProperty(key.toString(),snap.available(key));if(snap.canEmit(key))emitted.add(key.toString());}data.add("recipes",recipes);data.add("stock",stocks);data.add("emits",emitted);try{Files.writeString(Path.of("actual-snapshot.json"),data.toString());}catch(Exception e){throw new RuntimeException(e);}
                    plan=org.ae2ts.ae2ts.crafting.amount.ExactOrderJobs.submit(()->new org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlanner(snap,true).plan(appeng.api.stacks.AEItemKey.of(item),org.ae2ts.ae2ts.crafting.amount.ExactCount.ONE));
                });stage=2;return;}
                if(stage==2){if(!plan.isDone())return;try{var exact=plan.get();System.out.println("PACK_PLAN_RESULT bytes="+exact.bytes()+" missing="+exact.missing()+" tasks="+exact.tasks().size());}catch(Exception e){e.printStackTrace();}capture("original-plan");server(p->camera(p,397,280,190,new BlockPos(351,277,136)));stage=3;return;}
                if(stage==3){capture("original-hollow");Files.writeString(Path.of("result.txt"),"PASS original world inspection and planning diagnostics\n");done=true;mc.stop();}return;
            }
            if(stage==0){server(p->{var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.setInvulnerable(true);p.getAbilities().flying=true;p.getAbilities().mayfly=true;p.onUpdateAbilities();l.setDayTime(6000);
                for(var c:RecursiveTimeEntropyBlueprint.cells())l.setBlock(T.offset(c.offset()),c.block().defaultBlockState(),2);
                l.setBlock(T,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),3);
                var center=TimeCoreAssembly.center(T);
                for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){var b=TimeCubeAssembly.enclosureBlock(x,y,z);if(b!=null)l.setBlock(center.offset(x,y,z),b.defaultBlockState(),2);}
                l.setBlock(center,TimeCoreAssembly.CORES.get(3).block().get().defaultBlockState(),2);
                for(var d:Direction.values())l.setBlock(center.relative(d),TimeUnitRegistration.ENTROPY_REDUCTION.block().get().defaultBlockState(),2);
                for(var at:TimeCubeUnitControl.cells(T))l.setBlock(at,TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);
                var port=(AccessPortBlockEntity)l.getBlockEntity(T);check(port.refreshCubeAnimation(),"Actual time array formed");
                var tag=port.saveWithoutMetadata(l.registryAccess());tag.putLong("CubeAnimationStart",Math.max(0,l.getGameTime()-1600));port.loadWithComponents(tag,l.registryAccess());l.sendBlockUpdated(T,port.getBlockState(),port.getBlockState(),3);
                for(var c:HollowStructure.cells())l.setBlock(c.at(H,Direction.NORTH),c.block().defaultBlockState(),2);
                var hollow=(HollowBlockEntity)l.getBlockEntity(H);hollow.invalidate();check(hollow.formed(),"Actual hollow structure formed");
                camera(p,35,130,40,T.above(20));
            });stage++;return;}
            if(stage==1){check(((AccessPortBlockEntity)mc.level.getBlockEntity(T)).cubeAnimationFormed(),"Time formation reaches client");capture("time-front");server(p->camera(p,-35,130,40,T.above(20)));stage++;return;}
            if(stage==2){capture("time-side");server(p->camera(p,150,125,55,H.offset(0,24,24)));stage++;return;}
            if(stage==3){check(((HollowBlockEntity)mc.level.getBlockEntity(H)).visualFormed(),"Hollow formation reaches client");capture("hollow-front");server(p->camera(p,90,125,55,H.offset(0,24,24)));stage++;return;}
            if(stage==4){capture("hollow-side");server(p->camera(p,206,154,95,H.offset(0,24,24)));stage++;return;}
            if(stage==5){capture("hollow-far");server(p->camera(p,78,155,75,T.above(20)));stage++;return;}
            if(stage==6){capture("time-far");if(!Boolean.getBoolean("ae2ts.renderBaseline")){
                var method=net.minecraft.world.level.block.entity.BlockEntityType.class.getMethod("embPlus$isAllowed");
                check((boolean)method.invoke(AccessPortRegistration.ENTITY.get())&&(boolean)method.invoke(HollowRegistration.ENTITY.get()),"Only giant types bypass Sodium Extras point-distance test");
                check(!(boolean)method.invoke(net.minecraft.world.level.block.entity.BlockEntityType.CHEST),"Ordinary chest still follows Sodium Extras rule");
            }mc.reloadResourcePacks();stage++;next=System.nanoTime()+12_000_000_000L;return;}
            if(stage==7){capture("time-far-reload");Files.writeString(Path.of("result.txt"),"PASS actual structures / formation / six camera screenshots / Sodium Extras type bounds / resource reload\n");done=true;mc.stop();}
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("result.txt"),"FAIL stage="+stage+" "+e);done=true;mc.stop();}
    }
    private static void checkTime(){if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);}
}
