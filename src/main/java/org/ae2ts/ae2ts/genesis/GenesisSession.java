package org.ae2ts.ae2ts.genesis;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid="ae2ts")
public final class GenesisSession {
    @SubscribeEvent public static void privateSave(ServerAboutToStartEvent event){
        var server=event.getServer();
        if(!server.isSingleplayer()&&Files.exists(GenesisLedger.world(server).resolve(GenesisLedger.MARKER)))throw new IllegalStateException("Genesis lineage saves are singleplayer only");
    }
    public static void beforeStart(MinecraftServer server){
        try {
            var ledger=GenesisLedger.open(server,false);if(ledger==null)return;
            if(!server.isSingleplayer()||server.isPublished())throw new IOException("Genesis saves require private singleplayer");
            GenesisOffline.recover(ledger);
            var data=ledger.data();
            if(data.contains("Active")&&!data.getString("Active").equals(ledger.world.getFileName().toString()))copyProgress(ledger.activeWorld(),ledger.world);
            GenesisQuests.restore(ledger);
        }catch(Exception e){GenesisLedger.stopped(server);throw new IllegalStateException("Cannot safely open Genesis save",e);}
    }
    public static CompoundTag load(ServerPlayer p){
        var ledger=GenesisLedger.get(p.server);if(ledger==null)return null;
        try{return ledger.load(p);}catch(IOException e){throw new IllegalStateException("Cannot restore Genesis player",e);}
    }
    public static void save(ServerPlayer p){
        var ledger=GenesisLedger.get(p.server);if(ledger==null)return;
        try{ledger.snapshot(p);}catch(IOException e){throw new IllegalStateException("Cannot save Genesis player",e);}
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){
        if(event.getEntity() instanceof ServerPlayer p){var l=GenesisLedger.get(p.server);if(l!=null)l.restoreCursor(p);}
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){GenesisOffline.forget(event.getServer());GenesisLedger.stopped(event.getServer());}
    public static void copyProgress(Path source,Path target)throws IOException {
        for(String name:List.of("ftbquests","ftbteams")){
            Path from=source.resolve(name),to=target.resolve(name);
            if(!Files.isDirectory(from))continue;
            try(var files=Files.walk(from)){
                for(Path path:files.toList()){
                    if(Files.isSymbolicLink(path))throw new IOException("Symbolic links in quest data are unsupported");
                    Path dest=to.resolve(from.relativize(path));
                    if(Files.isDirectory(path))Files.createDirectories(dest);
                    else {Files.createDirectories(dest.getParent());Path temp=Files.createTempFile(dest.getParent(),"genesis-",".tmp");
                        try{Files.copy(path,temp,StandardCopyOption.REPLACE_EXISTING);Files.move(temp,dest,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(temp);}}
                }
            }
        }
    }
    private GenesisSession(){}
}
