package org.ae2ts.ae2ts.terminal;

import appeng.client.gui.Icon;
import appeng.client.gui.me.common.*;
import appeng.client.gui.widgets.IconButton;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.ae2ts.ae2ts.mixin.TerminalPartitionToolbarAccessor;
import java.util.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TerminalPartitionClient {
    private static final Map<MEStorageScreen<?>,java.lang.ref.WeakReference<TerminalPartitionPanel>> PANELS=new WeakHashMap<>();
    private static final Map<MEStorageScreen<?>,Repo> REPOS=new WeakHashMap<>();
    private static final Map<MEStorageScreen<?>,Integer> SEARCH_WIDTHS=new WeakHashMap<>();
    private static final Set<MEStorageScreen<?>> BOUND=Collections.newSetFromMap(new WeakHashMap<>());
    public static TerminalPartitions preferences(MEStorageScreen<?> screen){bind(screen);return ((GroupedTerminalRepo)REPOS.get(screen)).ae2ts$partitions();}
    public static void bind(MEStorageScreen<?> screen){
        if(BOUND.contains(screen)||!REPOS.containsKey(screen))return;
        var mc=Minecraft.getInstance();var locator=screen.getMenu().getLocator();
        if(mc.level==null||locator==null)return;
        String world=mc.getSingleplayerServer()!=null?mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().toString():mc.getCurrentServer()!=null?mc.getCurrentServer().ip:null;
        if(world==null)return;
        if(locator instanceof appeng.menu.locator.ItemMenuHostLocator item){
            var stack=item.locateItem(mc.player);var tag=stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
            if(!tag.hasUUID("ae2ts:partition_terminal"))return;
            String key=world+"|item|"+tag.getUUID("ae2ts:partition_terminal")+"|"+net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(screen.getMenu().getType());
            ((GroupedTerminalRepo)REPOS.get(screen)).ae2ts$setPartitions(TerminalPartitions.scoped(key));BOUND.add(screen);return;
        }
        var buffer=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try{
            appeng.menu.locator.MenuLocators.writeToPacket(buffer,locator);byte[] bytes=new byte[buffer.readableBytes()];buffer.getBytes(0,bytes);
            String key=world+"|"+mc.level.dimension().location()+"|"+net.minecraft.core.registries.BuiltInRegistries.MENU.getKey(screen.getMenu().getType())+"|"+java.util.HexFormat.of().formatHex(bytes);
            ((GroupedTerminalRepo)REPOS.get(screen)).ae2ts$setPartitions(TerminalPartitions.scoped(key));BOUND.add(screen);
        }catch(IllegalArgumentException ex){
            // An unregistered addon locator stays session-local rather than sharing another terminal's settings.
            BOUND.add(screen);
        }finally{buffer.release();}
    }
    public static void register(MEStorageScreen<?> screen,Repo repo){REPOS.put(screen,repo);}
    public static IconButton button(MEStorageScreen<?> screen){
        var button=new IconButton(b->open(screen)) {
            @Override protected Icon getIcon(){return Icon.COG;}
            @Override public void renderWidget(net.minecraft.client.gui.GuiGraphics graphics,int mouseX,int mouseY,float partial){
                Icon.COG.getBlitter().dest(getX(),getY(),16,16).blit(graphics);
            }
            @Override public List<Component> getTooltipMessage(){return List.of(Component.translatable("gui.ae2ts.partitions.title"));}
        };
        button.setDisableBackground(true);button.setWidth(16);button.setHeight(16);
        return button;
    }
    @SubscribeEvent public static void init(ScreenEvent.Init.Post event){
        if(!(event.getScreen() instanceof MEStorageScreen<?> screen)||!REPOS.containsKey(screen))return;
        bind(screen);
        // The backpack owns its responsive search/partition row, including AE2's in-place style changes.
        if(screen.getMenu() instanceof org.ae2ts.ae2ts.BrainInventoryMenu)return;
        var search=((TerminalPartitionToolbarAccessor)screen).ae2ts$searchField();
        var button=button(screen);
        // Reserve the search widget's left edge without covering the terminal title.
        int originalWidth=SEARCH_WIDTHS.computeIfAbsent(screen,ignored->search.getWidth());
        int originalX=search.getX();search.setX(originalX+20);search.setWidth(Math.max(20,originalWidth-20));
        button.setX(originalX-1);button.setY(search.getY()-3);
        event.addListener(button);
    }
    public static boolean titleAt(MEStorageScreen<?> screen,double x,double y){
        var repo=REPOS.get(screen);if(repo==null)return false;
        for(var slot:screen.getMenu().slots)if(slot instanceof RepoSlot r&&r.getEntry() instanceof TerminalGroups.Section
            &&x>=screen.getGuiLeft()+slot.x&&x<screen.getGuiLeft()+slot.x+repo.getRowSize()*18
            &&y>=screen.getGuiTop()+slot.y&&y<screen.getGuiTop()+slot.y+18)return true;
        return false;
    }
    public static int titleWidth(TerminalGroups.Section section,int rowSize){
        int text=net.minecraft.client.Minecraft.getInstance().font.width((section.collapsed?"▸ ":"▾ ")+section.name);
        return Math.min(rowSize*18-2,Math.max(24,(int)Math.ceil(text*.75)+10));
    }
    public static TerminalPartitionPanel panel(MEStorageScreen<?> screen){var ref=PANELS.get(screen);return ref==null?null:ref.get();}
    public static boolean active(Object screen){return screen instanceof MEStorageScreen<?> terminal&&panel(terminal)!=null&&panel(terminal).open;}
    public static void open(MEStorageScreen<?> screen){
        var repo=REPOS.get(screen);if(repo==null)return;
        bind(screen);
        if(screen.getMenu().getLocator() instanceof appeng.menu.locator.ItemMenuHostLocator&&!BOUND.contains(screen))return;
        var panel=panel(screen);if(panel==null){panel=new TerminalPartitionPanel(screen,repo,()->((GroupedTerminalRepo)repo).ae2ts$refreshPartitions());PANELS.put(screen,new java.lang.ref.WeakReference<>(panel));}
        visiblePanel=panel;panel.show();
    }
    private static TerminalPartitionPanel visiblePanel;
    public static void closed(TerminalPartitionPanel panel){if(visiblePanel==panel)visiblePanel=null;}
    @SubscribeEvent public static void screenClosed(ScreenEvent.Closing event){if(event.getScreen() instanceof MEStorageScreen<?> screen){var panel=panel(screen);if(panel!=null)panel.open=false;closed(panel);PANELS.remove(screen);REPOS.remove(screen);}}
    private static TerminalPartitionPanel activePanel(Object screen){return active(screen)?panel((MEStorageScreen<?>)screen):null;}
    @SubscribeEvent public static void render(ScreenEvent.Render.Post event){
        var panel=activePanel(event.getScreen());if(panel==null)return;
        if(panel.width!=event.getScreen().width||panel.height!=event.getScreen().height)panel.resize(Minecraft.getInstance(),event.getScreen().width,event.getScreen().height);
        panel.render(event.getGuiGraphics(),event.getMouseX(),event.getMouseY(),event.getPartialTick());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void click(ScreenEvent.MouseButtonPressed.Pre event){var p=activePanel(event.getScreen());if(p!=null){p.click(event.getMouseX(),event.getMouseY(),event.getButton());event.setCanceled(true);}}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void release(ScreenEvent.MouseButtonReleased.Pre event){var p=activePanel(event.getScreen());if(p!=null){p.release(event.getMouseX(),event.getMouseY(),event.getButton());event.setCanceled(true);}}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void drag(ScreenEvent.MouseDragged.Pre event){var p=activePanel(event.getScreen());if(p!=null){p.drag(event.getMouseX(),event.getMouseY(),event.getMouseButton(),event.getDragX(),event.getDragY());event.setCanceled(true);}}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void scroll(ScreenEvent.MouseScrolled.Pre event){var p=activePanel(event.getScreen());if(p!=null){p.scroll(event.getMouseX(),event.getMouseY(),event.getScrollDeltaY());event.setCanceled(true);}}
    @SubscribeEvent public static void key(ScreenEvent.KeyPressed.Pre event){var p=activePanel(event.getScreen());if(p!=null){p.key(event.getKeyCode(),event.getScanCode(),event.getModifiers());event.setCanceled(true);}}
    @SubscribeEvent public static void character(ScreenEvent.CharacterTyped.Pre event){var p=activePanel(event.getScreen());if(p!=null){p.character(event.getCodePoint(),event.getModifiers());event.setCanceled(true);}}
}

