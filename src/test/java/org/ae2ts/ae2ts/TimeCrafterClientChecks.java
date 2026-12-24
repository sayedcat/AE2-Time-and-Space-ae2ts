package org.ae2ts.ae2ts;
import appeng.core.definitions.AEBlocks;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.SlotSemantics;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.compat.create.*;
import org.ae2ts.ae2ts.provider.*;
import java.nio.file.*;
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeCrafterClientChecks {
 private static boolean done,opened;private static int stage,frames;private static long changed,deadline;
 private static java.util.concurrent.CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);report.append("PASS ").append(msg).append('\n');}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.timeCrafterChecks")||mc.getOverlay()!=null)return;
  try{
   mc.options.pauseOnLostFocus=false;
   if(!opened){opened=true;deadline=System.nanoTime()+180_000_000_000L;org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1100,760);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.level==null||mc.player==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;changed=System.nanoTime();}
   if(++frames<35||System.nanoTime()-changed<1_000_000_000L)return;
   if(stage==0){server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.connection.teleport(151.5,191,4.5,180,10);
    var level=p.serverLevel();var crafter=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:mechanical_crafter"));
    for(int i=0;i<2;i++){var pos=new BlockPos(151+i*3,190,0);level.setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,crafter.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
     var state=((TimeCrafterHost)level.getBlockEntity(pos)).ae2ts$timeCrafter();state.infiltrated=true;state.install((i==0?ConjugatePatternProviderRegistration.ITEM:ConjugatePatternProviderRegistration.EXTENDED_ITEM).toStack(),p);
     var pattern=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.STONE),21)),java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),2)));
     state.logic().getPatternInv().setItemDirect(state.capacity()-1,pattern);
     state.status="missing";state.changed();level.setBlockAndUpdate(pos.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
    }});stage=1;return;}
   if(stage==1||stage==3){boolean extended=stage==3;server(p->{p.closeContainer();MenuOpener.open(TimeCrafterRegistration.MENU.get(),p,MenuLocators.forBlockEntity(p.serverLevel().getBlockEntity(new BlockPos(extended?154:151,190,0))));});stage++;return;}
   if(stage==2||stage==4){if(!(mc.screen instanceof TimeCrafterScreen screen))return;var menu=screen.getMenu();var slots=menu.getSlots(SlotSemantics.ENCODED_PATTERN);
    check(slots.size()==(stage==2?36:72),"Actual client receives correct pattern capacity at stage "+stage);
    check(slots.stream().filter(s->s.isActive()).count()==36,"Exactly 36 visible slots");
    check(menu.status.equals("missing")||menu.status.equals("recipe"),"Server diagnostic synchronizes to client");
    var be=(TimeCrafterHost)mc.level.getBlockEntity(new BlockPos(stage==2?151:154,190,0));
    check(be.ae2ts$timeCrafter().infiltrated&&be.ae2ts$timeCrafter().installed(),"Original Create client block entity synchronizes transformation");
    if(stage==4){menu.selectPage(1);stage=5;frames=0;changed=System.nanoTime();return;}
    screenshot("time-crafter-base.png");stage=3;frames=0;return;
   }
   if(stage==5){if(!(mc.screen instanceof TimeCrafterScreen screen)||screen.getMenu().page!=1)return;
    var slots=screen.getMenu().getSlots(SlotSemantics.ENCODED_PATTERN);
    check(slots.get(71).isActive()&&!slots.get(71).getItem().isEmpty(),"Second-page real pattern synchronizes and displays");
    check(!slots.getFirst().isActive()&&slots.getFirst().x<0,"Hidden page cannot be clicked");
    screenshot("time-crafter-extended.png");
    server(p->{p.closeContainer();p.connection.teleport(163.5,190,8.5,180,0);var level=p.serverLevel();
     var recipe=(net.minecraft.world.item.crafting.ShapedRecipe)level.getRecipeManager().byKey(ResourceLocation.parse("create:mechanical_crafting/crushing_wheel")).orElseThrow().value();
     var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:mechanical_crafter"));var origin=new BlockPos(161,192,0);var materials=new appeng.api.stacks.KeyCounter();
     for(int y=0;y<5;y++)for(int x=0;x<5;x++){
      var pos=origin.offset(x,-y,0);var state=block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH);var property=(net.minecraft.world.level.block.state.properties.EnumProperty)block.getStateDefinition().getProperty("pointing");
      for(Object v:property.getPossibleValues())try{var candidate=state.setValue(property,(Enum)v);var direction=(Direction)Class.forName("com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock").getMethod("getTargetDirection",net.minecraft.world.level.block.state.BlockState.class).invoke(null,candidate);if(direction==(x<4?Direction.EAST:Direction.DOWN)){state=candidate;break;}}catch(Exception ex){throw new RuntimeException(ex);}
      level.setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,state);
      var ing=recipe.getIngredients().get(y*5+x);if(!ing.isEmpty())materials.add(appeng.api.stacks.AEItemKey.of(ing.getItems()[0]),1);
     }
     var host=(TimeCrafterHost)level.getBlockEntity(origin);host.ae2ts$timeCrafter().infiltrated=true;host.ae2ts$timeCrafter().install(ConjugatePatternProviderRegistration.ITEM.toStack(),p);
     var output=recipe.getResultItem(level.registryAccess());var encoded=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(materials.spliterator(),false).map(e->new appeng.api.stacks.GenericStack(e.getKey(),e.getLongValue())).toList(),java.util.List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(output),output.getCount())));
     host.getLogic().getPatternInv().setItemDirect(0,encoded);host.getLogic().updatePatterns();level.setBlockAndUpdate(origin.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
    });stage=6;return;
   }
   if(stage==6){server(p->{var host=(TimeCrafterHost)p.serverLevel().getBlockEntity(new BlockPos(161,192,0));var pattern=host.getLogic().getAvailablePatterns().getFirst();if(!host.getLogic().pushPattern(pattern,CreateCrafterAccess.templateInputs(pattern)))throw new AssertionError("Client fixture task rejected");});stage=7;return;}
   if(stage==7){var host=(TimeCrafterHost)mc.level.getBlockEntity(new BlockPos(161,192,0));if(host==null||!host.ae2ts$timeCrafter().task.assigned())return;
    check(((Number)host.getBlockEntity().getClass().getMethod("getSpeed").invoke(host)).floatValue()==CreateCrafterAccess.maximumSpeed(),"Actual client renders task at maximum configured RPM without shaft");screenshot("time-crafter-auto-drive.png");stage=8;return;}
   if(stage==8){var host=(TimeCrafterHost)mc.level.getBlockEntity(new BlockPos(161,192,0));if(host.ae2ts$timeCrafter().task.assigned())return;
    check(((Number)host.getBlockEntity().getClass().getMethod("getSpeed").invoke(host)).floatValue()==0,"Actual client stops temporary drive after batch completion");
    server(p->{var h=(TimeCrafterHost)p.serverLevel().getBlockEntity(new BlockPos(161,192,0));var inv=h.getLogic().getReturnInv();long count=0;var key=appeng.api.stacks.AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create:crushing_wheel")));for(int i=0;i<inv.size();i++)if(key.equals(inv.getKey(i)))count+=inv.getAmount(i);if(count!=2)throw new AssertionError("Actual client world return inventory count "+count);});stage=9;return;
   }
   if(stage==9){check(true,"Real client-world native recipe automatically returns exactly two wheels");done=true;finish();}
  }catch(Throwable ex){report.append("FAILED ").append(ex).append('\n');ex.printStackTrace();done=true;finish();}
 }
 private static void screenshot(String name)throws Exception{var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}}
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable ex){work.completeExceptionally(ex);}});}
 private static void finish()throws Exception{Files.writeString(Path.of("time-crafter-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
