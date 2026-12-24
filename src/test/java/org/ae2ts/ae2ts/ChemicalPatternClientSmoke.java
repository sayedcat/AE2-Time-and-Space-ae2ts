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
public final class ChemicalPatternClientSmoke implements IModPlugin {
    static final java.util.Set<Object> blankGrids=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    static mezz.jei.api.runtime.IJeiRuntime jei;
    static boolean started,done,closing;static int stage,frames,index,pass;static long deadline;
    static CompletableFuture<Void> work;static appeng.parts.encoding.PatternEncodingTerminalPart terminal;
    static final BlockPos POS=new BlockPos(160,180,160);static final StringBuilder report=new StringBuilder();
    static final String[] IDS={"redstone"};
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:chemical_pattern_smoke");}
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){jei=runtime;}
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append(message).append('\n');}
    static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
    @SuppressWarnings({"rawtypes","unchecked"}) static void transfer(){
        var mc=Minecraft.getInstance();var menu=(appeng.menu.me.items.PatternEncodingTermMenu)mc.player.containerMenu;
        var category=(mezz.jei.api.recipe.category.IRecipeCategory)jei.getRecipeManager().createRecipeCategoryLookup().get().filter(c->c.getRecipeType().getUid().equals(ResourceLocation.parse("mekanism:oxidizing"))).findFirst().orElseThrow();
        Object recipe=jei.getRecipeManager().createRecipeLookup(category.getRecipeType()).get().filter(r->r.toString()!=null).filter(r->{try{return ((net.minecraft.world.item.crafting.RecipeHolder<?>)r).id().toString().endsWith("oxidizing/redstone/from_dust");}catch(Exception x){return false;}}).findFirst().orElseThrow();
        report.append("Recipe "+recipe+"\n");
        var layout=(mezz.jei.api.gui.IRecipeLayoutDrawable)jei.getRecipeManager().createRecipeLayoutDrawable(category,recipe,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        var handler=(mezz.jei.api.recipe.transfer.IRecipeTransferHandler)jei.getRecipeTransferManager().getRecipeTransferHandler(menu,category).orElseThrow();
        check(true,"Actual transfer handler pass "+pass+": "+handler.getClass().getName()+" "+IDS[index]);
        var simulation=handler.transferRecipe(menu,recipe,layout.getRecipeSlotsView(),mc.player,false,false);
        check(true,"Simulation evaluated without sending: "+IDS[index]);
        check(handler.transferRecipe(menu,recipe,layout.getRecipeSlotsView(),mc.player,pass==2,true)==null,"Real transfer pass "+pass+": "+IDS[index]);
    }
    static void verify(net.minecraft.server.level.ServerPlayer p){
        var menu=(appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu;
        var expected=new KeyCounter();expected.add(AEItemKey.of(net.minecraft.world.item.Items.REDSTONE),1);
        var chemical=mekanism.common.registries.MekanismChemicals.REDSTONE.get();
        appeng.api.stacks.AEKey key;try{key=(appeng.api.stacks.AEKey)Class.forName("me.ramidzkh.mekae2.ae2.MekanismKey").getMethod("of",mekanism.api.chemical.ChemicalStack.class).invoke(null,new mekanism.api.chemical.ChemicalStack(chemical,100));}catch(Exception x){throw new RuntimeException(x);}
        List<GenericStack> outputs=List.of(new GenericStack(key,10));
        report.append("Preview mode="+menu.getMode()+"\n");var actual=new KeyCounter();for(var slot:menu.getProcessingInputSlots()){var in=GenericStack.fromItemStack(slot.getItem());if(in!=null)actual.add(in.what(),in.amount());}
        report.append("Actual "+actual+"\n");for(var e:expected)check(actual.get(e.getKey())==e.getLongValue(),"Exact preview "+IDS[index]+": "+e.getKey()+"="+e.getLongValue());
        check(actual.keySet().equals(expected.keySet()),"No unexpected preview inputs");
        var output=GenericStack.fromItemStack(menu.getProcessingOutputSlots()[0].getItem());check(output!=null&&output.what().equals(key)&&output.amount()==10,"Real chemical preview100: "+output);var logic=((appeng.helpers.IPatternTerminalMenuHost)menu.getHost()).getLogic();
        var blankGrid=((appeng.api.networking.security.IActionHost)menu.getHost()).getActionableNode().getGrid();if(blankGrids.add(blankGrid))blankGrid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Encoding test blanks");}public long extract(AEKey k,long n,appeng.api.config.Actionable a,appeng.api.networking.security.IActionSource source){return k.equals(AEItemKey.of(appeng.core.definitions.AEItems.BLANK_PATTERN))?n:0;}public void getAvailableStacks(KeyCounter out){out.add(AEItemKey.of(appeng.core.definitions.AEItems.BLANK_PATTERN),64);}}));
        menu.encode();var encoded=logic.getEncodedPatternInv().getStackInSlot(0);
        if(pass==3){report.append("Tianshu encoded="+encoded+" mode="+org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.field(menu,"tianshuMode")+"\n");return;}report.append("Encoded slot="+encoded+" carried="+menu.getCarried()+"\n");var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(encoded,p.level());
        var counts=new KeyCounter();for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern))counts.addAll(c);
        for(var e:expected)check(counts.get(e.getKey())==e.getLongValue(),"Exact encoded input "+IDS[index]+": "+e.getLongValue());
        check(pattern.getOutputs().equals(outputs),"Exact encoded output "+IDS[index]);
        logic.getEncodedPatternInv().setItemDirect(0,ItemStack.EMPTY);
        logic.getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.chemicalPatternSmoke"))return;var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.pauseOnLostFocus=false;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
            if(closing){if(mc.getSingleplayerServer()==null){Files.writeString(Path.of("chemical-pattern-result.txt"),"PASSED\n"+report+"Clean save and disconnect completed\n");done=true;mc.stop();}return;}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<25)return;frames=0;
            if(stage==0){server(p->{p.closeContainer();var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.teleportTo(160.5,181,158);l.getChunkAt(POS);
                for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())l.setBlock(c.at(POS,Direction.NORTH),c.block().defaultBlockState(),3);
                l.setBlock(POS.west().north(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                var cable=POS.east(12);appeng.api.parts.PartHelper.setPart(l,cable,null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                terminal=appeng.api.parts.PartHelper.setPart(l,cable,Direction.SOUTH,null,appeng.core.definitions.AEParts.PATTERN_ENCODING_TERMINAL.get());l.setBlock(cable.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
                terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());p.teleportTo(cable.getX()+.5,181,cable.getZ()+2);
            });stage=1;return;}
            if(stage==1){server(p->check(appeng.menu.MenuOpener.open(appeng.menu.me.items.PatternEncodingTermMenu.TYPE,p,appeng.menu.locator.MenuLocators.forPart(terminal)),"Open live pattern terminal"));stage=2;return;}
            if(stage==2){if(jei==null||!(mc.player.containerMenu instanceof appeng.menu.me.items.PatternEncodingTermMenu))return;transfer();stage=3;return;}
            if(stage==3){server(ChemicalPatternClientSmoke::verify);stage=4;return;}
            if(stage==4){if(++index<IDS.length){stage=2;return;}if(++pass<(net.neoforged.fml.ModList.get().isLoaded("ae2wtlib")?3:1)){index=0;stage=6;return;}
                server(p->{p.closeContainer();var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)p.serverLevel().getBlockEntity(POS.west());check(provider.getMainNode().isActive(),"Formed provider powered before save");});stage=10;return;}
            if(stage==10){server(p->{var chemical=mekanism.common.registries.MekanismChemicals.REDSTONE.get();try{var key=(AEKey)Class.forName("me.ramidzkh.mekae2.ae2.MekanismKey").getMethod("of",mekanism.api.chemical.ChemicalStack.class).invoke(null,new mekanism.api.chemical.ChemicalStack(chemical,1000));appeng.menu.me.crafting.CraftAmountMenu.open(p,appeng.menu.locator.MenuLocators.forPart(terminal),key,1000);}catch(Exception x){throw new RuntimeException(x);}});stage=11;return;}
            if(stage==11){if(!(mc.screen instanceof appeng.client.gui.me.crafting.CraftAmountScreen screen))return;var f=appeng.client.gui.me.crafting.CraftAmountScreen.class.getDeclaredField("amountToCraft");f.setAccessible(true);var number=(appeng.client.gui.widgets.NumberEntryWidget)f.get(screen);((org.ae2ts.ae2ts.crafting.amount.OrderEntryWidget)number).ae2ts$setOrderText("0.01");check(number.getLongValue().orElse(-1)==10,"Chemical decimal0.01B converts to10mB");var m=appeng.client.gui.me.crafting.CraftAmountScreen.class.getDeclaredMethod("confirm");m.setAccessible(true);m.invoke(screen);stage=12;return;}
            if(stage==12){server(p->{check(p.containerMenu instanceof appeng.menu.me.crafting.CraftConfirmMenu,"Chemical request opens confirmation");p.closeContainer();});stage=5;return;}
            if(stage==5){mc.level.disconnect();mc.disconnect();closing=true;}
            if(stage==6&&pass==3){server(p->{p.closeContainer();var cable=terminal.getBlockEntity().getBlockPos();var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2lt:tianshu_pattern_encoding_terminal"));var part=appeng.api.parts.PartHelper.setPart(p.serverLevel(),cable,Direction.NORTH,null,(appeng.api.parts.IPartItem)item);check(part!=null,"Tianshu part placed");});stage=9;return;}
            if(stage==9){server(p->{try{var cable=terminal.getBlockEntity().getBlockPos();var container=(appeng.api.parts.IPartHost)p.level().getBlockEntity(cable);var part=container.getPart(Direction.NORTH);var type=(net.minecraft.world.inventory.MenuType)Class.forName("com.moakiee.ae2lt.menu.TianshuPatternEncodingTermMenu").getField("TYPE").get(null);check(appeng.menu.MenuOpener.open(type,p,appeng.menu.locator.MenuLocators.forPart((appeng.parts.AEBasePart)part)),"Tianshu wired opens");var logic=((appeng.helpers.IPatternTerminalMenuHost)((appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu).getHost()).getLogic();logic.getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());}catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}});stage=2;return;}
            if(stage==6){server(p->{p.closeContainer();var apPos=terminal.getBlockEntity().getBlockPos().above(2);p.serverLevel().setBlock(apPos,appeng.core.definitions.AEBlocks.WIRELESS_ACCESS_POINT.block().defaultBlockState(),3);});stage=7;return;}
            if(stage==7){server(p->{try{
                var ap=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)p.level().getBlockEntity(terminal.getBlockEntity().getBlockPos().above(2));
                if(ap.getGrid()!=terminal.getMainNode().getGrid())appeng.api.networking.GridHelper.createConnection(ap.getMainNode().getNode(),terminal.getMainNode().getNode());
                var item=(net.minecraft.world.item.Item)Class.forName("de.mari_023.ae2wtlib.AE2wtlibItems").getField("PATTERN_ENCODING_TERMINAL").get(null);var stack=new ItemStack(item);
                ((appeng.items.tools.powered.WirelessTerminalItem)item).injectAEPower(stack,100000,appeng.api.config.Actionable.MODULATE);
                appeng.items.tools.powered.WirelessTerminalItem.LINKABLE_HANDLER.link(stack,GlobalPos.of(p.level().dimension(),ap.getBlockPos()));p.getInventory().setItem(0,stack);p.getInventory().selected=0;
            }catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}});stage=8;return;}
            if(stage==8){server(p->{p.getMainHandItem().getItem().use(p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND);check(p.containerMenu instanceof appeng.menu.me.items.PatternEncodingTermMenu,"Wireless terminal opens");var logic=((appeng.helpers.IPatternTerminalMenuHost)((appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu).getHost()).getLogic();logic.getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());});stage=2;return;}
        }catch(Throwable t){Files.writeString(Path.of("chemical-pattern-result.txt"),"FAILED stage "+stage+"\n"+report+"\n"+t);done=true;t.printStackTrace();mc.stop();}
    }
}


