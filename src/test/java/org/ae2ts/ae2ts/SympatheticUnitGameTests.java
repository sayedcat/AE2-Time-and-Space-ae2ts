package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.AECapabilities;
import appeng.api.networking.*;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.neural.*;
import org.ae2ts.ae2ts.terminal.SpacetimeInventoryTerminalRegistration;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SympatheticUnitGameTests {
    private static final BlockPos POS=new BlockPos(3,4,3);
    @GameTest(template="empty",batch="neural_recipe")
    public static void workbenchRecipe(GameTestHelper h) {
        var level=h.getLevel();
        var recipes=level.getRecipeManager();
        var id=ResourceLocation.parse("ae2ts:me_sympathetic_unit");
        var terminal=new ItemStack(SpacetimeInventoryTerminalRegistration.ITEM.get());
        var grid=new ArrayList<>(List.of(
                new ItemStack(Item.ModItem.TIME_PROCESSOR.get()),terminal,new ItemStack(Item.ModItem.TIME_PROCESSOR.get()),
                AEBlocks.DRIVE.stack(),AEBlocks.IO_PORT.stack(),AEBlocks.DRIVE.stack(),
                AEItems.CALCULATION_PROCESSOR.stack(),AEParts.STORAGE_BUS.stack(),AEItems.CALCULATION_PROCESSOR.stack()));
        var input=CraftingInput.of(3,3,grid);
        var matches=recipes.getRecipesFor(RecipeType.CRAFTING,input,level);
        h.assertTrue(matches.size()==1 && matches.getFirst().id().equals(id),"Unique sympathetic unit recipe");
        var result=matches.getFirst().value().assemble(input,level.registryAccess());
        h.assertTrue(result.is(SympatheticRegistration.ITEM.get()) && result.getCount()==1,"Craft one unit");
        for (int i=0;i<9;i++) {
            var original=grid.set(i,ItemStack.EMPTY);
            h.assertTrue(!matches.getFirst().value().matches(CraftingInput.of(3,3,grid),level),"Required slot "+i);
            grid.set(i,original);
        }
        var player=GameTestPlayers.create(h);
        try {
            h.assertTrue(!player.getRecipeBook().contains(id),"Not unlocked on first login");
            player.getInventory().setItem(0,terminal);
            CriteriaTriggers.INVENTORY_CHANGED.trigger(player,player.getInventory(),terminal);
            h.assertTrue(player.getRecipeBook().contains(id),"Inventory terminal unlocks the recipe");
        } finally {
            player.server.getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template="empty",batch="neural_north",timeoutTicks=250) public static void eightNorth(GameTestHelper h){channels(h,Direction.NORTH);}
    @GameTest(template="empty",batch="neural_south",timeoutTicks=250) public static void eightSouth(GameTestHelper h){channels(h,Direction.SOUTH);}
    @GameTest(template="empty",batch="neural_west",timeoutTicks=250) public static void eightWest(GameTestHelper h){channels(h,Direction.WEST);}
    @GameTest(template="empty",batch="neural_east",timeoutTicks=250) public static void eightEast(GameTestHelper h){channels(h,Direction.EAST);}
    @GameTest(template="empty",batch="neural_up",timeoutTicks=250) public static void eightUp(GameTestHelper h){channels(h,Direction.UP);}
    @GameTest(template="empty",batch="neural_down",timeoutTicks=250) public static void eightDown(GameTestHelper h){channels(h,Direction.DOWN);}
    private static void channels(GameTestHelper h,Direction face){
        var origin=h.absolutePos(POS);var controller=origin.relative(face.getOpposite());var level=h.getLevel();
        level.setBlock(controller,AEBlocks.CONTROLLER.block().defaultBlockState(),3);
        level.setBlock(controller.relative(face.getOpposite()),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        level.setBlock(origin,SympatheticRegistration.BLOCK.get().defaultBlockState(),3);
        var unit=(SympatheticBlockEntity)level.getBlockEntity(origin);var endpoints=new ArrayList<IManagedGridNode>();
        h.runAtTickTime(35,()->{
            for(var d:Direction.values()){
                h.assertTrue(level.getCapability(AECapabilities.IN_WORLD_GRID_NODE_HOST,origin)==unit,"Real AE host capability "+d);
                h.assertTrue(GridHelper.getExposedNode(level,origin,d)==unit.node.getNode(),"Six exposed node faces "+d);
                h.assertTrue(unit.getCableConnectionType(d)==appeng.api.util.AECableType.COVERED,"Standard cable connection "+d);
            }
            h.assertTrue(unit.node.getNode().getMaxChannels()==8&&!unit.node.getNode().hasFlag(GridFlags.DENSE_CAPACITY)&&!unit.node.getNode().hasFlag(GridFlags.REQUIRE_CHANNEL),"Eight-channel conductor uses no channel for itself");
            h.assertTrue(unit.node.getNode().getInWorldConnections().containsKey(face.getOpposite()),"Physical controller connection on "+face.getOpposite());
            // Real adjacent terminal on the output face, plus seven actual channel consumers.
            var target=origin.relative(face);level.setBlock(target,AEBlocks.INTERFACE.block().defaultBlockState(),3);
            h.runAfterDelay(5,()->{
                var output=GridHelper.getNodeHost(level,target).getGridNode(face.getOpposite());
                h.assertTrue(unit.node.getNode().getInWorldConnections().containsKey(face),"Physical output connection on "+face);
                for(int i=0;i<7;i++){
                    var node=GridHelper.createManagedNode(new Object(),new IGridNodeListener<Object>(){@Override public void onSaveChanges(Object host,IGridNode n){}}).setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(0);
                    node.create(level,target);endpoints.add(node);GridHelper.createConnection(output,node.getNode());
                }
                h.runAfterDelay(65,()->{
                    h.assertTrue(endpoints.stream().allMatch(IManagedGridNode::isActive)&&output.isActive()&&unit.node.getNode().getUsedChannels()==8,"Eight real consumers active through "+face);
                    h.assertTrue(unit.online(),"Powered device is online");jade(h,unit,"online");
                    var extra=GridHelper.createManagedNode(new Object(),new IGridNodeListener<Object>(){@Override public void onSaveChanges(Object host,IGridNode n){}}).setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(0);
                    extra.create(level,target);endpoints.add(extra);GridHelper.createConnection(output,extra.getNode());
                    h.runAfterDelay(55,()->{
                        long active=endpoints.stream().filter(IManagedGridNode::isActive).count()+(output.isActive()?1:0);
                        h.assertTrue(active<=8&&unit.node.getNode().getUsedChannels()<=8,"Ninth consumer never expands to dense capacity; active="+active);
                        extra.destroy();endpoints.remove(extra);
                        h.runAfterDelay(50,()->{
                            h.assertTrue(endpoints.stream().allMatch(IManagedGridNode::isActive)&&output.isActive(),"Removing ninth restores all eight consumers");
                            var node=unit.node.getNode();level.removeBlock(origin,false);
                            h.assertTrue(unit.isRemoved()&&!unit.node.isReady()&&!unit.online()&&output.getGrid()!=GridHelper.getExposedNode(level,controller,face).getGrid(),"Removal destroys node and splits physical grid");jade(h,unit,"offline");
                            endpoints.forEach(IManagedGridNode::destroy);h.succeed();
                        });
                    });
                });
            });
        });
    }
    private static void jade(GameTestHelper h,SympatheticBlockEntity unit,String expected){
        if(!net.neoforged.fml.ModList.get().isLoaded("jade"))return;
        var accessor=(snownee.jade.api.BlockAccessor)java.lang.reflect.Proxy.newProxyInstance(SympatheticUnitGameTests.class.getClassLoader(),new Class[]{snownee.jade.api.BlockAccessor.class},(p,m,a)->m.getName().equals("getBlockEntity")?unit:null);
        var tag=new CompoundTag();org.ae2ts.ae2ts.integration.jade.TimeMachineJadePlugin.Provider.INSTANCE.appendServerData(tag,accessor);
        h.assertTrue(tag.getString("ae2ts:device_status").equals(expected),"Actual Jade provider server data "+expected);
    }
    @GameTest(template="empty",batch="neural_lifecycle",timeoutTicks=210)
    public static void nodeReloadPersistenceOfflineAndMining(GameTestHelper h){
        h.setBlock(POS,SympatheticRegistration.BLOCK.get());var unit=(SympatheticBlockEntity)h.getBlockEntity(POS);
        h.runAtTickTime(20,()->{
            h.assertTrue(!unit.online(),"Unpowered device is offline");jade(h,unit,"offline");unit.node.setOwningPlayerId(42);
            var saved=unit.saveWithoutMetadata(h.getLevel().registryAccess());
            var restored=new SympatheticBlockEntity(unit.getBlockPos(),unit.getBlockState());restored.setLevel(h.getLevel());restored.loadWithComponents(saved,h.getLevel().registryAccess());
            var remote=unit.getBlockPos().east(12);h.getLevel().getChunkAt(remote);
            SympatheticBlockEntity.tick(h.getLevel(),remote,restored);
            h.assertTrue(restored.node.getNode().getOwningPlayerId()==42,"Loaded node restores actual saved owner after native initialization");restored.setRemoved();
            var first=unit.node;unit.onChunkUnloaded();h.assertTrue(!first.isReady()&&!unit.online(),"Chunk unload destroys original node");unit.clearRemoved();
            h.runAfterDelay(5,()->{
                h.assertTrue(unit.node!=first&&unit.node.isReady()&&unit.node.getNode().getOwningPlayerId()==42,"Same BE reentry recreates node with saved owner");
                h.setBlock(POS.east(),AEBlocks.CREATIVE_ENERGY_CELL.block());
                h.runAfterDelay(50,()->{
                    h.assertTrue(unit.online(),"Actual power restores online state");jade(h,unit,"online");h.setBlock(POS.east(),Blocks.AIR);
                    h.runAfterDelay(50,()->{
                        h.assertTrue(!unit.online(),"Power removal restores offline state");jade(h,unit,"offline");
                        var state=unit.getBlockState();var pick=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
                        h.assertTrue(pick.isCorrectToolForDrops(state),"Iron pick mines the machine");
                        var loot=net.minecraft.world.level.block.Block.getDrops(state,h.getLevel(),unit.getBlockPos(),unit,null,pick);
                        h.assertTrue(loot.size()==1&&loot.getFirst().is(SympatheticRegistration.ITEM.get())&&loot.getFirst().getCount()==1,"Actual loot drops one machine");h.succeed();
                    });
                });
            });
        });
    }
}
