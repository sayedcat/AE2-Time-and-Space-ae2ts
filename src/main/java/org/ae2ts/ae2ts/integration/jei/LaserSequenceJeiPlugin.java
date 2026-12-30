package org.ae2ts.ae2ts.integration.jei;

import Item.ModItem;
import java.util.List;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.LaserAssemblySequence;
import org.ae2ts.ae2ts.lens.PrismSpectrum;

@JeiPlugin
public final class LaserSequenceJeiPlugin implements IModPlugin {
    public record Sequence() {}
    public static final RecipeType<Sequence> TYPE=RecipeType.create("ae2ts","laser_sequence",Sequence.class);
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:laser_sequence");}
    public void registerCategories(IRecipeCategoryRegistration r){
        r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper().createDrawableItemStack(Ae2ts.LASER_EMITTER_ITEM.toStack())));
    }
    public void registerRecipes(IRecipeRegistration r){r.addRecipes(TYPE,List.of(new Sequence()));}
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
        r.addRecipeCatalyst(Ae2ts.LASER_EMITTER_ITEM.toStack(),TYPE);
        r.addRecipeCatalyst(Ae2ts.CONVEYOR_BELT_ITEM.toStack(),TYPE);
    }

    public static final class Category implements IRecipeCategory<Sequence> {
        private static final int MARGIN=28, PITCH=96, INK=0xff413f54;
        private static final int WIDTH=2*MARGIN+LaserAssemblySequence.STEPS.size()*PITCH;
        private final IDrawable icon;
        Category(IDrawable icon){this.icon=icon;}
        public RecipeType<Sequence> getRecipeType(){return TYPE;}
        public Component getTitle(){return Component.translatable("jei.ae2ts.laser_sequence");}
        public IDrawable getIcon(){return icon;}
        public int getWidth(){return WIDTH;}
        public int getHeight(){return 152;}
        private static int center(int i){return MARGIN+i*PITCH+PITCH/2;}
        public void setRecipe(IRecipeLayoutBuilder b,Sequence recipe,IFocusGroup focus){
            b.addSlot(RecipeIngredientRole.INPUT,5,48).addItemStack(ModItem.CHIP_SUBSTRATE.toStack());
            b.addSlot(RecipeIngredientRole.OUTPUT,WIDTH-21,48).addItemStack(ModItem.MECHANICAL_CHIP.toStack());
            for(int i=0;i<LaserAssemblySequence.STEPS.size();i++)
                b.addSlot(RecipeIngredientRole.CATALYST,center(i)-8,31).addItemStack(Ae2ts.LASER_EMITTER_ITEM.toStack());
        }
        private static void label(GuiGraphics g,Component text,int cx,int y,int width){
            var font=Minecraft.getInstance().font;
            float scale=Math.min(1f,width/(float)Math.max(1,font.width(text)));
            g.pose().pushPose();
            g.pose().translate(cx,y,0);
            g.pose().scale(scale,scale,1);
            g.drawString(font,text,-font.width(text)/2,0,INK,false);
            g.pose().popPose();
        }
        public void draw(Sequence recipe,IRecipeSlotsView slots,GuiGraphics g,double mouseX,double mouseY){
            long millis=net.minecraft.Util.getMillis();
            long elapsed=millis%(LaserAssemblySequence.TOTAL_TICKS*50L);
            g.fill(0,0,WIDTH,getHeight(),0xffececf0);
            label(g,Component.translatable("jei.ae2ts.laser_sequence.flow"),WIDTH/2,5,WIDTH-8);
            g.fill(22,64,WIDTH-22,69,0xff878fa5);
            for(int x=23+(int)(millis/90%9);x<WIDTH-25;x+=9)g.fill(x,65,x+3,68,0xffadb0c4);
            for(int i=0;i<LaserAssemblySequence.STEPS.size();i++){
                int cx=center(i);
                var step=LaserAssemblySequence.STEPS.get(i);
                int color=0xff000000|PrismSpectrum.COLORS[step.color()];
                int duration=step.ticks()*50;
                label(g,Component.translatable("jei.ae2ts.laser_sequence.step",i+1),cx,18,PITCH-8);
                g.fill(cx-32,28,cx+32,30,color);
                if(elapsed>=0 && elapsed<duration){
                    double phase=elapsed/(double)duration;
                    int scan=cx+(int)(Math.sin(phase*Math.PI*6)*6);
                    g.renderItem(ModItem.CHIP_SUBSTRATE.toStack(),cx-8,48);
                    g.fill(scan,46,scan+2,62,color);
                    g.fill(cx-32,70,cx+32,72,0xffadb0c4);
                    g.fill(cx-32,70,cx-32+(int)(64*phase),72,color);
                }
                elapsed-=duration;
                label(g,Component.translatable("jei.ae2ts.laser_sequence.yellow",PrismSpectrum.frequency(step.color())),cx,76,PITCH-4);
                label(g,Component.literal("S "+step.strength()+"  ·  "+step.energy()+" J"),cx,88,PITCH-4);
                label(g,Component.literal(step.ticks()+" t"),cx,100,PITCH-4);
            }
            label(g,Component.translatable("jei.ae2ts.laser_sequence.units"),WIDTH/2,114,WIDTH-8);
            label(g,Component.translatable("jei.ae2ts.laser_sequence.total",LaserAssemblySequence.TOTAL_TICKS,LaserAssemblySequence.TOTAL_TICKS/20),WIDTH/2,126,WIDTH-8);
            label(g,Component.translatable("jei.ae2ts.laser_sequence.reset"),WIDTH/2,138,WIDTH-8);
        }
        public List<Component> getTooltipStrings(Sequence recipe,IRecipeSlotsView slots,double x,double y){
            if(x<MARGIN || x>=WIDTH-MARGIN || y<70 || y>=111)return List.of();
            int index=(int)(x-MARGIN)/PITCH;
            var step=LaserAssemblySequence.STEPS.get(index);
            return List.of(Component.translatable("jei.ae2ts.laser_sequence.step",index+1),
                    Component.translatable("jei.ae2ts.laser_sequence.exact"),
                    Component.literal(PrismSpectrum.frequency(step.color())+" ×10¹⁵ kHz / S "+step.strength()+" / "+step.energy()+" J / "+step.ticks()+" t"));
        }
        public ResourceLocation getRegistryName(Sequence recipe){return ResourceLocation.parse("ae2ts:laser_sequence/mechanical_chip");}
    }
}
