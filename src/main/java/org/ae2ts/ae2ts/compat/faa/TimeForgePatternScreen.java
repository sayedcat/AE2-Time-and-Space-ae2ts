package org.ae2ts.ae2ts.compat.faa;

import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.Icon;
import appeng.client.gui.widgets.IconButton;
import appeng.menu.SlotSemantics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.mixin.SlotPositionAccessor;

public final class TimeForgePatternScreen extends PatternProviderScreen<TimeForgePatternMenu> {
    public TimeForgePatternScreen(TimeForgePatternMenu menu,Inventory inventory,Component title,ScreenStyle style){
        super(menu,inventory,title,style);
        addToLeftToolbar(new ActionButton(Icon.BACK,"gui.ae2ts.time_forge.return_network",menu::returnToNetwork));
        if(menu.pages()>1){
            addToLeftToolbar(new ActionButton(Icon.ARROW_LEFT,"gui.ae2ts.previous_pattern_page",()->menu.selectPage(menu.page-1)));
            addToLeftToolbar(new ActionButton(Icon.ARROW_RIGHT,"gui.ae2ts.next_pattern_page",()->menu.selectPage(menu.page+1)));
        }
    }
    @Override protected void updateBeforeRender(){
        super.updateBeforeRender();menu.updatePage();var slots=menu.getSlots(SlotSemantics.ENCODED_PATTERN);
        for(int i=0;i<slots.size();i++){var p=(SlotPositionAccessor)slots.get(i);p.ae2ts$setX(slots.get(i).isActive()?8+(i%36)%9*18:-10000);p.ae2ts$setY(slots.get(i).isActive()?42+(i%36)/9*18:-10000);}
        var message=menu.returnStatus.isEmpty()?menu.status:menu.returnStatus;
        setTextContent("time_status",message.isEmpty()?Component.empty():Component.translatable("gui.ae2ts.time_forge."+message));
        setTextContent("pattern_page",menu.pages()>1?Component.literal((menu.page+1)+" / "+menu.pages()):Component.empty());
    }
    private static final class ActionButton extends IconButton {
        private final Icon icon;
        ActionButton(Icon icon,String key,Runnable action){super(b->action.run());this.icon=icon;setMessage(Component.translatable(key));}
        @Override protected Icon getIcon(){return icon;}
    }
}
