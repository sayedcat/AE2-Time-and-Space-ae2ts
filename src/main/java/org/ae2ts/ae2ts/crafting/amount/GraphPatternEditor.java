package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.*;
import appeng.crafting.pattern.*;
import appeng.client.gui.Icon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

public final class GraphPatternEditor {
 private final CycleGraphScreen screen;
 private PlanningPatterns.Entry selected;
 private final List<ItemStack> inputs=new ArrayList<>(),outputs=new ArrayList<>();
 private int nativeSlots=9;
 private boolean crafting,substitute,fluids,picking;private int selectedSlot=-1,page;private AEKey anchor;
 private PlanningPatterns.View entriesFrom;
 private List<PlanningPatterns.Entry> cachedEntries=List.of();
 private boolean settingAmount;
 private EditBox search,amount;private String message="",cachedQuery;private List<net.minecraft.world.item.Item> cachedItems=List.of();
 private static final ResourceLocation BG=ResourceLocation.parse("ae2:textures/guis/pattern_modes.png");
 public GraphPatternEditor(CycleGraphScreen screen){this.screen=screen;}
 public int width(){return 0;}
 private double[] origin(){return screen.editorOrigin(anchor);}
 private int x(){return (int)Math.round(origin()[0]);}
 private int y(){return (int)Math.round(origin()[1]);}
 public void openAt(AEKey key){anchor=key;reset();}
 public boolean contains(double mx,double my){var p=origin();return p!=null&&mx>=p[0]&&mx<p[0]+156*p[2]&&my>=p[1]&&my<p[1]+(picking?184:100)*p[2];}
 public void reset(){selected=null;inputs.clear();outputs.clear();page=0;selectedSlot=-1;picking=false;message="";}
 private void load(PlanningPatterns.Entry entry){
  var details=PatternDetailsHelper.decodePattern(entry.stack(),Minecraft.getInstance().level);
  selected=null;selectedSlot=-1;inputs.clear();outputs.clear();crafting=!(details instanceof AEProcessingPattern);nativeSlots=details instanceof AEStonecuttingPattern?1:details instanceof AESmithingTablePattern?3:9;
  List<GenericStack> in,out;
  if(details instanceof AECraftingPattern p){in=p.getSparseInputs();out=p.getSparseOutputs();substitute=p.canSubstitute();fluids=p.canSubstituteFluids();}
  else if(details instanceof AESmithingTablePattern p){in=List.of(new GenericStack(p.getTemplate(),1),new GenericStack(p.getBase(),1),new GenericStack(p.getAddition(),1));out=p.getOutputs();substitute=p.canSubstitute();fluids=false;}
  else if(details instanceof AEStonecuttingPattern p){in=List.of(new GenericStack(p.getInput(),1));out=p.getOutputs();substitute=p.canSubstitute();fluids=false;}
  else if(details instanceof AEProcessingPattern p){in=p.getSparseInputs();out=p.getSparseOutputs();substitute=fluids=false;}
  else {message="暂不支持此类型的样板编辑";return;}
  // AE terminals persist their full processing inventory, including trailing empty pages.
  // Keep occupied slots in place; only unused trailing capacity is irrelevant to this panel.
  in=trimEmptyTail(in);out=trimEmptyTail(out);
  if(in.size()>9||out.size()>3){message="此样板超过 9 输入 / 3 输出，请在终端编辑";return;}
  for(int i=0;i<9;i++)inputs.add(i<in.size()?display(in.get(i)):ItemStack.EMPTY);
  for(int i=0;i<3;i++)outputs.add(i<out.size()?display(out.get(i)):ItemStack.EMPTY);
  selected=entry;selectedSlot=-1;message="";
 }
 private static List<GenericStack> trimEmptyTail(List<GenericStack> stacks){
  int end=stacks.size();while(end>0&&stacks.get(end-1)==null)end--;return stacks.subList(0,end);
 }
 private ItemStack display(GenericStack stack){return stack==null?ItemStack.EMPTY:stack.what() instanceof AEItemKey item&&stack.amount()<=99?item.toStack((int)stack.amount()):GenericStack.wrapInItemStack(stack);}
 private List<PlanningPatterns.Entry> entries(){
  var v=PlanningPatternClient.view(screen.getParent());if(v==entriesFrom)return cachedEntries;entriesFrom=v;
  if(v==null)return cachedEntries=List.of();
  var unique=new LinkedHashMap<Integer,PlanningPatterns.Entry>();for(var e:v.outputs())unique.put(e.handle(),e);for(var e:v.inputs())unique.put(e.handle(),e);
  return cachedEntries=List.copyOf(unique.values());
 }
 private int selectedIndex(List<PlanningPatterns.Entry> entries){if(selected==null)return -1;for(int i=0;i<entries.size();i++)if(entries.get(i).handle()==selected.handle())return i;return -1;}
 private boolean canPrevious(List<PlanningPatterns.Entry> entries){var v=entriesFrom;return selected!=null&&selectedIndex(entries)>0||v!=null&&(v.outputPage()>0||v.inputPage()>0);}
 private boolean canNext(List<PlanningPatterns.Entry> entries){var v=entriesFrom;return selected!=null&&selectedIndex(entries)+1<entries.size()||v!=null&&((v.outputPage()+1)*8<v.outputCount()||(v.inputPage()+1)*8<v.inputCount());}
 private void control(GuiGraphics g,int x,int y,int w,String label,boolean enabled,int mx,int my){
  TimePlanningSkin.button(g,x,y,w,18,enabled&&mx>=x&&mx<x+w&&my>=y&&my<y+18);
  TimePlanningSkin.center(g,Component.literal(label),x+1,y+5,w-2,enabled?TimePlanningSkin.INK:TimePlanningSkin.MUTED,.75f);
 }


 public void render(GuiGraphics g,int mx,int my){
  var entries=entries();if(selected!=null){for(var entry:entries)if(entry.handle()==selected.handle()&&!ItemStack.matches(entry.stack(),selected.stack())){load(entry);break;}}if(selected==null&&message.isEmpty()&&!entries.isEmpty())load(entries.getFirst());
  var origin=origin();if(origin==null)return;
  int rawX=mx,rawY=my;mx=(int)((mx-origin[0])/origin[2]);my=(int)((my-origin[1])/origin[2]);
  g.enableScissor(0,54,screen.width,screen.height-24);g.pose().pushPose();g.pose().translate((float)origin[0],(float)origin[1],0);g.pose().scale((float)origin[2],(float)origin[2],1);
  int x=0,y=0;var font=Minecraft.getInstance().font;
  // The exact 124x66 crafting/processing backgrounds used by AE's encoding terminal.
  g.blit(BG,x,y,crafting?0:0,crafting?0:71,124,66,256,256);
  control(g,128,55,24,"清空",selected!=null,mx,my);if(crafting){icon(g,substitute?Icon.S_SUBSTITUTION_ENABLED:Icon.S_SUBSTITUTION_DISABLED,x+72,y+7);icon(g,fluids?Icon.S_FLUID_SUBSTITUTION_ENABLED:Icon.S_FLUID_SUBSTITUTION_DISABLED,x+82,y+7);}
  control(g,128,30,24,"保存",selected!=null,mx,my);control(g,128,3,18,"×",true,mx,my);
  if(selected!=null){
   for(int i=0;i<9;i++)item(g,inputs.get(i),x+(crafting?7:16)+i%3*18,y+7+i/3*18,selectedSlot==i);
   for(int i=0;i<(crafting?1:3);i++)item(g,outputs.get(i),x+(crafting?98:101),y+7+(crafting?18:i*18),selectedSlot==9+i);
  }
  var view=PlanningPatternClient.view(screen.getParent());
  if(entries.size()>1||view!=null&&(view.outputCount()>8||view.inputCount()>8)){
   control(g,0,69,22,"‹",canPrevious(entries),mx,my);control(g,108,69,22,"›",canNext(entries),mx,my);
   int index=selected==null?-1:entries.stream().map(PlanningPatterns.Entry::handle).toList().indexOf(selected.handle());
   g.drawString(font,(index+1)+" / "+entries.size(),x+47,y+73,0xff44506a,false);
  }
  if(view==null||view.scanning())TimePlanningSkin.label(g,Component.literal("正在读取样板…"),0,88,TimePlanningSkin.MUTED,.8f,148);
  else if(entries.isEmpty()&&selected==null)TimePlanningSkin.label(g,Component.literal("没有在线关联样板"),0,88,TimePlanningSkin.MUTED,.8f,148);
  if(!message.isEmpty())TimePlanningSkin.label(g,Component.literal(message),0,88,TimePlanningSkin.WARNING,.8f,148);
  if(picking){
   g.fill(x,y+90,x+148,y+180,0xff9b9eb3);
   ensureFields();search.setX(x+3);search.setY(y+94);amount.setX(x+3);amount.setY(y+115);
   search.render(g,mx,my,0);if(!crafting)amount.render(g,mx,my,0);
   var items=items();for(int i=0;i<16&&page*16+i<items.size();i++)item(g,new ItemStack(items.get(page*16+i)),x+2+i%8*18,y+138+i/8*18,false);
  }
  g.pose().popPose();g.disableScissor();
  if(contains(rawX,rawY)){
   GenericStack hovered=null;
   if(selected!=null)for(int i=0;i<(crafting?10:12);i++){
    int sx=i<9?(crafting?7:16)+i%3*18:(crafting?98:101),sy=i<9?7+i/3*18:7+(crafting?18:(i-9)*18);
    if(mx>=sx&&mx<sx+16&&my>=sy&&my<sy+16)hovered=GenericStack.fromItemStack(i<9?inputs.get(i):outputs.get(i-9));
   }
   if(hovered!=null){var tip=new ArrayList<Component>(appeng.api.client.AEKeyRendering.getTooltip(hovered.what()));tip.add(Component.literal("数量："+hovered.amount()+(hovered.what() instanceof AEFluidKey?" mB":"")));g.renderTooltip(font,tip,Optional.empty(),rawX,rawY);}
   else if(mx>=128&&my<73){String tip=my<21?"关闭":my<48?"保存编码并重新规划":"清空样板";g.renderTooltip(font,Component.literal(tip),rawX,rawY);}
  }
 }
 private void icon(GuiGraphics g,Icon icon,int x,int y){icon.getBlitter().dest(x,y).blit(g);}
 private void item(GuiGraphics g,ItemStack stack,int x,int y,boolean active){
  if(active)g.fill(x,y,x+16,y+16,0x887ac25f);if(stack.isEmpty())return;
  var generic=GenericStack.fromItemStack(stack);if(generic==null)return;
  TimePlanningSkin.item(g,generic.what(),x,y,16);
  if(generic.amount()!=1){String text=generic.what() instanceof AEFluidKey?java.math.BigDecimal.valueOf(generic.amount(),3).stripTrailingZeros().toPlainString()+"B":PlanningDisplay.quantity(ExactCount.of(generic.amount()));
   g.pose().pushPose();g.pose().translate(0,0,200);g.fill(x,y+10,x+17,y+17,0xb018334e);TimePlanningSkin.label(g,Component.literal(text),x,y+10,0xffffffff,.6f,17);g.pose().popPose();}
 }
 private void ensureFields(){if(search!=null)return;var font=Minecraft.getInstance().font;
  search=new EditBox(font,0,0,142,18,Component.literal("搜索物品"));search.setHint(Component.literal("搜索物品"));search.setMaxLength(80);search.setResponder(s->page=0);
  amount=new EditBox(font,0,0,72,18,Component.literal("数量"));amount.setValue("1");amount.setMaxLength(19);amount.setFilter(s->s.matches("[0-9]{0,19}"));
  amount.setResponder(s->{if(!settingAmount&&!crafting&&selectedSlot>=0){try{long n=Long.parseLong(s);var old=GenericStack.fromItemStack(selectedSlot<9?inputs.get(selectedSlot):outputs.get(selectedSlot-9));if(n>0&&old!=null)set(display(new GenericStack(old.what(),n)));}catch(NumberFormatException ignored){}}});
 }
 private List<net.minecraft.world.item.Item> items(){String query=search==null?"":search.getValue().toLowerCase(Locale.ROOT);if(!query.equals(cachedQuery)){cachedQuery=query;cachedItems=net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().filter(i->i!=net.minecraft.world.item.Items.AIR&&(query.isEmpty()||i.getDescription().getString().toLowerCase(Locale.ROOT).contains(query)||net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).toString().contains(query))).toList();}return cachedItems;}
 public boolean click(double mx,double my,int button){
  if(!contains(mx,my)){picking=false;return false;}var origin=origin();mx=(mx-origin[0])/origin[2];my=(my-origin[1])/origin[2];int lx=(int)mx,ly=(int)my;
  if(button==0&&lx>=128&&lx<146&&ly>=3&&ly<21){CycleGraphScreen.clickSound();screen.closeEditor();return true;}
  if(button==0&&lx>=128&&lx<152&&ly>=30&&ly<48){if(selected!=null)save();return true;}
  if(button==0&&ly>=69&&ly<87&&(lx<22||lx>=108&&lx<130)){
   var es=entries();boolean previous=lx<22;if(previous?!canPrevious(es):!canNext(es))return true;
   int i=selected==null?-1:selectedIndex(es),next=i+(previous?-1:1);
   if(next<0||next>=es.size()){PlanningPatternClient.page(screen.getParent(),previous?-1:1);selected=null;message="";}
   else load(es.get(next));CycleGraphScreen.clickSound();return true;
  }
  if(selected==null)return true;
  if(button==0&&lx>=128&&lx<152&&ly>=55&&ly<73){CycleGraphScreen.clickSound();Collections.fill(inputs,ItemStack.EMPTY);Collections.fill(outputs,ItemStack.EMPTY);return true;}
  if(button==0&&crafting&&ly>=7&&ly<17&&lx>=72&&lx<90){CycleGraphScreen.clickSound();if(lx<82)substitute=!substitute;else fluids=!fluids;return true;}
  for(int i=0;i<(crafting?10:12);i++){
   int sx=i<9?(crafting?7:16)+i%3*18:(crafting?98:101),sy=i<9?7+i/3*18:7+(crafting?18:(i-9)*18);
   if((button==0||button==1)&&lx>=sx&&lx<sx+16&&ly>=sy&&ly<sy+16){if(crafting&&(i==9||i>=nativeSlots))return true;selectedSlot=i;ensureFields();var old=GenericStack.fromItemStack(i<9?inputs.get(i):outputs.get(i-9));settingAmount=true;try{amount.setValue(old==null?"1":Long.toString(old.amount()));}finally{settingAmount=false;}CycleGraphScreen.clickSound();
    if(button==1){set(ItemStack.EMPTY);picking=false;}else if(!screen.getMenu().getCarried().isEmpty()){set(screen.getMenu().getCarried().copy());picking=false;}else {picking=true;search.setFocused(true);amount.setFocused(false);}return true;}
  }
  if(picking&&ly>=90){boolean searchHit=search.mouseClicked(mx,my,button);boolean amountHit=!crafting&&amount.mouseClicked(mx,my,button);search.setFocused(searchHit);amount.setFocused(amountHit);if(ly>=138&&ly<174){int i=page*16+(ly-138)/18*8+(lx-2)/18;var es=items();if(button==0&&lx>=2&&lx<146&&i>=0&&i<es.size()){long n=1;try{n=Math.max(1,Long.parseLong(amount.getValue()));}catch(NumberFormatException ignored){}CycleGraphScreen.clickSound();set(display(new GenericStack(AEItemKey.of(es.get(i)),crafting?1:n)));picking=false;}}}
  return true;
 }
 public boolean scroll(double mx,double my,double dy){if(!contains(mx,my))return false;var origin=origin();my=(my-origin[1])/origin[2];if(picking&&my>=90){page=Math.clamp(page+(dy>0?-1:1),0,Math.max(0,(items().size()-1)/16));return true;}return false;}
 public boolean ready(){return selected!=null;}
 public boolean isCrafting(){return crafting;}
 private List<ItemStack> encodedInputs(){return crafting?new ArrayList<>(inputs.subList(0,nativeSlots)):inputs;}
 public void applyRecipe(List<ItemStack> in,List<ItemStack> out,int slots){
  if(selected==null){message="请先选择需要修改的样板";return;}
  if(in.size()>9||out.size()>3||crafting!=(slots>0)){message="配方类型或槽位不匹配";return;}
  nativeSlots=slots>0?slots:9;inputs.clear();outputs.clear();
  for(int i=0;i<9;i++)inputs.add(i<in.size()?in.get(i).copy():ItemStack.EMPTY);
  for(int i=0;i<3;i++)outputs.add(i<out.size()?out.get(i).copy():ItemStack.EMPTY);
  save();
 }
 private void save(){if(selected==null)return;ItemStack encoded;try{encoded=PlanningPatternEdit.encode(selected.stack(),encodedInputs(),outputs,substitute,fluids,Minecraft.getInstance().level);}catch(RuntimeException invalid){encoded=ItemStack.EMPTY;}if(encoded.isEmpty()){message="配方无效";return;}
  var view=PlanningPatternClient.view(screen.getParent());if(view==null)return;
  CycleGraphScreen.clickSound();PacketDistributor.sendToServer(new PlanningPatternNetwork.Edit(screen.getMenu().containerId,view.revision(),selected.handle(),selected.stack(),encodedInputs(),outputs,substitute,fluids));message="已提交，正在重新规划";picking=false;
 }
 private void set(ItemStack item){if(selectedSlot<0)return;if(selectedSlot<9)inputs.set(selectedSlot,item);else outputs.set(selectedSlot-9,item);if(crafting){var encoded=PlanningPatternEdit.encode(selected.stack(),encodedInputs(),outputs,substitute,fluids,Minecraft.getInstance().level);var p=encoded.isEmpty()?null:PatternDetailsHelper.decodePattern(encoded,Minecraft.getInstance().level);outputs.set(0,p==null?ItemStack.EMPTY:display(p.getPrimaryOutput()));}}

 public boolean key(int key,int scan,int modifiers){return picking&&search!=null&&(search.keyPressed(key,scan,modifiers)||amount.keyPressed(key,scan,modifiers)||search.isFocused()||amount.isFocused());}
 public boolean character(char c,int mods){return picking&&search!=null&&(search.charTyped(c,mods)||amount.charTyped(c,mods));}
}
