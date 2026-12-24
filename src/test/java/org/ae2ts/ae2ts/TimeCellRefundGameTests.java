package org.ae2ts.ae2ts;

import java.util.*;
import appeng.core.definitions.AEItems;
import Item.ModItem;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeCellRefundGameTests {
    static Item time(String tier){return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("ae2ts:time_storage_component_"+tier));}
    static ItemStack craft(GameTestHelper h,ItemStack component) {
        var input=CraftingInput.of(2,1,List.of(AEItems.ITEM_CELL_HOUSING.stack(),component));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel()).orElseThrow().value().assemble(input,h.getLevel().registryAccess());
    }
    static int count(net.minecraft.world.entity.player.Player p,Item item){return p.getInventory().items.stream().filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    static void disassemble(GameTestHelper h,net.minecraft.server.level.ServerPlayer p,ItemStack cell){p.getInventory().clearContent();p.getInventory().selected=0;p.setItemInHand(InteractionHand.MAIN_HAND,cell);p.setShiftKeyDown(true);cell.use(h.getLevel(),p,InteractionHand.MAIN_HAND);}
    @GameTest(template="empty",timeoutTicks=160)
    public static void craftedTimeCellReturnsActualComponent(GameTestHelper h){
        var p=GameTestPlayers.create(h);
        try {
            var cell=craft(h,ModItem.TIME_STORAGE_COMPONENT_1K.toStack());
            h.assertTrue(cell.is(AEItems.ITEM_CELL_1K.asItem()),"Real recipe makes native 1K item cell");
            disassemble(h,p,cell);
            h.assertTrue(count(p,ModItem.TIME_STORAGE_COMPONENT_1K.asItem())==1,"Disassembly returns original 1K time component");
            h.assertTrue(count(p,AEItems.CELL_COMPONENT_1K.asItem())==0,"No conversion to native storage component");
            h.assertTrue(count(p,AEItems.ITEM_CELL_HOUSING.asItem())==1,"One original housing returned");
            disassemble(h,p,craft(h,AEItems.CELL_COMPONENT_1K.stack()));
            h.assertTrue(count(p,AEItems.CELL_COMPONENT_1K.asItem())==1&&count(p,ModItem.TIME_STORAGE_COMPONENT_1K.asItem())==0,"Ordinary component still returned unchanged");
            h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(p);}
    }
    @GameTest(template="empty",timeoutTicks=240)
    public static void allNativeDiskRecipesSerializationAndUpgradeConserveComponents(GameTestHelper h){
        var level=h.getLevel();var p=GameTestPlayers.create(h);int recipes=0,upgrades=0;
        try {
            for(var holder:level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)){
                var recipe=holder.value();var display=recipe.getResultItem(level.registryAccess());
                if(!holder.id().getNamespace().equals("ae2")||!(recipe instanceof ShapedRecipe||recipe instanceof ShapelessRecipe)||!org.ae2ts.ae2ts.compat.TimeCellComponents.isCell(display))continue;
                int width=recipe instanceof ShapedRecipe s?s.getWidth():3,height=recipe instanceof ShapedRecipe s?s.getHeight():3;
                var inputs=new ArrayList<ItemStack>(Collections.nCopies(width*height,ItemStack.EMPTY));Item component=null;
                for(int i=0;i<recipe.getIngredients().size();i++){
                    var ingredient=recipe.getIngredients().get(i);if(ingredient.isEmpty())continue;
                    var original=ingredient.getItems()[0].copy();var replacement=org.ae2ts.ae2ts.compat.TimeComponentRecipes.replacement(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(original.getItem()).toString());
                    if(replacement!=null){original=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(replacement)));component=original.getItem();}inputs.set(i,original);
                }
                if(component==null)continue;
                var input=CraftingInput.of(width,height,inputs);h.assertTrue(recipe.matches(input,level),"Time input matches "+holder.id());
                var output=recipe.assemble(input,level.registryAccess());
                var restored=ItemStack.parse(level.registryAccess(),output.save(level.registryAccess())).orElseThrow();
                h.assertTrue(ItemStack.matches(output,restored),"Disk provenance survives save/reload "+holder.id());
                var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
                try{Recipe.STREAM_CODEC.encode(buffer,recipe);var received=(CraftingRecipe)Recipe.STREAM_CODEC.decode(buffer);h.assertTrue(ItemStack.matches(output,received.assemble(input,level.registryAccess())),"Client codec computes same marked result "+holder.id());}finally{buffer.release();}
                var grid=new ItemStack[9];Arrays.fill(grid,ItemStack.EMPTY);for(int y=0;y<height;y++)for(int x=0;x<width;x++)grid[y*3+x]=inputs.get(y*width+x);
                var details=appeng.api.crafting.PatternDetailsHelper.decodePattern(appeng.api.crafting.PatternDetailsHelper.encodeCraftingPattern(holder,grid,output,true,false),level);
                h.assertTrue(details!=null&&details.getOutputs().getFirst().what().equals(appeng.api.stacks.AEItemKey.of(output)),"AE encoded output retains provenance "+holder.id());
                h.assertTrue(ItemStack.matches(output,((appeng.crafting.pattern.AECraftingPattern)details).assemble(input,level)),"AE pattern execution returns same marked disk "+holder.id());
                disassemble(h,p,restored);h.assertTrue(count(p,component)==1,"Real disassembly conserves component "+holder.id());recipes++;
            }
            for(boolean oldTime:List.of(false,true))for(boolean newTime:List.of(false,true)){
                var oldCell=craft(h,oldTime?new ItemStack(time("1k")):AEItems.CELL_COMPONENT_1K.stack());
                var tag=oldCell.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();tag.putString("unrelated","keep");oldCell.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
                var inv=appeng.api.storage.StorageCells.getCellInventory(oldCell,null);
                inv.insert(appeng.api.stacks.AEItemKey.of(Items.IRON_INGOT),37,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
                disassemble(h,p,oldCell.copy());h.assertTrue(p.getMainHandItem().is(oldCell.getItem())&&count(p,time("1k"))==0,"Nonempty time/ordinary disk still refuses disassembly");
                var input=CraftingInput.of(2,1,List.of(oldCell,newTime?new ItemStack(time("4k")):AEItems.CELL_COMPONENT_4K.stack()));
                var upgrade=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow().value();
                var result=upgrade.assemble(input,level.registryAccess());var remainder=upgrade.getRemainingItems(input);
                h.assertTrue(remainder.getFirst().is(oldTime?time("1k"):AEItems.CELL_COMPONENT_1K.asItem()),"Upgrade returns actual old component "+oldTime+"/"+newTime);
                h.assertTrue(appeng.api.storage.StorageCells.getCellInventory(result,null).getAvailableStacks().get(appeng.api.stacks.AEItemKey.of(Items.IRON_INGOT))==37,"Upgrade keeps 37 stored items");
                h.assertTrue(result.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getString("unrelated").equals("keep"),"Unrelated custom data preserved");
                var resultInv=appeng.api.storage.StorageCells.getCellInventory(result,null);resultInv.extract(appeng.api.stacks.AEItemKey.of(Items.IRON_INGOT),37,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
                disassemble(h,p,result);h.assertTrue(count(p,newTime?time("4k"):AEItems.CELL_COMPONENT_4K.asItem())==1,"Upgraded disk returns actual new component "+oldTime+"/"+newTime);upgrades++;
            }
            h.assertTrue(recipes>=20&&upgrades==4,"All native item/fluid direct and housing recipes plus four upgrade routes covered: "+recipes);
            System.out.println("TIME_CELL_REFUND_PASSED recipes="+recipes+" upgrades="+upgrades);h.succeed();
        }finally{level.getServer().getPlayerList().remove(p);}
    }
}
