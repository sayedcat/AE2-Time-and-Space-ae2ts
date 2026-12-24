package org.ae2ts.ae2ts.compat.mystical;

import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.Icon;
import appeng.client.gui.widgets.IconButton;
import appeng.menu.SlotSemantics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.mixin.SlotPositionAccessor;

public final class TimeAltarScreen extends PatternProviderScreen<TimeAltarMenu> {
    public TimeAltarScreen(TimeAltarMenu menu,Inventory inventory,Component title,ScreenStyle style){
        super(menu,inventory,title,style);
        setTextContent("dialog_title",title);
        if(menu.pages()>1){addToLeftToolbar(new PageButton(Icon.ARROW_LEFT,()->menu.selectPage(menu.page-1)));addToLeftToolbar(new PageButton(Icon.ARROW_RIGHT,()->menu.selectPage(menu.page+1)));}
    }
    @Override protected void updateBeforeRender(){
        super.updateBeforeRender();menu.updatePage();var slots=menu.getSlots(SlotSemantics.ENCODED_PATTERN);
        for(int i=0;i<slots.size();i++){var p=(SlotPositionAccessor)slots.get(i);p.ae2ts$setX(slots.get(i).isActive()?8+(i%36)%9*18:-10000);p.ae2ts$setY(slots.get(i).isActive()?42+(i%36)/9*18:-10000);}
        setTextContent("time_status",menu.status.isEmpty()?Component.empty():Component.translatable("gui.ae2ts.time_altar."+menu.status));
        setTextContent("pattern_page",Component.literal((menu.page+1)+" / "+menu.pages()));
    }
    private static final class PageButton extends IconButton {
        private final Icon icon;
        PageButton(Icon icon,Runnable action){super(b->action.run());this.icon=icon;setMessage(Component.translatable(icon==Icon.ARROW_LEFT?"gui.ae2ts.previous_pattern_page":"gui.ae2ts.next_pattern_page"));}
        @Override protected Icon getIcon(){return icon;}
    }
}
