package org.ae2ts.ae2ts.genesis;

import java.io.IOException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

public final class GenesisQuests {
    public static void capture(ServerPlayer p,CompoundTag ledger)throws IOException {
        if(!ModList.get().isLoaded("ftbquests"))return;
        try{
            Class<?> type=Class.forName("dev.ftb.mods.ftbquests.quest.TeamData");
            Object data=type.getMethod("get",net.minecraft.world.entity.player.Player.class).invoke(null,p);
            if(data==null)throw new IOException("FTB quest team not available");
            ledger.put("Quests",((CompoundTag)type.getMethod("serializeNBT").invoke(data)).copy());
            ledger.putString("QuestTeam",type.getMethod("getTeamId").invoke(data).toString());
        }catch(ReflectiveOperationException e){throw new IOException("Unsupported FTB Quests state API",e);}
    }
    public static void restore(GenesisLedger ledger)throws IOException {
        var tag=ledger.data();if(!tag.contains("Quests"))return;
        if(!ModList.get().isLoaded("ftbquests"))throw new IOException("FTB Quests is required by this Genesis lineage");
        try{
            String team=java.util.UUID.fromString(tag.getString("QuestTeam")).toString();
            var folder=ledger.world.resolve("ftbquests");java.nio.file.Files.createDirectories(folder);
            Class.forName("dev.ftb.mods.ftblibrary.snbt.SNBT").getMethod("tryWrite",java.nio.file.Path.class,CompoundTag.class)
                    .invoke(null,folder.resolve(team+".snbt"),tag.getCompound("Quests"));
        }catch(ReflectiveOperationException|IllegalArgumentException e){throw new IOException("Cannot restore FTB Quests",e);}
    }
    private GenesisQuests(){}
}
