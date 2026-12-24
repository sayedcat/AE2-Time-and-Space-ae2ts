package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.*;
import appeng.api.stacks.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class WtlibPickClientSmoke {
    static int stage,scenario,frames;static boolean started,closing,done;static long deadline;static CompletableFuture<Void> work;
    static final StringBuilder report=new StringBuilder();
    static void check(boolean ok,String text){report.append(ok?"PASS ":"FAIL ").append(text).append('\n');if(!ok)throw new AssertionError(text);}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();work=CompletableFuture.runAsync(()->task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID())),mc.getSingleplayerServer());}
    @SuppressWarnings("unchecked") static void setting(ItemStack s,String name,boolean value)throws Exception {s.set((net.minecraft.core.component.DataComponentType<Boolean>)Class.forName("de.mari_023.ae2wtlib.api.AE2wtlibComponents").getField(name).get(null),value);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done)return;var mc=Minecraft.getInstance();
        try {
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("wtlib-pick-result.txt"),"PASSED\n"+report);done=true;mc.stop();}return;}
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}if(++frames<15)return;frames=0;
            if(stage==0){server(TerminalPickPinClientSmoke::setup);stage=1;return;}
            if(stage==1){if(mc.level.getGameTime()<TerminalPickPinClientSmoke.readyTick)return;server(p->{
                var t=TerminalPickPinClientSmoke.terminal;var ap=TerminalPickPinClientSmoke.ap;var node=t.getMainNode().getNode();
                if(ap.getGrid()!=node.getGrid())appeng.api.networking.GridHelper.createConnection(ap.getMainNode().getNode(),node);
                var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT),1)),List.of(new GenericStack(TerminalPickPinClientSmoke.STONE,1))),p.level());
                node.getGrid().getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}public boolean isBusy(){return false;}public boolean pushPattern(IPatternDetails d,KeyCounter[] in){return false;}});
            });stage=2;return;}
            if(stage==2){server(p->{try{
                p.closeContainer();p.getInventory().clearContent();p.getInventory().selected=0;
                var item=(Item)Class.forName("de.mari_023.ae2wtlib.AE2wtlibItems").getField("WIRELESS_CRAFTING_TERMINAL").get(null);var stack=new ItemStack(item);
                ((appeng.items.tools.powered.WirelessTerminalItem)item).injectAEPower(stack,100000,Actionable.MODULATE);
                appeng.items.tools.powered.WirelessTerminalItem.LINKABLE_HANDLER.link(stack,net.minecraft.core.GlobalPos.of(p.level().dimension(),TerminalPickPinClientSmoke.ap.getBlockPos()));
                setting(stack,"PICK_BLOCK",scenario!=3);setting(stack,"CRAFT_IF_MISSING",scenario!=1);p.getInventory().setItem(10,stack);
                p.level().setBlock(TerminalPickPinClientSmoke.TARGET,(scenario==4?net.minecraft.world.level.block.Blocks.DIAMOND_BLOCK:net.minecraft.world.level.block.Blocks.STONE).defaultBlockState(),3);
                var inv=TerminalPickPinClientSmoke.terminal.getInventory();inv.extract(TerminalPickPinClientSmoke.STONE,Long.MAX_VALUE,Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
                if(scenario>=2)inv.insert(TerminalPickPinClientSmoke.STONE,128,Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
                var type=Class.forName("de.mari_023.ae2wtlib.wct.CraftingTerminalHandler");var handler=type.getMethod("getCraftingTerminalHandler",net.minecraft.world.entity.player.Player.class).invoke(null,p);var invalidate=type.getDeclaredMethod("invalidateCache");invalidate.setAccessible(true);invalidate.invoke(handler);
                check(type.getMethod("getTargetGrid").invoke(handler)==TerminalPickPinClientSmoke.terminal.getMainNode().getGrid(),"Real WTLib terminal linked scenario="+scenario);
            }catch(Exception e){throw new RuntimeException(e);}});stage=3;return;}
            if(stage==3){TerminalPickPinClientSmoke.requestPick();stage=4;return;}
            if(stage==4){server(p->{
                if(scenario==0)check(p.containerMenu instanceof appeng.menu.me.crafting.CraftAmountMenu,"Missing stock with pattern opens original AE amount menu");
                else if(scenario==1||scenario==4)check(!(p.containerMenu instanceof appeng.menu.me.crafting.CraftAmountMenu)&&p.getMainHandItem().isEmpty(),"Disabled setting or absent pattern does not open or fabricate scenario="+scenario);
                else check(p.getMainHandItem().is(Items.STONE)&&p.getMainHandItem().getCount()==64&&TerminalPickPinClientSmoke.terminal.getInventory().getAvailableStacks().get(TerminalPickPinClientSmoke.STONE)==64,"Stock pick extracts exactly one stack; no double request scenario="+scenario);
            });stage=5;return;}
            if(stage==5){if(scenario==0)check(mc.screen instanceof appeng.client.gui.me.crafting.CraftAmountScreen,"Actual client displays amount screen");if(++scenario<5){stage=2;return;}closing=true;mc.level.disconnect();mc.disconnect(new net.minecraft.client.gui.screens.TitleScreen());}
        }catch(Throwable t){Files.writeString(Path.of("wtlib-pick-result.txt"),"FAILED\n"+report+"\n"+t);t.printStackTrace();done=true;mc.stop();}
    }
}
