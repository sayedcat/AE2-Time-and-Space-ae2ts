package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.integration.jade.FactoryJadePlugin;
import snownee.jade.api.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class FactoryProgressClientSmoke {
    static boolean started,done;static int stage,frames;static long deadline;static CompletableFuture<Void> work;static CompoundTag data;
    static final BlockPos POS=new BlockPos(160,180,160);
    static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);}
    static BlockAccessor accessor(Object be,CompoundTag data){return (BlockAccessor)java.lang.reflect.Proxy.newProxyInstance(BlockAccessor.class.getClassLoader(),new Class[]{BlockAccessor.class},(p,m,a)->switch(m.getName()){case "getBlockEntity"->be;case "getServerData"->data;default->null;});}
    static final class Review extends net.minecraft.client.gui.screens.Screen {
        final ITooltip tooltip;
        Review(ITooltip tooltip){super(Component.literal("Jade factory progress"));this.tooltip=tooltip;}
        public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial){
            g.fill(0,0,width,height,0xff68686c);int x=(width-240)/2,y=(height-70)/2;g.fill(x-8,y-8,x+232,y+64,0xffd8d8df);
            g.drawString(font,Component.translatable("block.ae2ts.spacetime_factory_nucleus"),x,y,0xff242432,false);y+=16;
            for(int row=0;row<tooltip.size();row++){for(var element:tooltip.get(row,snownee.jade.api.ui.IElement.Align.LEFT))element.render(g,x,y,x+220,y+14);y+=18;}
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.factoryProgressSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout "+stage);
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<15)return;frames=0;
            if(stage==0){var uuid=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);p.closeContainer();var l=p.serverLevel();l.getChunkAt(POS);
                l.setBlock(POS,org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration.BLOCK.get().defaultBlockState(),3);
                var f=(FactoryBlockEntity)l.getBlockEntity(POS);var tag=f.saveWithoutMetadata(l.registryAccess());tag.putInt("FactoryTicks",640);tag.putInt("FactoryTotalTicks",1280);
                var list=new ListTag();list.add(appeng.api.stacks.GenericStack.writeTag(l.registryAccess(),new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT),1)));tag.put("FactoryInputs",list);f.loadWithComponents(tag,l.registryAccess());
                data=new CompoundTag();FactoryJadePlugin.Provider.INSTANCE.appendServerData(data,accessor(f,data));check(data.getInt("ae2ts:factory_done")==640&&data.getInt("ae2ts:factory_total")==1280,"Real server progress data");work.complete(null);
            }catch(Throwable t){work.completeExceptionally(t);}});stage=1;return;}
            if(stage==1){
                var tooltip=snownee.jade.api.ui.IElementHelper.get().tooltip();FactoryJadePlugin.Provider.INSTANCE.appendTooltip(tooltip,accessor(null,data),null);
                check(tooltip.size()==2,"Status and long progress bar");var element=tooltip.get(1,snownee.jade.api.ui.IElement.Align.LEFT).getFirst();
                check(element instanceof FactoryJadePlugin.TaskProgress&&element.getMessage().equals("32 s / 64 s"),"Jade bar contains done/total seconds");
                check(element.getCachedSize().x>=180,"Long horizontal bar");
                check(FactoryJadePlugin.progressText(1,20).getString().equals("0.05 s / 1 s"),"Exact sub-second formatting");
                mc.setScreen(new Review(tooltip));stage=2;return;
            }
            try(var img=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){img.writeToFile(Path.of("factory-jade-progress.png"));}
            Files.writeString(Path.of("factory-progress-result.txt"),"PASSED real server done/total data; Jade native long bar; 32 s / 64 s; exact subsecond text; rendered screenshot\n");done=true;mc.stop();
        }catch(Throwable t){Files.writeString(Path.of("factory-progress-result.txt"),"FAILED stage "+stage+" "+t);done=true;t.printStackTrace();mc.stop();}
    }
}
