package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.api.util.AEColor;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.neural.*;
import java.nio.file.*;
import java.util.*;

/** End-to-end integrated server -> actual menu packets -> registered full-window screen. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SympatheticGraphClientSmoke {
    private static boolean started,done;private static int stage,frames;private static long deadline;
    private static final BlockPos BASE=new BlockPos(32,120,32);
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT);
    private static int motionFrame;
    private static double mouseX,mouseY;
    private static int hoverX, hoverY;
    private static int take;
    private static long start;
    private static final List<String> times=new ArrayList<>();

    private static void installShapeExample(Minecraft mc){
        var server=mc.getSingleplayerServer();
        server.execute(()->{
            var drive=(DriveBlockEntity)server.overworld().getBlockEntity(BASE.east(2));
            var big=AEItems.ITEM_CELL_256K.stack();
            var small=AEItems.ITEM_CELL_4K.stack();
            var source=IActionSource.empty();
            var large=StorageCells.getCellInventory(big,null);
            large.insert(IRON,40,Actionable.MODULATE,source);
            large.insert(AEItemKey.of(Items.GOLD_INGOT),12,Actionable.MODULATE,source);
            StorageCells.getCellInventory(small,null).insert(IRON,4096,Actionable.MODULATE,source);
            drive.getInternalInventory().setItemDirect(0,big);
            drive.getInternalInventory().setItemDirect(1,small);
            drive.getInternalInventory().setItemDirect(2,ItemStack.EMPTY);
        });
    }
    private static void shapeExample(Minecraft mc, SympatheticScreen screen)throws Exception{
        boolean small=stage<60;
        var menu=(SympatheticMenu)mc.player.containerMenu;
        var graph=menu.graph();
        int x=screen.width-206;
        if(stage%10==0){
            if(graph.links().stream().noneMatch(e->e.amount()==4096)||graph.links().stream().noneMatch(e->e.amount()==40))return;
            screen.mouseClicked(screen.width-82,20,0);
            if(!small)screen.mouseClicked(x,24,1);
            stage++;take=0;
            Files.createDirectories(Path.of("shape"));
            return;
        }
        String name=small?"small":"large";
        if(stage%10==1){
            if(++take<10)return;
            capture("shape/"+name+"-before");
            screen.mouseClicked(x,24,0);
            check(menu.progress()!=null&&menu.progress().outcome()==SympatheticNetwork.Outcome.RUNNING,"Shape button sends action");
            start=System.nanoTime();take=0;stage++;return;
        }
        if(stage%10==2){
            if(take<160){
                String file=name+String.format(Locale.ROOT,"-%03d",take++);
                times.add(file+" "+(System.nanoTime()-start));
                capture("shape/"+file);
            }
            var report=menu.progress();
            if(report==null||report.outcome()==SympatheticNetwork.Outcome.RUNNING)return;
            check(report.outcome()==SympatheticNetwork.Outcome.DONE&&report.transfers()==1,"One live server transfer "+report);
            check(report.flows().size()==1&&report.flows().getFirst().amount()==(small?40:4096),"Exact animation packet "+report);
            if(graph.links().stream().noneMatch(e->e.amount()==4136)||layout(screen).graph()!=graph)return;
            int target=graph.links().stream().filter(e->e.amount()==4136).findFirst().orElseThrow().storage();
            check(graph.nodes().get(target).location().endsWith(small?"#2":"#1"),"Correct disk received iron");
            check(graph.links().stream().anyMatch(e->e.amount()==37)&&graph.links().stream().anyMatch(e->e.amount()==12),"Barrel and unique gold unchanged");
            take=0;stage++;return;
        }
        if(++take<35)return;
        capture("shape/"+name+"-after");
        Files.write(Path.of("shape/times.txt"),times);
        if(small){installShapeExample(mc);stage=60;}else stage=70;
    }
    // Exercise hover in the actual GUI pass. After the frame has been presented the GUI projection is gone.
    @SubscribeEvent public static void hoverFrame(net.neoforged.neoforge.client.event.ScreenEvent.Render.Pre event){
        if(stage!=30||done||!(event.getScreen() instanceof SympatheticScreen screen))return;
        screen.render(event.getGuiGraphics(),hoverX,hoverY,event.getPartialTick());
        event.setCanceled(true);
    }
    private static void denseExample(SympatheticMenu receiver){
        var nodes=new ArrayList<StorageGraph.Node>();
        var links=new ArrayList<StorageGraph.Link>();
        nodes.add(new StorageGraph.Node("drive",AEItemKey.of(AEItems.ITEM_CELL_4K.stack()),"","[32, 120, 32] #1",true));
        nodes.add(new StorageGraph.Node("barrel",AEItemKey.of(Items.BARREL),"","[32, 120, 34]",true));
        var items=List.of(Items.IRON_INGOT,Items.GOLD_INGOT,Items.DIAMOND,Items.REDSTONE,Items.QUARTZ,Items.LAPIS_LAZULI,
            Items.EMERALD,Items.COAL,Items.COPPER_INGOT,Items.AMETHYST_SHARD,Items.RAW_GOLD,Items.BLAZE_ROD,Items.ENDER_PEARL,
            Items.NETHERITE_INGOT,Items.PRISMARINE_CRYSTALS,Items.SLIME_BALL,Items.BONE,Items.GUNPOWDER);
        for(int i=0;i<items.size();i++){
            nodes.add(new StorageGraph.Node("",AEItemKey.of(items.get(i)),"","",false));
            links.add(new StorageGraph.Link(0,i+2,i==0?Long.MAX_VALUE:26L+i*17));
            if(i==0||i==3||i==8)links.add(new StorageGraph.Link(1,i+2,37+i*4));
        }
        nodes.add(new StorageGraph.Node("",AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),"","",false));
        links.add(new StorageGraph.Link(0,nodes.size()-1,1250));
        receiver.receive(new SympatheticNetwork.Update(receiver.containerId,100001,nodes.size(),links.size(),0,0,nodes,links,true,false));
    }
    private static void record(SympatheticScreen screen)throws Exception{
        var data=layout(screen);
        int t=motionFrame++;
        if(t==0){
            var numbers=SympatheticScreen.class.getDeclaredField("amounts");numbers.setAccessible(true);
            var labels=Arrays.asList((String[])numbers.get(screen));
            check(labels.contains("1.25 B")&&labels.stream().anyMatch(v->v!=null&&v.endsWith("E")),"Bucket and compact large number labels "+labels);
            capture("storage-graph-dense");Files.createDirectories(Path.of("frames"));
        }
        if(Boolean.getBoolean("ae2ts.graphMovie"))capture("frames/"+String.format(Locale.ROOT,"%03d",t));
        if(t==10||t==75){
            var at=data.position(t==10?0:1);
            mouseX=coordinate(screen,"sx",at[0]);mouseY=coordinate(screen,"sy",at[1]);
            screen.mouseClicked(mouseX,mouseY,0);
        }
        if(t>=10&&t<53||t>=75&&t<109){
            double dx=t<53?4.1*Math.sin(Math.PI*(t-9)/44):-5*Math.sin(Math.PI*(t-74)/35);
            double dy=t<53?-2.2*Math.cos(Math.PI*(t-9)/44):2.1;
            mouseX+=dx;mouseY+=dy;
            screen.mouseDragged(mouseX,mouseY,0,dx,dy);
        }
        if(t==35)capture("storage-graph-drag");
        if(t==53||t==109)screen.mouseReleased(mouseX,mouseY,0);
        if(t>=134){capture("storage-graph-settled");stage++;}
    }
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void capture(String name)throws Exception{try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
    private static StorageGraphLayout layout(SympatheticScreen screen)throws Exception{var field=SympatheticScreen.class.getDeclaredField("layout");field.setAccessible(true);return (StorageGraphLayout)field.get(screen);}
    private static double scalar(SympatheticScreen screen,String name)throws Exception{var f=SympatheticScreen.class.getDeclaredField(name);f.setAccessible(true);return f.getDouble(screen);}
    private static int coordinate(SympatheticScreen screen,String name,double value)throws Exception{var f=SympatheticScreen.class.getDeclaredMethod(name,double.class);f.setAccessible(true);return (int)f.invoke(screen,value);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.sympatheticGraphSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;check(System.nanoTime()<deadline,"Client timeout stage"+stage);
            mc.getToasts().clear();
            if(stage>=50&&stage<70&&mc.screen instanceof SympatheticScreen screen){shapeExample(mc,screen);return;}
            if(stage==7&&mc.screen instanceof SympatheticScreen screen){record(screen);return;}
            if(++frames<30)return;frames=0;
            if(stage==0){
                mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.options.guiScale().set(2);mc.resizeDisplay();mc.reloadResourcePacks();
                var server=mc.getSingleplayerServer();server.execute(()->{
                    var world=server.overworld();for(int x=30;x<=37;x++)for(int z=30;z<=37;z++)for(int y=119;y<=123;y++)world.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);
                    world.setBlock(BASE,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);world.setBlock(BASE.east(),SympatheticRegistration.BLOCK.get().defaultBlockState(),3);world.setBlock(BASE.east(2),AEBlocks.DRIVE.block().defaultBlockState(),3);
                    var drive=(DriveBlockEntity)world.getBlockEntity(BASE.east(2));
                    for(int i=0;i<3;i++){var cell=AEItems.ITEM_CELL_4K.stack();var storage=StorageCells.getCellInventory(cell,null);if(i<2)storage.insert(IRON,100+i,Actionable.MODULATE,IActionSource.empty());if(i==1)storage.insert(AEItemKey.of(Items.GOLD_INGOT),12,Actionable.MODULATE,IActionSource.empty());drive.getInternalInventory().setItemDirect(i,cell);}
                    var cable=BASE.east().south();PartHelper.setPart(world,cable,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));PartHelper.setPart(world,cable,Direction.SOUTH,null,AEParts.STORAGE_BUS.get());
                    world.setBlock(cable.south(),Blocks.BARREL.defaultBlockState(),3);var barrel=(BarrelBlockEntity)world.getBlockEntity(cable.south());barrel.setItem(0,new ItemStack(Items.IRON_INGOT,37));barrel.setItem(1,new ItemStack(Items.DIAMOND,8));
                    var player=server.getPlayerList().getPlayer(mc.player.getUUID());player.teleportTo(BASE.getX()+1.5,BASE.getY()+1,BASE.getZ()+.5);
                });stage++;return;
            }
            if(stage==1){mc.setScreen(null);mc.getSingleplayerServer().execute(()->{
                var world=mc.getSingleplayerServer().overworld();var player=world.getServer().getPlayerList().getPlayer(mc.player.getUUID());var pos=BASE.east();
                world.getBlockState(pos).useWithoutItem(world,player,new net.minecraft.world.phys.BlockHitResult(pos.getCenter(),Direction.UP,pos,false));
            });stage++;return;}
            if(!(mc.screen instanceof SympatheticScreen screen))return;
            var graph=((SympatheticMenu)mc.player.containerMenu).graph();if(graph.nodes().isEmpty())return;
            if(stage==2){
                if(graph.nodes().stream().filter(StorageGraph.Node::storage).count()!=4){System.out.println("NEURAL_WAIT_MOUNTS "+graph);return;}check(graph.online(),"Real server packets describe three disks and external barrel");
                check(screen.getXSize()==screen.width&&screen.getYSize()==screen.height,"Registered screen covers full window");
                var data=layout(screen);int iron=-1;for(int i=0;i<graph.nodes().size();i++)if(!graph.nodes().get(i).storage()&&graph.nodes().get(i).icon().equals(IRON))iron=i;
                check(iron>=0,"Shared iron resource present");final int shared=iron;check(graph.links().stream().filter(e->e.resource()==shared).count()==3,"Shared iron has all three real links");
                screen.mouseClicked(screen.width-82,20,0);
                stage++;return;
            }
            if(stage==3||stage==30){
                var data=layout(screen);
                int iron=graph.links().stream().mapToInt(StorageGraph.Link::resource).filter(i->graph.nodes().get(i).icon().equals(IRON)).findFirst().orElseThrow();
                final int shared=iron;
                var numbers=SympatheticScreen.class.getDeclaredField("amounts");numbers.setAccessible(true);
                var labels=Arrays.asList((String[])numbers.get(screen));
                check(labels.size()==5&&labels.containsAll(List.of("100","101","37","8","12")),"Separate per-link counts "+labels);
                var barrel=graph.links().stream().filter(e->e.amount()==37).findFirst().orElseThrow();
                if(stage==3){
                    capture("storage-graph");
                    var start=data.position(barrel.storage());var end=data.position(barrel.resource());
                    hoverX=coordinate(screen,"sx",(start[0]+end[0])/2);
                    hoverY=coordinate(screen,"sy",(start[1]+end[1])/2);
                    stage=30;return;
                }
                var hover=SympatheticScreen.class.getDeclaredField("hoverEdge");hover.setAccessible(true);
                check(hover.getInt(screen)==graph.links().indexOf(barrel),"Hover resolves precise source for shared item");
                capture("storage-graph-amount");
                check(Files.mismatch(Path.of("storage-graph.png"),Path.of("storage-graph-amount.png"))>=0,"Hover changes actual rendered frame");
                stage=3;
                var before=new ArrayList<double[]>();for(int i=0;i<graph.nodes().size();i++)before.add(data.position(i).clone());
                var at=data.position(iron);int x=coordinate(screen,"sx",at[0]),y=coordinate(screen,"sy",at[1]);double zoom=scalar(screen,"zoom");
                screen.mouseClicked(x,y,0);screen.mouseDragged(x+30,y+15,0,30,15);data.step(iron);
                check(Math.abs(data.position(iron)[0]-before.get(iron)[0]-30/zoom)<.001,"Pointer follows zoom");
                for(var e:graph.links())if(e.resource()==shared){
                    double dx=data.position(e.storage())[0]-before.get(e.storage())[0];
                    check(dx>0&&dx<30/zoom,"Both disks and barrel move gradually");
                }
                screen.mouseReleased(x+30,y+15,0);
                for(int i=0;i<200;i++)data.step(-1);
                int store=graph.links().stream().filter(e->e.resource()==shared).findFirst().orElseThrow().storage();at=data.position(store);x=coordinate(screen,"sx",at[0]);y=coordinate(screen,"sy",at[1]);var old=data.position(iron).clone();
                screen.mouseClicked(x,y,0);screen.mouseDragged(x-12,y+6,0,-12,6);data.step(store);screen.mouseReleased(x-12,y+6,0);check(!Arrays.equals(old,data.position(iron)),"Dragging storage moves shared item");
                double oldPan=scalar(screen,"panX");screen.mouseClicked(8,62,0);screen.mouseDragged(28,72,0,20,10);screen.mouseReleased(28,72,0);check(scalar(screen,"panX")==oldPan+20,"Empty canvas pans");
                double oldZoom=scalar(screen,"zoom");screen.mouseScrolled(200,200,0,2);check(scalar(screen,"zoom")>oldZoom,"Wheel zoom works");
                screen.mouseClicked(screen.width-140,20,0);mc.options.guiScale().set(3);mc.resizeDisplay();stage++;return;
            }
            if(stage==4){capture("storage-graph-small");mc.options.guiScale().set(2);mc.resizeDisplay();
                var held=layout(screen).position(graph.links().stream().mapToInt(StorageGraph.Link::resource).filter(i->graph.nodes().get(i).icon().equals(IRON)).findFirst().orElseThrow());
                screen.mouseClicked(coordinate(screen,"sx",held[0]),coordinate(screen,"sy",held[1]),0);
                mc.getSingleplayerServer().execute(()->{var drive=(DriveBlockEntity)mc.getSingleplayerServer().overworld().getBlockEntity(BASE.east(2));drive.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);});stage++;return;}
            if(stage==5){if(graph.nodes().stream().filter(StorageGraph.Node::storage).count()!=3)return;
                var dragged=SympatheticScreen.class.getDeclaredField("dragged");dragged.setAccessible(true);
                int held=dragged.getInt(screen);
                check(held>=0&&graph.nodes().get(held).icon().equals(IRON),"Live removal preserves dragged item identity");
                screen.mouseReleased(0,0,0);
                check(graph.links().stream().filter(e->!graph.nodes().get(e.resource()).storage()&&graph.nodes().get(e.resource()).icon().equals(IRON)).mapToLong(StorageGraph.Link::amount).sum()==138,"Actual disk removal refreshes client graph");
                installShapeExample(mc);stage=50;return;
            }
            if(stage==70){
                var receiver=(SympatheticMenu)mc.player.containerMenu;
                var prior=receiver.graph();var stores=new ArrayList<StorageGraph.Node>();
                for(int i=0;i<130;i++)stores.add(new StorageGraph.Node("test"+i,AEItemKey.of(Items.CHEST),"Chest","",true));
                receiver.receive(new SympatheticNetwork.Update(receiver.containerId,100000,130,0,0,0,stores.subList(0,128),List.of(),true,false));
                check(receiver.graph()==prior,"Partial graph page never replaces current complete graph");
                receiver.receive(new SympatheticNetwork.Update(receiver.containerId,99999,130,0,128,0,stores.subList(128,130),List.of(),true,false));
                check(receiver.graph()==prior,"Stale page rejected");
                receiver.receive(new SympatheticNetwork.Update(receiver.containerId,100000,130,0,128,0,stores.subList(128,130),List.of(),true,false));
                check(receiver.graph().nodes().size()==130,"Ordered pages publish as one complete snapshot");
                denseExample(receiver);stage=6;return;
            }
            if(stage==6){screen.mouseClicked(screen.width-82,20,0);stage++;return;}
            if(stage==8){
                screen.onClose();check(mc.screen==null,"Close returns to world");Files.writeString(Path.of("result.txt"),"PASS real menu packets / 3 disks + barrel / per-source counts / elastic motion / pan zoom / live removal while dragging / small and large consolidation 40+4096 / transfer animations / atomic pages / dense fixture / close\n");done=true;mc.stop();
            }
        }catch(Throwable failure){failure.printStackTrace();Files.writeString(Path.of("result.txt"),"FAIL stage="+stage+" "+failure);done=true;mc.stop();}
    }
}
