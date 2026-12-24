package org.ae2ts.ae2ts.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.ae2ts.ae2ts.compat.faa.TimeForgeMenuAccess;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo @Mixin(targets="com.stal111.forbidden_arcanus.client.gui.screen.HephaestusForgeScreen",remap=false)
public abstract class ForbiddenTimeForgeScreenMixin extends AbstractContainerScreen<AbstractContainerMenu> {
    @Unique private Button ae2ts$patterns;
    protected ForbiddenTimeForgeScreenMixin(AbstractContainerMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Override protected void init(){
        super.init();
        ae2ts$patterns=addRenderableWidget(new Button(leftPos-26,topPos+67,26,24,Component.translatable("gui.ae2ts.time_forge.patterns"),
                b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,81),supplier->supplier.get()){
            @Override public void renderWidget(GuiGraphics g,int mx,int my,float partial){
                var texture=ResourceLocation.parse("forbidden_arcanus:textures/gui/container/hephaestus_forge.png");
                // Reuse the native enhancer tab border so the new tab joins its lower edge.
                g.blit(texture,getX(),getY()-2,176,65,29,23);
                g.blit(texture,getX(),getY()+21,176,109,29,3);
                if(isHoveredOrFocused())g.fill(getX()+3,getY()+2,getX()+25,getY()+22,0x30ffffff);
                g.blit(ResourceLocation.parse("ae2ts:textures/gui/time_forge_pattern_tab.png"),getX()+6,getY()+4,0,0,16,16,16,16);
            }
        });
        ae2ts$patterns.setTooltip(Tooltip.create(Component.translatable("gui.ae2ts.time_forge.patterns")));
    }
    @Inject(method="render",at=@At("HEAD")) private void buttonState(GuiGraphics g,int x,int y,float partial,CallbackInfo ci){
        if(ae2ts$patterns!=null)ae2ts$patterns.visible=ae2ts$patterns.active=((TimeForgeMenuAccess)menu).ae2ts$forgeTier()>0;
    }
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top,int button){
        if(((TimeForgeMenuAccess)menu).ae2ts$forgeTier()>0&&x>=left-26&&x<left&&y>=top+67&&y<top+91)return false;
        return super.hasClickedOutside(x,y,left,top,button);
    }
}
