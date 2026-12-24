package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.ClickType;
import appeng.core.definitions.*;
import appeng.menu.SlotSemantics;
import org.ae2ts.ae2ts.io.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SpacetimeIOPortClientChecks {
 static boolean started,done,guard;static int stage;static long next,deadline;static CompletableFuture<Void> work;static final StringBuilder report=new StringBuilder();static final BlockPos P=new BlockPos(144,188,8);
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);report.append("PASS ").append(name).append('\n');}
 static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> a){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=CompletableFuture.runAsync(()->a.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id)),mc.getSingleplayerServer());}
 static void capture(String n)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(n+".png"));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||guard||!Boolean.getBoolean("ae2ts.spacetimeIOChecks"))return;guard=true;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+2_000_000_000L;}if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(p->{p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);var l=p.serverLevel();l.setDayTime(6000);l.setWeatherParameters(6000,0,false,false);
    for(int i=0;i<4;i++){
     var pos=P.east(i*3);l.removeBlock(pos,false);l.setBlock(pos,SpacetimeIOPortRegistration.BLOCK.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH),3);
     if(i%2==1)l.setBlock(pos.below(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
    }
    p.connection.teleport(149.5,190.5,1.4,0,13);p.getInventory().clearContent();p.getInventory().setItem(9,AEItems.SPEED_CARD.stack(4));
   });stage=1;return;}
   if(stage==1){
    for(boolean on:new boolean[]{false,true}){var state=SpacetimeIOPortRegistration.BLOCK.get().defaultBlockState().setValue(appeng.block.storage.IOPortBlock.POWERED,on);var model=mc.getBlockRenderer().getBlockModel(state);var random=net.minecraft.util.RandomSource.create(0);
     for(var face:Direction.values()){var quads=model.getQuads(state,face,random,net.neoforged.neoforge.client.model.data.ModelData.EMPTY,net.minecraft.client.renderer.RenderType.solid());check(!quads.isEmpty()&&quads.stream().noneMatch(q->q.getSprite().contents().name().getPath().contains("missingno")),"Placed "+(on?"active":"idle")+" face texture resolves: "+face);}
    }
    capture("spacetime-io-placed");server(p->{p.connection.teleport(144.5,187.8,5.8,0,0);var l=p.serverLevel();l.getBlockState(P).useWithoutItem(l,p,new net.minecraft.world.phys.BlockHitResult(P.getCenter(),Direction.NORTH,P,false));});stage=2;return;
   }
   if(stage==2&&mc.screen instanceof SpacetimeIOPortScreen screen){
    var menu=screen.getMenu();check(menu.getSlots(SlotSemantics.UPGRADE).size()==4,"Actual screen displays four upgrade slots");check(menu.getSlots(SlotSemantics.MACHINE_INPUT).size()==6&&menu.getSlots(SlotSemantics.MACHINE_OUTPUT).size()==6,"AE screen retains six input and six output cells");
    try(var in=mc.getResourceManager().open(net.minecraft.resources.ResourceLocation.parse("ae2ts:textures/guis/spacetime_io_port.png"))){check(in.read()>0,"Custom extended background resolves at full resource path");}capture("spacetime-io-screen-empty");
    // Actual client shift-click routes a four-card stack into the four individual upgrade slots.
    var slot=menu.slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getContainerSlot()==9).findFirst().orElseThrow();
    mc.gameMode.handleInventoryMouseClick(menu.containerId,slot.index,0,ClickType.QUICK_MOVE,mc.player);stage=3;next=System.nanoTime()+2_000_000_000L;return;
   }
   if(stage==3){check(mc.screen instanceof SpacetimeIOPortScreen,"Menu stays open after actual shift insertion");var menu=(SpacetimeIOPortMenu)mc.player.containerMenu;
    check(menu.getSlots(SlotSemantics.UPGRADE).stream().allMatch(s->s.getItem().is(AEItems.SPEED_CARD.asItem())),"Four acceleration cards synchronize to real menu");capture("spacetime-io-screen-four-cards");
    server(p->{var be=(SpacetimeIOPortBlockEntity)p.serverLevel().getBlockEntity(P);check(be.getUpgrades().getInstalledUpgrades(AEItems.SPEED_CARD)==4,"Server confirms four installed cards from real client click");check(!be.getMainNode().getNode().hasFlag(appeng.api.networking.GridFlags.REQUIRE_CHANNEL),"Server confirms no channel consumption");});stage=4;return;
   }
   if(stage==4){
    var screen=(SpacetimeIOPortScreen)mc.screen;var menu=screen.getMenu();
    check(menu.transferRate==2_100_000_000L,"Actual rate stays at 2.1G per tick");check(menu.getSlots(SlotSemantics.CONFIG).size()==4,"Four ghost filter slots appear below transfer arrow");
    var filters=menu.getSlots(SlotSemantics.CONFIG);for(int i=0;i<4;i++)check(filters.get(i).x==71+i%2*18&&filters.get(i).y==53+i/2*18,"Centered 2x2 marker slot "+i);
    server(p->{p.containerMenu.setCarried(new ItemStack(Items.DIAMOND,32));});stage=5;return;
   }
   if(stage==5){
    var menu=(SpacetimeIOPortMenu)mc.player.containerMenu;var slot=menu.getSlots(SlotSemantics.CONFIG).getFirst();
    ((appeng.menu.slot.FakeSlot)slot).setFilterTo(new ItemStack(Items.DIAMOND));stage=6;next=System.nanoTime()+2_000_000_000L;return;
   }
   if(stage==6){
    var screen=(SpacetimeIOPortScreen)mc.screen;var menu=screen.getMenu();
    check(menu.getSlots(SlotSemantics.CONFIG).getFirst().getItem().is(Items.DIAMOND),"Actual ghost-filter packet synchronizes diamond marker");
    check(menu.getCarried().getCount()==32,"Setting ghost marker does not consume held items");
    var button=screen.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().equals("黑名单")).map(w->(net.minecraft.client.gui.components.Button)w).findFirst().orElseThrow();
    button.onPress();org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),20,20);server(p->p.containerMenu.setCarried(ItemStack.EMPTY));stage=7;next=System.nanoTime()+2_000_000_000L;return;
   }
   if(stage==7){
    var menu=(SpacetimeIOPortMenu)mc.player.containerMenu;check(!menu.blacklist,"Actual mode button synchronizes whitelist");capture("spacetime-io-filter-whitelist");
    server(p->{var be=(SpacetimeIOPortBlockEntity)p.serverLevel().getBlockEntity(P);check(!be.blacklist()&&be.allows(appeng.api.stacks.AEItemKey.of(Items.DIAMOND))&&!be.allows(appeng.api.stacks.AEItemKey.of(Items.GOLD_INGOT)),"Server applies whitelist independently");
     p.closeContainer();var l=p.serverLevel();l.getBlockState(P).useWithoutItem(l,p,new net.minecraft.world.phys.BlockHitResult(P.getCenter(),Direction.NORTH,P,false));});stage=8;return;
   }
   if(stage==8){var menu=(SpacetimeIOPortMenu)mc.player.containerMenu;check(!menu.blacklist&&menu.getSlots(SlotSemantics.CONFIG).getFirst().getItem().is(Items.DIAMOND),"Reopened menu retains marker and mode");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED ").append(t);done=true;finish();}finally{guard=false;}
 }
 static void finish()throws Exception{Files.writeString(Path.of("spacetime-io-client-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
