package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import guideme.*;
import mezz.jei.api.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.integration.jei.*;

@JeiPlugin @EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class CollapseCloseJeiClientSmoke implements IModPlugin {
    static mezz.jei.api.runtime.IJeiRuntime jei;
    static boolean started,done,closing;static int stage,frames;static long deadline;
    static final StringBuilder report=new StringBuilder();
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:collapse_close_smoke");}
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){jei=runtime;}
    static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
    @SuppressWarnings({"rawtypes","unchecked"}) static void jeiChecks() {
        var manager=jei.getRecipeManager();
        var category=(mezz.jei.api.recipe.category.IRecipeCategory)manager.createRecipeCategoryLookup().get()
                .filter(c->c.getRecipeType().getUid().equals(TimeCollapseJeiPlugin.TYPE.getUid())).findFirst().orElseThrow();
        check(category.getTitle().getString().equals("时间坍缩立场结构"),"Actual JEI category and translated title");
        var recipes=manager.createRecipeLookup(category.getRecipeType()).get().toList();check(recipes.size()==1,"One structure preview registered");
        var layout=(mezz.jei.api.gui.IRecipeLayoutDrawable)manager.createRecipeLayoutDrawable(category,recipes.getFirst(),jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        var slots=layout.getRecipeSlotsView().getSlotViews();var counts=new java.util.HashMap<String,Integer>();
        for(var slot:slots)slot.getDisplayedItemStack().ifPresent(s->counts.put(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount()));
        check(counts.get("ae2ts:lux_crystal_block")==1&&counts.get("ae2ts:time_injected_crystal_block")==42,"JEI exact material quantities");
        check(counts.get("ae2ts:gravity_slingshot")==1&&counts.get("ae2:quantum_entangled_singularity")==1,"Activation and closure items exposed");
        for(var stack:List.of(org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration.ITEM.toStack(),Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.toStack(),
                org.ae2ts.ae2ts.equipment.gravity.GravitySlingshotRegistration.ITEM.toStack(),appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack())) {
            var focus=jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.CATALYST,mezz.jei.api.constants.VanillaTypes.ITEM_STACK,stack);
            check(manager.createRecipeCategoryLookup().limitFocus(List.of(focus)).get().anyMatch(c->c.getRecipeType().getUid().equals(TimeCollapseJeiPlugin.TYPE.getUid())),"JEI catalyst opens structure: "+stack.getItem());
        }
        var widget=new TimeCollapseStructureWidget();
        check(widget.mouseDragged(100,100,0,15,-12),"Rotate interaction");check(widget.mouseScrolled(100,100,0,2),"Zoom interaction");
        check(widget.mouseClicked(20,215,0),"Reset interaction");
        try {
            var method=TimeCollapseStructureWidget.class.getDeclaredMethod("prepare");method.setAccessible(true);method.invoke(widget);
            var field=TimeCollapseStructureWidget.class.getDeclaredField("faces");field.setAccessible(true);var faces=(List<?>)field.get(widget);var visible=new HashSet<net.minecraft.core.BlockPos>();
            for(var face:faces){var accessor=face.getClass().getDeclaredMethod("pos");accessor.setAccessible(true);visible.add((net.minecraft.core.BlockPos)accessor.invoke(face));}
            check(visible.equals(new HashSet<>(org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure.OFFSETS)),"All 43 real baked blocks in full preview");
            for(int i=0;i<7;i++)check(widget.mouseClicked(190,215,0),"Layer control "+i);
            check(widget.mouseClicked(135,215,0),"Return to full structure");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        jei.getRecipesGui().show(jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.CATALYST,
                mezz.jei.api.constants.VanillaTypes.ITEM_STACK,org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration.ITEM.toStack()));
    }
    static final class Preview extends net.minecraft.client.gui.screens.Screen {
        final TimeCollapseStructureWidget widget=new TimeCollapseStructureWidget();
        Preview(){super(Component.literal("Collapse structure preview"));}
        @Override public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float partial){
            g.fill(0,0,width,height,0xff29354a);float scale=Math.min((width-32)/360f,(height-32)/238f);
            g.pose().pushPose();g.pose().translate(16,16,0);g.pose().scale(scale,scale,1);widget.drawWidget(g,0,0);
            int row=42;for(var entry:org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure.materials().entrySet()){
                var s=new net.minecraft.world.item.ItemStack(entry.getKey(),entry.getValue());g.renderItem(s,240,row);g.renderItemDecorations(Minecraft.getInstance().font,s,240,row);row+=35;
            }
            g.renderItem(org.ae2ts.ae2ts.equipment.gravity.GravitySlingshotRegistration.ITEM.toStack(),240,125);
            g.renderItem(appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack(),240,162);g.pose().popPose();
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.collapseCloseJei"))return;var mc=Minecraft.getInstance();
        try {
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.pauseOnLostFocus=false;mc.options.guiScale().set(2);mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.resizeDisplay();mc.reloadResourcePacks();stage=-1;return;}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(stage==-1&&mc.getOverlay()==null){stage=0;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);return;}
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("collapse-close-jei-result.txt"),"PASSED\n"+report);done=true;mc.stop();}return;}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null||jei==null)return;
            if(++frames<35)return;frames=0;mc.getToasts().clear();
            if(stage==0){jeiChecks();stage=1;return;}
            if(stage==1){check(mc.screen!=null&&mc.screen.getClass().getName().contains("RecipesGui"),"Actual JEI recipe screen open");try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("collapse-jei-actual.png"));}mc.setScreen(new Preview());stage=2;return;}
            if(stage==2){try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("collapse-jei-structure.png"));}
                var guide=Guides.getById(ResourceLocation.parse("ae2:guide"));var id=ResourceLocation.parse("ae2ts:time_collapse.md");var page=guide.getPage(id);check(page!=null,"Guide page compiles");
                var text=page.document().getTextContent();check(!text.contains("Unknown")&&!text.contains("should be")&&!text.contains("Couldn't"),"Guide has no diagnostics");
                check(text.contains("量子缠绕态奇点")&&text.contains("42")&&text.contains("关闭入口"),"Guide contains closing and exact structure rules");
                GuidesCommon.openGuide(mc.player,guide.getId(),new PageAnchor(id,null));stage=3;return;}
            if(stage==3){check(mc.screen instanceof guideme.internal.screen.GuideScreen,"Actual guide screen opens");try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("collapse-close-guide.png"));}
                mc.setScreen(null);closing=true;mc.level.disconnect();mc.disconnect();}
        }catch(Throwable t){Files.writeString(Path.of("collapse-close-jei-result.txt"),"FAILED "+t+"\n"+report);t.printStackTrace();done=true;mc.stop();}
    }
}
