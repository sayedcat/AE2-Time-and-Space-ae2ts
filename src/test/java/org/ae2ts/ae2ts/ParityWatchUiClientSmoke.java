package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import Item.ModItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.equipment.parity.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class ParityWatchUiClientSmoke {
    static boolean started,done,closing;static int stage,frames;static long deadline;
    static CompletableFuture<Void> work;static final StringBuilder report=new StringBuilder();
    static int controlStep;static long frozenDay;static int frozenFrames;
    static net.minecraft.core.BlockPos furnacePos;static long sampleStart,normalNanos;static int furnacePhase;
    static void startFurnace(net.minecraft.server.level.ServerPlayer p,int preset){
        var level=p.serverLevel();var s=ParityWatchState.get(level);for(int i=0;i<3;i++)s.configure(i,1);
        ParityWatchNetwork.handle(p,new ParityWatchNetwork.Request(level.dimension().location(),3,preset,s.revision()));
        furnacePos=p.blockPosition().offset(3,0,0);level.removeBlock(furnacePos,false);level.setBlock(furnacePos,net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState(),3);
        var furnace=(net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity)level.getBlockEntity(furnacePos);furnace.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RAW_IRON,8));furnace.setItem(1,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL,8));
        sampleStart=System.nanoTime();furnacePhase=1;
    }
    @SubscribeEvent public static void furnaceTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
        if(furnacePhase!=1||!Boolean.getBoolean("ae2ts.parityWatchUiSmoke"))return;
        var level=event.getServer().overworld();var furnace=(net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity)level.getBlockEntity(furnacePos);
        if(furnace==null)return;var tag=furnace.saveWithoutMetadata(level.registryAccess());
        if(tag.getShort("CookTime")<100)return;
        long elapsed=System.nanoTime()-sampleStart;furnacePhase=2;
        if(stage==81){normalNanos=elapsed;check(true,"Actual furnace cooks 100 ticks at 20 TPS in "+elapsed/1_000_000+" ms");}
        else if(stage==82){check(elapsed<normalNanos*.65,"Actual furnace cooks 100 ticks faster at 80 TPS: "+elapsed/1_000_000+" ms vs "+normalNanos/1_000_000+" ms");}
    }
    static void serverCheck(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();var future=new CompletableFuture<Void>();work=future;
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));future.complete(null);}catch(Throwable t){future.completeExceptionally(t);}});
    }
    static void check(boolean value,String label){if(!value)throw new AssertionError(label);report.append("PASS ").append(label).append('\n');}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.parityWatchUiSmoke"))return;var mc=Minecraft.getInstance();
        try {
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;stage=-1;mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.resizeDisplay();mc.reloadResourcePacks();return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(stage==-1&&mc.getOverlay()==null){stage=0;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("parity-watch-ui-result.txt"),"PASSED\n"+report);done=true;mc.stop();}return;}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;}
            if(++frames<25)return;frames=0;mc.getToasts().clear();
            if(stage==0){
                var id=mc.player.getUUID();work=new CompletableFuture<>();
                mc.getSingleplayerServer().execute(()->{try{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);p.closeContainer();
                    p.setItemInHand(InteractionHand.MAIN_HAND,ModItem.PARITY_POCKET_WATCH.toStack());
                    var before=p.serverLevel().getGameRules().createTag();var menu=p.containerMenu;
                    var result=ModItem.PARITY_POCKET_WATCH.get().use(p.level(),p,InteractionHand.MAIN_HAND);
                    check(result.getResult().consumesAction()&&p.containerMenu==menu,"Server item use succeeds without opening a container");
                    check(p.serverLevel().getGameRules().createTag().equals(before),"Server use does not alter gamerules");work.complete(null);
                }catch(Throwable t){work.completeExceptionally(t);}});stage=1;return;
            }
            if(stage==1){
                mc.setScreen(null);mc.player.setItemInHand(InteractionHand.MAIN_HAND,ModItem.PARITY_POCKET_WATCH.toStack());
                ModItem.PARITY_POCKET_WATCH.get().use(mc.level,mc.player,InteractionHand.MAIN_HAND);
                check(mc.screen instanceof ParityPocketWatchScreen,"Right-click item use opens standalone screen");stage=2;return;
            }
            if(stage==2){
                var screen=(ParityPocketWatchScreen)mc.screen;
                check(!screen.isPauseScreen(),"Watch screen does not pause simulation");
                var buttons=screen.children().stream().filter(x->x instanceof Button).map(x->(Button)x).toList();
                if(!buttons.getFirst().active)return;
                check(buttons.size()==11,"Three switches, seven multiplier controls and close button");
                var labels=List.of("昼夜更替","实体更新","天气更新");
                check(buttons.get(0).getX()==(screen.width-Math.min(520,screen.width-12))/2+12,"Controls aligned to terminal left inset");
                for(int i=0;i<3;i++){
                    var b=buttons.get(i);check(b.getMessage().getString().startsWith(labels.get(i))&&b.active,"Live translated control: "+labels.get(i));
                    if(i>0)check(b.getX()==buttons.get(0).getX()&&b.getY()==buttons.get(i-1).getY()+30,"Single vertical column in requested order: "+i);
                    check(b.getX()>=0&&b.getY()>=0&&b.getX()+b.getWidth()<=screen.width&&b.getY()+b.getHeight()<=screen.height,"Control within window: "+i);
                }
                var presets=List.of("4-","2-","↶","2x","4x","8x","16x");
                for(int i=0;i<7;i++)check(buttons.get(3+i).getMessage().getString().equals(presets.get(i)),"Multiplier label "+presets.get(i));
                // Start all controls in a known running state on this independent test world.
                serverCheck(p->{var s=ParityWatchState.get(p.serverLevel());for(int i=0;i<3;i++)s.configure(i,1);s.configure(3,2);s.applyTickRate(p.server);ParityWatchNetwork.broadcast(p.server);});stage=3;return;
            }
            if(stage==3){
                var buttons=mc.screen.children().stream().filter(x->x instanceof Button).map(x->(Button)x).toList();
                if(!buttons.getFirst().active||!buttons.get(controlStep).getMessage().getString().contains("运行"))return;
                var b=buttons.get(controlStep);check(b.mouseClicked(b.getX()+3,b.getY()+3,0),"Click actual switch "+controlStep);stage=4;return;
            }
            if(stage==4){
                var buttons=mc.screen.children().stream().filter(x->x instanceof Button).map(x->(Button)x).toList();
                if(!buttons.getFirst().active||!buttons.get(controlStep).getMessage().getString().contains("暂停"))return;
                int which=controlStep;
                serverCheck(p->{var s=ParityWatchState.get(p.serverLevel());check(!(which==0?s.daylight():which==1?s.entities():s.weather()),"Real server accepted switch "+which);
                    check(ParityWatchState.get(p.server.getLevel(net.minecraft.world.level.Level.NETHER))==s,"Same control state in Nether "+which);});
                if(++controlStep<3){stage=3;return;}controlStep=0;frozenDay=mc.level.getDayTime();frozenFrames=0;stage=5;return;
            }
            if(stage==5){
                // Wait through multiple vanilla time broadcasts; sky must stay frozen on the actual client.
                if(++frozenFrames<30)return;
                check(mc.level.getDayTime()==frozenDay,"Client daylight stays frozen across periodic time packets");
                var entity=new net.minecraft.world.entity.item.ItemEntity(mc.level,0,80,0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE));
                int age=entity.tickCount;mc.level.tickNonPassenger(entity);check(entity.tickCount==age,"Actual client item ticks frozen");
                stage=6;return;
            }
            if(stage==6){
                var buttons=mc.screen.children().stream().filter(x->x instanceof Button).map(x->(Button)x).toList();if(!buttons.getFirst().active)return;
                var b=buttons.get(3+controlStep);check(b.mouseClicked(b.getX()+3,b.getY()+3,0),"Click actual multiplier "+controlStep);stage=7;return;
            }
            if(stage==7){
                var buttons=mc.screen.children().stream().filter(x->x instanceof Button).map(x->(Button)x).toList();if(!buttons.getFirst().active)return;
                int preset=controlStep;check(mc.level.tickRateManager().tickrate()==ParityWatchState.TICK_RATES[preset],"Vanilla client scheduler synchronized TPS "+ParityWatchState.TICK_RATES[preset]);serverCheck(p->check(p.server.tickRateManager().tickrate()==ParityWatchState.TICK_RATES[preset],"Real server scheduler TPS "+ParityWatchState.TICK_RATES[preset]));
                if(++controlStep<7){stage=6;return;}stage=8;return;
            }
            if(stage==8){
                stage=81;serverCheck(p->startFurnace(p,2));return;
            }
            if(stage==81){if(furnacePhase!=2)return;stage=82;serverCheck(p->startFurnace(p,4));return;}
            if(stage==82){if(furnacePhase!=2)return;
                serverCheck(p->{var s=ParityWatchState.get(p.serverLevel());for(int i=0;i<3;i++)s.configure(i,1);s.configure(3,2);s.applyTickRate(p.server);ParityWatchNetwork.broadcast(p.server);p.server.forceTimeSynchronization();});stage=9;return;
            }
            if(stage==9){
                var buttons=mc.screen.children().stream().filter(x->x instanceof Button).map(x->(Button)x).toList();if(!buttons.getFirst().active||!buttons.getFirst().getMessage().getString().contains("运行"))return;
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("parity-watch-ui.png"));}
                check(buttons.get(10).getMessage().getString().equals("×")&&buttons.get(10).mouseClicked(buttons.get(10).getX()+3,buttons.get(10).getY()+3,0)&&mc.screen==null,"Title-bar close button closes standalone screen");
                ModItem.PARITY_POCKET_WATCH.get().use(mc.level,mc.player,InteractionHand.OFF_HAND);
                check(mc.screen instanceof ParityPocketWatchScreen,"Offhand use opens same screen");stage=10;return;
            }
            if(stage==10){
                var button=(Button)mc.screen.children().getFirst();if(!button.active)return;
                check(button.getMessage().getString().contains("运行"),"Reopen retrieves shared saved control state");mc.screen.onClose();
                check(mc.screen==null,"Escape/onClose returns to game");closing=true;mc.level.disconnect();mc.disconnect();
            }
        }catch(Throwable t){Files.writeString(Path.of("parity-watch-ui-result.txt"),"FAILED "+t+"\n"+report);t.printStackTrace();done=true;mc.stop();}
    }
}
