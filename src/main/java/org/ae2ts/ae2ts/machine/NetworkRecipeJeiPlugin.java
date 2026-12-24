package org.ae2ts.ae2ts.machine;

import java.util.*;
import appeng.api.stacks.*;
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
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class NetworkRecipeJeiPlugin implements IModPlugin {
    public record View(String machine,List<GenericStack> inputs,List<GenericStack> outputs,int ticks,double energy,long parallel){
        public View(String machine,List<GenericStack> inputs,List<GenericStack> outputs,int ticks,double energy){this(machine,inputs,outputs,ticks,energy,1);}
        public List<GenericStack> materialInputs(){return inputs.stream().filter(s->s.what()!=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE).toList();}
        public long timeCost(){long total=0;for(var s:inputs)if(s.what()==org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)total=Math.addExact(total,s.amount());return total;}
    }
    private static final RecipeType<View> FACTORY=RecipeType.create("ae2ts","factory_processing",View.class),HOLLOW=RecipeType.create("ae2ts","dimension_processing",View.class);
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:network_processing");}
    private static ItemStack icon(String machine){return machine.equals("factory")?org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration.ITEM.toStack():org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration.ITEM.toStack();}
    public void registerCategories(IRecipeCategoryRegistration r){for(var machine:List.of("factory","hollow"))r.addRecipeCategories(new Category(machine,r.getJeiHelpers().getGuiHelper(),r.getJeiHelpers().getIngredientManager().getIngredientRenderer(mezz.jei.api.constants.VanillaTypes.ITEM_STACK)));}
    public void registerRecipes(IRecipeRegistration r){var l=Minecraft.getInstance().level;if(l==null)return;
        r.addRecipes(FACTORY,networkViews(l,"factory",true));
        r.addRecipes(HOLLOW,networkViews(l,"hollow",true));
    }
    public static List<View> networkViews(net.minecraft.world.level.Level level,String machine){
        return networkViews(level,machine,false);
    }
    public static List<View> networkViews(net.minecraft.world.level.Level level,String machine,boolean nativeOnly){
        int tier=MachineTier.level(machine);var result=new ArrayList<View>();
        for(var e:TierRecipeCatalog.forTier(level,tier)){
            if(nativeOnly&&e.tier()!=tier)continue;
            long n=1;var inputs=new ArrayList<GenericStack>();
            for(var in:e.inputs())if(!in.keys().isEmpty())inputs.add(new GenericStack(in.keys().getFirst(),Math.multiplyExact(in.count(),n)));
            if(e.time()>0)inputs.add(new GenericStack(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,Math.multiplyExact(e.time(),n)));
            result.add(new View(machine,inputs,e.outputs().stream().map(s->new GenericStack(s.what(),Math.multiplyExact(s.amount(),n))).toList(),e.duration(tier),e.energyAE(),e.maxCopies(tier)));
        }
        return result;
    }
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r){r.addRecipeCatalyst(icon("factory"),FACTORY);r.addRecipeCatalyst(icon("hollow"),FACTORY);r.addRecipeCatalyst(icon("hollow"),HOLLOW);}
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration r){
        for(var type:List.of(FACTORY,HOLLOW))new CountedPatternTransfer<>(type,
            view->view.materialInputs().stream().map(stack->stack.what() instanceof AEItemKey item
                ?InterfaceRecipeForms.alternatives(item).stream().map(form->new GenericStack(AEItemKey.of(form),stack.amount())).toList():List.of(stack)).toList(),View::outputs).register(r);
    }
    private static final class Category implements IRecipeCategory<View>{
        final String machine;final IDrawable icon,arrow;
        final mezz.jei.api.ingredients.IIngredientRenderer<ItemStack> countedRenderer;
        Category(String m,mezz.jei.api.helpers.IGuiHelper h,mezz.jei.api.ingredients.IIngredientRenderer<ItemStack> renderer){machine=m;icon=h.createDrawableItemStack(NetworkRecipeJeiPlugin.icon(m));arrow=h.createAnimatedRecipeArrow(80);
            countedRenderer=new mezz.jei.api.ingredients.IIngredientRenderer<>(){
                public void render(GuiGraphics graphics,ItemStack stack){renderer.render(graphics,stack.copyWithCount(1));}
                public List<Component> getTooltip(ItemStack stack,net.minecraft.world.item.TooltipFlag flag){return renderer.getTooltip(stack,flag);}
            };
        }
        public RecipeType<View> getRecipeType(){return machine.equals("factory")?FACTORY:HOLLOW;}
        public Component getTitle(){return NetworkRecipeJeiPlugin.icon(machine).getHoverName();}
        public IDrawable getIcon(){return icon;}
        public int getWidth(){return 190;}public int getHeight(){return 102;}
        public void setRecipe(IRecipeLayoutBuilder b,View r,IFocusGroup f){
            var materials=r.materialInputs();
            for(int i=0;i<materials.size();i++)slot(b,materials.get(i),true,3+i%4*18,CompactRecipeLayout.top(materials.size(),4)+i/4*18);
            for(int i=0;i<r.outputs().size();i++)slot(b,r.outputs().get(i),false,142+i%2*18,35+i/2*18);
        }
        private void slot(IRecipeLayoutBuilder b,GenericStack stack,boolean input,int x,int y){
            var s=input?b.addInputSlot(x,y):b.addOutputSlot(x,y);s.setStandardSlotBackground();
            s.setOverlay(CompactRecipeLayout.count(stack.what()==org.ae2ts.ae2ts.substance.TimeKey.INSTANCE?stack.amount()/1000:stack.amount()),0,0);
            if(stack.what() instanceof AEItemKey item){
                // Exact long quantities are transferred by CountedPatternTransfer; ItemStack counts are ints.
                int count=(int)Math.min(Integer.MAX_VALUE,stack.amount());
                if(input)s.addItemStacks(InterfaceRecipeForms.alternatives(item).stream().map(form->form.copyWithCount(count)).toList());else s.addItemStack(item.toStack(count));
                s.setCustomRenderer(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,countedRenderer);
            }
            else s.addItemStack(GenericStack.wrapInItemStack(stack));
            s.addTooltipCallback((view,tooltip)->tooltip.add(Component.literal(stack.what()==org.ae2ts.ae2ts.substance.TimeKey.INSTANCE?stack.amount()/1000+" B":Long.toString(stack.amount()))));
        }
        public void draw(View r,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){
            arrow.draw(g,102,35);
            MachineJeiPresentation.draw(g,MachineTier.level(machine),r.ticks(),appeng.api.config.PowerUnit.AE.convertTo(appeng.api.config.PowerUnit.FE,r.energy()),r.timeCost(),getWidth());
        }
    }
}
