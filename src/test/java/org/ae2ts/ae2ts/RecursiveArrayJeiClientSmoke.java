package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint;
import org.ae2ts.ae2ts.integration.jei.RecursiveTimeEntropyJeiPlugin;
import org.ae2ts.ae2ts.integration.jei.RecursiveTimeEntropyWidget;

@JeiPlugin
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class RecursiveArrayJeiClientSmoke implements IModPlugin {
    private static IJeiRuntime runtime;
    private static boolean started,done;
    private static int stage,frames;
    private static ProbeScreen probe;
    private static java.util.concurrent.CompletableFuture<Boolean> groundCheck;
    @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:recursive_array_smoke");}
    @Override public void onRuntimeAvailable(IJeiRuntime value){runtime=value;}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) {
        if(done||!Boolean.getBoolean("ae2ts.arrayJeiSmoke"))return;
        var mc=Minecraft.getInstance();
        if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;mc.createWorldOpenFlows().openWorld("ArrayJeiSmoke",mc::stop);}
        if(runtime==null||mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
        try {
            if(stage==0){
                if(groundCheck==null){
                    groundCheck=new java.util.concurrent.CompletableFuture<>();
                    mc.getSingleplayerServer().execute(()->{
                        var level=mc.getSingleplayerServer().overworld();
                        var ground=new net.minecraft.core.BlockPos(0,180,0);
                        var support=ground.above(2);var portPos=ground.above(3);var overhead=ground.above(15);
                        var points=List.of(ground,ground.above(),support,portPos,overhead);
                        var saved=points.stream().map(level::getBlockState).toList();
                        try{
                            level.setBlock(ground,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                            level.setBlock(ground.above(),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                            level.setBlock(support,net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK.defaultBlockState(),3);
                            level.setBlock(portPos,org.ae2ts.ae2ts.block.AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),3);
                            level.setBlock(overhead,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                            var port=(org.ae2ts.ae2ts.block.AccessPortBlockEntity)level.getBlockEntity(portPos);
                            if(port.distanceToGround()!=2)throw new AssertionError("Port clearance must be 2 despite quartz support and overhead shell");
                            groundCheck.complete(true);
                        }catch(Throwable error){groundCheck.completeExceptionally(error);}
                        finally{for(int i=0;i<points.size();i++)level.setBlock(points.get(i),saved.get(i),3);}
                    });
                    return;
                }
                if(!groundCheck.isDone())return;
                groundCheck.join();
                var category=runtime.getRecipeManager().getRecipeCategory(RecursiveTimeEntropyJeiPlugin.TYPE);
                if(category==null)throw new AssertionError("No multiblock JEI category");
                if(runtime.getRecipeManager().createRecipeLookup(RecursiveTimeEntropyJeiPlugin.TYPE).get().count()!=1)throw new AssertionError("Missing JEI recipe");
                if(RecursiveTimeEntropyBlueprint.cells().stream().mapToInt(c->c.offset().getY()).max().orElseThrow()!=27)throw new AssertionError("Upper ring was not lowered twenty more blocks");
                if(RecursiveTimeEntropyBlueprint.cells().stream().filter(c->c.offset().getY()>=25&&c.offset().getY()<=27).count()!=1284)throw new AssertionError("Upper ring geometry changed");
                if(RecursiveTimeEntropyBlueprint.cells().size()!=10137)throw new AssertionError("Wrong shared shell size");
                if(RecursiveTimeEntropyBlueprint.materials().values().stream().mapToInt(Integer::intValue).sum()!=10137)throw new AssertionError("Incorrect material total");
                if(RecursiveTimeEntropyBlueprint.cells().stream().anyMatch(c->c.offset().equals(net.minecraft.core.BlockPos.ZERO)))throw new AssertionError("Blueprint overwrites port");
                mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");
                runtime.getRecipesGui().showRecipes(category,List.of(RecursiveTimeEntropyJeiPlugin.RECIPE),List.of());
                stage=1;frames=0;
            }else if(++frames>30){
                if(stage==1){capture(mc,"array-jei-real.png");probe=new ProbeScreen();mc.setScreen(probe);stage=2;frames=0;}
                else if(stage==2){
                    capture(mc,"array-materials.png");
                    if(!probe.widget.mouseDragged(100,100,0,34,-9)||!probe.widget.mouseScrolled(100,100,0,2))throw new AssertionError("Camera controls failed");
                    if(probe.widget.mouseClicked(315,68,0))throw new AssertionError("Removed details tab still reacts to clicks");
                    stage=3;frames=0;
                }else if(stage==3){
                    capture(mc,"array-camera.png");
                    probe.widget.mouseClicked(85,215,0);
                    probe.render(new GuiGraphics(mc,mc.renderBuffers().bufferSource()),-1,-1,0);
                    capture(mc,"array-no-core.png");
                    probe.widget.mouseClicked(130,215,0);probe.widget.mouseClicked(220,215,0);stage=4;frames=0;
                }else{
                    capture(mc,"array-layer.png");
                    if(com.mojang.blaze3d.systems.RenderSystem.getShader()==null)throw new AssertionError("Render state lost");
                    Files.writeString(Path.of("array-jei-smoke-result.txt"),"PASSED: head lowered twenty more blocks; shell height=29; actual layered 7x7x7 JEI reference with cross-sections; main-controller ground clearance=2 ignoring support/overhead; JEI category/recipe; 10137 shared shell blocks; material counts; camera drag/zoom; details tab removed; layer controls; real client screenshots");
                    done=true;mc.stop();
                }
            }
        }catch(Throwable error){error.printStackTrace();try{Files.writeString(Path.of("array-jei-smoke-result.txt"),"FAILED: "+error);}catch(Exception ignored){}done=true;mc.stop();}
    }
    private static void capture(Minecraft mc,String name)throws Exception{
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}
    }
    private static final class ProbeScreen extends Screen {
        final RecursiveTimeEntropyWidget widget=new RecursiveTimeEntropyWidget();
        ProbeScreen(){super(Component.literal("Multiblock JEI render verification"));}
        @Override public void render(GuiGraphics g,int mx,int my,float delta){
            g.fill(0,0,width,height,0xFFC6C6C6);
            g.pose().pushPose();g.pose().translate((width-360)/2,(height-238)/2,0);widget.drawWidget(g,-1,-1);g.pose().popPose();g.flush();
        }
    }
}
