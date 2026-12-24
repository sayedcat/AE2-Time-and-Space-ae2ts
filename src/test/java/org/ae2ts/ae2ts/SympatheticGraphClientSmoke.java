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
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static void capture(String name)throws Exception{try(var image=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){image.writeToFile(Path.of(name+".png"));}}
    private static StorageGraphLayout layout(SympatheticScreen screen)throws Exception{var field=SympatheticScreen.class.getDeclaredField("layout");field.setAccessible(true);return (StorageGraphLayout)field.get(screen);}
    private static double scalar(SympatheticScreen screen,String name)throws Exception{var f=SympatheticScreen.class.getDeclaredField(name);f.setAccessible(true);return f.getDouble(screen);}
    private static int coordinate(SympatheticScreen screen,String name,double value)throws Exception{var f=SympatheticScreen.class.getDeclaredMethod(name,double.class);f.setAccessible(true);return (int)f.invoke(screen,value);}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.sympatheticGraphSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(!started||mc.player==null||mc.level==null||mc.getOverlay()!=null)return;check(System.nanoTime()<deadline,"Client timeout stage"+stage);if(++frames<30)return;frames=0;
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
                var before=new ArrayList<double[]>();for(int i=0;i<graph.nodes().size();i++)before.add(data.position(i).clone());
                var at=data.position(iron);int x=coordinate(screen,"sx",at[0]),y=coordinate(screen,"sy",at[1]);double zoom=scalar(screen,"zoom");
                screen.mouseClicked(x,y,0);screen.mouseDragged(x+30,y+15,0,30,15);screen.mouseReleased(x+30,y+15,0);
                for(var e:graph.links())if(e.resource()==shared)check(Math.abs(data.position(e.storage())[0]-before.get(e.storage())[0]-30/zoom)<.001,"Dragging item moves both disks and barrel");
                int store=graph.links().stream().filter(e->e.resource()==shared).findFirst().orElseThrow().storage();at=data.position(store);x=coordinate(screen,"sx",at[0]);y=coordinate(screen,"sy",at[1]);var old=data.position(iron).clone();
                screen.mouseClicked(x,y,0);screen.mouseDragged(x-12,y+6,0,-12,6);screen.mouseReleased(x-12,y+6,0);check(Math.abs(data.position(iron)[0]-old[0]+12/zoom)<.001,"Dragging storage moves shared item");
                double oldPan=scalar(screen,"panX");screen.mouseClicked(8,62,0);screen.mouseDragged(28,72,0,20,10);screen.mouseReleased(28,72,0);check(scalar(screen,"panX")==oldPan+20,"Empty canvas pans");
                double oldZoom=scalar(screen,"zoom");screen.mouseScrolled(200,200,0,2);check(scalar(screen,"zoom")>oldZoom,"Wheel zoom works");
                screen.mouseClicked(screen.width-140,20,0);stage++;return;
            }
            if(stage==3){
                var graphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());screen.render(graphics,-20,-20,0);graphics.flush();
                capture("storage-graph");screen.resize(mc,480,300);stage++;return;
            }
            if(stage==4){capture("storage-graph-small");screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                mc.getSingleplayerServer().execute(()->{var drive=(DriveBlockEntity)mc.getSingleplayerServer().overworld().getBlockEntity(BASE.east(2));drive.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);});stage++;return;}
            if(stage==5){if(graph.nodes().stream().filter(StorageGraph.Node::storage).count()!=3)return;
                check(graph.links().stream().filter(e->!graph.nodes().get(e.resource()).storage()&&graph.nodes().get(e.resource()).icon().equals(IRON)).mapToLong(StorageGraph.Link::amount).sum()==138,"Actual disk removal refreshes client graph");
                var receiver=(SympatheticMenu)mc.player.containerMenu;
                var prior=receiver.graph();var stores=new ArrayList<StorageGraph.Node>();
                for(int i=0;i<130;i++)stores.add(new StorageGraph.Node("test"+i,AEItemKey.of(Items.CHEST),"Chest","",true));
                receiver.receive(new SympatheticNetwork.Update(receiver.containerId,100000,130,0,0,0,stores.subList(0,128),List.of(),true,false));
                check(receiver.graph()==prior,"Partial graph page never replaces current complete graph");
                receiver.receive(new SympatheticNetwork.Update(receiver.containerId,99999,130,0,128,0,stores.subList(128,130),List.of(),true,false));
                check(receiver.graph()==prior,"Stale page rejected");
                receiver.receive(new SympatheticNetwork.Update(receiver.containerId,100000,130,0,128,0,stores.subList(128,130),List.of(),true,false));
                check(receiver.graph().nodes().size()==130,"Ordered pages publish as one complete snapshot");
                screen.onClose();check(mc.screen==null,"Close returns to world");Files.writeString(Path.of("result.txt"),"PASS real block/menu/server packets/fullscreen+JEI /3disks+barrel/shared iron / drag both directions linked group / pan zoom / live removal /atomic pages+stale rejection /close\n");done=true;mc.stop();
            }
        }catch(Throwable failure){failure.printStackTrace();Files.writeString(Path.of("result.txt"),"FAIL stage="+stage+" "+failure);done=true;mc.stop();}
    }
}
