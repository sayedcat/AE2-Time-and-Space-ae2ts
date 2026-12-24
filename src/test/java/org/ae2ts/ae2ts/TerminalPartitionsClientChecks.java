package org.ae2ts.ae2ts;

import appeng.api.stacks.*;
import appeng.client.gui.me.common.*;
import appeng.menu.me.common.GridInventoryEntry;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.ae2ts.ae2ts.terminal.*;
import org.ae2ts.ae2ts.integration.jei.TerminalPartitionsJeiPlugin;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import java.util.function.BiConsumer;

/** Runs after the 1009-variant real terminal checks in a dedicated copied world. */
public final class TerminalPartitionsClientChecks {
    private static int step;
    private static String tools,ingots;
    private static TerminalPartitionPanel panel;
    private static Object menu;
    private static int entries;
    private static ItemStack carried;
    private static boolean dragStarted;
    private static String draggedItem;
    private static ItemStack savedDragInventory;
    private static int[] dragBackground,secondDragBackground;
    private static int dragX,dragY,secondDragX,secondDragY;
    private static int sourceX,sourceY;
    private static int[] sourceIdle;
    private static BiConsumer<Boolean,String> check;
    private static void ok(boolean value,String text){check.accept(value,text);}
    private static void click(MEStorageScreen<?> screen,int x,int y){
        var b=panel.bounds();double scale=b.getWidth()/(double)TerminalPartitionPanel.W;
        var event=new ScreenEvent.MouseButtonPressed.Pre(screen,b.getX()+x*scale,b.getY()+y*scale,0);NeoForge.EVENT_BUS.post(event);ok(event.isCanceled(),"Partition editor consumes real pre-click event");
        NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonReleased.Pre(screen,b.getX()+x*scale,b.getY()+y*scale,0));
    }
    private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}}
    public static boolean run(MEStorageScreen<?> screen,Repo repo,BiConsumer<Boolean,String> assertion)throws Exception {
        check=assertion;var prefs=TerminalPartitionClient.preferences(screen);var mc=Minecraft.getInstance();
        if(step==0){
            ok(screen.getMenu().getLocator()!=null,"Actual AE network-opened client menu retains its terminal locator");
            prefs.reset();entries=repo.getAllEntries().size();menu=screen.getMenu();carried=screen.getMenu().getCarried().copy();
            var button=screen.children().stream().filter(w->w instanceof appeng.client.gui.widgets.IconButton b&&b.getTooltipMessage().stream().anyMatch(t->t.getString().contains("Partitions")||t.getString().contains("分区抉择"))).findFirst().orElseThrow();
            var b=(net.minecraft.client.gui.components.Button)button;screen.mouseClicked(b.getX()+3,b.getY()+3,0);
            var search=((org.ae2ts.ae2ts.mixin.TerminalPartitionToolbarAccessor)screen).ae2ts$searchField();
            ok(b.getX()+b.getWidth()<search.getX()&&Math.abs(b.getY()-search.getY())<4&&b.getWidth()==16,"Larger partition settings sits left of search field");
            panel=TerminalPartitionClient.panel(screen);ok(panel!=null&&panel.open,"Real terminal toolbar opens partition editor");
            ok(!panel.inside()&&appeng.integration.modules.itemlists.DropTargets.getTargets(screen).isEmpty(),"Editor opens at all-partitions overview without collection targets");
            var bounds=panel.bounds();ok(bounds.getX()>=screen.width/5&&bounds.getX()+bounds.getWidth()<=screen.width-screen.width/5,"Compact centered editor preserves both JEI side columns");
            ok(mc.screen==screen&&mc.player.containerMenu==menu,"Embedded editor keeps original terminal screen and menu alive");step++;return false;
        }
        if(step==1){
            var field=panel.children().stream().filter(w->w instanceof EditBox).map(w->(EditBox)w).findFirst().orElseThrow();
            field.setValue("Tools");click(screen,30,244);tools=prefs.zones().getFirst().id;
            field.setValue("Ingots");click(screen,30,244);ingots=prefs.zones().getLast().id;
            ok(prefs.zones().size()==2,"Create two named partitions through actual editor buttons");
            step=5;return false;
        }
        if(step==5){
            capture("terminal-partitions-overview.png");
            click(screen,30,68);ok(!panel.inside(),"Single click only selects partition");
            click(screen,30,68);ok(panel.inside()&&ingots.equals(panel.selected()),"Double click enters selected partition");
            // Real JEI typed-ingredient handler, target bounds and accept callback, with no inventory insertion.
            final IGhostIngredientHandler[] ghost={null};
            var registration=(IGuiHandlerRegistration)Proxy.newProxyInstance(IGuiHandlerRegistration.class.getClassLoader(),new Class[]{IGuiHandlerRegistration.class},(p,m,args)->{if(m.getName().equals("addGhostIngredientHandler"))ghost[0]=(IGhostIngredientHandler)args[1];return null;});
            new TerminalPartitionsJeiPlugin().registerGuiHandlers(registration);
            var typed=(ITypedIngredient<ItemStack>)Proxy.newProxyInstance(ITypedIngredient.class.getClassLoader(),new Class[]{ITypedIngredient.class},(p,m,args)->switch(m.getName()){case "getItemStack"->Optional.of(new ItemStack(Items.IRON_INGOT));case "getIngredient"->new ItemStack(Items.IRON_INGOT);default->null;});
            var targets=ghost[0].getTargetsTyped(screen,typed,true);
            ok(!ghost[0].shouldHighlightTargets(),"JEI marking target does not request available-slot highlighting");
            ok(targets.size()==1&&((IGhostIngredientHandler.Target)targets.getFirst()).getArea().getWidth()<20,"JEI exposes exactly one single-slot collection target");
            var runtime=Class.forName("mezz.jei.common.Internal").getMethod("getJeiRuntime").invoke(null);
            var helper=((mezz.jei.api.runtime.IJeiRuntime)runtime).getScreenHelper();
            var realRuntime=(mezz.jei.api.runtime.IJeiRuntime)runtime;
            realRuntime.getBookmarkManager().add(realRuntime.getIngredientManager().createTypedIngredient(new ItemStack(Items.DIAMOND)).orElseThrow());
            var handlers=helper.getGhostIngredientHandlers(screen);
            ok(handlers.size()==1&&((IGhostIngredientHandler)handlers.getFirst()).getTargetsTyped(screen,typed,true).size()==1,"Actual JEI runtime isolates single collection slot from covered AE integration slots");
            ok(helper.getGuiProperties(screen).orElseThrow().guiRight()==panel.bounds().getX()+panel.bounds().getWidth(),"JEI lays out its ingredient column beside actual editor bounds");
            ((IGhostIngredientHandler.Target)targets.getFirst()).accept(new ItemStack(Items.IRON_INGOT));
            ok(prefs.favorites().contains("minecraft:iron_ingot"),"JEI target adds favorite without owning item");
            ok(prefs.find(ingots).items.contains("minecraft:iron_ingot"),"JEI target assigns chosen partition");
            panel.acceptFavorite(new ItemStack(Items.IRON_INGOT));
            ok(prefs.find(ingots).items.size()==1,"Repeated single-slot collection adds item type only once");
            click(screen,18,87);ok(!prefs.find(ingots).items.contains("minecraft:iron_ingot"),"Left click on collected icon removes it from this partition");
            var original=screen.getMenu().getCarried().copy();var manual=new ItemStack(Items.GOLD_INGOT,12);screen.getMenu().setCarried(manual);
            click(screen,19,49);
            ok(prefs.find(ingots).items.contains("minecraft:gold_ingot")&&screen.getMenu().getCarried().getCount()==12,"Manual single-slot collection preserves held stack and quantity");
            screen.getMenu().setCarried(original);prefs.assign("minecraft:gold_ingot",TerminalPartitions.OTHER);
            var inventory=mc.player.getInventory();var saved=inventory.getItem(9).copy();inventory.setItem(9,new ItemStack(Items.GOLD_INGOT,12));
            click(screen,65,234);
            ok(!prefs.find(ingots).items.contains("minecraft:gold_ingot"),"Picking inventory ghost does not immediately favorite item");
            var bounds=panel.bounds();double scale=bounds.getWidth()/(double)TerminalPartitionPanel.W;
            double dx=bounds.getX()+19*scale,dy=bounds.getY()+49*scale;
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseDragged.Pre(screen,dx,dy,0,-46*scale,-185*scale));
            ok(!prefs.find(ingots).items.contains("minecraft:gold_ingot"),"Dragging over marking slot waits for release before assigning");
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonReleased.Pre(screen,dx,dy,0));
            ok(prefs.find(ingots).items.contains("minecraft:gold_ingot")&&inventory.getItem(9).getCount()==12&&screen.getMenu().getCarried().isEmpty(),"Workbench-style ghost drag into collection slot preserves inventory and real cursor");
            prefs.assign("minecraft:gold_ingot",TerminalPartitions.OTHER);
            click(screen,65,234);
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonPressed.Pre(screen,dx,dy,0));
            ok(!prefs.find(ingots).items.contains("minecraft:gold_ingot"),"Pick-then-place waits for mouse release instead of marking on press");
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonReleased.Pre(screen,dx,dy,0));
            ok(prefs.find(ingots).items.contains("minecraft:gold_ingot")&&inventory.getItem(9).getCount()==12,"Workbench-style pick then place also copies item filter without consuming it");
            prefs.assign("minecraft:gold_ingot",TerminalPartitions.OTHER);
            click(screen,65,234);
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseDragged.Pre(screen,dx+80,dy+20,0,80,20));
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonReleased.Pre(screen,dx+80,dy+20,0));
            click(screen,19,49);
            ok(!prefs.find(ingots).items.contains("minecraft:gold_ingot")&&inventory.getItem(9).getCount()==12,"Releasing outside cancels virtual drag and preserves original stack");
            click(screen,65,234);panel.key(256,0,0);click(screen,19,49);
            ok(panel.inside()&&!prefs.find(ingots).items.contains("minecraft:gold_ingot"),"Escape cancels cursor marker while keeping partition editor open");
            inventory.setItem(9,saved);prefs.assign("minecraft:gold_ingot",TerminalPartitions.OTHER);
            panel.acceptFavorite(new ItemStack(Items.IRON_INGOT));
            panel.key(256,0,0);ok(panel.open&&!panel.inside(),"Escape returns from partition to overview");
            click(screen,30,50);click(screen,30,50);
            panel.acceptFavorite(new ItemStack(Items.WOODEN_SWORD));
            panel.acceptFavorite(new ItemStack(Items.NETHERITE_SWORD));
            prefs.assign("minecraft:wooden_sword",tools);prefs.assign("minecraft:netherite_sword",tools);
            ok(!appeng.integration.modules.itemlists.DropTargets.getTargets(screen).isEmpty(),"Native AE ghost targets switch to editor without exposing underlying fake slots");
            ((GroupedTerminalRepo)repo).ae2ts$refreshPartitions();
            savedDragInventory=inventory.getItem(9).copy();inventory.setItem(9,new ItemStack(Items.GOLD_INGOT,12));
            click(screen,65,234);
            step=6;return false;
        }
        if(step==2){
            if(!dragStarted){
                dragStarted=true;
                var runtime=(mezz.jei.api.runtime.IJeiRuntime)Class.forName("mezz.jei.common.Internal").getMethod("getJeiRuntime").invoke(null);
                var overlay=runtime.getIngredientListOverlay();
                var bookmarks=runtime.getBookmarkOverlay();var bookmarkMethod=bookmarks.getClass().getMethod("getIngredientUnderMouse",double.class,double.class);
                boolean bookmarkVisible=false;
                for(int bx=4;bx<panel.bounds().getX()&&!bookmarkVisible;bx+=8)for(int by=30;by<screen.height-24;by+=8){
                    try(var stream=(java.util.stream.Stream<?>)bookmarkMethod.invoke(bookmarks,(double)bx,(double)by)){if(stream.findAny().isPresent()){bookmarkVisible=true;break;}}
                }
                ok(bookmarkVisible,"Actual JEI left bookmark remains visible beside compact editor");
                var method=overlay.getClass().getMethod("getIngredientUnderMouse",double.class,double.class);
                for(int x=panel.bounds().getX()+panel.bounds().getWidth()+8;x<screen.width-8;x+=8){
                    for(int y=45;y<screen.height-28;y+=8){
                        Object found;
                        try(var stream=(java.util.stream.Stream<?>)method.invoke(overlay,(double)x,(double)y)){found=stream.findFirst().orElse(null);}
                        if(found==null)continue;
                        var typed=(ITypedIngredient<?>)found.getClass().getMethod("getTypedIngredient").invoke(found);
                        var stack=typed.getItemStack();if(stack.isEmpty())continue;
                        draggedItem=TerminalPartitions.itemId(stack.get().getItem());prefs.unfavorite(draggedItem);
                        var bounds=panel.bounds();
                        dragX=bounds.getX()+bounds.getWidth()/2;dragY=bounds.getY()+bounds.getHeight()/2;
                        secondDragX=dragX+40;secondDragY=dragY+30;
                        sourceX=x;sourceY=y;moveCursor(screen,20,screen.height-15);
                        step=9;return false;
                    }
                }
                throw new AssertionError("JEI has no usable ingredient beside editor");
            }
            capture("terminal-partitions-editor.png");
            var slot=screen.getMenu().slots.stream().filter(s->s instanceof RepoSlot r&&r.getEntry()!=null).findFirst().orElseThrow();
            var graphics=new GuiGraphics(mc,mc.renderBuffers().bufferSource());
            screen.render(graphics,screen.getGuiLeft()+slot.x+4,screen.getGuiTop()+slot.y+4,0);graphics.flush();
            ok(screen.getSlotUnderMouse()==null&&screen.getStackUnderMouse(screen.getGuiLeft()+slot.x+4,screen.getGuiTop()+slot.y+4)==null,"Editor blocks covered terminal hovered slot and ingredient lookup");
            var event=new ScreenEvent.KeyPressed.Pre(screen,256,0,0);NeoForge.EVENT_BUS.post(event);
            ok(event.isCanceled()&&panel.open&&!panel.inside(),"Escape from details returns to overview without closing terminal");
            event=new ScreenEvent.KeyPressed.Pre(screen,256,0,0);NeoForge.EVENT_BUS.post(event);
            ok(event.isCanceled()&&!panel.open&&mc.player.containerMenu==menu,"Escape closes only editor and preserves server menu");
            ok(repo.get(0) instanceof TerminalGroups.Section s&&s.id.equals(tools),"First partition starts at first network row");
            ok(java.util.stream.IntStream.range(0,repo.size()).mapToObj(repo::get).noneMatch(e->e instanceof TerminalGroups.Section s&&s.id.equals(TerminalPartitions.OTHER)),"Unassigned items have no synthetic title");
            ok(TerminalPartitionClient.titleWidth((TerminalGroups.Section)repo.get(0),repo.getRowSize())<repo.getRowSize()*18/2,"Short partition title background follows text width");
            ok(repo.get(repo.getRowSize()) instanceof TerminalGroups.Header,"Partition contents start on following row and retain NBT folding");
            long real=repo.getAllEntries().size();var first=repo.get(0);((GroupedTerminalRepo)repo).ae2ts$toggleGroup(first);
            ok(repo.get(0) instanceof TerminalGroups.Section s&&s.collapsed,"Partition title toggles collapsed state");
            ok(repo.getAllEntries().size()==real,"Collapsing never changes real inventory entries");
            ok(repo.get(repo.getRowSize()) instanceof TerminalGroups.Section s&&s.id.equals(ingots),"Collapsed partition hides all contents and preserves next full-row header");
            prefs.move(ingots,-1);((GroupedTerminalRepo)repo).ae2ts$refreshPartitions();
            ok(repo.get(0) instanceof TerminalGroups.Section s&&s.id.equals(ingots),"Partition order changes displayed top-to-bottom order");
            var restored=TerminalPartitionClient.preferences(screen);
            ok(restored.zones().getFirst().id.equals(ingots)&&restored.collapsed(tools)&&restored.favorites().contains("minecraft:iron_ingot"),"Names, order, favorites and collapse state survive disk reload");
            ok(repo.getAllEntries().size()==entries&&ItemStack.isSameItemSameComponents(carried,screen.getMenu().getCarried()),"Editor and JEI favorites preserve actual stock and cursor NBT");
            // A compact terminal must keep all editor bounds and input transforms on-screen.
            screen.resize(mc,280,230);TerminalPartitionClient.open(screen);panel=TerminalPartitionClient.panel(screen);
            var bounds=panel.bounds();ok(bounds.getX()>=0&&bounds.getY()>=0&&bounds.getX()+bounds.getWidth()<=280&&bounds.getY()+bounds.getHeight()<=230,"Compact-screen editor scales entirely within window");
            panel.onClose();screen.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            step++;return false;
        }
        if(step==3){
            capture("terminal-partitions-sections.png");
            var title=screen.getMenu().slots.stream().filter(s->s instanceof RepoSlot r&&r.getEntry() instanceof TerminalGroups.Section).findFirst().orElseThrow();
            var graphics=new GuiGraphics(mc,mc.renderBuffers().bufferSource());int tx=screen.getGuiLeft()+title.x+22,ty=screen.getGuiTop()+title.y+5;
            screen.render(graphics,tx,ty,0);graphics.flush();
            ok(screen.getStackUnderMouse(tx,ty)==null,"Partition title and padded cells never expose placeholder ingredient");
            capture("terminal-partitions-title-hover.png");
            freezeChecks();
            compatibilityChecks(screen);
            isolationChecks(screen,repo);
            prefs.reset();((GroupedTerminalRepo)repo).ae2ts$refreshPartitions();ok(!(repo.get(0) instanceof TerminalGroups.Section),"Removing all partitions restores ordinary terminal layout");
            step++;return true;
        }
        if(step==4){
            ok(!prefs.find(tools).items.contains(draggedItem),"Actual JEI drag has not marked item before release");
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseDragged.Pre(screen,dragX,dragY,0,1,1));
            moveCursor(screen,dragX,dragY);step=11;return false;
        }
        if(step==9){
            sourceIdle=pixels(sourceX,sourceY,6);
            dragBackground=pixels(dragX,dragY,8);secondDragBackground=pixels(secondDragX,secondDragY,8);
            moveCursor(screen,sourceX,sourceY);step=10;return false;
        }
        if(step==10){
            capture("terminal-partitions-jei-hover.png");
            ok(!Arrays.equals(sourceIdle,pixels(sourceX,sourceY,6)),"Native JEI item under mouse visibly highlights beside editor");
            var press=new ScreenEvent.MouseButtonPressed.Pre(screen,sourceX,sourceY,0);NeoForge.EVENT_BUS.post(press);
            ok(press.isCanceled(),"Real JEI ingredient mouse press starts drag beside partition editor");
            step=4;return false;
        }
        if(step==11){
            capture("terminal-partitions-jei-drag-first.png");
            ok(!Arrays.equals(dragBackground,pixels(dragX,dragY,8)),"Native JEI dragged icon is visible above partition panel");
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseDragged.Pre(screen,secondDragX,secondDragY,0,40,30));
            moveCursor(screen,secondDragX,secondDragY);step=12;return false;
        }
        if(step==12){
            capture("terminal-partitions-jei-drag-second.png");
            ok(!Arrays.equals(secondDragBackground,pixels(secondDragX,secondDragY,8))&&Arrays.equals(dragBackground,pixels(dragX,dragY,8)),"Native JEI icon follows mouse and leaves previous position clear");
            var area=panel.favoriteDrop();
            var release=new ScreenEvent.MouseButtonReleased.Pre(screen,area.getX()+area.getWidth()/2.,area.getY()+area.getHeight()/2.,0);NeoForge.EVENT_BUS.post(release);
            ok(release.isCanceled()&&prefs.find(tools).items.contains(draggedItem),"Actual JEI drag into single slot assigns favorite to current partition");
            ok(panel.selected().equals(tools),"Single-slot collection stays inside same partition");
            step=13;return false;
        }
        if(step==13){
            ok(Arrays.equals(secondDragBackground,pixels(secondDragX,secondDragY,8)),"Native JEI dragged icon clears on release");
            step=2;return false;
        }
        if(step==6){
            mc.getMainRenderTarget().bindWrite(true);
            var bounds=panel.bounds();double scale=bounds.getWidth()/(double)TerminalPartitionPanel.W;
            var graphics=new GuiGraphics(mc,mc.renderBuffers().bufferSource());
            panel.render(graphics,(int)(bounds.getX()+100*scale),(int)(bounds.getY()+55*scale),0);graphics.flush();
            capture("terminal-partitions-inventory-drag.png");
            int idle=slotCorner(screen);
            panel.render(graphics,(int)(bounds.getX()+28*scale),(int)(bounds.getY()+58*scale),0);graphics.flush();
            ok(slotCorner(screen)==idle,"Available marking slot keeps identical background during drag hover");
            var area=panel.favoriteDrop();
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseDragged.Pre(screen,area.getX()+area.getWidth()/2.,area.getY()+area.getHeight()/2.,0,1,1));
            NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonReleased.Pre(screen,area.getX()+area.getWidth()/2.,area.getY()+area.getHeight()/2.,0));
            mc.player.getInventory().setItem(9,savedDragInventory);prefs.assign("minecraft:gold_ingot",TerminalPartitions.OTHER);
            step=2;return false;
        }
        return true;
    }
    private static void moveCursor(MEStorageScreen<?> screen,int x,int y)throws Exception{
        var mc=Minecraft.getInstance();
        var move=net.minecraft.client.MouseHandler.class.getDeclaredMethod("onMove",long.class,double.class,double.class);move.setAccessible(true);
        move.invoke(mc.mouseHandler,mc.getWindow().getWindow(),x*(double)mc.getWindow().getScreenWidth()/screen.width,y*(double)mc.getWindow().getScreenHeight()/screen.height);
    }
    private static int[] pixels(int x,int y,int radius){
        var mc=Minecraft.getInstance();
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            double ratio=mc.getMainRenderTarget().width/(double)mc.screen.width;
            int cx=(int)(x*ratio),cy=(int)(y*ratio),r=(int)(radius*ratio);
            int[] result=new int[r*r*4];int i=0;
            for(int yy=cy-r;yy<cy+r;yy++)for(int xx=cx-r;xx<cx+r;xx++)result[i++]=image.getPixelRGBA(xx,yy);
            return result;
        }
    }
    private static int slotCorner(MEStorageScreen<?> screen){
        var mc=Minecraft.getInstance();var area=panel.favoriteDrop();
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            double ratio=mc.getMainRenderTarget().width/(double)screen.width;
            return image.getPixelRGBA((int)((area.getX()+2)*ratio),(int)((area.getY()+2)*ratio));
        }
    }
    private static void freezeChecks(){
        var repo=new Repo(()->0,new appeng.client.gui.widgets.ISortSource(){
            public appeng.api.config.SortOrder getSortBy(){return appeng.api.config.SortOrder.NAME;}
            public appeng.api.config.SortDir getSortDir(){return appeng.api.config.SortDir.ASCENDING;}
            public appeng.api.config.ViewItems getSortDisplay(){return appeng.api.config.ViewItems.ALL;}
            public Set<AEKeyType> getSortKeyTypes(){return Set.of(AEKeyType.items());}
        });
        repo.handleUpdate(true,List.of(new GridInventoryEntry(500,AEItemKey.of(Items.IRON_INGOT),4,0,false)));
        int index=java.util.stream.IntStream.range(0,repo.size()).filter(i->repo.get(i)!=null&&repo.get(i).getSerial()==500).findFirst().orElseThrow();
        repo.setPaused(true);repo.handleUpdate(false,List.of(new GridInventoryEntry(501,AEItemKey.of(Items.APPLE),1,0,false)));
        ok(repo.get(index).getSerial()==500,"Shift freezes existing partition slots while new types arrive");
        repo.handleUpdate(false,List.of(new GridInventoryEntry(500,null,0,0,false)));
        ok(repo.get(index).getSerial()==500&&repo.get(index).getStoredAmount()==0,"Removed partition item remains inert at its frozen slot");
        repo.setPaused(false);
        ok(java.util.stream.IntStream.range(0,repo.size()).mapToObj(repo::get).anyMatch(e->e!=null&&e.getSerial()==501),"Releasing Shift reveals queued arrivals in correct section");
        ((GroupedTerminalRepo)repo).ae2ts$partitions().toggle(TerminalPartitions.OTHER);((GroupedTerminalRepo)repo).ae2ts$refreshPartitions();
        ok(java.util.stream.IntStream.range(0,repo.size()).mapToObj(repo::get).anyMatch(e->e!=null&&e.getSerial()==501),"Legacy collapsed unassigned preference cannot hide unassigned items without title");
        ((GroupedTerminalRepo)repo).ae2ts$partitions().toggle(TerminalPartitions.OTHER);
    }
    private static void compatibilityChecks(MEStorageScreen<?> original)throws Exception{
        var mc=Minecraft.getInstance();var inv=mc.player.getInventory();
        var crafting=(appeng.parts.reporting.CraftingTerminalPart)appeng.core.definitions.AEParts.CRAFTING_TERMINAL.get().createPart();
        var pattern=appeng.core.definitions.AEParts.PATTERN_ENCODING_TERMINAL.get().createPart();
        var cm=new appeng.menu.me.items.CraftingTermMenu(71,inv,crafting);
        var pm=new appeng.menu.me.items.PatternEncodingTermMenu(72,inv,pattern);
        var stack=appeng.core.definitions.AEItems.WIRELESS_CRAFTING_TERMINAL.stack();
        var host=new appeng.helpers.WirelessCraftingTerminalMenuHost<>((appeng.items.tools.powered.WirelessCraftingTerminalItem)stack.getItem(),mc.player,appeng.menu.locator.MenuLocators.forStack(stack),(p,m)->{});
        var wm=new appeng.menu.me.items.WirelessCraftingTermMenu(73,inv,host);
        var screens=List.<MEStorageScreen<?>>of(
            new appeng.client.gui.me.items.CraftingTermScreen<>(cm,inv,net.minecraft.network.chat.Component.literal("Crafting"),appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/terminals/crafting_terminal.json")),
            new appeng.client.gui.me.items.PatternEncodingTermScreen<>(pm,inv,net.minecraft.network.chat.Component.literal("Pattern"),appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/terminals/pattern_encoding_terminal.json")),
            new appeng.client.gui.me.items.CraftingTermScreen<>(wm,inv,net.minecraft.network.chat.Component.literal("Wireless"),appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/terminals/crafting_terminal.json")));
        for(var screen:screens){
            screen.init(mc,original.width,original.height);TerminalPartitionClient.open(screen);
            ok(TerminalPartitionClient.active(screen),"Partition editor available in "+screen.getMenu().getClass().getSimpleName());
            ok(mc.screen==original&&mc.player.containerMenu==original.getMenu(),"Opening compatibility editor never replaces active menu");
            TerminalPartitionClient.panel(screen).onClose();
            NeoForge.EVENT_BUS.post(new ScreenEvent.Closing(screen));
            ok(TerminalPartitionClient.panel(screen)==null,"Closing terminal clears partition editor references");
        }
    }
    private static void isolationChecks(MEStorageScreen<?> original,Repo originalRepo)throws Exception{
        var mc=Minecraft.getInstance();var inv=mc.player.getInventory();var pos=new net.minecraft.core.BlockPos(120,190,0);
        var host=appeng.core.definitions.AEParts.TERMINAL.get().createPart();
        var a=new appeng.menu.me.common.MEStorageMenu(appeng.menu.me.common.MEStorageMenu.TYPE,81,inv,host);
        var b=new appeng.menu.me.common.MEStorageMenu(appeng.menu.me.common.MEStorageMenu.TYPE,82,inv,host);
        // Use real serialized locators for two separate in-world terminal positions.
        var buffer=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buffer.writeUtf("appeng.menu.locator.PartLocator");buffer.writeBlockPos(pos.east(10));buffer.writeBoolean(true);buffer.writeByte(net.minecraft.core.Direction.NORTH.ordinal());a.setLocator(appeng.menu.locator.MenuLocators.readFromPacket(buffer));buffer.clear();
        buffer.writeUtf("appeng.menu.locator.PartLocator");buffer.writeBlockPos(pos.east(11));buffer.writeBoolean(true);buffer.writeByte(net.minecraft.core.Direction.NORTH.ordinal());b.setLocator(appeng.menu.locator.MenuLocators.readFromPacket(buffer));buffer.release();
        var style=appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/terminals/terminal.json");
        var sa=new appeng.client.gui.me.common.MEStorageScreen<>(a,inv,net.minecraft.network.chat.Component.literal("A"),style);
        var sb=new appeng.client.gui.me.common.MEStorageScreen<>(b,inv,net.minecraft.network.chat.Component.literal("B"),style);
        sa.init(mc,original.width,original.height);sb.init(mc,original.width,original.height);
        var prefA=TerminalPartitionClient.preferences(sa);var prefB=TerminalPartitionClient.preferences(sb);prefA.reset();prefB.reset();
        String zoneA=prefA.create("A only");prefA.favorite(new ItemStack(Items.DIAMOND));prefA.assign("minecraft:diamond",zoneA);prefA.toggle(zoneA);
        ok(prefB.zones().isEmpty()&&prefB.favorites().isEmpty(),"Two real terminal locators isolate partition enablement, markers and collapse");
        String zoneB=prefB.create("B only");prefB.assign("minecraft:gold_ingot",zoneB);
        ok(prefA.find(zoneB)==null&&prefA.zoneOf("minecraft:gold_ingot").equals(TerminalPartitions.OTHER),"Editing second terminal never changes first terminal assignments");
        var reopened=new appeng.menu.me.common.MEStorageMenu(appeng.menu.me.common.MEStorageMenu.TYPE,83,inv,host);reopened.setLocator(a.getLocator());
        var sr=new appeng.client.gui.me.common.MEStorageScreen<>(reopened,inv,net.minecraft.network.chat.Component.literal("A reopened"),style);sr.init(mc,original.width,original.height);
        var reload=TerminalPartitionClient.preferences(sr);ok(reload.find(zoneA)!=null&&reload.collapsed(zoneA)&&reload.favorites().contains("minecraft:diamond"),"Reopening same terminal reloads its own partition settings from disk");
        ok(TerminalPartitionClient.preferences(original)==((GroupedTerminalRepo)originalRepo).ae2ts$partitions(),"Original terminal retains its own repository binding");
        prefA.reset();prefB.reset();for(var s:List.of(sa,sb,sr))NeoForge.EVENT_BUS.post(new ScreenEvent.Closing(s));
    }
}
