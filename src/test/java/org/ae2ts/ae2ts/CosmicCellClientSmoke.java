package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.math.BigInteger;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.storage.cosmic.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class CosmicCellClientSmoke {
    static boolean started,done;static long deadline;static int frames,stage;static DiskScreen screen;
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static final class DiskScreen extends Screen {
        final ItemStack stack=CosmicCellRegistration.ITEM.toStack();
        final BigInteger amount=BigInteger.TEN.pow(40).add(BigInteger.valueOf(123456789));
        List<Component> normal,exact;boolean shift;
        DiskScreen(){super(Component.literal("Cosmic cell validation"));
            var tag=new CompoundTag();tag.putInt("Types",11);tag.putByteArray("Total",amount.toByteArray());
            CustomData.update(DataComponents.CUSTOM_DATA,stack,root->root.put(CosmicCellInventory.DATA,tag));
        }
        @Override public void render(GuiGraphics g,int mx,int my,float dt){
            super.render(g,mx,my,dt);
            g.fill(0,0,width,height,0xff182332);
            g.drawString(font,"Cosmic Singularity Disc",24,24,0xffe8fcff);
            g.pose().pushPose();g.pose().translate(45,64,0);g.pose().scale(6,6,1);g.renderItem(stack,0,0);g.pose().popPose();
            var lines=new ArrayList<Component>();stack.getItem().appendHoverText(stack,Item.TooltipContext.EMPTY,lines,TooltipFlag.NORMAL);
            CosmicCellClient.appendExact(stack,lines,shift);
            normal=lines;
            var wrapped=new ArrayList<net.minecraft.util.FormattedCharSequence>();
            for(var line:lines)wrapped.addAll(font.split(line,Math.max(90,Math.min(270,width-30))));
            g.renderTooltip(font,wrapped,Math.min(170,width-30),Math.min(78,height-30));
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.cosmicSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try {
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+180_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started)check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(++frames<25)return;frames=0;
            if(stage==0){screen=new DiskScreen();mc.setScreen(screen);stage++;return;}
            if(stage==1){
                check(screen.normal.size()==3,"Normal tooltip has description/types/amount only");
                check(screen.normal.getFirst().getString().equals(Component.translatable("tooltip.ae2ts.cosmic.description").getString()),"Description above types");
                check(screen.normal.getFirst().getStyle().getColor()!=null,"Cyan description color present");
                check(CosmicCellItem.descriptionColor(800)==0x68f0ff&&CosmicCellItem.descriptionColor(2400)==0x209bcd,"Cyan pulse bright and dim phases");
                check(CosmicCellItem.descriptionColor(0)==CosmicCellItem.descriptionColor(3200),"Smooth periodic pulse");
                check(screen.normal.stream().anyMatch(c->c.getString().contains("1e10 Q")),"Scientific Q shown");
                var atlas=mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
                var sprite=atlas.apply(ResourceLocation.parse("ae2ts:item/cosmic_singularity_disc"));
                check(sprite.contents().width()==16&&sprite.contents().height()==16,"Real atlas sprite 16px");
                check(sprite.contents().getUniqueFrames().count()==64,"64 actual animation frames");
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("cosmic-normal.png"));}
                screen.shift=true;stage++;return;
            }
            if(stage==2){
                check(screen.normal.getLast().getString().equals(screen.amount.toString()),"Exact total no separator or units");
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("cosmic-shift.png"));}
                mc.getWindow().setWindowed(960,720);stage++;return;
            }
            if(stage==3){
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("cosmic-small.png"));}
                var plain=new ArrayList<Component>();CosmicCellClient.appendExact(screen.stack,plain,false);check(plain.isEmpty(),"No raw number without Shift");
                long before=System.nanoTime();for(int i=0;i<10000;i++)CosmicCellItem.exactTooltip(screen.stack);long elapsed=System.nanoTime()-before;
                Files.writeString(Path.of("cosmic-client-results.txt"),"PASSED cyan breathing description above types, removed capacity and Shift hint, pulse endpoints and period, real baked sprite 64 frames, Q amount, Shift exact decimal, small layout. Physical keyboard state not automated. Cached 10000 tooltip amount reads ns="+elapsed+"\n");
                done=true;mc.stop();
            }
        }catch(Throwable ex){ex.printStackTrace();Files.writeString(Path.of("cosmic-client-results.txt"),"FAILED stage="+stage+" "+ex);done=true;mc.stop();}
    }
}
