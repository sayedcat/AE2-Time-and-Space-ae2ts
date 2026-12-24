package org.ae2ts.ae2ts;

import appeng.api.stacks.AEItemKey;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.StyleManager;
import appeng.core.definitions.AEBlocks;
import appeng.core.localization.GuiText;
import appeng.menu.me.crafting.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import java.nio.file.*;
import java.util.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class LightningLayoutClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static CraftConfirmScreen screen;private static CraftConfirmMenu menu;private static String report="";
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}}
    private static Object field(Object o,Class<?> type,String name)throws Exception{var f=type.getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void verify()throws Exception{
        int rows=(int)field(screen,screen.getClass(),"visibleRows");
        check(screen.getYSize()==27+rows*23+64,"Lightning owns report height: actual="+screen.getYSize()+", expected="+(27+rows*23+64));
        var original=StyleManager.loadStyleDoc("/screens/ae2lt_craft_confirm.json");
        for(String id:List.of("start","selectCpu","cancel","bookmarkMissing")){
            Button b;
            if(id.equals("cancel"))b=screen.children().stream().filter(x->x instanceof Button bt&&bt.getMessage().equals(GuiText.Cancel.text())).map(x->(Button)x).findFirst().orElseThrow();
            else b=(Button)field(screen,id.equals("bookmarkMissing")?screen.getClass():CraftConfirmScreen.class,id.equals("selectCpu")?"selectCPU":id);
            var s=original.getWidget(id);var pos=s.resolve(new net.minecraft.client.renderer.Rect2i(screen.getGuiLeft(),screen.getGuiTop(),screen.getXSize(),screen.getYSize()));
            check(b.getX()==pos.getX()&&b.getY()==pos.getY(),id+" original lightning position");
            check(b.getWidth()==s.getWidth()&&b.getHeight()==s.getHeight(),id+" original lightning dimensions");
        }
        var table=field(screen,screen.getClass(),"table");
        Class<?> base=Class.forName("appeng.client.gui.me.crafting.AbstractTableRenderer");
        check((int)field(table,base,"rows")==rows,"Lightning table row count remains "+rows);
        report+="PASS lightning rows="+rows+", height="+screen.getYSize()+", CPU/start/cancel/bookmark positions and sizes\n";
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.lightningLayoutSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try{
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;check(System.nanoTime()<deadline,"Timeout stage="+stage);
            if(++frames<20)return;frames=0;
            if(stage==0){
                var host=(appeng.blockentity.misc.InterfaceBlockEntity)AEBlocks.INTERFACE.block().newBlockEntity(BlockPos.ZERO,AEBlocks.INTERFACE.block().defaultBlockState());
                menu=new CraftConfirmMenu(72,mc.player.getInventory(),host);mc.player.containerMenu=menu;
                menu.setPlan(new CraftingPlanSummary(5016,false,List.of(new CraftingPlanSummaryEntry(AEItemKey.of(Items.BUCKET),0,0,1000),new CraftingPlanSummaryEntry(AEItemKey.of(Items.IRON_INGOT),0,3000,0))));
                var type=Class.forName("com.moakiee.ae2lt.client.crafting.AE2LtCraftConfirmScreen");
                screen=(CraftConfirmScreen)type.getConstructor(CraftConfirmMenu.class,net.minecraft.world.entity.player.Inventory.class,Component.class,appeng.client.gui.style.ScreenStyle.class).newInstance(menu,mc.player.getInventory(),Component.empty(),StyleManager.loadStyleDoc("/screens/ae2lt_craft_confirm.json"));
                mc.setScreen(screen);stage++;return;
            }
            if(stage==1){capture("lightning.png");verify();
                appeng.core.AEConfig.instance().setTerminalStyle(appeng.api.config.TerminalStyle.FULL);mc.options.guiScale().set(2);mc.resizeDisplay();stage++;return;}
            if(stage==2){verify();capture("lightning-large.png");
                menu.setPlan(new CraftingPlanSummary(5016,true,List.of(new CraftingPlanSummaryEntry(AEItemKey.of(Items.BUCKET),1,0,1000))));screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());stage++;return;}
            if(stage==3){verify();capture("lightning-missing.png");Files.writeString(Path.of("result.txt"),report);done=true;mc.stop();}
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("result.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
}
