package org.ae2ts.ae2ts.mixin;

import appeng.api.client.AEKeyRendering;
import appeng.client.gui.me.common.*;
import appeng.menu.me.common.GridInventoryEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.ae2ts.ae2ts.terminal.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.List;

@Mixin(value=MEStorageScreen.class,remap=false)
public abstract class TerminalGroupsScreenMixin implements GroupedTerminalScreen {
    @Shadow @Final protected Repo repo;
    @Unique private boolean ae2ts$groupRelease;
    @Override public boolean ae2ts$consumeGroupRelease(){boolean pending=ae2ts$groupRelease;ae2ts$groupRelease=false;return pending;}
    @Unique private MEStorageScreen<?> ae2ts$screen(){return (MEStorageScreen<?>)(Object)this;}
    @Inject(method="<init>",at=@At("TAIL"))
    private void ae2ts$partitionButton(CallbackInfo ci){
        TerminalPartitionClient.register(ae2ts$screen(),repo);
    }

    @Inject(method="renderSlot",at=@At("HEAD"),cancellable=true)
    private void ae2ts$header(GuiGraphics g,Slot slot,CallbackInfo ci) {
        if(slot instanceof RepoSlot r&&r.getEntry() instanceof TerminalGroups.Section section){
            int width=TerminalPartitionClient.titleWidth(section,repo.getRowSize());
            g.fill(slot.x-1,slot.y-1,slot.x+repo.getRowSize()*18-1,slot.y+17,0xffc6c6d4);
            g.fill(slot.x,slot.y+3,slot.x+width,slot.y+13,0xffadbaca);
            var font=Minecraft.getInstance().font;
            g.pose().pushPose();g.pose().translate(slot.x+3,slot.y+5,0);g.pose().scale(.75f,.75f,1);
            g.drawString(font,font.plainSubstrByWidth((section.collapsed?"▸ ":"▾ ")+section.name,(int)((width-6)/.75f)),0,0,0xff3b586b,false);
            g.pose().popPose();
            ci.cancel();return;
        }
        if(!(slot instanceof RepoSlot r)||!(r.getEntry() instanceof TerminalGroups.Header h))return;
        var screen=ae2ts$screen();
        if(screen.getMenu().getLinkStatus().connected()) {
            AEKeyRendering.drawInGui(Minecraft.getInstance(),g,slot.x,slot.y,h.getWhat());
            g.pose().pushPose();g.pose().translate(0,0,250);
            // Slightly larger quiet five-pixel marker; no amount overlay or background.
            int x=slot.x+11,y=slot.y+11;
            int color=0x884bc9e3;
            for(int i=0;i<5;i++) {
                if(h.expanded)g.fill(x+i/2,y+i,x+5-i/2,y+i+1,color);
                else g.fill(x+i,y+i/2,x+i+1,y+5-i/2,color);
            }
            g.pose().popPose();
        }
        ci.cancel();
    }

    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void ae2ts$triangle(double x,double y,int button,CallbackInfoReturnable<Boolean> cir) {
        ae2ts$groupRelease=false;
        if(TerminalPartitionClient.active(this)){TerminalPartitionClient.panel(ae2ts$screen()).click(x,y,button);cir.setReturnValue(true);return;}
        if(button!=0)return;
        var screen=ae2ts$screen();
        for(var slot:screen.getMenu().slots) {
            if(slot instanceof RepoSlot r&&r.getEntry() instanceof TerminalGroups.Section section
                    &&x>=screen.getGuiLeft()+slot.x&&x<screen.getGuiLeft()+slot.x+TerminalPartitionClient.titleWidth(section,repo.getRowSize())
                    &&y>=screen.getGuiTop()+slot.y&&y<screen.getGuiTop()+slot.y+16){
                ((GroupedTerminalRepo)repo).ae2ts$toggleGroup(section);ae2ts$groupRelease=true;cir.setReturnValue(true);return;
            }
            if(!(slot instanceof RepoSlot r)||!(r.getEntry() instanceof TerminalGroups.Header h))continue;
            if(x>=screen.getGuiLeft()+slot.x+9&&x<screen.getGuiLeft()+slot.x+16
                    &&y>=screen.getGuiTop()+slot.y+9&&y<screen.getGuiTop()+slot.y+16) {
                ((GroupedTerminalRepo)repo).ae2ts$toggleGroup(h);ae2ts$groupRelease=true;cir.setReturnValue(true);return;
            }
        }
    }

    @Inject(method="handleGridInventoryEntryMouseClick",at=@At("HEAD"),cancellable=true)
    private void ae2ts$safeHeader(GridInventoryEntry entry,int button,ClickType type,CallbackInfo ci) {
        if(entry instanceof TerminalGroups.Section){((GroupedTerminalRepo)repo).ae2ts$toggleGroup(entry);ci.cancel();return;}
        if(!(entry instanceof TerminalGroups.Header))return;
        // A normal click selects a variant before extraction. No synthetic serial reaches the server.
        if(ae2ts$screen().getMenu().getCarried().isEmpty())((GroupedTerminalRepo)repo).ae2ts$toggleGroup(entry);
        else if(type==ClickType.PICKUP) {
            // Insertion does not target a stored variant and can use AE's ordinary empty-slot action.
            ae2ts$screen().getMenu().handleInteraction(-1,button==1?
                    appeng.helpers.InventoryAction.SPLIT_OR_PLACE_SINGLE:appeng.helpers.InventoryAction.PICKUP_OR_SET_DOWN);
        }
        ci.cancel();
    }

    @Inject(method="mouseScrolled",at=@At("HEAD"),cancellable=true)
    private void ae2ts$noSyntheticScroll(double x,double y,double dx,double dy,CallbackInfoReturnable<Boolean> cir) {
        if(TerminalPartitionClient.active(this)){TerminalPartitionClient.panel(ae2ts$screen()).scroll(x,y,dy);cir.setReturnValue(true);return;}
        var screen=ae2ts$screen();
        if(!net.minecraft.client.gui.screens.Screen.hasShiftDown())return;
        for(var slot:screen.getMenu().slots) {
            if(slot instanceof RepoSlot r&&(r.getEntry() instanceof TerminalGroups.Header||r.getEntry() instanceof TerminalGroups.Section)
                    &&x>=screen.getGuiLeft()+slot.x&&x<screen.getGuiLeft()+slot.x+16
                    &&y>=screen.getGuiTop()+slot.y&&y<screen.getGuiTop()+slot.y+16) {
                cir.setReturnValue(true);return;
            }
        }
    }

    @Inject(method="renderGridInventoryEntryTooltip",at=@At("HEAD"),cancellable=true)
    private void ae2ts$groupTooltip(GuiGraphics g,GridInventoryEntry entry,int x,int y,CallbackInfo ci) {
        if(entry instanceof TerminalGroups.Section){ci.cancel();return;}
        if(!(entry instanceof TerminalGroups.Header h))return;
        g.renderComponentTooltip(Minecraft.getInstance().font,List.of(h.getWhat().getDisplayName()),x,y);
        ci.cancel();
    }
    @Inject(method="containerTick",at=@At("TAIL"))
    private void ae2ts$preferencesChanged(CallbackInfo ci){
        TerminalPartitionClient.bind(ae2ts$screen());
        var grouped=(GroupedTerminalRepo)repo;
        if(ae2ts$partitionRevision!=grouped.ae2ts$partitions().revision()){ae2ts$partitionRevision=grouped.ae2ts$partitions().revision();grouped.ae2ts$refreshPartitions();}
    }
    @Unique private long ae2ts$partitionRevision=-1;
}
