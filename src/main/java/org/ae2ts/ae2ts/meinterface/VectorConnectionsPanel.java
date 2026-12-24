package org.ae2ts.ae2ts.meinterface;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.vector.VectorResourceMode;

final class VectorConnectionsPanel {
    private static final int WIDTH = 358, HEIGHT = 246;
    private static final net.minecraft.client.renderer.Rect2i BACK = new net.minecraft.client.renderer.Rect2i(306, 7, 42, 18);
    private record Layout(float scale, int left, int top) {
        double localX(double x) { return (x - left) / scale; }
        double localY(double y) { return (y - top) / scale; }
    }
    private static final String PREFIX = "gui.ae2ts.vector.manager.";
    private final TimeTechInterfaceMenu menu;
    private boolean open;
    private String cachedData = "";
    private List<Row> rows = List.of();
    private record Row(int number, ItemStack icon, Component name, String location, Component face,
            int input, int output, boolean inputEnabled, boolean outputEnabled, int tier) {}
    VectorConnectionsPanel(TimeTechInterfaceMenu menu) { this.menu = menu; }
    boolean isOpen() { return open; }
    void open() { open = true; menu.setVectorView(true); }
    void close() { open = false; menu.setVectorView(false); }
    private Component tr(String key) { return Component.translatable(PREFIX + key); }
    private float scale(int width, int height) { return Math.min(1F, Math.min((width - 8F) / WIDTH, (height - 8F) / HEIGHT)); }
    private Layout layout(int width, int height) {
        float scale = scale(width, height);
        return new Layout(scale, (int)((width - WIDTH * scale) / 2), (int)((height - HEIGHT * scale) / 2));
    }
    net.minecraft.client.renderer.Rect2i bounds(int width, int height) {
        var layout = layout(width, height);
        return new net.minecraft.client.renderer.Rect2i(layout.left(), layout.top(),
                (int)Math.ceil(WIDTH * layout.scale()), (int)Math.ceil(HEIGHT * layout.scale()));
    }
    private void refresh() {
        if (cachedData.equals(menu.vectorPageData)) return;
        cachedData = menu.vectorPageData;
        var result = new ArrayList<Row>();
        try {
            for (var value : JsonParser.parseString(cachedData).getAsJsonArray()) {
                var row = value.getAsJsonObject(); ItemStack icon = ItemStack.EMPTY;
                Component name = tr("unloaded");
                if (row.has("block")) {
                    var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse(row.get("block").getAsString()));
                    icon = block.asItem().getDefaultInstance(); name = block.getName();
                }
                result.add(new Row(row.get("number").getAsInt(), icon, name,
                        row.get("x").getAsInt() + ", " + row.get("y").getAsInt() + ", " + row.get("z").getAsInt(),
                        Component.translatable(PREFIX + "face." + row.get("face").getAsString()),
                        row.get("input").getAsInt(),row.get("output").getAsInt(),row.get("inputEnabled").getAsBoolean(),
                        row.get("outputEnabled").getAsBoolean(),row.get("tier").getAsInt()));
            }
        } catch (RuntimeException ignored) { result.clear(); }
        rows = List.copyOf(result);
    }
    private void text(GuiGraphics g, Component text, int x, int y, int maxWidth, int color) {
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(.8F, .8F, 1);
        var font = Minecraft.getInstance().font;
        g.drawString(font, font.substrByWidth(text, (int)(maxWidth / .8F)).getString(), 0, 0, color, false);
        g.pose().popPose();
    }
    private boolean inside(double x, double y, int bx, int by, int w, int h) { return x >= bx && x < bx+w && y >= by && y < by+h; }
    private void button(GuiGraphics g, int x, int y, int w, Component label, double mx, double my, boolean enabled) {
        g.fill(x, y, x+w, y+18, 0xFF606071);
        g.fill(x+1, y+1, x+w-1, y+17, enabled && inside(mx,my,x,y,w,18) ? 0xFFDDEBF0 : 0xFFBDBDCB);
        g.fill(x+1,y+1,x+w-1,y+2,0xFFF3F3F8);
        text(g,label,x+4,y+5,w-8,enabled?0xFF353546:0xFF858592);
    }
    private Component mode(boolean output) {
        boolean active = output ? menu.vectorOutput : menu.vectorInput;
        var resource = VectorResourceMode.fromId(output ? menu.vectorOutputMode : menu.vectorInputMode).name().toLowerCase(java.util.Locale.ROOT);
        var label = Component.translatable("gui.ae2ts.vector."+(output?"output.":"input.")+resource);
        return active || resource.equals("reject") ? label : Component.translatable(PREFIX+"disabled", label);
    }
    private Component mode(Row row,boolean output) {
        boolean active=output?row.outputEnabled():row.inputEnabled();
        if(output)return Component.translatable("gui.ae2ts.vector.output."+(active&&(row.output()==1||row.output()==2)?"items":"reject"));
        var resource=VectorResourceMode.fromId(output?row.output():row.input()).name().toLowerCase(java.util.Locale.ROOT);
        var label=Component.translatable("gui.ae2ts.vector."+(output?"output.":"input.")+resource);
        return active||resource.equals("reject")?label:Component.translatable(PREFIX+"disabled",label);
    }
    private void compact(GuiGraphics g,int x,int y,int w,Component label,double mx,double my,boolean enabled,int color) {
        g.fill(x,y,x+w,y+11,enabled&&inside(mx,my,x,y,w,11)?0xFFEAF3F5:0xFFC5C5D0);
        g.fill(x,y,x+w,y+1,0xFFF0F0F6);
        text(g,label,x+3,y+2,w-6,enabled?color:0xFF898994);
    }
    void render(GuiGraphics g, int mouseX, int mouseY, int width, int height) {
        refresh(); var layout = layout(width,height);
        double mx=layout.localX(mouseX),my=layout.localY(mouseY);
        g.fill(0,0,width,height,0xA0101018);
        g.pose().pushPose();g.pose().translate(layout.left(),layout.top(),0);g.pose().scale(layout.scale(),layout.scale(),1);
        g.fill(0,0,WIDTH,HEIGHT,0xFF454554);g.fill(1,1,WIDTH-1,HEIGHT-1,0xFFF2F2F7);g.fill(3,3,WIDTH-3,HEIGHT-3,0xFFC8C8D1);
        text(g,tr("title"),10,12,260,0xFF353546);
        button(g,BACK.getX(),BACK.getY(),BACK.getWidth(),tr("back"),mx,my,true);
        text(g,tr("source"),14,34,65,0xFF56566A);
        text(g,tr("modes"),100,34,110,0xFF56566A);
        text(g,tr("target"),224,34,76,0xFF56566A);
        g.fill(9,47,81,214,0xFFDCDCE4);
        var source=menu.vectorSourceIcon();g.renderItem(source,36,91);
        text(g,source.getHoverName(),14,119,63,0xFF353546);
        Component hover=null;
        if(inside(mx,my,10,48,70,164))hover=source.getHoverName();
        for(int i=0;i<rows.size();i++){
            var row=rows.get(i);int y=48+i*41;
            g.fill(85,y,349,y+38,0xFFDBDBE3);g.fill(85,y,349,y+1,0xFFF0F0F6);
            compact(g,90,y+1,122,mode(row,false),mx,my,true,row.inputEnabled()?0xFF287E89:0xFF898994);
            compact(g,90,y+13,122,mode(row,true),mx,my,true,row.outputEnabled()?0xFF48485D:0xFF898994);
            for(int tier=0;tier<4;tier++){
                if((menu.vectorAccelerationMask & (1<<tier))==0)continue;
                int tx=90+tier*31;
                boolean selected=row.outputEnabled()&&(row.output()==0||row.output()==2)&&tier==row.tier();
                boolean allowed=true;
                compact(g,tx,y+25,30,Component.literal((128<<tier)+"×"),mx,my,allowed,0xFF48485D);
                if(selected)g.fill(tx+1,y+35,tx+28,y+36,0xFF428D9F);
                if(inside(mx,my,tx,y+25,30,11))hover=Component.translatable("gui.ae2ts.vector.acceleration",128<<tier,org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.costBucketsLabel(tier));
            }
            g.renderItem(row.icon(),218,y+10);
            text(g,row.name(),238,y+5,65,0xFF353546);
            text(g,Component.translatable("gui.ae2ts.vector.port",row.number()),238,y+17,65,0xFF656577);
            text(g,row.face(),238,y+28,65,0xFF656577);
            button(g,306,y+10,40,tr("disconnect"),mx,my,true);
            if(inside(mx,my,215,y,89,38))hover=row.name().copy().append("\n").append(row.location()).append("\n").append(row.face());
            if(inside(mx,my,90,y+1,122,23))hover=mode(row,false).copy().append("\n").append(mode(row,true))
                    .append("\n").append(Component.translatable("gui.ae2ts.vector.click_cycle"));
        }
        if(rows.isEmpty())text(g,tr("empty"),117,119,216,0xFF717183);
        button(g,93,220,26,Component.literal("<"),mx,my,menu.vectorPage>0);
        text(g,Component.translatable(PREFIX+"page",menu.vectorPage+1,menu.vectorPageCount),132,225,130,0xFF56566A);
        button(g,274,220,26,Component.literal(">"),mx,my,menu.vectorPage+1<menu.vectorPageCount);
        g.pose().popPose();
        if(hover!=null)g.renderComponentTooltip(Minecraft.getInstance().font,java.util.Arrays.stream(hover.getString().split("\n")).<Component>map(Component::literal).toList(),mouseX,mouseY);
    }
    boolean click(double x, double y, int button, int width, int height) {
        if(button!=0 && button!=1)return true;
        var layout=layout(width,height);double mx=layout.localX(x),my=layout.localY(y);
        boolean action=false;
        if(inside(mx,my,BACK.getX(),BACK.getY(),BACK.getWidth(),BACK.getHeight())){close();action=true;}
        else if(inside(mx,my,93,220,26,18)&&menu.vectorPage>0){menu.setVectorPage(menu.vectorPage-1);action=true;}
        else if(inside(mx,my,274,220,26,18)&&menu.vectorPage+1<menu.vectorPageCount){menu.setVectorPage(menu.vectorPage+1);action=true;}
        else {
            refresh();
            for(int i=0;i<rows.size();i++){
                var row=rows.get(i);int ry=48+i*41;
                if(inside(mx,my,306,ry+10,40,18)){menu.disconnectVector(row.number());action=true;break;}
                for(int field=0;field<2;field++)if(inside(mx,my,90,ry+1+field*12,122,11)){
                    menu.changeVectorPort(row.number()+":"+field+":0");action=true;break;
                }
                if(action)break;
                for(int tier=0;tier<4;tier++)if((menu.vectorAccelerationMask & (1<<tier))!=0
                        &&inside(mx,my,90+tier*31,ry+25,30,11)){
                    menu.changeVectorPort(row.number()+":2:"+tier);action=true;break;
                }
                if(action)break;
            }
        }
        if(action)Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1F));
        return true;
    }
    void scroll(double amount) { if(amount!=0)menu.setVectorPage(menu.vectorPage+(amount>0?-1:1)); }
}
