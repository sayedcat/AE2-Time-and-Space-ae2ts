package org.ae2ts.ae2ts;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.compat.draconic.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingCore;
import codechicken.lib.gui.modular.elements.*;
import codechicken.lib.gui.modular.ModularGuiContainer;
import java.nio.file.*;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TimeFusionClientChecks {
 private static final BlockPos P=new BlockPos(600,190,0);
 private static boolean opened,done;private static int stage,frames;private static long deadline,changed;
 private static java.util.concurrent.CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.fusionChecks"))return;
  try{
   mc.options.pauseOnLostFocus=false;if(mc.getOverlay()!=null){if(opened&&System.nanoTime()>deadline)throw new AssertionError("overlay timeout stage "+stage);return;}
   if(!opened){opened=true;deadline=System.nanoTime()+240_000_000_000L;org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1280,800);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("timeout stage "+stage);if(mc.level==null||mc.player==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;changed=System.nanoTime();}
   if(++frames<30||System.nanoTime()-changed<1_000_000_000L)return;
   if(stage==0){server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.connection.teleport(600.5,191,5.5,180,0);
    p.serverLevel().setBlockAndUpdate(P,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());p.serverLevel().setBlockAndUpdate(P,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("draconicevolution:crafting_core")).defaultBlockState());
    p.setShiftKeyDown(true);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,Item.ModItem.MOLECULAR_SCISSORS.toStack());interact(p);
    var h=(TimeFusionHost)p.serverLevel().getBlockEntity(P);check(h.ae2ts$timeFusion().infiltrated&&!h.ae2ts$timeFusion().installed(),"Real shift scissors converts native core first stage");
    p.setShiftKeyDown(false);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ConjugatePatternProviderRegistration.EXTENDED_ITEM.toStack());interact(p);
    check(h.ae2ts$timeFusion().installed()&&h.ae2ts$timeFusion().capacity()==72,"Real provider interaction installs extended second stage");
    var pattern=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),1)),java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.EMERALD),1)));
    h.getLogic().getPatternInv().setItemDirect(71,pattern);h.getLogic().updatePatterns();p.serverLevel().setBlockAndUpdate(P.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
   });stage=1;return;}
   if(stage==1){server(p->{p.closeContainer();p.openMenu((net.minecraft.world.MenuProvider)p.serverLevel().getBlockEntity(P),P);});stage=2;return;}
   if(stage==2){
    if(!(mc.screen instanceof ModularGuiContainer<?> screen))return;check(mc.screen.getClass().getName().contains("FusionCraftingCoreGui$Screen"),"Original Draconic Evolution screen retained");
    var host=(TimeFusionHost)mc.level.getBlockEntity(P);check(host.ae2ts$timeFusion().installed(),"Client native core synchronizes embedded provider");
    var root=screen.getModularGui().getRoot();var button=find(root);check(button!=null&&Math.abs(button.xMax()-(root.xMax()-7))<1&&Math.abs(button.yMin()-(root.yMin()+110))<1,"Manage patterns button fits inside lower right crafting area");
    try(var input=mc.getResourceManager().getResource(ResourceLocation.parse("ae2ts:lang/zh_cn.json")).orElseThrow().open()){
     var language=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();check(language.get("gui.ae2ts.time_fusion.patterns").getAsString().equals("管理样板"),"Chinese button label is manage patterns");
    }
    com.brandon3055.brandonscore.BCConfig.darkMode=true;stage=21;return;


   }
   if(stage==21||stage==22){var screen=(ModularGuiContainer<?>)mc.screen;var root=screen.getModularGui().getRoot();var button=find(root);boolean dark=stage==21;
    check(com.brandon3055.brandonscore.BCConfig.darkMode==dark,"Native theme toggled to "+(dark?"dark":"light"));
    screenshot(dark?"fusion-manage-dark.png":"fusion-manage-light.png");
    if(dark){var theme=findTheme(root,root);check(theme!=null,"Original theme switch available");click(screen,theme);stage=22;frames=0;changed=System.nanoTime();return;}
    var theme=findTheme(root,root);click(screen,theme);stage=20;frames=0;changed=System.nanoTime();return;
   }
   if(stage==20){var screen=(ModularGuiContainer<?>)mc.screen;var button=find(screen.getModularGui().getRoot());screen.mouseMoved(button.xMin()+button.xSize()/2,button.yMin()+button.ySize()/2);screen.getModularGui().getRoot().updateMouseOver(button.xMin()+button.xSize()/2,button.yMin()+button.ySize()/2,false);check(button.isMouseOver(),"Actual native button hover resolves at cursor");check(screen.mouseClicked(button.xMin()+button.xSize()/2,button.yMin()+button.ySize()/2,0),"Actual right-side button receives click");screen.mouseReleased(button.xMin()+button.xSize()/2,button.yMin()+button.ySize()/2,0);stage=3;return;}
   if(stage==3){if(!(mc.screen instanceof TimeFusionScreen screen))return;var menu=(TimeFusionMenu)screen.getMenu();check(menu.pages()==2,"Button opens separate original AE provider controls with 72 patterns");screenshot("fusion-patterns.png");menu.selectPage(1);stage=4;return;}
   if(stage==4){var screen=(TimeFusionScreen)mc.screen;var menu=(TimeFusionMenu)screen.getMenu();if(menu.page!=1)return;
    var slots=menu.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN);check(slots.get(71).isActive()&&!slots.get(71).getItem().isEmpty(),"Extended last pattern synchronizes on page two");check(!slots.getFirst().isActive(),"Hidden page slots inactive on actual client");screenshot("fusion-patterns-extended.png");
    server(p->{var m=(TimeFusionMenu)p.containerMenu;check(m.page==1,"Server accepted validated page change");});stage=5;return;
   }
   if(stage==5){server(p->{var h=(TimeFusionHost)p.serverLevel().getBlockEntity(P);check(h.getLogic().getPatternInv().size()==72,"Native provider stores all actual slots");p.closeContainer();});done=true;finish();}
  }catch(Throwable e){e.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(e).append('\n');done=true;finish();}
 }
 private static void click(ModularGuiContainer<?> screen,GuiButton button){double x=button.xMin()+button.xSize()/2,y=button.yMin()+button.ySize()/2;screen.getModularGui().getRoot().updateMouseOver(x,y,false);screen.mouseClicked(x,y,0);screen.mouseReleased(x,y,0);}
 private static GuiButton findTheme(GuiElement<?> element,GuiElement<?> root){if(element instanceof GuiButton b&&b.getLabel()==null&&b.xMin()>root.xMax()-16&&b.yMin()<root.yMin()+18)return b;for(var child:element.getChildren()){var b=findTheme(child,root);if(b!=null)return b;}return null;}
 private static GuiButton find(GuiElement<?> root){if(root instanceof GuiButton b&&b.getLabel()!=null&&b.getLabel().getText().getString().equals(Component.translatable("gui.ae2ts.time_fusion.patterns").getString()))return b;for(var child:root.getChildren()){var b=find(child);if(b!=null)return b;}return null;}
 private static void interact(net.minecraft.server.level.ServerPlayer p){net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p,net.minecraft.world.InteractionHand.MAIN_HAND,P,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(P),Direction.SOUTH,P,false)));}
 private static void screenshot(String name)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(name));}}
 private static void finish()throws Exception{Files.writeString(Path.of("fusion-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
