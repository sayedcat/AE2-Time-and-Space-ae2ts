package org.ae2ts.ae2ts.integration.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.factory.FactoryBlockEntity;
import org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusBlock;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.*;

@WailaPlugin
public final class FactoryJadePlugin implements IWailaPlugin {
    public void register(IWailaCommonRegistration r){r.registerBlockDataProvider(Provider.INSTANCE,FactoryBlockEntity.class);}
    public void registerClient(IWailaClientRegistration r){r.registerBlockComponent(Provider.INSTANCE,SpacetimeFactoryNucleusBlock.class);}
    public static Component progressText(int done,int total){
        return Component.literal(seconds(done)+" s / "+seconds(total)+" s");
    }
    private static String seconds(int ticks){return java.math.BigDecimal.valueOf(Math.max(0,ticks),0).divide(java.math.BigDecimal.valueOf(20)).stripTrailingZeros().toPlainString();}
    public enum Provider implements IBlockComponentProvider,IServerDataProvider<BlockAccessor>{
        INSTANCE;
        public ResourceLocation getUid(){return ResourceLocation.parse("ae2ts:factory_progress");}
        public int getDefaultPriority(){return 1100;}
        public void appendServerData(CompoundTag tag,BlockAccessor accessor){
            if(accessor.getBlockEntity() instanceof FactoryBlockEntity factory){
                tag.putString("ae2ts:factory_status",!factory.formed()?"message.ae2ts.factory.incomplete":!factory.online()?"message.ae2ts.factory.offline":factory.hasContents()?"message.ae2ts.factory.working":"message.ae2ts.factory.ready");
                if(factory.hasContents()&&factory.ticksTotal()>0){
                    tag.putInt("ae2ts:factory_total",factory.ticksTotal());
                    tag.putInt("ae2ts:factory_done",factory.ticksDone());
                }
            }
        }
        public void appendTooltip(ITooltip tooltip,BlockAccessor accessor,IPluginConfig config){
            var tag=accessor.getServerData();String status=tag.getString("ae2ts:factory_status");
            if(!status.isEmpty())tooltip.add(Component.translatable(status));
            int total=tag.getInt("ae2ts:factory_total");if(total<=0)return;
            int done=Math.max(0,Math.min(total,tag.getInt("ae2ts:factory_done")));
            tooltip.add(new TaskProgress(done,total));
        }
    }
    public static final class TaskProgress extends Element {
        private final int done,total;
        public TaskProgress(int done,int total){this.done=done;this.total=total;}
        public net.minecraft.world.phys.Vec2 getSize(){return new net.minecraft.world.phys.Vec2(180,14);}
        public String getMessage(){return progressText(done,total).getString();}
        public void render(net.minecraft.client.gui.GuiGraphics g,float x,float y,float right,float bottom){
            int left=(int)x,top=(int)y,width=Math.max(180,(int)(right-x));
            g.fill(left,top,left+width,top+14,0xFF545865);
            g.fill(left+1,top+1,left+width-1,top+13,0xFF252B34);
            int filled=(int)((long)(width-2)*done/Math.max(1,total));
            if(filled>0)g.fill(left+1,top+1,left+1+filled,top+13,0xFF64AEBE);
            var font=net.minecraft.client.Minecraft.getInstance().font;String text=getMessage();
            g.drawString(font,text,left+(width-font.width(text))/2,top+3,0xFFFFFFFF,true);
        }
    }
}
