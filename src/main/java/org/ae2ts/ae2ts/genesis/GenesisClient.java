package org.ae2ts.ae2ts.genesis;

import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class GenesisClient {
    private static boolean requested,busy;
    private static GenesisWaypoints.Point returnPoint;
    private static java.util.concurrent.CompletableFuture<Void> preparingReturn;
    private static GenesisWaypoints.Point preparedPoint;
    private static net.minecraft.server.MinecraftServer preparingServer;
    public static void request(){requested=true;}
    public static void returnTo(GenesisWaypoints.Point point){if(!busy&&!requested&&returnPoint==null)returnPoint=point;}
    private static void capture(Path source)throws java.io.IOException {
        if(net.neoforged.fml.ModList.get().isLoaded("ftbchunks"))GenesisFtbWaypoints.capture(source);
    }
    public static void beforeDisconnect(){
        var server=Minecraft.getInstance().getSingleplayerServer();if(server==null)return;
        if(GenesisLedger.get(server)!=null)try{capture(GenesisLedger.world(server));}catch(Exception e){com.mojang.logging.LogUtils.getLogger().warn("Cannot snapshot Genesis FTB waypoints on logout",e);}
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(preparingReturn!=null){
            if(!preparingReturn.isDone())return;
            var task=preparingReturn;var destination=preparedPoint;preparingReturn=null;preparedPoint=null;
            var mc=Minecraft.getInstance();
            try{
                task.join();
                if(mc.getSingleplayerServer()!=preparingServer||mc.player==null)return;
                if(mc.level!=null)mc.level.disconnect();
                mc.disconnect(new GenericMessageScreen(Component.translatable("ae2ts.genesis.returning",destination.world())));
                mc.createWorldOpenFlows().openWorld(destination.world(),()->mc.setScreen(new TitleScreen()));
            }catch(Exception e){com.mojang.logging.LogUtils.getLogger().error("Genesis waypoint return failed",e);mc.setScreen(null);if(mc.player!=null)mc.player.displayClientMessage(Component.translatable("ae2ts.genesis.failed").append(": "+e.getMessage()),false);}
            finally{busy=false;preparingServer=null;}
            return;
        }
        if((!requested&&returnPoint==null)||busy)return;var point=returnPoint;returnPoint=null;requested=false;busy=true;var mc=Minecraft.getInstance();
        var server=mc.getSingleplayerServer();
        try{
            if(server==null||server.isPublished()||mc.player==null)throw new IllegalStateException("Not private singleplayer");
            var player=server.getPlayerList().getPlayer(mc.player.getUUID());
            if(player==null||(point==null&&!GenesisTrigger.pending(player)))throw new IllegalStateException("Missing server crossing");
            var ledger=GenesisLedger.get(server);Path source=ledger.world;
            capture(source);
            if(point!=null){
                var target=GenesisWaypoints.target(ledger,point.world());
                preparingReturn=new java.util.concurrent.CompletableFuture<>();preparedPoint=point;
                preparingServer=server;
                var task=preparingReturn;
                server.execute(()->{try{GenesisWaypoints.prepare(player,point);task.complete(null);}catch(Throwable e){task.completeExceptionally(e);}});
                return;
            }
            var old=server.getWorldData().getLevelSettings();
            String name=nextName(source.getParent());
            ledger.addDestination(name);
            Path target=GenesisFiles.child(source.getParent(),name);
            // Source-only datapacks are required to retain the same registered items and quest definitions.
            copyTree(source.resolve("datapacks"),target.resolve("datapacks"));
            if(mc.level!=null)mc.level.disconnect();
            mc.disconnect(new GenericMessageScreen(Component.translatable("ae2ts.genesis.creating")));
            GenesisSession.copyProgress(source,target);
            var settings=new LevelSettings(name,old.gameType(),old.hardcore(),old.difficulty(),old.allowCommands(),new GameRules(),old.getDataConfiguration());
            mc.createWorldOpenFlows().createFreshLevel(name,settings,WorldOptions.defaultWithRandomSeed(),WorldPresets::createNormalWorldDimensions,
                    new AlertScreen(()->mc.setScreen(new TitleScreen()),Component.translatable("ae2ts.genesis.failed"),Component.translatable("ae2ts.genesis.recovery")));
        }catch(Exception e){
            com.mojang.logging.LogUtils.getLogger().error("Cannot create Genesis save; player remains in lineage ledger",e);
            if(point!=null&&mc.level!=null&&mc.player!=null){mc.setScreen(null);mc.player.displayClientMessage(Component.translatable("ae2ts.genesis.failed").append(": "+e.getMessage()),false);return;}
            mc.setScreen(new AlertScreen(()->mc.setScreen(new TitleScreen()),Component.translatable("ae2ts.genesis.failed"),Component.translatable("ae2ts.genesis.recovery")));
        }finally{if(preparingReturn==null)busy=false;}
    }
    public static String nextName(Path saves){for(int i=1;;i++){String name=i==1?"创世纪":"创世纪 "+i;if(!Files.exists(saves.resolve(name)))return name;}}
    private static void copyTree(Path from,Path to)throws java.io.IOException {
        if(!Files.isDirectory(from))return;
        try(var paths=Files.walk(from)){for(var path:paths.toList()){
            if(Files.isSymbolicLink(path))throw new java.io.IOException("Symlink datapack");
            var dest=to.resolve(from.relativize(path));if(Files.isDirectory(path))Files.createDirectories(dest);else Files.copy(path,dest);
        }}
    }
    private GenesisClient(){}
}
