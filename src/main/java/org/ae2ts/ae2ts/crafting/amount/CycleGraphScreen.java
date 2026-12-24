package org.ae2ts.ae2ts.crafting.amount;

import appeng.client.gui.AESubScreen;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class CycleGraphScreen extends AESubScreen<CraftConfirmMenu,CraftConfirmScreen> {
    public interface RecipeBrowser {
        void show(appeng.api.stacks.AEKey key,boolean uses);
        default void create(appeng.api.stacks.AEKey key){show(key,false);}
        default void result(appeng.api.stacks.AEKey key,String message){}
        void render(GuiGraphics g,int x,int y);
        boolean click(double x,double y,int button);
        boolean key(int key,int scan);
        boolean scroll(double x,double y,double delta);
    }
    public static java.util.function.Function<CycleGraphScreen,RecipeBrowser> recipeBrowserFactory;
    private final RecipeBrowser recipes=recipeBrowserFactory==null?null:recipeBrowserFactory.apply(this);
    public boolean recipeKey(int key,int scan){return amountEditing==null&&recipes!=null&&recipes.key(key,scan);}
    public GraphPatternEditor patternEditor(){return editor;}
    public void creationResult(appeng.api.stacks.AEKey key,String message){if(recipes!=null)recipes.result(key,message);}
    public boolean missing(appeng.api.stacks.AEKey key){var plan=menu.getPlan();return plan!=null&&plan.getEntries().stream().anyMatch(e->e.getWhat().equals(key)&&ChronologyView.missing(e));}
    public appeng.api.stacks.AEKey hoveredKey(){return hover>=0&&hover<graph.materials().size()?graph.materials().get(hover):null;}
    public int graphWidth(){return width;}
    private record EdgeLabel(PlanCycleGraph.Recipe recipe,PlanCycleGraph.Link output,int x,int y,int width,String tooltip){}
    private record EdgeText(String input,String output,String times){}
    private final Map<EdgeText,String[]> edgeText=new HashMap<>();
    private record RenderEdge(PlanCycleGraph.Recipe recipe,PlanCycleGraph.Link input,PlanCycleGraph.Link output,double lane){}
    private List<RenderEdge> renderEdges;
    private List<RenderEdge> edges(){
        if(renderEdges!=null)return renderEdges;
        var raw=new ArrayList<RenderEdge>();var seen=new HashSet<List<Object>>();var counts=new HashMap<Long,Integer>();
        outer:for(var r:graph.recipes())for(var in:r.inputs())for(var out:r.outputs()){
            if(in.material()==out.material()||!seen.add(Arrays.asList(r.pattern(),in,out)))continue;
            if(raw.size()>=8192)break outer;
            raw.add(new RenderEdge(r,in,out,0));counts.merge(((long)in.material()<<32)|out.material(),1,Integer::sum);
        }
        var used=new HashMap<Long,Integer>();var result=new ArrayList<RenderEdge>();
        for(var edge:raw){long pair=((long)edge.input.material()<<32)|edge.output.material();int index=used.merge(pair,1,Integer::sum)-1;result.add(new RenderEdge(edge.recipe,edge.input,edge.output,(index-(counts.get(pair)-1)/2.0)*10));}
        return renderEdges=List.copyOf(result);
    }
    private String[] amounts(PlanCycleGraph.Link in,PlanCycleGraph.Link out,PlanCycleGraph.Recipe recipe){
        return edgeText.computeIfAbsent(new EdgeText(in.amount(),out.amount(),recipe.executions()),key->{
            String a=branchTotal(key.input,key.times),b=branchTotal(key.output,key.times);
            return new String[]{compact(key.input)+" → "+compact(key.output)+"  |  "+compact(a)+" → "+compact(b),"每份 "+key.input+" → "+key.output+"；总计 "+a+" → "+b};
        });
    }
    private static String compact(String text){if(text.equals("0"))return text;try{return PlanningDisplay.quantity(ExactCount.of(OrderAmount.parse(text)));}catch(IllegalArgumentException e){return text;}}
    public static void clickSound(){net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1));}
    private final List<EdgeLabel> amountLabels=new ArrayList<>();
    private EdgeLabel amountEditing;private net.minecraft.client.gui.components.EditBox branchAmount;private String amountMessage="";
    private PlanCycleGraph graph;
    private double panX,panY,zoom=1;
    private boolean dragging;
    private int hover=-1;
    private int context=-1,contextX,contextY;
    private boolean editing;
    private final GraphPatternEditor editor=new GraphPatternEditor(this);
    private final Map<Integer,double[]> positions=new HashMap<>();
    public CycleGraphScreen(CraftConfirmScreen parent,PlanCycleGraph graph){super(parent,"/screens/craft_confirm.json");this.graph=graph;}
    @Override protected boolean shouldAddToolbar(){return false;}
    private boolean positioned;
    @Override protected void init(){imageWidth=graphWidth();imageHeight=height;super.init();leftPos=0;topPos=0;if(!positioned){fit();positioned=true;}}
    @Override public boolean isPauseScreen(){return false;}
    @Override public List<net.minecraft.client.renderer.Rect2i> getExclusionZones(){return List.of(new net.minecraft.client.renderer.Rect2i(0,0,graphWidth(),height));}
    private void arrange(){
        if(!positions.isEmpty())return;
        int n=graph.materials().size();
        double radius=radius();
        int shared=sharedProduct();
        if(shared>=0){
            positions.put(shared,new double[]{0,0});int placed=0;
            for(int i=0;i<n;i++)if(i!=shared){double a=2*Math.PI*placed++/Math.max(1,n-1)-Math.PI/2;positions.put(i,new double[]{Math.cos(a)*radius,Math.sin(a)*radius});}
            return;
        }
        for(int i=0;i<n;i++){double a=2*Math.PI*i/Math.max(1,n)-Math.PI/2;positions.put(i,new double[]{Math.cos(a)*radius,Math.sin(a)*radius});}
    }
    private int sharedProduct(){
        var counts=new HashMap<Integer,Integer>();
        for(var r:graph.recipes())for(var out:r.outputs())if(counts.merge(out.material(),1,Integer::sum)>1)return out.material();
        return -1;
    }
    private int canvasWidth(){return graphWidth();}
    void closeEditor(){editing=false;PlanningPatternClient.select(getParent(),null);}
    double[] editorOrigin(appeng.api.stacks.AEKey key){
        int index=graph.materials().indexOf(key);var at=positions.get(index);if(at==null)return null;
        // Align the native panel's left midpoint with the actual item icon center.
        double scale=Math.clamp(zoom,.8,1.5);
        return new double[]{Math.clamp(sx(at[0])+65*zoom,4,Math.max(4,canvasWidth()-160*scale)),Math.clamp(sy(at[1])-43*scale,56,Math.max(56,height-24-184*scale)),scale};
    }
    private int sx(double x){return (int)Math.round(canvasWidth()/2.0+panX+x*zoom);}
    private int sy(double y){return (int)Math.round((height+54)/2.0+panY+y*zoom);}
    private static void segment(com.mojang.blaze3d.vertex.BufferBuilder b,org.joml.Matrix4f pose,double x,double y,double xx,double yy,double half,int color){
        double length=Math.hypot(xx-x,yy-y);if(length<.001)return;double nx=-(yy-y)/length,ny=(xx-x)/length;
        for(int side:new int[]{-1,1}){
            double inner=half*.55,outer=half+.22;
            triangle(b,pose,x,y,color,xx,yy,color,xx+nx*inner*side,yy+ny*inner*side,color);
            triangle(b,pose,x,y,color,xx+nx*inner*side,yy+ny*inner*side,color,x+nx*inner*side,y+ny*inner*side,color);
            int fade=color&0xffffff;
            triangle(b,pose,x+nx*inner*side,y+ny*inner*side,color,xx+nx*inner*side,yy+ny*inner*side,color,xx+nx*outer*side,yy+ny*outer*side,fade);
            triangle(b,pose,x+nx*inner*side,y+ny*inner*side,color,xx+nx*outer*side,yy+ny*outer*side,fade,x+nx*outer*side,y+ny*outer*side,fade);
        }
    }
    private static void triangle(com.mojang.blaze3d.vertex.BufferBuilder b,org.joml.Matrix4f p,double x,double y,int c,double xx,double yy,int cc,double xxx,double yyy,int ccc){
        b.addVertex(p,(float)x,(float)y,0).setColor(c);b.addVertex(p,(float)xx,(float)yy,0).setColor(cc);b.addVertex(p,(float)xxx,(float)yyy,0).setColor(ccc);
    }
    private void edge(GuiGraphics g,int from,int to,String amount,String tooltip,boolean dashed,PlanCycleGraph.Recipe recipe,PlanCycleGraph.Link output,double lane){
        var a=positions.get(from);var b=positions.get(to);if(a==null||b==null)return;
        double x1=sx(a[0]),y1=sy(a[1]),x2=sx(b[0]),y2=sy(b[1]);double dx=x2-x1,dy=y2-y1,len=Math.hypot(dx,dy);if(len<1)return;
        // Straight material-to-product edges end at the existing item cards.
        double halfWidth=Math.max(16,(int)(112*zoom))/2.0,halfHeight=Math.max(12,(int)(50*zoom))/2.0;
        lane=Math.clamp(lane,-Math.max(0,Math.min(halfWidth,halfHeight)-3),Math.max(0,Math.min(halfWidth,halfHeight)-3));
        double source=Math.min(halfWidth/Math.max(.001,Math.abs(dx)/len),halfHeight/Math.max(.001,Math.abs(dy)/len));
        double target=source;
        x1+=-dy/len*lane;y1+=dx/len*lane;x2+=-dy/len*lane;y2+=dx/len*lane;
        x1+=dx/len*(source+2);y1+=dy/len*(source+2);x2-=dx/len*(target+2);y2-=dy/len*(target+2);
        double tx=x2-x1,ty=y2-y1,tl=Math.hypot(tx,ty);if(tl<4||tx*dx+ty*dy<=0)return;tx/=tl;ty/=tl;
        if(Math.max(x1,x2)<0||Math.min(x1,x2)>width||Math.max(y1,y2)<54||Math.min(y1,y2)>height-24)return;
        int steps=Math.min(256,Math.max(1,(int)(len/4)));int color=recipe.executions().equals("0")?0xc0788e9f:0xff47869f;
        g.flush();com.mojang.blaze3d.systems.RenderSystem.enableBlend();com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        var builder=com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES,com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        var pose=g.pose().last().pose();double px=x1,py=y1;
        for(int i=1;i<=steps;i++){double t=i/(double)steps,x=x1+(x2-x1)*t,y=y1+(y2-y1)*t;
            if(!dashed||i%3!=0)segment(builder,pose,px,py,x,y,.35,color);px=x;py=y;}
        for(int side:new int[]{-1,1})segment(builder,pose,x2,y2,x2-tx*7-ty*side*3.5,y2-ty*7+tx*side*3.5,.35,color);
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(builder.buildOrThrow());com.mojang.blaze3d.systems.RenderSystem.enableCull();com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        if(zoom>.12){
            int labelWidth=Math.min(180,(int)(font.width(amount)*.75)+8);
            int lx=(int)((x1+x2)/2)+4,ly=(int)((y1+y2)/2)-10;
            for(var old:amountLabels)if(lx<old.x+old.width&&lx+labelWidth>old.x&&Math.abs(ly-old.y)<14)ly=old.y+15;
            if(lx>=0&&lx+labelWidth<=canvasWidth()&&ly>=56&&ly+12<height-24){
                g.fill(lx-2,ly-2,lx+labelWidth,ly+10,TimePlanningSkin.BG);
                TimePlanningSkin.label(g,Component.literal(amount),lx,ly,TimePlanningSkin.INK,.75f,180);
                if(recipe!=null&&recipe.pattern()!=null)amountLabels.add(new EdgeLabel(recipe,output,lx,ly,labelWidth,tooltip));
            }
        }
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        if(minecraft.player==null||minecraft.player.containerMenu!=menu){onClose();return;}
        var current=menu.getPlan();var updated=PlanRelationships.graph(current);if(current!=null&&updated!=graph){graph=updated;positions.clear();edgeText.clear();renderEdges=null;amountEditing=null;}
        arrange();amountLabels.clear();g.fill(0,0,width,height,TimePlanningSkin.BG);hover=-1;
        int spacing=Math.max(16,(int)(32*zoom));int ox=Math.floorMod((int)(width/2+panX),spacing),oy=Math.floorMod((int)(height/2+panY),spacing);
        for(int x=ox;x<width;x+=spacing)for(int y=54+oy;y<height-24;y+=spacing)g.fill(x,y,x+1,y+1,0xffd4e2ed);
        g.enableScissor(0,54,canvasWidth(),height-24);
        int n=graph.materials().size();
        int drawn=0;
        for(var edge:edges()){
            var r=edge.recipe;var in=edge.input;var out=edge.output;var text=amounts(in,out,r);
            edge(g,in.material(),out.material(),text[0],text[1],r.multiTarget(),r,out,edge.lane);drawn++;
        }
        for(int i=0;i<n;i++){
            var p=positions.get(i);int x=sx(p[0]),y=sy(p[1]);int w=Math.max(16,(int)(112*zoom)),h=Math.max(12,(int)(50*zoom));
            if(x+w/2<0||x-w/2>width||y+h/2<54||y-h/2>height-24)continue;
            boolean over=mx>=x-w/2&&mx<x+w/2&&my>=y-h/2&&my<y+h/2;if(over)hover=i;
            g.fill(x-w/2,y-h/2,x+w/2,y+h/2,over?0xff54a6c2:TimePlanningSkin.LINE);
            g.fill(x-w/2+1,y-h/2+1,x+w/2-1,y+h/2-1,missing(graph.materials().get(i))?0xffffb9b9:TimePlanningSkin.PANEL);
            float textScale=(float)Math.min(1.2,.85*zoom);
            int size=Math.max(6,(int)(20*zoom));TimePlanningSkin.item(g,graph.materials().get(i),x-size/2,y-(int)(20*zoom),size);
            TimePlanningSkin.center(g,graph.materials().get(i).getDisplayName(),x-w/2+3,y+(int)(7*zoom),w-6,TimePlanningSkin.INK,textScale);
        }
        g.disableScissor();g.fill(0,0,width,54,TimePlanningSkin.PANEL);g.fill(0,53,width,54,TimePlanningSkin.LINE);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.cycles.title"),16,12,TimePlanningSkin.INK,1.3f,width-160);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.cycles.count",n,graph.recipes().size()),16,34,TimePlanningSkin.MUTED,.8f,width-140);
        button(g,graphWidth()-118,12,50,26,Component.translatable("gui.ae2ts.cycles.fit"),mx,my);button(g,graphWidth()-62,12,50,26,Component.translatable("gui.ae2ts.cycles.back"),mx,my);
        g.fill(0,height-24,width,height,TimePlanningSkin.PANEL);
        TimePlanningSkin.label(g,Component.translatable(graph.truncated()||drawn>=8192?"gui.ae2ts.cycles.truncated":"gui.ae2ts.cycles.help"),12,height-16,TimePlanningSkin.MUTED,.8f,width-20);
        if(graph.materials().isEmpty())TimePlanningSkin.center(g,Component.translatable("gui.ae2ts.cycles.empty"),20,height/2,width-40,TimePlanningSkin.MUTED,1);
        if(editing)editor.render(g,mx,my);
        if(amountEditing!=null){g.pose().pushPose();g.pose().translate(0,0,400);int ax=Math.max(4,Math.min(graphWidth()-222,amountEditing.x)),ay=Math.max(56,Math.min(height-106,amountEditing.y));
            g.fill(ax-4,ay-17,ax+216,ay+67,0xffe9eff6);g.renderOutline(ax-4,ay-17,220,84,TimePlanningSkin.LINE);
            g.drawString(font,"修改该分支产出数量（目标订单不变）",ax,ay-12,TimePlanningSkin.INK,false);
            branchAmount.setX(ax);branchAmount.setY(ay+2);branchAmount.render(g,mx,my,partial);
            button(g,ax+146,ay+1,64,20,Component.literal("重新规划"),mx,my);
            g.drawString(font,amountMessage.isEmpty()?"按完整批次取整，比例保留；Esc取消":amountMessage,ax,ay+29,TimePlanningSkin.MUTED,false);g.pose().popPose();
        }
        if(recipes!=null)recipes.render(g,mx,my);
        if(context>=0){g.flush();g.pose().pushPose();g.pose().translate(0,0,900);g.fill(contextX,contextY,contextX+96,contextY+(recipes==null?22:66),TimePlanningSkin.PANEL);TimePlanningSkin.button(g,contextX,contextY,96,recipes==null?22:66,false);TimePlanningSkin.center(g,Component.literal(missing(graph.materials().get(context))?"编写样板":"修改样板"),contextX+3,contextY+7,90,TimePlanningSkin.INK,.9f);if(recipes!=null){TimePlanningSkin.center(g,Component.literal("来源"),contextX+3,contextY+29,90,TimePlanningSkin.INK,.9f);TimePlanningSkin.center(g,Component.literal("去向"),contextX+3,contextY+51,90,TimePlanningSkin.INK,.9f);}g.flush();g.pose().popPose();}
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.ContainerScreenEvent.Render.Foreground(this,g,mx,my));
        if(context<0&&amountEditing==null&&(!editing||!editor.contains(mx,my)))for(var label:amountLabels)
            if(mx>=label.x&&mx<label.x+label.width&&my>=label.y-2&&my<label.y+12)g.renderTooltip(font,List.of(Component.literal(label.tooltip),Component.literal("点击修改该支路产出数量")),Optional.empty(),mx,my);
        if(context<0&&hover>=0&&hover<n&&(!editing||!editor.contains(mx,my)))g.renderTooltip(font,appeng.api.client.AEKeyRendering.getTooltip(graph.materials().get(hover)),Optional.empty(),mx,my);
    }
    private static String branchTotal(String unit,String times){if(times.equals("0"))return "0";try{return ExactCount.of(OrderAmount.parse(times)).multiply(Long.parseLong(unit)).display();}catch(IllegalArgumentException invalid){return "…";}}
    private void submitBranch(){try{if(!branchAmount.getValue().trim().equals("0"))OrderAmount.parse(branchAmount.getValue());
        var selected=amountEditing;clickSound();net.neoforged.neoforge.network.PacketDistributor.sendToServer(new PlanningPatternNetwork.Branch(menu.containerId,selected.recipe.pattern(),graph.materials().get(selected.output.material()),branchAmount.getValue()));amountEditing=null;
    }catch(IllegalArgumentException invalid){amountMessage="请输入非负整数或有效数量表达式";}}
    private void button(GuiGraphics g,int x,int y,int w,int h,Component text,int mx,int my){TimePlanningSkin.button(g,x,y,w,h,mx>=x&&mx<x+w&&my>=y&&my<y+h);TimePlanningSkin.center(g,text,x+3,y+8,w-6,TimePlanningSkin.INK,.85f);}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(amountEditing!=null){if(branchAmount.mouseClicked(x,y,button))return true;if(button==0&&x>=branchAmount.getX()+146&&x<branchAmount.getX()+210&&y>=branchAmount.getY()-1&&y<branchAmount.getY()+20){submitBranch();return true;}amountEditing=null;return true;}
        if(context<0&&recipes!=null&&recipes.click(x,y,button))return true;
        if(button==0&&y>=54&&y<height-24&&(!editing||!editor.contains(x,y))){for(var label:amountLabels)if(x>=label.x&&x<label.x+label.width&&y>=label.y-2&&y<label.y+13){amountEditing=label;branchAmount=new net.minecraft.client.gui.components.EditBox(font,0,0,140,20,Component.literal("分支产出数量"));branchAmount.setMaxLength(256);branchAmount.setValue(branchTotal(label.output.amount(),label.recipe.executions()));branchAmount.setFocused(true);amountMessage="";dragging=false;clickSound();return true;}}
        if(context>=0&&recipes!=null&&button==0&&x>=contextX&&x<contextX+96&&y>=contextY+22&&y<contextY+66){var key=graph.materials().get(context);context=-1;clickSound();recipes.show(key,y>=contextY+44);return true;}

        if(x>=graphWidth())return false;
        if(context>=0){int selected=context;context=-1;if(button==0&&x>=contextX&&x<contextX+96&&y>=contextY&&y<contextY+22){clickSound();if(missing(graph.materials().get(selected))&&recipes!=null){recipes.create(graph.materials().get(selected));return true;}editing=true;editor.openAt(graph.materials().get(selected));PlanningPatternClient.select(getParent(),graph.materials().get(selected));return true;}}
        if(editing&&editor.click(x,y,button))return true;
        if(button==1&&hover>=0&&x<canvasWidth()&&y>=54&&y<height-24){context=hover;contextX=Math.clamp((int)x,0,Math.max(0,canvasWidth()-96));contextY=Math.clamp((int)y,54,Math.max(54,height-(recipes==null?46:90)));return true;}
        if(button!=0)return false;if(y<54){if(y<12||y>=38)return true;if(x>=graphWidth()-62&&x<graphWidth()-12){clickSound();onClose();return true;}if(x>=graphWidth()-118&&x<graphWidth()-68){clickSound();fit();return true;}return true;}if(y>=height-24)return true;dragging=true;return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods){if(amountEditing!=null){if(key==256){amountEditing=null;return true;}if(key==257||key==335){submitBranch();return true;}branchAmount.keyPressed(key,scan,mods);return true;}if(recipes!=null&&recipes.key(key,scan))return true;if(editing&&key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){editing=false;PlanningPatternClient.select(getParent(),null);return true;}return editing&&editor.key(key,scan,mods)||super.keyPressed(key,scan,mods);}
    @Override public boolean charTyped(char c,int mods){return amountEditing!=null?branchAmount.charTyped(c,mods):editing&&editor.character(c,mods)||super.charTyped(c,mods);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(button==0&&dragging){panX+=dx;panY+=dy;return true;}return false;}
    @Override public boolean mouseReleased(double x,double y,int button){if(button==0){dragging=false;return true;}return false;}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){if(x>=graphWidth())return false;if(recipes!=null&&recipes.scroll(x,y,dy))return true;if(editing&&editor.scroll(x,y,dy))return true;double old=zoom;zoom=Math.clamp(zoom*Math.pow(1.12,dy),.12,2.5);panX=(panX-(x-canvasWidth()/2.0))*(zoom/old)+(x-canvasWidth()/2.0);panY=(panY-(y-(height+54)/2.0))*(zoom/old)+(y-(height+54)/2.0);return true;}
    private double radius(){return Math.max(sharedProduct()>=0?300:160,Math.min(4000,Math.max(graph.materials().size(),graph.recipes().size())*45));}
    @Override public void resize(net.minecraft.client.Minecraft client,int width,int height){super.resize(client,width,height);fit();}
    private void fit(){panX=panY=0;double radius=radius();zoom=Math.clamp(Math.min((canvasWidth()-30)/(2*radius+120),(height-100)/(2*radius+60)),.04,1);}
    @Override public void onClose(){if(editing)PlanningPatternClient.select(getParent(),null);returnToParent();}
    public double panX(){return panX;}public double panY(){return panY;}
}
