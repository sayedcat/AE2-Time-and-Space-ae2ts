package org.ae2ts.ae2ts.integration.jei;

import appeng.api.stacks.*;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.integration.modules.itemlists.DropTargets;
import mezz.jei.api.*;
import mezz.jei.api.gui.handlers.*;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.terminal.TerminalPartitionClient;
import java.util.*;

@JeiPlugin
public final class TerminalPartitionsJeiPlugin implements IModPlugin {
    public static final IGhostIngredientHandler<MEStorageScreen> PARTITION_GHOST=new IGhostIngredientHandler<MEStorageScreen>(){
        @Override public <I> List<Target<I>> getTargetsTyped(MEStorageScreen screen,ITypedIngredient<I> ingredient,boolean start){
            if(!TerminalPartitionClient.active(screen))return List.of();
            var stack=ingredient.getItemStack();if(stack.isEmpty())return List.of();
            var key=AEItemKey.of(stack.get());if(key==null)return List.of();var generic=new GenericStack(key,1);
            var targets=new ArrayList<Target<I>>();
            for(var target:DropTargets.getTargets(screen))if(target.canDrop(generic))targets.add(new Target<I>(){
                public Rect2i getArea(){return target.area();}
                public void accept(I ignored){target.drop(generic);}
            });return targets;
        }
        @Override public void onComplete(){}
        @Override public boolean shouldHighlightTargets(){return false;}
    };
    @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:terminal_partitions");}
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration){
        registration.addGhostIngredientHandler(MEStorageScreen.class,PARTITION_GHOST);
        registration.addGuiScreenHandler(MEStorageScreen.class,screen->{
            if(!TerminalPartitionClient.active(screen))return null;
            var area=TerminalPartitionClient.panel(screen).bounds();
            return new IGuiProperties(){
                public Class<? extends net.minecraft.client.gui.screens.Screen> screenClass(){return screen.getClass();}
                public int guiLeft(){return area.getX();}public int guiTop(){return area.getY();}
                public int guiXSize(){return area.getWidth();}public int guiYSize(){return area.getHeight();}
                public int screenWidth(){return screen.width;}public int screenHeight(){return screen.height;}
            };
        });
        registration.addGenericGuiContainerHandler(MEStorageScreen.class,new IGuiContainerHandler<MEStorageScreen<?>>(){
            @Override public List<Rect2i> getGuiExtraAreas(MEStorageScreen<?> screen){
                var areas=new ArrayList<Rect2i>(screen.getExclusionZones());if(TerminalPartitionClient.active(screen))areas.add(TerminalPartitionClient.panel(screen).bounds());return areas;
            }
        });
    }
}
