package org.ae2ts.ae2ts.integration.jei;

import appeng.api.stacks.*;
import com.mojang.blaze3d.platform.InputConstants;
import mezz.jei.api.*;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;

/** Optional, in-canvas JEI browser. Never opens a second container or writes terminal filters. */
@JeiPlugin
public final class GraphRecipesJeiPlugin implements IModPlugin {
 private static IJeiRuntime runtime;
 private static boolean enabled(){return net.neoforged.fml.ModList.get().isLoaded("ae2jeiintegration")&&runtime!=null;}
 public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:graph_recipes");}
 @Override public void onRuntimeAvailable(IJeiRuntime value){runtime=value;CycleGraphScreen.recipeBrowserFactory=s->enabled()?new Browser(s):null;}
 @Override public void onRuntimeUnavailable(){runtime=null;CycleGraphScreen.recipeBrowserFactory=null;}
 @Override public void registerGuiHandlers(IGuiHandlerRegistration r){r.addGuiScreenHandler(CycleGraphScreen.class,s->!enabled()||s.width<=0||s.height<=0?null:new IGuiProperties(){
  public Class<? extends net.minecraft.client.gui.screens.Screen> screenClass(){return s.getClass();}
  public int guiLeft(){return 0;}public int guiTop(){return 0;}public int guiXSize(){return s.graphWidth();}public int guiYSize(){return s.height;}
  public int screenWidth(){return s.width;}public int screenHeight(){return s.height;}
 });}
 public static final class Browser implements CycleGraphScreen.RecipeBrowser {
  private final CycleGraphScreen screen;
  private final List<IRecipeLayoutDrawable<?>> layouts=new ArrayList<>();
  private List<ResourceLocation> machineGroups=List.of();private final Map<ResourceLocation,ItemStack> machineIcons=new HashMap<>();private int machineIndex;
  private List<Integer> currentRecipes(){if(machineGroups.isEmpty())return List.of();var id=machineGroups.get(machineIndex);var result=new ArrayList<Integer>();for(int i=0;i<layouts.size();i++)if(layouts.get(i).getRecipeCategory().getRecipeType().getUid().equals(id))result.add(i);return result;}
  private void turn(int delta){var group=currentRecipes();if(!group.isEmpty())index=group.get(Math.floorMod(group.indexOf(index)+delta,group.size()));message="";}
  private int machineRows(){return (machineGroups.size()+1)/2;}
  private int buttonY(){return y+40+machineRows()*24;}
  private int index,x,y,w,h,mx,my;private boolean open;private AEKey creating;private Boolean family;private ITypedIngredient<?> focus;private boolean uses;private String message="";
  Browser(CycleGraphScreen s){screen=s;}
  @SuppressWarnings({"rawtypes","unchecked"}) private void find(){
   layouts.clear();index=0;family=creating!=null?null:screen.patternEditor().ready()?screen.patternEditor().isCrafting():null;
   var factory=runtime.getJeiHelpers().getFocusFactory();var f=factory.createFocus(uses?RecipeIngredientRole.INPUT:RecipeIngredientRole.OUTPUT,(ITypedIngredient)focus);var fs=List.<IFocus<?>>of(f);var group=factory.createFocusGroup(fs);
   runtime.getRecipeManager().createRecipeCategoryLookup().limitFocus(fs).get().forEach(c->{
    if(family!=null&&nativeType(c)!=family)return;
    if(c.getRecipeType().getUid().getNamespace().equals("jei"))return;
    add(c,fs,group);
   });
   machineGroups=layouts.stream().map(l->l.getRecipeCategory().getRecipeType().getUid()).distinct().toList();machineIndex=0;machineIcons.clear();for(var l:layouts){var c=l.getRecipeCategory();machineIcons.computeIfAbsent(c.getRecipeType().getUid(),id->runtime.getRecipeManager().createRecipeCatalystLookup(c.getRecipeType()).getItemStack().findFirst().map(ItemStack::copy).orElse(ItemStack.EMPTY));}
  }
  @SuppressWarnings({"rawtypes","unchecked"}) private void add(IRecipeCategory category,List<IFocus<?>> fs,IFocusGroup group){
   runtime.getRecipeManager().createRecipeLookup(category.getRecipeType()).limitFocus(fs).get().forEach(recipe->{
    if(layouts.size()<2048)runtime.getRecipeManager().createRecipeLayoutDrawable(category,recipe,group).ifPresent(v->layouts.add((IRecipeLayoutDrawable<?>)v));
   });
  }
  private static boolean nativeType(IRecipeCategory<?> c){var id=c.getRecipeType().getUid();return id.equals(ResourceLocation.parse("minecraft:crafting"))||id.equals(ResourceLocation.parse("minecraft:smithing"))||id.equals(ResourceLocation.parse("minecraft:stonecutting"));}
  public void create(AEKey key){show(key,false);creating=key;find();}
  public void show(AEKey key,boolean uses){creating=null;
   try{var helper=Class.forName("tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters");
    for(var converter:(Iterable<?>)helper.getMethod("getConverters").invoke(null)){
     var api=Class.forName("tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverter");
     var value=api.getMethod("getIngredientFromStack",GenericStack.class).invoke(converter,new GenericStack(key,1));
     if(value instanceof Optional<?> optional)value=optional.orElse(null);
     if(value!=null){var type=(mezz.jei.api.ingredients.IIngredientType)api.getMethod("getIngredientType").invoke(converter);var typed=runtime.getIngredientManager().createTypedIngredient(type,value,false);if(typed.isPresent()){show((ITypedIngredient<?>)typed.get(),uses);return;}}
    }
   }catch(ReflectiveOperationException ignored){}
   if(key instanceof AEItemKey item)runtime.getIngredientManager().createTypedIngredient(item.toStack(),false).ifPresent(t->show(t,uses));
  }
  public void show(ITypedIngredient<?> item,boolean uses){this.focus=item;this.uses=uses;open=true;message="";find();}
  public void result(AEKey key,String text){if(Objects.equals(creating,key))message=text;}
  public void render(GuiGraphics g,int mx,int my){this.mx=mx;this.my=my;if(!open)return;
   Boolean now=creating!=null?null:screen.patternEditor().ready()?screen.patternEditor().isCrafting():null;if(!Objects.equals(now,family))find();
   var layout=layouts.isEmpty()?null:layouts.get(index);w=layout==null?190:Math.max(190,layout.getRecipeCategory().getWidth()+76);h=layout==null?70:Math.max(layout.getRecipeCategory().getHeight()+66,40+machineRows()*24+48);
   int messageHeight=message.isEmpty()?0:Minecraft.getInstance().font.split(Component.literal(message),w-12).size()*10+6;h+=messageHeight;
   x=8;y=Math.max(54,screen.height-h-30);
   g.flush();g.pose().pushPose();g.pose().translate(0,0,600);
   g.fill(x,y,x+w,y+h,0xffe9eff6);g.renderOutline(x,y,w,h,0xff667f92);var font=Minecraft.getInstance().font;
   g.drawString(font,(uses?"去向":"来源")+"  "+(layouts.isEmpty()?0:currentRecipes().indexOf(index)+1)+"/"+currentRecipes().size(),x+6,y+6,0xff33465c,false);
   g.drawString(font,"‹    ›    ×",x+w-64,y+6,0xff33465c,false);
   if(layout!=null){g.drawString(font,layout.getRecipeCategory().getTitle(),x+6,y+21,0xff33465c,false);layout.setPosition(x+8,y+38);layout.tick();layout.drawRecipe(g,mx,my);int bx=x+w-60,by=buttonY();boolean active=creating!=null||screen.patternEditor().ready(),over=mx>=bx&&mx<bx+52&&my>=by&&my<by+24;g.fill(bx,by,bx+52,by+24,active?(over?0xff4d9860:0xff397a49):0xff858b93);g.renderOutline(bx,by,52,24,0xff284c35);g.drawCenteredString(font,"+ 编写",bx+26,by+8,0xffffffff);layout.drawOverlays(g,mx,my);
    for(int i=0;i<machineGroups.size();i++){int tx=x+w-60+i%2*26,ty=y+38+i/2*24;boolean hover=mx>=tx&&mx<tx+24&&my>=ty&&my<ty+22;g.fill(tx,ty,tx+24,ty+22,i==machineIndex?0xff9fc5db:hover?0xffc6dce8:0xffcbd1dc);g.renderOutline(tx,ty,24,22,0xff667f92);var icon=machineIcons.get(machineGroups.get(i));if(!icon.isEmpty())g.renderItem(icon,tx+4,ty+3);else{var iconId=machineGroups.get(i);var category=layouts.stream().map(l->l.getRecipeCategory()).filter(c->c.getRecipeType().getUid().equals(iconId)).findFirst().orElse(null);if(category!=null&&category.getIcon()!=null)category.getIcon().draw(g,tx+3,ty+3);}if(hover){var selectedId=machineGroups.get(i);var title=layouts.stream().map(l->l.getRecipeCategory()).filter(c->c.getRecipeType().getUid().equals(selectedId)).findFirst().orElseThrow().getTitle();g.renderTooltip(font,title,mx,my);}}
   }
   else g.drawString(font,"没有符合样板类型的配方",x+6,y+27,0xff33465c,false);
   if(!message.isEmpty()){int lineY=y+h-messageHeight;for(var line:font.split(Component.literal(message),w-12)){g.drawString(font,line,x+6,lineY,message.startsWith("已成功")?0xff267c35:0xff994444,false);lineY+=10;}}g.flush();g.pose().popPose();
  }
  public boolean click(double mx,double my,int button){if(!open||mx<x||mx>=x+w||my<y||my>=y+h)return false;
   if(button==0&&my<y+20){if(mx>x+w-22)open=false;else if(!layouts.isEmpty()&&mx>=x+w-68){CycleGraphScreen.clickSound();turn(mx>x+w-43?1:-1);}return true;}
   if(button==0&&mx>=x+w-60&&mx<x+w-8&&my>=y+38&&my<y+38+machineRows()*24){int cell=((int)my-y-38)/24*2+((int)mx-(x+w-60))/26;if(cell<machineGroups.size()){machineIndex=cell;index=currentRecipes().getFirst();message="";CycleGraphScreen.clickSound();}return true;}
   if(button==0&&!layouts.isEmpty()&&mx>=x+w-60&&mx<x+w-8&&my>=buttonY()&&my<buttonY()+24){CycleGraphScreen.clickSound();apply(layouts.get(index));}return true;
  }
  public void apply(IRecipeLayoutDrawable<?> layout){
   if(creating==null&&!screen.patternEditor().ready()){message="请先右键物品，选择修改样板";return;}
   try{
    var in=new ArrayList<ItemStack>();var out=new ArrayList<ItemStack>();int slots=0;Object recipe=layout.getRecipe();if(recipe instanceof RecipeHolder<?> holder)recipe=holder.value();
    if(nativeType(layout.getRecipeCategory())){
     if(!(recipe instanceof Recipe<?> r)){message="该配方无法编码";return;}
     out.add(r.getResultItem(Minecraft.getInstance().level.registryAccess()).copy());
     slots=recipe instanceof StonecutterRecipe?1:recipe instanceof SmithingRecipe?3:9;
     for(int i=0;i<slots;i++)in.add(ItemStack.EMPTY);
     var ingredients=r.getIngredients();for(int i=0;i<ingredients.size();i++){int target=recipe instanceof ShapedRecipe shaped?i/shaped.getWidth()*3+i%shaped.getWidth():i;var items=ingredients.get(i).getItems();if(target<slots&&items.length>0)in.set(target,items[0].copyWithCount(1));}
    }else{
     var helper=Class.forName("tamaized.ae2jeiintegration.integration.modules.jei.GenericEntryStackHelper");
     var iv=(List<List<GenericStack>>)helper.getMethod("ofInputs",mezz.jei.api.gui.ingredient.IRecipeSlotsView.class).invoke(null,layout.getRecipeSlotsView());
     var ov=(List<GenericStack>)helper.getMethod("ofOutputs",mezz.jei.api.gui.ingredient.IRecipeSlotsView.class).invoke(null,layout.getRecipeSlotsView());
     for(var alternatives:iv){if(alternatives.isEmpty())throw new IllegalArgumentException();in.add(GenericStack.wrapInItemStack(alternatives.getFirst()));}
     for(var stack:ov)out.add(GenericStack.wrapInItemStack(stack));
    }
    if(creating!=null){net.neoforged.neoforge.network.PacketDistributor.sendToServer(new PlanningPatternNetwork.Create(screen.getMenu().containerId,creating,slots,in,out,runtime.getRecipeManager().createRecipeCatalystLookup(layout.getRecipeCategory().getRecipeType()).getItemStack().filter(s->s.getItem() instanceof net.minecraft.world.item.BlockItem).map(s->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(((net.minecraft.world.item.BlockItem)s.getItem()).getBlock())).distinct().limit(128).toList()));message="已提交编写请求";}else{screen.patternEditor().applyRecipe(in,out,slots);message="";}
   }catch(ReflectiveOperationException|RuntimeException e){message="此配方的材料或数量无法编码";}
  }
  public boolean key(int key,int scan){var k=InputConstants.getKey(key,scan);boolean recipe=runtime.getKeyMappings().getShowRecipe().isActiveAndMatches(k),use=runtime.getKeyMappings().getShowUses().isActiveAndMatches(k);if(!recipe&&!use)return false;
   if(open&&!layouts.isEmpty()){var slot=layouts.get(index).getRecipeSlotUnderMouse(mx,my);if(slot.isPresent()){var typed=slot.get().getDisplayedIngredient();if(typed.isPresent()){show(typed.get(),use);return true;}}}

   var hovered=screen.hoveredKey();if(hovered!=null){show(hovered,use);return true;}return false;
  }
  public boolean scroll(double mx,double my,double delta){if(!open||mx<x||mx>=x+w||my<y||my>=y+h)return false;if(!layouts.isEmpty())turn(delta>0?-1:1);return true;}
 }
}
