package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.*;

/** Opt-in actual-client trigger, networking, trajectory and screenshot checks. Never included in the jar. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeCubeAnimationClientSmoke {
    private static final BlockPos ORIGIN=new BlockPos(0,180,0),CORNER=TimeCoreAssembly.center(ORIGIN).offset(1,1,1);
    private static boolean started,done,respawned;
    private static int stage,frames;
    private static long deadline;
    private static long lastReport;
    private static CompletableFuture<Void> work;
    public static void startInCurrentWorld(){
        System.setProperty("ae2ts.timeCubeAnimationSmoke","true");
        started=true;deadline=System.nanoTime()+180_000_000_000L;stage=1;
        server(TimeCubeAnimationClientSmoke::prepare);
    }
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        work=new CompletableFuture<>();var mc=Minecraft.getInstance();var id=mc.player.getUUID();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static AccessPortBlockEntity port(ServerPlayer p){return (AccessPortBlockEntity)p.serverLevel().getBlockEntity(ORIGIN);}
    private static void time(ServerPlayer p,int seconds){
        var port=port(p);var level=p.serverLevel();var tag=port.getUpdateTag(level.registryAccess());
        tag.putLong("CubeAnimationStart",level.getGameTime()-seconds*20L);
        port.loadWithComponents(tag,level.registryAccess());port.setChanged();level.sendBlockUpdated(ORIGIN,port.getBlockState(),port.getBlockState(),3);
    }
    private static void trajectories(){
        TimePolyhedronGeometryCheck.main(new String[0]);
        int[] faces={4,6,8,12,8,6,4},vertices={4,8,6,20,6,8,4};
        for(int i=0;i<faces.length;i++){
            var f=TimePolyhedronAnimation.sample(6+i*12);
            check(f.faces().size()==faces[i]&&f.vertices().size()==vertices[i],"Wrong polyhedron topology at "+(6+i*12));
        }
        for(double t=0;t<96;t+=.125){
            var f=TimePolyhedronAnimation.sample(t);
            check(!f.faces().isEmpty(),"Missing surface");
            for(var p:f.vertices())check(Double.isFinite(p.length())&&p.length()<18,"Invalid geometry");
            check(Math.abs(TimePolyhedronAnimation.rotation(t).lengthSquared()-1)<1e-5,"Invalid spin");
            check(TimePolyhedronAnimation.upperRingAngle(t)==-TimePolyhedronAnimation.lowerRingAngle(t),"Rings not opposite");
        }
        for(double t:new double[]{6,8,18,20,30,32,42,44,54,56,66,68,78}){
            var a=TimePolyhedronAnimation.sample(t-.0001);var b=TimePolyhedronAnimation.sample(t+.0001);
            for(var p:a.vertices())check(b.vertices().stream().anyMatch(q->p.sub(q).length()<.005),"Morph discontinuity at "+t);
        }
    }
    private static void ringVisibility(AccessPortBlockEntity port,boolean hidden){
        int count=0;
        for(var cell:RecursiveTimeEntropyBlueprint.cells())if(TimeArrayMovingRings.ringY(cell.offset().getY())){
            var pos=ORIGIN.offset(cell.offset());var state=cell.block().defaultBlockState();
            check(TimeArrayMovingRings.hides(pos,state)==hidden,"Incorrect stationary ring visibility at "+pos);
            check(port.getLevel().getBlockState(pos).equals(state),"Animation moved real ring blocks");count++;
        }
        check(count==2016,"Unexpected ring cell count");
        check(!TimeArrayMovingRings.hides(ORIGIN,port.getBlockState()),"Port hidden with rings");
        var center=TimeCoreAssembly.center(ORIGIN);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var pos=center.offset(x,y,z);
            check(TimeArrayMovingRings.hides(pos,port.getLevel().getBlockState(pos))==hidden,"Head render not restored/hidden at "+pos);
        }
    }
    private static void prepare(ServerPlayer player){
        trajectories();var level=player.serverLevel();player.closeContainer();player.setGameMode(GameType.CREATIVE);
        player.setNoGravity(true);player.getAbilities().flying=true;player.getAbilities().mayfly=true;player.onUpdateAbilities();
        level.setDayTime(6000);player.connection.teleport(64.5,199,90.5,144.6F,-1.8F);
        for(var cell:RecursiveTimeEntropyBlueprint.cells())level.getChunkAt(ORIGIN.offset(cell.offset()));
        level.setBlock(ORIGIN,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
        for(var cell:RecursiveTimeEntropyBlueprint.cells())level.setBlock(ORIGIN.offset(cell.offset()),cell.block().defaultBlockState(),2);
        var center=TimeCoreAssembly.center(ORIGIN);var port=port(player);
        check(TimeCoreAssembly.CENTER_Y==26,"Core was not lowered by twenty blocks");
        check(RecursiveTimeEntropyBlueprint.cells().stream().mapToInt(c->c.offset().getY()).max().orElseThrow()==27,"Upper ring height wrong");
        // Remove the former head in this disposable test world, without migrating real player worlds.
        for(var cell:RecursiveTimeEntropyBlueprint.cells())if(TimeArrayMovingRings.upperRingY(cell.offset().getY()))
            level.setBlock(ORIGIN.offset(cell.offset()).above(20),Blocks.AIR.defaultBlockState(),2);
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)
            level.setBlock(center.offset(x,y+20,z),Blocks.AIR.defaultBlockState(),2);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var block=TimeCubeAssembly.enclosureBlock(x,y,z);
            if(block!=null)level.setBlock(center.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);
        }
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){
            int d=Math.abs(x)+Math.abs(y)+Math.abs(z);
            var block=d==0?TimeCoreRegistration.STABILITY.block().get():d==1?TimeUnitRegistration.ENTROPY_REDUCTION.block().get()
                    :Math.floorMod(x+y+z,3)==0?TimeUnitRegistration.MEMORY.block().get():x==0?TimeUnitRegistration.PARALLEL.block().get():TimeUnitRegistration.MEMORY.block().get();
            level.setBlock(center.offset(x,y,z),block.defaultBlockState(),2);
        }

        check(!port.refreshCubeAnimation(),"Old bare 3x3x3 still formed");
        int entropy=0,field=0;
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var block=TimeCubeAssembly.enclosureBlock(x,y,z);
            if(block==null)continue;
            if(block==FieldFoundationRegistration.FIELD_SHELL.get())field++;else entropy++;
            level.setBlock(center.offset(x,y,z),block.defaultBlockState(),2);
        }
        check(entropy==98&&field==218,"Wrong complete layer counts");
        check(port.refreshCubeAnimation(),"Valid layered 343-cell assembly did not form");
        // Every face, edge and corner in each new layer is mandatory.
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var block=TimeCubeAssembly.enclosureBlock(x,y,z);
            if(block==null)continue;
            var pos=center.offset(x,y,z);
            level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
            check(!TimeCubeAssembly.complete(level,ORIGIN),"Missing enclosure cell accepted at "+pos);
            level.setBlock(pos,block.defaultBlockState(),2);
        }
        for(int radius:new int[]{2,3}){
            var pos=center.offset(radius,radius,radius);var block=TimeCubeAssembly.enclosureBlock(radius,radius,radius);
            level.setBlock(pos,TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);
            check(!port.refreshCubeAnimation()&&!port.cubeCapacity().available(),"Wrong layer material accepted");
            level.setBlock(pos,block.defaultBlockState(),2);
            check(port.refreshCubeAnimation(),"Layer repair failed");
        }
        for(int i=0;i<3;i++){
            level.setBlock(center,TimeCoreAssembly.CORES.get(i).block().get().defaultBlockState(),2);
            check(port.refreshCubeAnimation(),"Changed core still forms before capacity refresh");
            var capacity=port.cubeCapacity();
            check(capacity.available()&&capacity.memoryBytes()==capacity.memoryUnits()*(2L<<30)*TimeCubeCapacity.multiplier(i)
                    &&capacity.parallelism()==capacity.parallelUnits()*256*TimeCubeCapacity.multiplier(i),"Original inner capacity formula changed");
        }
        level.setBlock(center,TimeCoreRegistration.STABILITY.block().get().defaultBlockState(),2);
        check(port.refreshCubeAnimation(),"Restored stability core did not form");
        long start=port.cubeAnimationStartTick();check(port.refreshCubeAnimation()&&port.cubeAnimationStartTick()==start,"Complete assembly restarted every check");
        var tag=port.getUpdateTag(level.registryAccess());var restored=new AccessPortBlockEntity(ORIGIN,port.getBlockState());
        restored.loadWithComponents(tag,level.registryAccess());check(restored.cubeAnimationFormed()&&restored.cubeAnimationStartTick()==start,"Animation clock not saved/synchronized");
        level.setBlock(CORNER,Blocks.AIR.defaultBlockState(),2);check(!port.refreshCubeAnimation(),"Incomplete 26-cell assembly accepted");
        level.setBlock(CORNER,Blocks.STONE.defaultBlockState(),2);check(!port.refreshCubeAnimation(),"Unrelated corner block accepted");
        level.setBlock(CORNER,TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);check(port.refreshCubeAnimation(),"Repair not recognized");
        level.setBlock(center.above(),TimeUnitRegistration.MEMORY.block().get().defaultBlockState(),2);check(!port.refreshCubeAnimation(),"Wrong face unit accepted");
        level.setBlock(center.above(),TimeUnitRegistration.ENTROPY_REDUCTION.block().get().defaultBlockState(),2);
        level.setBlock(center,TimeCoreRegistration.EULER.block().get().defaultBlockState(),2);check(port.refreshCubeAnimation()&&port.cubeCapacity().euler()&&port.cubeCapacity().memoryBytes()==Long.MAX_VALUE,"Current Euler capacity preserved");
        var cell=RecursiveTimeEntropyBlueprint.cells().getFirst();level.setBlock(ORIGIN.offset(cell.offset()),Blocks.AIR.defaultBlockState(),2);
        check(!port.refreshCubeAnimation(),"Damaged shell still animated");
        level.setBlock(ORIGIN.offset(cell.offset()),cell.block().defaultBlockState(),2);check(port.refreshCubeAnimation(),"Shell repair failed");
        level.setBlock(center,TimeCoreRegistration.STABILITY.block().get().defaultBlockState(),2);check(port.refreshCubeAnimation(),"Core replacement failed");
        time(player,0);
    }
    private static void capture(Minecraft mc,String name)throws Exception{
        mc.getToasts().clear();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.timeCubeAnimationSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){
            mc.options.renderDistance().set(8);mc.options.simulationDistance().set(8);
            started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld(System.getProperty("ae2ts.animationWorld","ArrayJeiSmoke"),mc::stop);
        }
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        try{
            check(System.nanoTime()<deadline,"Client test timed out at stage "+stage);
            if(System.nanoTime()-lastReport>10_000_000_000L){lastReport=System.nanoTime();System.out.println("CUBE ANIMATION stage="+stage+" screen="+(mc.screen==null?"none":mc.screen.getClass().getSimpleName())+" position="+mc.player.position()+" port="+mc.level.getBlockEntity(ORIGIN));}
            if(stage==0&&mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen&&!respawned){respawned=true;mc.player.respawn();mc.setScreen(null);return;}
            if(stage==0&&mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<50)return;
            if(stage==0){if(mc.screen!=null||!mc.player.isAlive())return;stage=1;server(TimeCubeAnimationClientSmoke::prepare);return;}
            var port=mc.level.getBlockEntity(ORIGIN) instanceof AccessPortBlockEntity p?p:null;
            if(port==null)return;
            mc.options.hideGui=true;mc.options.fov().set(55);
            if(stage==1){
                if(!port.cubeAnimationFormed())return;
                check(TimeCubeAnimationRenderer.visible(port),"Client renderer refused complete assembly");ringVisibility(port,true);capture(mc,"polyhedron-formed.png");
                stage=2;server(p->{p.serverLevel().setBlock(TimeCoreAssembly.center(ORIGIN).offset(3,3,3),Blocks.AIR.defaultBlockState(),2);check(!port(p).refreshCubeAnimation(),"Break did not stop animation");});
            }else if(stage==2){
                if(port.cubeAnimationFormed())return;
                check(!TimeCubeAnimationRenderer.visible(port),"Missing-unit effect remained visible");ringVisibility(port,false);capture(mc,"polyhedron-missing.png");
                stage=3;server(p->{p.serverLevel().setBlock(TimeCoreAssembly.center(ORIGIN).offset(3,3,3),FieldFoundationRegistration.FIELD_SHELL.get().defaultBlockState(),2);check(port(p).refreshCubeAnimation(),"Live repair failed");time(p,16);});
            }else if(stage==3){
                if(!port.cubeAnimationFormed())return;
                ringVisibility(port,true);capture(mc,"polyhedron-cube.png");stage=4;server(p->time(p,40));
            }else if(stage==4){
                if((mc.level.getGameTime()-port.cubeAnimationStartTick())/20.0<42)return;
                ringVisibility(port,true);capture(mc,"polyhedron-dodecahedron.png");
                Files.writeString(Path.of("cube-animation-result.txt"),"PASSED: real layered 343-cell trigger; original inner 27 with six entropy faces and 20 memory/parallel/chiral cells; all 98 entropy-layer and 218 field-layer cells required; original capacity multipliers; core Y+26 and upper ring Y25..27; missing/wrong units and damaged shell stop; repairs restart; current Euler fixed capacity preserved; persistent shared clock; real server/client start-stop synchronization; continuous 72-second 4/6/8/12/8/6 direct evolution and loop boundaries; eight persistent clean star arcs; opposite 96-second rings; 2016 stationary cells hidden only while formed; physical rings unchanged and restored after damage; actual client screenshots.");
                done=true;mc.stop();
            }
        }catch(Throwable e){e.printStackTrace();capture(mc,"cube-animation-failure.png");Files.writeString(Path.of("cube-animation-result.txt"),"FAILED: "+e);done=true;mc.stop();}
    }
}
