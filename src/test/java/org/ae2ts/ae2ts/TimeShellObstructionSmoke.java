package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;

/** Opt-in integration check in the disposable ArrayJeiSmoke world, excluded from the mod jar. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeShellObstructionSmoke {
    private static final String KEY="message.ae2ts.array.blocked";
    private static boolean started, done;
    private static int messages;
    private static long finishedAt;
    private static Throwable chatError;
    private static CompletableFuture<Integer> result;

    private static void check(boolean condition,String message) {
        if(!condition)throw new AssertionError(message);
    }

    @SubscribeEvent public static void chat(ClientChatReceivedEvent.System event) {
        if(!Boolean.getBoolean("ae2ts.shellObstructionSmoke") || done)return;
        if(!(event.getMessage().getContents() instanceof TranslatableContents text) || !text.getKey().equals(KEY))return;
        try {
            check(!event.isOverlay(),"Obstruction feedback was sent to the action bar");
            check(TextColor.fromLegacyFormat(ChatFormatting.RED).equals(event.getMessage().getStyle().getColor()),"Obstruction feedback was not red");
            check(event.getMessage().getString().equals("多方块建造遭到阻碍!"),"Wrong chat text: "+event.getMessage().getString());
            messages++;
        }catch(Throwable error){chatError=error;}
    }

    private static boolean useScheduler(ServerPlayer player,BlockPos origin) {
        var stack=player.getMainHandItem();
        return player.gameMode.useItemOn(player,player.serverLevel(),stack,InteractionHand.MAIN_HAND,
                new BlockHitResult(origin.getCenter(),Direction.UP,origin,false)).consumesAction();
    }

    private static ArrayList<ItemStack> inventory(ServerPlayer player) {
        var snapshot=new ArrayList<ItemStack>();
        for(var stack:player.getInventory().items)snapshot.add(stack.copy());
        return snapshot;
    }

    private static void sameInventory(ServerPlayer player,ArrayList<ItemStack> before) {
        for(int i=0;i<before.size();i++)check(ItemStack.matches(before.get(i),player.getInventory().getItem(i)),"Inventory changed on rejected build at slot "+i);
    }

    private static int runChecks(ServerPlayer player) {
        var level=player.serverLevel();
        var origin=new BlockPos(0,180,0);
        var cells=RecursiveTimeEntropyBlueprint.cells();
        player.closeContainer();
        player.setGameMode(GameType.CREATIVE);
        player.setNoGravity(true);
        player.getAbilities().mayfly=true;
        player.getAbilities().flying=true;
        player.onUpdateAbilities();
        player.teleportTo(.5,182,.5);
        player.setShiftKeyDown(true);
        for(var cell:cells)level.getChunkAt(origin.offset(cell.offset()));
        level.setBlock(origin,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
        for(var cell:cells)level.setBlock(origin.offset(cell.offset()),Blocks.AIR.defaultBlockState(),2);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND,Item.ModItem.STRUCTURE_SCHEDULER.get().getDefaultInstance());

        // Put the obstruction last so an implementation that places while scanning cannot pass.
        var last=cells.getLast();
        var blockedPos=origin.offset(last.offset());
        check(last.block()!=Blocks.STONE,"Test obstruction matches blueprint");
        level.setBlock(blockedPos,Blocks.STONE.defaultBlockState(),2);
        var emptyInventory=inventory(player);
        check(!useScheduler(player,origin),"Creative built through stone");
        sameInventory(player,emptyInventory);
        for(var cell:cells)check(level.getBlockState(origin.offset(cell.offset())).is(cell==last?Blocks.STONE:Blocks.AIR),"Rejected creative build placed part of the shell");

        // Existing correct cells must remain valid while several missing cells require paid repairs.
        for(var cell:cells)level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
        var first=cells.getFirst();
        var middle=cells.get(cells.size()/2);
        var firstPos=origin.offset(first.offset());
        var middlePos=origin.offset(middle.offset());
        level.setBlock(firstPos,Blocks.AIR.defaultBlockState(),2);
        level.setBlock(middlePos,Blocks.AIR.defaultBlockState(),2);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().setItem(9,new ItemStack(first.block().asItem(),4));
        player.getInventory().setItem(10,new ItemStack(middle.block().asItem(),4));
        player.getInventory().setItem(11,new ItemStack(last.block().asItem(),4));
        BlockState[] obstructions={Blocks.STONE.defaultBlockState(),Blocks.SHORT_GRASS.defaultBlockState(),
                Blocks.SNOW.defaultBlockState(),Blocks.WATER.defaultBlockState(),Blocks.CHEST.defaultBlockState()};
        check(obstructions[1].canBeReplaced() && obstructions[2].canBeReplaced(),"Replaceable test states are invalid");
        for(var obstruction:obstructions) {
            level.setBlock(blockedPos,obstruction,2);
            if(level.getBlockEntity(blockedPos) instanceof ChestBlockEntity chest)chest.setItem(0,new ItemStack(Items.DIAMOND,3));
            var before=inventory(player);
            check(!useScheduler(player,origin),"Survival built through "+obstruction);
            sameInventory(player,before);
            check(level.isEmptyBlock(firstPos)&&level.isEmptyBlock(middlePos),"Rejected build partially repaired the shell");
            check(level.getBlockState(blockedPos).equals(obstruction),"Obstruction overwritten: "+obstruction);
            if(level.getBlockEntity(blockedPos) instanceof ChestBlockEntity chest)check(chest.getItem(0).is(Items.DIAMOND)&&chest.getItem(0).getCount()==3,"Chest contents modified");
        }

        // Successful repair charges only missing blueprint cells and still fills quartz below the port.
        level.setBlock(blockedPos,last.block().defaultBlockState(),2);
        level.setBlock(firstPos,first.block().defaultBlockState(),2);
        level.setBlock(middlePos,middle.block().defaultBlockState(),2);
        var quartz=origin.below();
        check(cells.stream().anyMatch(cell->origin.offset(cell.offset()).equals(quartz)&&cell.block()==Blocks.QUARTZ_BLOCK),"Base quartz missing from blueprint");
        var another=cells.stream().filter(cell->cell.block()!=Blocks.QUARTZ_BLOCK).findFirst().orElseThrow();
        var anotherPos=origin.offset(another.offset());
        level.setBlock(quartz,Blocks.AIR.defaultBlockState(),2);
        level.setBlock(anotherPos,Blocks.AIR.defaultBlockState(),2);
        var sentinel=origin.above(10);
        check(cells.stream().noneMatch(cell->origin.offset(cell.offset()).equals(sentinel)),"Sentinel overlaps shell");
        level.setBlock(sentinel,Blocks.STONE.defaultBlockState(),2);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND,Item.ModItem.STRUCTURE_SCHEDULER.get().getDefaultInstance());
        player.getInventory().setItem(9,new ItemStack(Blocks.QUARTZ_BLOCK,2));
        player.getInventory().setItem(10,new ItemStack(another.block().asItem(),2));
        check(useScheduler(player,origin),"Unobstructed repair failed");
        check(player.getInventory().getItem(9).getCount()==1&&player.getInventory().getItem(10).getCount()==1,"Repair did not charge exactly the two missing blocks");
        for(var cell:cells)check(level.getBlockState(origin.offset(cell.offset())).is(cell.block()),"Repair left incomplete shell");
        check(level.getBlockState(sentinel).is(Blocks.STONE),"Unrelated interior block modified");
        var after=inventory(player);
        check(useScheduler(player,origin),"Complete shell not accepted");
        sameInventory(player,after);
        return obstructions.length+1;
    }

    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.shellObstructionSmoke"))return;
        var mc=Minecraft.getInstance();
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);}
        if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
        if(result==null) {
            result=new CompletableFuture<>();
            mc.getSingleplayerServer().execute(()->{
                try{result.complete(runChecks(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID())));}
                catch(Throwable error){result.completeExceptionally(error);}
            });return;
        }
        if(!result.isDone())return;
        try {
            int expected=result.join();
            if(chatError!=null)throw new AssertionError("Client chat validation failed",chatError);
            if(finishedAt==0)finishedAt=System.nanoTime();
            if(messages<expected&&System.nanoTime()-finishedAt<15_000_000_000L)return;
            check(messages==expected,"Expected "+expected+" red chat messages, received "+messages);
            Files.writeString(Path.of("shell-obstruction-result.txt"),"PASSED: actual Shift+right-click scheduler refuses stone, replaceable grass/snow, water and occupied chest; creative refusal; no partial shell placement or inventory cost; correct existing cells accepted; missing quartz auto-filled; exact survival repair costs; complete shell costs nothing; unrelated interior block preserved; all 6 obstruction messages received in chat (not overlay), red, exact Chinese text.");
        }catch(Throwable error){error.printStackTrace();Files.writeString(Path.of("shell-obstruction-result.txt"),"FAILED: "+error);}
        done=true;mc.stop();
    }
}
