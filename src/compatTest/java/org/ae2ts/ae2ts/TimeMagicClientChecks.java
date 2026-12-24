package org.ae2ts.ae2ts;
import Item.ModItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.compat.magic.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import java.nio.file.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TimeMagicClientChecks {
 private static final BlockPos P=new BlockPos(650,190,0);
 private static long logged;
 private static boolean opened,done;private static int stage,frames,altar;private static long deadline,changed;
 private static java.util.concurrent.CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.magicChecks"))return;
  try{
   if(System.nanoTime()-logged>10_000_000_000L){logged=System.nanoTime();System.out.println("MAGIC CLIENT state="+stage+" frame="+frames+" overlay="+mc.getOverlay()+" screen="+mc.screen+" player="+(mc.player!=null));if(opened)screenshot("magic-progress.png");}
   mc.options.pauseOnLostFocus=false;if(mc.getOverlay()!=null){if(opened&&System.nanoTime()>deadline)throw new AssertionError("overlay timeout stage "+stage);return;}
   if(!opened){opened=true;deadline=System.nanoTime()+240_000_000_000L;org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1280,800);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("timeout stage "+stage);if(mc.level==null||mc.player==null)return;
   if(mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen&&mc.getSingleplayerServer()!=null&&mc.player!=null)mc.setScreen(null);
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;changed=System.nanoTime();}
   if(++frames<30||System.nanoTime()-changed<1_000_000_000L)return;
   if(stage==0){server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.connection.teleport(650.5,191,4.5,180,0);
    p.serverLevel().setBlockAndUpdate(P,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());p.serverLevel().setBlockAndUpdate(P,BuiltInRegistries.BLOCK.get(ResourceLocation.parse((altar==0?"ars_nouveau:enchanting_apparatus":altar==1?"malum:spirit_altar":"occultism:golden_sacrificial_bowl"))).defaultBlockState());
    p.setShiftKeyDown(true);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.MOLECULAR_SCISSORS.toStack());interact(p);
    var host=(TimeMagicHost)p.serverLevel().getBlockEntity(P);check(host.ae2ts$timeMagic().infiltrated&&!host.ae2ts$timeMagic().installed(),"Real scissors interaction converts altar "+altar);
    p.setShiftKeyDown(false);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,(altar==0?ConjugatePatternProviderRegistration.ITEM:ConjugatePatternProviderRegistration.EXTENDED_ITEM).toStack());interact(p);
    check(host.ae2ts$timeMagic().installed()&&host.ae2ts$timeMagic().capacity()==(altar==0?36:72),"Real provider installs altar "+altar);
    var pattern=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),1)),java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.EMERALD),1)));
    host.getLogic().getPatternInv().setItemDirect(host.ae2ts$timeMagic().capacity()-1,pattern);host.getLogic().updatePatterns();p.serverLevel().setBlockAndUpdate(P.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
   });stage=1;return;}
   if(stage==1){server(p->{p.closeContainer();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));interact(p);check(p.containerMenu instanceof TimeMagicMenu,"Right-click directly opens pattern menu server "+altar);});stage=2;return;}
   if(stage==2){if(!(mc.screen instanceof TimeMagicScreen screen))return;var m=screen.getMenu();check(m.pages()==(altar==0?1:2),"Actual client opens matching provider screen "+altar);
    var host=(TimeMagicHost)mc.level.getBlockEntity(P);check(host.ae2ts$timeMagic().installed(),"Client block packet retains installed provider "+altar);
    check(screen.getTitle().getString().equals(Component.translatable("block.ae2ts.time_"+(altar==0?"enchanting_apparatus":altar==1?"spirit_altar":"golden_sacrificial_bowl")).getString()),"Actual menu has correct altar title "+altar);
    check(mc.getResourceManager().getResource(ResourceLocation.parse("ae2:screens/ae2ts/time_magic.json")).isPresent(),"AE provider screen resource resolves "+altar);
    screenshot("magic-"+altar+"-patterns.png");if(altar>0)m.selectPage(1);stage=3;return;
   }
   if(stage==3){var screen=(TimeMagicScreen)mc.screen;var m=screen.getMenu();if(altar>0&&m.page!=1)return;
    var slots=m.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN);check(slots.get(slots.size()-1).isActive()&&!slots.get(slots.size()-1).getItem().isEmpty(),"Last actual pattern syncs correctly "+altar);
    if(altar>0){check(!slots.getFirst().isActive(),"Extended page hides first page slots");screenshot("magic-"+altar+"-extended.png");}
    server(p->{var host=(TimeMagicHost)p.serverLevel().getBlockEntity(P);var tag=new net.minecraft.nbt.CompoundTag();
     var accessor=snownee.jade.impl.WailaClientRegistration.instance().blockAccessor().level(p.serverLevel()).player(p).blockState(host.getBlockEntity().getBlockState()).blockEntity(host.getBlockEntity()).hit(new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(P),Direction.SOUTH,P,false)).serverData(tag).build();
     org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.INSTANCE.appendServerData(tag,accessor);
     check(tag.getString("ae2ts:time_magic_name").equals(host.ae2ts$name(true)),"Jade reports native altar time name "+altar);check(!tag.contains("ae2ts:time_magic_status"),"Idle altar shows no red task warning "+altar);p.closeContainer();});stage=4;return;
   }
   if(stage==4){if(altar<2){altar++;stage=0;return;}done=true;finish();}
  }catch(Throwable e){e.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(e).append('\n');done=true;finish();}
 }
 private static void interact(net.minecraft.server.level.ServerPlayer p){net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p,net.minecraft.world.InteractionHand.MAIN_HAND,P,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(P),Direction.SOUTH,P,false)));}
 private static void screenshot(String name)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(name));}}
 private static void finish()throws Exception{Files.writeString(Path.of("magic-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
