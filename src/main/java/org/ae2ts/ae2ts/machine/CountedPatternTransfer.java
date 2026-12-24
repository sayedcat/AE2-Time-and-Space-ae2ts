package org.ae2ts.ae2ts.machine;

import java.util.*;
import java.util.function.Function;
import appeng.api.stacks.GenericStack;
import appeng.menu.me.items.PatternEncodingTermMenu;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.*;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;

public final class CountedPatternTransfer<R> implements IRecipeTransferHandler<PatternEncodingTermMenu,R> {
    private Class<? extends PatternEncodingTermMenu> containerClass=PatternEncodingTermMenu.class;
    private final RecipeType<R> type;
    private final Function<R,List<List<GenericStack>>> inputs;
    private final Function<R,List<GenericStack>> outputs;
    public CountedPatternTransfer(RecipeType<R> type,Function<R,List<List<GenericStack>>> inputs,Function<R,List<GenericStack>> outputs){
        this.type=type;this.inputs=inputs;this.outputs=outputs;
    }
    public Class<? extends PatternEncodingTermMenu> getContainerClass(){return containerClass;}
    public Optional<MenuType<PatternEncodingTermMenu>> getMenuType(){return containerClass==PatternEncodingTermMenu.class?Optional.of(PatternEncodingTermMenu.TYPE):Optional.empty();}
    public void register(mezz.jei.api.registration.IRecipeTransferRegistration registration){
        registration.addRecipeTransferHandler(this,type);
        try{
            var wireless=Class.forName("de.mari_023.ae2wtlib.wet.WETMenu",false,getClass().getClassLoader())
                    .asSubclass(PatternEncodingTermMenu.class);
            var handler=new CountedPatternTransfer<R>(type,inputs,outputs);
            handler.containerClass=wireless;
            registration.addRecipeTransferHandler(handler,type);
        }catch(ClassNotFoundException ignored){ /* Optional wireless terminal mod is absent. */ }
    }
    public RecipeType<R> getRecipeType(){return type;}
    public IRecipeTransferError transferRecipe(PatternEncodingTermMenu menu,R recipe,IRecipeSlotsView slots,Player player,boolean maxTransfer,boolean doTransfer){
        if(doTransfer)appeng.integration.modules.itemlists.EncodingHelper.encodeProcessingRecipe(menu,inputs.apply(recipe),outputs.apply(recipe));
        return null;
    }
}
