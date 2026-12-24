package org.ae2ts.ae2ts.storage.cosmic;

import java.math.BigInteger;
import java.util.List;
import java.util.IdentityHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

public final class CosmicCellItem extends Item {
    private static final class Summary {
        final BigInteger total; final String amount; final int types; private String exact;
        Summary(BigInteger total,int types){this.total=total;this.amount=CosmicAmounts.format(total);this.types=types;}
        String amount(){return amount;} int types(){return types;}
        String exact(){if(exact==null)exact=total.toString();return exact;}
    }
    private static final IdentityHashMap<CustomData,Summary> SUMMARY=new IdentityHashMap<>();
    private static synchronized Summary summary(ItemStack stack){
        var data=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY);
        var cached=SUMMARY.get(data);if(cached!=null)return cached;
        var tag=CosmicCellInventory.metadata(stack);
        var bytes=tag.getByteArray("Total");
        BigInteger total=bytes.length==0?BigInteger.ZERO:new BigInteger(bytes).max(BigInteger.ZERO);
        var next=new Summary(total,Math.max(0,tag.getInt("Types")));
        if(SUMMARY.size()>=64)SUMMARY.clear();SUMMARY.put(data,next);return next;
    }
    public static String exactTooltip(ItemStack stack){return summary(stack).exact();}
    public static int descriptionColor(long millis){
        double glow=(1+Math.sin((millis%3200L)*Math.PI*2/3200L))/2;
        int red=(int)Math.round(32+72*glow);
        int green=(int)Math.round(155+85*glow);
        int blue=(int)Math.round(205+50*glow);
        return red<<16|green<<8|blue;
    }
    public CosmicCellItem(Properties properties){super(properties.stacksTo(1));}
    @Override public void inventoryTick(ItemStack stack,net.minecraft.world.level.Level level,net.minecraft.world.entity.Entity entity,int slot,boolean selected){
        if(!level.isClientSide&&level.getGameTime()%20==0)new CosmicCellInventory(stack,null).refreshSummary();
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        var summary=summary(stack);
        lines.add(Component.translatable("tooltip.ae2ts.cosmic.description")
                .withColor(descriptionColor(net.minecraft.Util.getMillis())));
        lines.add(Component.translatable("tooltip.ae2ts.cosmic.types",summary.types()));
        lines.add(Component.translatable("tooltip.ae2ts.cosmic.stored",summary.amount()));
    }
}
