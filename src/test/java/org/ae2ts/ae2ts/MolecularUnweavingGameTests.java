package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.me.helpers.MachineSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.machine.MegastructureStatusNetwork.*;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class MolecularUnweavingGameTests {
    private static final ResourceLocation FIRST = ResourceLocation.parse("fixture:unweave_first");
    private static final ResourceLocation SECOND = ResourceLocation.parse("fixture:unweave_second");
    private static final ResourceLocation TARGET = ResourceLocation.parse("minecraft:barrier");

    private static RecipeHolder<BatchRecipe> route(ResourceLocation id, Item material, int count) {
        return new RecipeHolder<>(id, new BatchRecipe("assembly",
                List.of(new BatchRecipe.Input(Ingredient.of(material), count)), new ItemStack(Items.BARRIER, 4), 80, 10240, 0));
    }

    @GameTest(template="empty",batch="unweave_catalog")
    public static void exactRecipeGroupsAndDataReload(GameTestHelper h) {
        var level = h.getLevel();
        var manager = level.getRecipeManager();
        var original = new ArrayList<>(manager.getRecipes());
        try {
            var boards = MolecularRecipe.forItem(level, Items.OAK_PLANKS);
            h.assertTrue(boards.stream().anyMatch(r -> r.required()==4 && r.materials().size()==1
                    && r.materials().getFirst().amount()==1), "Only one log from four planks, even with a tag");
            var diamond = MolecularRecipe.forItem(level, Items.DIAMOND_BLOCK);
            h.assertTrue(diamond.stream().anyMatch(r -> r.required()==1 && r.materials().equals(
                    List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),9)))), "Repeated crafting slots condensed");
            var transforms = MolecularRecipe.forItem(level, ModItem.TIME_INFUSED_CIRCUIT.get());
            h.assertTrue(transforms.stream().anyMatch(r -> r.materials().equals(
                    List.of(new GenericStack(AEItemKey.of(ModItem.FIXED_TIME_CIRCUIT.get()),1)))), "Time display transformation");
            var cube = MolecularRecipe.forItem(level, Ae2ts.LASER_EMITTER_ITEM.get());
            h.assertTrue(cube.stream().anyMatch(r -> r.required()==2 && r.materials().size()==6
                    && r.materials().contains(new GenericStack(AEItemKey.of(ModItem.TIME_PROCESSOR.get()),8))), "Counted batch inverse");
            h.assertTrue(MolecularRecipe.forItem(level, Items.CAKE).stream().noneMatch(r -> r.id().toString().equals("minecraft:cake")),
                    "No filled buckets recreated from a recipe returning empty buckets");
            var custom = new ArrayList<>(original);
            custom.add(route(FIRST, Items.IRON_INGOT, 5));
            manager.replaceRecipes(custom);
            h.assertTrue(MolecularRecipe.forItem(level, Items.BARRIER).size()==1,"Datapack addition");
            custom.set(custom.size()-1,route(FIRST, Items.COPPER_INGOT, 7));
            manager.replaceRecipes(custom);
            h.assertTrue(MolecularRecipe.forItem(level, Items.BARRIER).getFirst().materials().equals(
                    List.of(new GenericStack(AEItemKey.of(Items.COPPER_INGOT),7))),"Same ID changed on reload");
        } finally {
            manager.replaceRecipes(original);
        }
        h.assertTrue(MolecularRecipe.forItem(level, Items.BARRIER).isEmpty(),"Reload invalidated deleted recipe");
        h.succeed();
    }

    @GameTest(template="hollow_empty",batch="unweave_cube",timeoutTicks=240)
    public static void formedCubeOwnedReturnAndChoice(GameTestHelper h) {
        var level=h.getLevel();
        var origin=h.absolutePos(new BlockPos(56,3,29));
        for(var c:HollowBlueprint.open().cells())level.setBlock(c.at(origin,Direction.NORTH),c.block().defaultBlockState(),3);
        var host=(HollowBlockEntity)level.getBlockEntity(origin);
        var provider=host.provider();
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(60,()->{
            var manager=level.getRecipeManager();
            var original=new ArrayList<>(manager.getRecipes());
            var recipes=new ArrayList<>(original);
            recipes.add(route(FIRST,Items.IRON_INGOT,5));
            recipes.add(route(SECOND,Items.GOLD_INGOT,3));
            var player=GameTestPlayers.create(h);
            try {
                manager.replaceRecipes(recipes);
                var grid=provider.getMainNode().getGrid();
                h.assertTrue(host.online(),"Powered 36,784-block cube");
                var logic=provider.getLogic();
                var inv=logic.getReturnInv();
                var state=host.unweaver();
                var stock=new KeyCounter();
                var entropy=AEItemKey.of(ModItem.ENTROPY.get());
                var gold=AEItemKey.of(Items.GOLD_INGOT);
                boolean[] shortPay={false};
                grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                    public Component getDescription(){return Component.literal("Unweaving stock");}
                    public long extract(AEKey k,long n,Actionable a,IActionSource s){
                        long got=Math.min(n,stock.get(k));
                        if(a==Actionable.MODULATE){
                            if(shortPay[0])got=Math.min(7,got);
                            stock.remove(k,got);
                        }
                        return got;
                    }
                    public long insert(AEKey k,long n,Actionable a,IActionSource s){
                        if(a==Actionable.MODULATE)stock.add(k,n);
                        return n;
                    }
                    public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
                }));
                Runnable flush=()->inv.injectIntoNetwork(grid.getStorageService().getInventory(),new MachineSource(provider),s->{});
                Runnable reload=()->host.loadWithComponents(host.saveWithoutMetadata(level.registryAccess()),level.registryAccess());
                var control=new Control(level.dimension().location(),origin,Action.UNWEAVE,null,null);
                player.setPos(origin.getCenter().add(10,0,0));
                MegastructureStatusNetwork.control(player,control);
                h.assertFalse(state.enabled(),"Remote switch rejected");
                player.setPos(origin.getCenter());
                h.assertTrue(!state.enabled() && level.getCapability(Capabilities.ItemHandler.BLOCK,origin,Direction.NORTH)==null,"Normal by default");
                MegastructureStatusNetwork.control(player,control);
                h.assertTrue(state.enabled(),"Mode switched");
                var handler=level.getCapability(Capabilities.ItemHandler.BLOCK,origin,Direction.NORTH);
                var inlet=level.getCapability(Capabilities.ItemHandler.BLOCK,provider.getBlockPos(),Direction.NORTH);
                h.assertTrue(handler!=null && inlet!=null,"Both automation entry points");
                var named=new ItemStack(Items.BARRIER,3);
                named.set(DataComponents.CUSTOM_NAME,Component.literal("NBT test"));
                h.assertTrue(handler.insertItem(0,named,true).isEmpty() && !state.busy(),"Simulated insertion side-effect free");
                h.assertTrue(handler.insertItem(0,named,false).isEmpty() && state.count()==3,"Controller automation deposit");
                h.assertFalse(state.setEnabled(false),"Cannot switch away with items");
                h.assertTrue(state.withdraw(player,TARGET) && player.getInventory().contains(named),"Withdrawal preserves custom name");
                h.assertTrue(handler.insertItem(0,named,false).isEmpty(),"Named stack accepted");
                player.getInventory().setItem(1,entropy.toStack(64));
                stock.add(entropy,255);
                host.tick();
                var view=MegastructureStatusNetwork.snapshot(host,0);
                h.assertTrue(view.reverse().selection()==null && view.rows().size()==2 && view.reverse().count()==3,"Both recipe IDs displayed");
                var expectedInput=List.of(new GenericStack(AEItemKey.of(Items.BARRIER),4));
                h.assertTrue(view.rows().stream().allMatch(row -> row.inputs().equals(expectedInput)),
                        "Only the target item is shown as a pattern input");
                var buf=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
                var choice=new Control(level.dimension().location(),origin,Action.CHOOSE,TARGET,SECOND);
                try {
                    var packet=new Update(level.dimension().location(),origin,false,view);
                    Update.CODEC.encode(buf,packet);
                    h.assertTrue(Update.CODEC.decode(buf).equals(packet),"Client preview codec");
                    Control.CODEC.encode(buf,choice);
                    h.assertTrue(Control.CODEC.decode(buf).equals(choice),"Choice codec");
                } finally {buf.release();}
                h.assertFalse(state.choose(TARGET,ResourceLocation.parse("fixture:wrong")),"Forged ID rejected");
                h.assertTrue(inlet.insertItem(0,new ItemStack(Items.BARRIER),false).isEmpty(),"Stack across NBT variants");
                host.tick();
                h.assertTrue(state.count()==4 && stock.get(entropy)==255 && !state.missingEntropy(),"Ambiguity waits before charging");
                MegastructureStatusNetwork.control(player,choice);
                host.tick();
                host.tick();
                h.assertTrue(state.missingEntropy() && state.count()==4 && stock.get(entropy)==255 && inv.isEmpty()
                        && player.getInventory().getItem(1).getCount()==64,"255 is insufficient even with Entropy in the hotbar");
                stock.add(entropy,1);
                shortPay[0]=true;
                host.tick();
                flush.run();
                h.assertTrue(state.count()==4 && stock.get(entropy)==256 && stock.get(gold)==0,"Refund short extraction");
                shortPay[0]=false;
                for(int i=0;i<inv.size();i++)inv.insert(i,AEItemKey.of(Items.COBBLESTONE),64,Actionable.MODULATE);
                host.tick();
                h.assertTrue(state.count()==0 && state.returning() && host.pendingReturns().get(gold)==3 && stock.get(entropy)==0,
                        "Exactly one batch in blocked return queue");
                reload.run();
                h.assertTrue(state.enabled() && state.returning() && state.selected().id().equals(SECOND),"Choice and paid buffer survived NBT");
                flush.run();
                host.tick();
                h.assertTrue(!state.busy() && stock.get(gold)==0 && !inv.isEmpty(),"Output routed into provider first");
                flush.run();
                h.assertTrue(stock.get(gold)==3,"No duplicates");
                stock.add(entropy,512);
                h.assertTrue(inlet.insertItem(0,named,false).isEmpty(),"Later intake");
                host.tick();
                h.assertTrue(state.count()==3 && stock.get(entropy)==512,"Partial batch waits");
                inlet.insertItem(0,new ItemStack(Items.BARRIER),false);
                host.tick();
                flush.run();
                h.assertTrue(stock.get(gold)==6 && stock.get(entropy)==256,"Remembered without another click");
                var manualFee=PatternDetailsHelper.encodeProcessingPattern(List.of(expectedInput.getFirst(),new GenericStack(entropy,256)),
                        List.of(new GenericStack(gold,3)));
                h.assertFalse(state.supports(PatternDetailsHelper.decodePattern(manualFee,level)),"Do not accept a manual Entropy fee");
                var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.BARRIER),4)),
                        List.of(new GenericStack(gold,3)));
                logic.getPatternInv().setItemDirect(0,encoded);
                logic.updatePatterns();
                var pattern=PatternDetailsHelper.decodePattern(encoded,level);
                var sent=new KeyCounter();
                sent.add(AEItemKey.of(Items.BARRIER),4);
                h.assertTrue(logic.pushPattern(pattern,new KeyCounter[]{sent}) && sent.isEmpty(),"ME reverse order accepted once");
                stock.remove(entropy,256);
                host.tick();
                h.assertTrue(state.missingEntropy() && state.count()==4 && inv.isEmpty() && stock.get(gold)==6,
                        "CPU order waits for network Entropy without producing anything");
                stock.add(entropy,256);
                reload.run();
                h.assertTrue(state.ordered() && !state.invalidOrder() && !state.withdraw(player,TARGET),"Valid saved CPU batch is locked");
                var changed=new ArrayList<>(recipes);
                changed.set(changed.size()-1,route(SECOND,Items.IRON_INGOT,2));
                manager.replaceRecipes(changed);
                host.tick();
                h.assertTrue(state.invalidOrder() && state.count()==4 && stock.get(entropy)==256
                        && !MegastructureStatusNetwork.snapshot(host,0).reverse().locked(),"Changed CPU route cannot charge after reload");
                manager.replaceRecipes(recipes);
                host.tick();
                h.assertTrue(stock.get(gold)==6 && stock.get(entropy)==0 && !inv.isEmpty(),"Provider owns the last paid output");
                h.assertTrue(state.setEnabled(false) && !state.enabled(),"Restore normal processing");
                h.assertTrue(handler.insertItem(0,named,false).getCount()==3 && inlet.insertItem(0,named,false).getCount()==3,"Cached handlers blocked");
                h.assertTrue(state.setEnabled(true) && state.selected().id().equals(SECOND),"Choice retained across modes");
                recipes.removeLast();
                manager.replaceRecipes(recipes);
                h.assertTrue(state.selected()==null,"Deleted choice never switches to another recipe automatically");
                h.runAfterDelay(25,()->{
                    h.assertTrue(inv.isEmpty() && stock.get(gold)==9 && stock.get(entropy)==0,"Native provider returned CPU output once");
                    h.succeed();
                });
            } finally {
                manager.replaceRecipes(original);
                level.getServer().getPlayerList().remove(player);
            }
        });
    }
}
