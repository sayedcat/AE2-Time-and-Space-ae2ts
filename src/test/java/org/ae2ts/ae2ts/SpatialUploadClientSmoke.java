package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import appeng.api.stacks.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import mezz.jei.api.*;
import org.ae2ts.ae2ts.machine.*;

@JeiPlugin @EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SpatialUploadClientSmoke implements IModPlugin {
    static mezz.jei.api.runtime.IJeiRuntime jei;
    static boolean started,done,closing;static int stage,frames,index,pass;static long deadline;
    static CompletableFuture<Void> work;static appeng.parts.encoding.PatternEncodingTerminalPart terminal;
    static final BlockPos POS=new BlockPos(160,180,160);static final StringBuilder report=new StringBuilder();
    static final String[] IDS={"crafting","stonecutting","smithing"};
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:spatial_upload_smoke");}
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){jei=runtime;}
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append(message).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    static org.ae2ts.ae2ts.block.AccessPortBlockEntity port;
    static org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity destination;
    static ItemStack pattern(net.minecraft.server.level.ServerPlayer p){
        var rm=p.level().getRecipeManager();
        if(index==0){var in=new ItemStack[9];Arrays.fill(in,ItemStack.EMPTY);in[0]=new ItemStack(net.minecraft.world.item.Items.GOLD_BLOCK);
            return appeng.api.crafting.PatternDetailsHelper.encodeCraftingPattern((net.minecraft.world.item.crafting.RecipeHolder)(Object)rm.byKey(ResourceLocation.parse("minecraft:gold_ingot_from_gold_block")).orElseThrow(),in,new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT,9),false,false);}
        if(index==1)return appeng.api.crafting.PatternDetailsHelper.encodeStonecuttingPattern((net.minecraft.world.item.crafting.RecipeHolder)(Object)rm.byKey(ResourceLocation.parse("minecraft:stone_bricks_from_stone_stonecutting")).orElseThrow(),AEItemKey.of(net.minecraft.world.item.Items.STONE),AEItemKey.of(net.minecraft.world.item.Items.STONE_BRICKS),false);
        return appeng.api.crafting.PatternDetailsHelper.encodeSmithingTablePattern((net.minecraft.world.item.crafting.RecipeHolder)(Object)rm.byKey(ResourceLocation.parse("minecraft:netherite_sword_smithing")).orElseThrow(),AEItemKey.of(net.minecraft.world.item.Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),AEItemKey.of(net.minecraft.world.item.Items.DIAMOND_SWORD),AEItemKey.of(net.minecraft.world.item.Items.NETHERITE_INGOT),AEItemKey.of(net.minecraft.world.item.Items.NETHERITE_SWORD),false);
    }
    static void verify(net.minecraft.server.level.ServerPlayer p){try{
        var menu=(appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu;
        check(menu.getHost().getLinkStatus().connected(),"Connected terminal "+pass+" "+menu.getClass().getName());
        check(menu.getGridNode().getGrid()==port.mainNode().getGrid()&&port.spatial().online(),"Actual formed online array on terminal grid");
        var group=org.ae2ts.ae2ts.spatial.SpatialPatternGroup.find(destination);for(var m:group.modules())m.patterns.clear();
        var source=((appeng.helpers.IPatternTerminalMenuHost)menu.getHost()).getLogic().getEncodedPatternInv();var encoded=pattern(p);source.setItemDirect(0,encoded.copy());
        if(pass<2){var cls=Class.forName("com.extendedae_plus.util.uploadPattern.ProviderUploadUtil");var preferences=Class.forName("com.extendedae_plus.api.upload.UploadPreferences");
            check((boolean)cls.getMethod("uploadFromEncodingMenuByPriority",net.minecraft.server.level.ServerPlayer.class,appeng.menu.me.items.PatternEncodingTermMenu.class,preferences).invoke(null,p,menu,preferences.getMethod("defaults").invoke(null)),"EAEP accepted "+IDS[index]);
        }else{var method=Class.forName("com.moakiee.ae2lt.menu.TianshuPatternEncodingTermMenu").getDeclaredMethod("uploadCraftingPatternServer",net.minecraft.server.level.ServerPlayer.class,ItemStack.class);method.setAccessible(true);method.invoke(menu,p,source.getStackInSlot(0));}
        check(source.getStackInSlot(0).isEmpty(),"Source consumed exactly once pass "+pass+" "+IDS[index]);
        int count=0;for(var m:group.modules())for(int i=0;i<m.patterns.size();i++){var stack=m.patterns.getStackInSlot(i);if(!stack.isEmpty()){check(ItemStack.isSameItemSameComponents(stack,encoded),"Exact encoded data preserved");count+=stack.getCount();}}
        check(count==1,"Exactly one real array pattern pass "+pass+" "+IDS[index]);
        if(pass>=2){org.ae2ts.ae2ts.crafting.MachineReflection.call(menu,"undoLastUpload");check(ItemStack.matches(source.getStackInSlot(0),encoded),"Tianshu original undo restores exact source");source.setItemDirect(0,ItemStack.EMPTY);}
        for(var m:group.modules())m.patterns.clear();
        var processing=appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(net.minecraft.world.item.Items.IRON_ORE),1)),List.of(new GenericStack(AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT),1)));
        check(org.ae2ts.ae2ts.spatial.SpatialPatternUpload.find(p,menu.getGridNode().getGrid(),processing)==null,"Processing pattern excluded");
        for(var m:group.modules())for(int i=0;i<m.patterns.size();i++)m.patterns.setItemDirect(i,encoded.copy());
        source.setItemDirect(0,encoded.copy());check(!org.ae2ts.ae2ts.spatial.SpatialPatternUpload.fromMenu(p,menu)&&ItemStack.matches(source.getStackInSlot(0),encoded),"Full array preserves source for original fallback");
        for(var m:group.modules())m.patterns.clear();
        var cell=org.ae2ts.ae2ts.spatial.SpatialStructure.cells().getFirst();var damaged=port.getBlockPos().offset(cell.offset());p.serverLevel().removeBlock(damaged,false);port.spatial().refresh();
        check(!org.ae2ts.ae2ts.spatial.SpatialPatternUpload.fromMenu(p,menu)&&ItemStack.matches(source.getStackInSlot(0),encoded),"Broken array preserves source");p.serverLevel().setBlock(damaged,cell.block().defaultBlockState(),3);var recheck=org.ae2ts.ae2ts.spatial.SpatialCraftingEngine.class.getDeclaredField("nextCheck");recheck.setAccessible(true);recheck.setLong(port.spatial(),0);port.spatial().refresh();source.setItemDirect(0,ItemStack.EMPTY);
        var matrix=Class.forName("com.extendedae_plus.util.uploadPattern.MatrixUploadUtil");check((boolean)matrix.getMethod("uploadPatternToMatrix",net.minecraft.server.level.ServerPlayer.class,ItemStack.class,appeng.api.networking.IGrid.class).invoke(null,p,encoded.copy(),menu.getGridNode().getGrid()),"EAEP direct matrix upload prioritizes array");

        
    }catch(ReflectiveOperationException e){throw new RuntimeException(e);}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.spatialUploadSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("spatial-upload-result.txt"),"PASSED\n"+report+"Clean save and disconnect completed\n");done=true;mc.stop();}return;}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<25)return;frames=0;
            if(stage==0){server(p->{p.closeContainer();var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.teleportTo(160.5,181,158);l.getChunkAt(POS);
                var origin=POS.offset(0,0,45);for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)l.getChunkAt(origin.offset(x*16,0,z*16));
                l.setBlock(origin,org.ae2ts.ae2ts.block.AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
                for(var c:org.ae2ts.ae2ts.spatial.SpatialStructure.cells())l.setBlock(origin.offset(c.offset()),c.block().defaultBlockState(),2);
                for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)if(x!=0||y!=0||z!=0){var block=org.ae2ts.ae2ts.spatial.SpatialCapacity.face(x,y,z)?org.ae2ts.ae2ts.block.ProgressiveSpatialCoreRegistration.BLOCK.get():org.ae2ts.ae2ts.block.AeUnitRegistration.SPACETIME_PATTERN.block().get();l.setBlock(origin.offset(x,y,z),block.defaultBlockState(),3);}
                port=(org.ae2ts.ae2ts.block.AccessPortBlockEntity)l.getBlockEntity(origin);destination=(org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity)l.getBlockEntity(origin.offset(1,1,1));
                var cable=POS.east(12);appeng.api.parts.PartHelper.setPart(l,cable,null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                terminal=appeng.api.parts.PartHelper.setPart(l,cable,Direction.SOUTH,null,appeng.core.definitions.AEParts.PATTERN_ENCODING_TERMINAL.get());l.setBlock(cable.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());p.teleportTo(cable.getX()+.5,181,cable.getZ()+2);
            });stage=1;return;}
            if(stage==1){server(p->{if(port.mainNode().getGrid()!=terminal.getMainNode().getGrid())appeng.api.networking.GridHelper.createConnection(port.mainNode().getNode(),terminal.getMainNode().getNode());port.spatial().refresh();check(appeng.menu.MenuOpener.open(appeng.menu.me.items.PatternEncodingTermMenu.TYPE,p,appeng.menu.locator.MenuLocators.forPart(terminal)),"Open live pattern terminal");});stage=2;return;}
            if(stage==2){if(jei==null||!(mc.player.containerMenu instanceof appeng.menu.me.items.PatternEncodingTermMenu))return;stage=3;return;}
            if(stage==3){server(SpatialUploadClientSmoke::verify);stage=4;return;}
            if(stage==4){if(++index<IDS.length){stage=2;return;}if(++pass<4){index=0;stage=6;return;}
                server(p->p.closeContainer());stage=5;return;}
            if(stage==5){mc.level.disconnect();mc.disconnect();closing=true;}
            if(stage==6&&pass==2){server(p->{p.closeContainer();var cable=terminal.getBlockEntity().getBlockPos();var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2lt:tianshu_pattern_encoding_terminal"));var part=appeng.api.parts.PartHelper.setPart(p.serverLevel(),cable,Direction.NORTH,null,(appeng.api.parts.IPartItem)item);check(part!=null,"Tianshu part placed");});stage=9;return;}
            if(stage==9){server(p->{try{var cable=terminal.getBlockEntity().getBlockPos();var container=(appeng.api.parts.IPartHost)p.level().getBlockEntity(cable);var part=container.getPart(Direction.NORTH);var type=(net.minecraft.world.inventory.MenuType)Class.forName("com.moakiee.ae2lt.menu.TianshuPatternEncodingTermMenu").getField("TYPE").get(null);check(appeng.menu.MenuOpener.open(type,p,appeng.menu.locator.MenuLocators.forPart((appeng.parts.AEBasePart)part)),"Tianshu wired opens");}catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}});stage=2;return;}
            if(stage==6){server(p->{p.closeContainer();var apPos=terminal.getBlockEntity().getBlockPos().above(2);p.serverLevel().setBlock(apPos,appeng.core.definitions.AEBlocks.WIRELESS_ACCESS_POINT.block().defaultBlockState(),3);});stage=7;return;}
            if(stage==7){server(p->{try{
                var ap=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)p.level().getBlockEntity(terminal.getBlockEntity().getBlockPos().above(2));
                if(ap.getGrid()!=terminal.getMainNode().getGrid())appeng.api.networking.GridHelper.createConnection(ap.getMainNode().getNode(),terminal.getMainNode().getNode());
                var item=pass==3?net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2lt:wireless_tianshu_pattern_encoding_terminal")):(net.minecraft.world.item.Item)Class.forName("de.mari_023.ae2wtlib.AE2wtlibItems").getField("PATTERN_ENCODING_TERMINAL").get(null);var stack=new ItemStack(item);
                ((appeng.items.tools.powered.WirelessTerminalItem)item).injectAEPower(stack,100000,appeng.api.config.Actionable.MODULATE);
                appeng.items.tools.powered.WirelessTerminalItem.LINKABLE_HANDLER.link(stack,GlobalPos.of(p.level().dimension(),ap.getBlockPos()));p.getInventory().setItem(0,stack);p.getInventory().selected=0;
            }catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}});stage=8;return;}
            if(stage==8){server(p->{p.getMainHandItem().getItem().use(p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND);check(p.containerMenu instanceof appeng.menu.me.items.PatternEncodingTermMenu,"Wireless terminal opens");var logic=((appeng.helpers.IPatternTerminalMenuHost)((appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu).getHost()).getLogic();logic.getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());});stage=2;return;}
        }catch(Throwable t){Files.writeString(Path.of("spatial-upload-result.txt"),"FAILED stage "+stage+"\n"+report+"\n"+t);done=true;t.printStackTrace();mc.stop();}
    }
}
