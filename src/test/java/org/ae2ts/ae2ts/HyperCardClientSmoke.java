package org.ae2ts.ae2ts;
import Item.ModItem;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import appeng.api.upgrades.Upgrades;
import java.nio.file.*;
import java.util.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class HyperCardClientSmoke {
 static boolean done;static int frames;static int reviewFrames;static boolean reviewing;static boolean loadedLanguage;
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.hyperCardClient"))return;var mc=Minecraft.getInstance();if(mc.getOverlay()!=null||mc.screen==null||++frames<30)return;
  try{
   if(reviewing){if(++reviewFrames<5)return;try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("hyper-card-tooltip.png"));}Files.writeString(Path.of("hyper-card-client-result.txt"),"PASSED card effect, all 19 machine registrations and both tooltip directions, cap 1, actual client render.");done=true;mc.stop();return;}
   if(!loadedLanguage){loadedLanguage=true;mc.options.guiScale().set(2);mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.resizeDisplay();mc.reloadResourcePacks();return;}
   var card=ModItem.HYPERSPACETIME_ACCELERATION_CARD.get();var lines=new ArrayList<Component>();lines.add(card.getDescription());card.appendHoverText(card.getDefaultInstance(),Item.TooltipContext.EMPTY,lines,TooltipFlag.NORMAL);
   if(lines.stream().anyMatch(c->c.getString().contains("1 tick")))throw new AssertionError("Card effect description must be hidden");
   for(String id:HyperspacetimeCard.MACHINES){var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id));if(item==Items.AIR)throw new AssertionError("Missing "+id);if(Upgrades.getMaxInstallable(card,item)!=1)throw new AssertionError("Machine card cap "+id);if(Upgrades.getTooltipLinesForMachine(item).stream().noneMatch(c->c.getString().contains(card.getDescription().getString())))throw new AssertionError("Machine tooltip "+id);}
   if(Upgrades.getTooltipLinesForCard(card).size()!=19)throw new AssertionError("19 machine tooltip names");
   if(lines.stream().filter(c->c.getString().endsWith(" (1)")).count()!=19)throw new AssertionError("All 19 applicable machines explicitly show native single-card count");
   mc.setScreen(new net.minecraft.client.gui.screens.Screen(Component.literal("")){
    @Override public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float pt){g.fill(0,0,width,height,0xff182334);g.renderItem(card.getDefaultInstance(),width/2-90,22);g.renderComponentTooltip(font,lines,width/2-60,42);g.renderComponentTooltip(font,HyperspacetimeCard.localTooltip(),55,height/2);}
   });
   reviewing=true;
  }catch(Throwable t){Files.writeString(Path.of("hyper-card-client-result.txt"),"FAILED "+t);done=true;mc.stop();}
 }
}
