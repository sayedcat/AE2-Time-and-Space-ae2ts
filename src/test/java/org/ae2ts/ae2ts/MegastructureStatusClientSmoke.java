package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import appeng.api.stacks.*;
import appeng.api.crafting.PatternDetailsHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class MegastructureStatusClientSmoke {
    static final BlockPos F=new BlockPos(180,180,180),H=new BlockPos(300,180,300);
    static boolean started,done,closing;static int stage,frames;static long deadline;static CompletableFuture<Void> work;
    static final StringBuilder report=new StringBuilder();
    static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);report.append("PASS ").append(label).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();var future=new CompletableFuture<Void>();work=future;mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));future.complete(null);}catch(Throwable t){future.completeExceptionally(t);}});}
    static void click(net.minecraft.server.level.ServerPlayer p,BlockPos pos){p.serverLevel().getBlockState(pos).useWithoutItem(p.serverLevel(),p,new net.minecraft.world.phys.BlockHitResult(pos.getCenter(),Direction.NORTH,pos,false));}
    static MegastructureStatusNetwork.View view(){return (MegastructureStatusNetwork.View)MachineReflection.get(Minecraft.getInstance().screen,"view");}
    static void capture(String file)throws Exception{var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(file));}}
    static void tasks(net.minecraft.world.level.block.entity.BlockEntity host,boolean hollow){
        var l=host.getLevel();var recipes=new ArrayList<>(l.getRecipeManager().getRecipes());var input=AEItemKey.of(Items.IRON_INGOT);
        Item[] products={Items.GOLD_INGOT,Items.DIAMOND,Items.EMERALD,Items.COPPER_INGOT,Items.REDSTONE,Items.LAPIS_LAZULI,Items.QUARTZ,Items.AMETHYST_SHARD};
        var work=(TierNetworkWork)MachineReflection.get(host,"work");work.clear();var ids=new HashSet<ResourceLocation>();
        for(int i=0;i<products.length;i++)ids.add(ResourceLocation.parse("fixture:mega_ui_"+(hollow?"hollow_":"factory_")+i));recipes.removeIf(r->ids.contains(r.id()));
        for(int i=0;i<products.length;i++){var in=List.of(new GenericStack(input,i+1));var out=List.of(new GenericStack(AEItemKey.of(products[i]),i+1));var id=ResourceLocation.parse("fixture:mega_ui_"+(hollow?"hollow_":"factory_")+i);
            recipes.add(hollow?new RecipeHolder<>(id,new HollowRecipe(in,out,100000,0)):new RecipeHolder<>(id,new FactoryRecipe(in,out,100000,0)));}
        l.getRecipeManager().replaceRecipes(recipes);
        for(int i=0;i<products.length;i++){
            var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(input,i+1)),List.of(new GenericStack(AEItemKey.of(products[i]),i+1))),l);
            var stock=new KeyCounter();stock.add(input,(i+1)*2);check(work.accept(host,1,pattern,new KeyCounter[]{stock}),"Actual recipe task accepted "+hollow+" / "+i);
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.megaStatusSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;stage=-1;deadline=System.nanoTime()+300_000_000_000L;mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.resizeDisplay();mc.reloadResourcePacks();return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(stage==-1&&mc.getOverlay()==null){stage=0;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("megastructure-status-results.txt"),"PASSED\n"+report);done=true;mc.stop();}return;}
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<60)return;frames=0;mc.getToasts().clear();
            if(stage==0){mc.setScreen(null);server(p->{var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.getAbilities().flying=true;p.setNoGravity(true);p.onUpdateAbilities();p.connection.teleport(F.getX()+.5,F.getY()+1,F.getZ()+2.5,180,15);
                for(var c:FactoryStructure.cells())l.setBlock(c.at(F,Direction.NORTH),c.block().defaultBlockState(),3);
                var f=(FactoryBlockEntity)l.getBlockEntity(F);check(f.formed(),"Real complete nucleus built");tasks(f,false);
                l.setBlock(f.provider().getBlockPos().north(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
            });stage=1;return;}
            if(stage==1){if(mc.screen instanceof MegastructureStatusScreen){check(true,"Real nucleus provider online");stage=2;return;}server(p->{var f=(FactoryBlockEntity)p.serverLevel().getBlockEntity(F);if(!f.provider().getMainNode().isActive())return;f.tick();click(p,F);});return;}
            if(stage==2){if(!(mc.screen instanceof MegastructureStatusScreen))return;var v=view();check(!v.hollow()&&v.parallel()==Integer.MAX_VALUE&&v.formed()&&v.matched()==v.required(),"Right-click opens actual nucleus UI with exact maximum and full formation");
                check(v.totalTasks()==8&&v.rows().size()==8&&v.rows().stream().anyMatch(r->r.left()>0),"Live paid tasks and actual processing progress synchronized");check(!mc.screen.isPauseScreen(),"Overview does not pause world");capture("nucleus-status-ui.png");
                check(mc.screen.mouseScrolled(mc.screen.width/2,mc.screen.height/2,0,-1),"Recipe list accepts wheel scroll");stage=3;return;}
            if(stage==3){check(view().offset()==1,"Wheel fetches next live task row");capture("nucleus-status-scroll.png");server(p->{var l=p.serverLevel();l.setBlock(F.above(6),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);});stage=4;return;}
            if(stage==4){var v=view();if(v.formed())return;check(v.matched()==v.required()-1&&v.totalTasks()==8,"Broken structure updates completion and preserves paused recipe list");capture("nucleus-status-incomplete.png");
                mc.screen.onClose();server(p->{var l=p.serverLevel();l.setBlock(F.above(6),ConstraintCubeRegistration.TIME.get().defaultBlockState(),3);p.connection.teleport(H.getX()+.5,H.getY()+1,H.getZ()+2.5,180,15);
                    for(int x=-2;x<=2;x++)for(int z=-4;z<=0;z++)l.getChunk((H.getX()>>4)+x,(H.getZ()>>4)+z);
                    for(var c:HollowStructure.cells())l.setBlock(c.at(H,Direction.NORTH),c.block().defaultBlockState(),3);
                    var h=(HollowBlockEntity)l.getBlockEntity(H);check(h.formed(),"Real complete dimension cube built");tasks(h,true);
                    l.setBlock(h.provider().getBlockPos().north(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                });stage=5;return;}
            if(stage==5){if(mc.screen instanceof MegastructureStatusScreen){check(true,"Real cube provider online");stage=6;return;}server(p->{var h=(HollowBlockEntity)p.serverLevel().getBlockEntity(H);if(!h.provider().getMainNode().isActive())return;h.tick();click(p,H);});return;}
            if(stage==6){if(!(mc.screen instanceof MegastructureStatusScreen))return;var v=view();check(v.hollow()&&v.parallel()==Long.MAX_VALUE&&v.formed()&&v.required()==4080,"Right-click cube opens shared style with exact 64-bit maximum and real blueprint");check(v.totalTasks()==8&&v.rows().stream().anyMatch(r->r.left()>0),"Cube live processing list synchronized");capture("dimension-cube-status-ui.png");
                var button=mc.screen.children().stream().filter(x->x instanceof Button b&&b.getMessage().getString().equals("结构管理")).map(x->(Button)x).findFirst().orElseThrow();check(button.mouseClicked(button.getX()+3,button.getY()+3,0),"Structure management button clicked");stage=7;return;}
            if(stage==7){if(!(mc.screen instanceof HollowScreen))return;check(true,"Existing cube management and dismantle UI remains reachable");mc.screen.onClose();server(p->{click(p,H);});stage=8;return;}
            if(stage==8){if(!(mc.screen instanceof MegastructureStatusScreen))return;server(p->p.connection.teleport(H.getX()+30,H.getY(),H.getZ(),0,0));stage=9;return;}
            if(stage==9){check(!(mc.screen instanceof MegastructureStatusScreen),"Walking away closes view");closing=true;mc.level.disconnect();mc.disconnect();}
        }catch(Throwable t){Files.writeString(Path.of("megastructure-status-results.txt"),"FAILED stage="+stage+" "+t+"\n"+report);t.printStackTrace();done=true;mc.stop();}
    }
}
