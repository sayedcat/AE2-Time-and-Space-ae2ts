from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/block/SpacetimeControllerRegistration.java');s=p.read_text();s=s.replace(' public static void register(',''' private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Ae2ts.MOD_ID);
 public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>,net.minecraft.world.inventory.MenuType<org.ae2ts.ae2ts.controller.ControllerDevicesMenu>> MENU=MENUS.register("spacetime_controller_devices",()->appeng.menu.implementations.MenuTypeBuilder.<org.ae2ts.ae2ts.controller.ControllerDevicesMenu,SpacetimeControllerEntity>create(org.ae2ts.ae2ts.controller.ControllerDevicesMenu::new,SpacetimeControllerEntity.class).buildUnregistered(net.minecraft.resources.ResourceLocation.parse("ae2ts:spacetime_controller_devices")));
 public static void register(''').replace('{TYPES.register(bus);','{TYPES.register(bus);MENUS.register(bus);');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/block/SpacetimeControllerBlock.java');p.write_text('''package org.ae2ts.ae2ts.block;
public final class SpacetimeControllerBlock extends appeng.block.networking.ControllerBlock {
 @Override protected net.minecraft.world.InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState state,net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){
  if(level.getBlockEntity(pos) instanceof SpacetimeControllerEntity be){if(!level.isClientSide)appeng.menu.MenuOpener.open(SpacetimeControllerRegistration.MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(be));return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);}return net.minecraft.world.InteractionResult.PASS;
 }
}
''')
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesScreen.java');p.write_text('''package org.ae2ts.ae2ts.controller;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import appeng.client.gui.style.ScreenStyle;
@net.neoforged.fml.common.EventBusSubscriber(modid="ae2ts",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ControllerDevicesScreen extends appeng.client.gui.AEBaseScreen<ControllerDevicesMenu> {
 public ControllerDevicesScreen(ControllerDevicesMenu m,Inventory i,Component t,ScreenStyle s){super(m,i,t,s);}
 @net.neoforged.bus.api.SubscribeEvent public static void register(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e){appeng.init.client.InitScreens.register(e,org.ae2ts.ae2ts.block.SpacetimeControllerRegistration.MENU.get(),ControllerDevicesScreen::new,"/screens/terminals/ae2ts_controller_devices.json");}
 @Override protected boolean shouldAddToolbar(){return false;}
 @Override public void drawBG(GuiGraphics g,int x,int y,int mx,int my,float partial){g.fill(x,y,x+imageWidth,y+imageHeight,0xffcbccd4);g.fill(x+8,y+34,x+imageWidth-8,y+260,0xff9a9fb4);}
 @Override public void drawFG(GuiGraphics g,int x,int y,int mx,int my){
  g.drawString(font,"超时空控制器 · 网络设备",12,12,0xff413f54,false);g.drawString(font,"设备                         刻预算占用 / ms每刻       定位",12,34,0xff413f54,false);
  var rows=menu.entries();for(int i=0;i<rows.size();i++){var r=rows.get(i);int yy=50+i*25;g.fill(10,yy-2,imageWidth-10,yy+21,i%2==0?0xffe5e6ec:0xffd6d8e2);var id=net.minecraft.resources.ResourceLocation.tryParse(r.icon());if(id!=null)g.renderItem(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)),14,yy);String name=Component.translatable(r.name()).getString();g.drawString(font,font.plainSubstrByWidth(name,190),36,yy+4,0xff413f54,false);String cost=r.nanos()<0?"未采样":String.format(java.util.Locale.ROOT,"%.3f%% / %.4f",r.nanos()/500000d,r.nanos()/1000000d);g.drawString(font,cost,235,yy+4,0xff413f54,false);g.drawString(font,"⌖",imageWidth-30,yy+4,0xff286b86,false);}
  g.drawString(font,"‹ 上页       "+(menu.page+1)+" / "+menu.pages+"       下页 ›",12,267,0xff413f54,false);g.drawString(font,"近20刻 AE调度耗时 / 50ms刻预算；不含独立世界tick",12,285,0xff64677b,false);
 }
 @Override public boolean mouseClicked(double mx,double my,int b){double x=mx-leftPos,y=my-topPos;if(b==0&&y>=50&&y<250&&x>=imageWidth-42&&x<imageWidth-10){int i=(int)(y-50)/25;var rows=menu.entries();if(i<rows.size()){menu.locate(rows.get(i).token());playDownSound(net.minecraft.client.Minecraft.getInstance().getSoundManager());return true;}}if(b==0&&y>=262&&y<282){menu.page(x<imageWidth/2?-1:1);return true;}return super.mouseClicked(mx,my,b);}
 @Override public void render(GuiGraphics g,int mx,int my,float partial){super.render(g,mx,my,partial);int x=mx-leftPos,y=my-topPos;if(x>=imageWidth-42&&x<imageWidth-10&&y>=50&&y<250){int i=(y-50)/25;var rows=menu.entries();if(i<rows.size()){var r=rows.get(i);g.renderTooltip(font,Component.literal(r.dimension()+" ["+r.x()+", "+r.y()+", "+r.z()+"]"),mx,my);}}}
}
''',encoding='utf-8')
p=Path('src/main/resources/assets/ae2/screens/terminals/ae2ts_controller_devices.json');p.write_text('{"includes":["../common/common.json"],"generatedBackground":{"width":480,"height":306}}')
