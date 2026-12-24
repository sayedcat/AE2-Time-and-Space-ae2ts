package org.ae2ts.ae2ts;
import java.util.*;
import appeng.api.stacks.*;
import appeng.api.parts.*;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.core.definitions.*;
import appeng.helpers.patternprovider.PatternContainer;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.provider.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ProviderUploadGameTests {
 @GameTest(template="hollow_empty",batch="upload_factory",timeoutTicks=180) public static void factory(GameTestHelper h){run(h,false);}
 @GameTest(template="hollow_empty",batch="upload_hollow",timeoutTicks=180) public static void hollow(GameTestHelper h){run(h,true);}
 static void run(GameTestHelper h,boolean large){
  var l=h.getLevel();var pos=h.absolutePos(new BlockPos(56,3,56));
  if(large)for(var c:org.ae2ts.ae2ts.hollow.HollowStructure.cells())l.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
  else for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())l.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),3);
  l.setBlock(pos.east(),ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState(),3);
  l.setBlock(pos.west(),ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState(),3);
  var host=l.getBlockEntity(pos);var first=(appeng.blockentity.crafting.PatternProviderBlockEntity)l.getBlockEntity(pos.east());var second=(appeng.blockentity.crafting.PatternProviderBlockEntity)l.getBlockEntity(pos.west());
  l.setBlock(pos.north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  var tianshu=(appeng.parts.encoding.PatternEncodingTerminalPart)PartHelper.setPart(l,pos.north(2),Direction.UP,null,(IPartItem)BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2lt:tianshu_pattern_encoding_terminal")));
  var normal=PartHelper.setPart(l,pos.north(3),Direction.UP,null,AEParts.PATTERN_ENCODING_TERMINAL.get());
  h.runAtTickTime(70,()->{
   h.assertTrue(large?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)host).formed():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)host).formed(),"Real structure formed");
   var energy=((appeng.api.networking.security.IActionHost)l.getBlockEntity(pos.north())).getActionableNode();
   for(var node:List.of(first.getMainNode().getNode(),second.getMainNode().getNode(),tianshu.getActionableNode(),normal.getActionableNode()))if(node.getGrid()!=energy.getGrid())appeng.api.networking.GridHelper.createConnection(node,energy);
   h.runAfterDelay(10,()->{
    var player=GameTestPlayers.create(h);player.setPos(pos.getCenter());
    try{
     var clazz=Class.forName("com.moakiee.ae2lt.menu.TianshuPatternEncodingTermMenu");var terminalHost=Class.forName("com.moakiee.ae2lt.logic.tianshu.terminal.TianshuPatternTerminalHost");
     var menu=(appeng.menu.me.items.PatternEncodingTermMenu)clazz.getConstructor(int.class,net.minecraft.world.entity.player.Inventory.class,terminalHost).newInstance(71,player.getInventory(),tianshu);player.containerMenu=menu;
     var targets=(List<?>)MachineReflection.call(menu,"discoverUploadTargets");
     var util=Class.forName("com.extendedae_plus.util.uploadPattern.ProviderUploadUtil");
     var available=(List<?>)util.getMethod("listAvailableProvidersFromGrid",appeng.api.networking.IGrid.class).invoke(null,energy.getGrid());
     for(var provider:List.of(first,second)){
      h.assertTrue(provider.isVisibleInTerminal()&&targets.contains(provider)&&available.contains(provider),"Both real upload discovery paths see ordinary and extended formed inlets");
      h.assertTrue(provider.getTerminalGroup().name().equals(host.getBlockState().getBlock().getName()),"Machine name identifies upload group");
     }
     var pattern=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT),1)),List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),1)));
     tianshu.getLogic().getEncodedPatternInv().setItemDirect(0,pattern);
     MachineReflection.call(menu,"uploadToProvider",player,first,0,pattern);
     h.assertTrue(ItemStack.matches(first.getLogic().getPatternInv().getStackInSlot(0),pattern)&&tianshu.getLogic().getEncodedPatternInv().getStackInSlot(0).isEmpty(),"Actual Tianshu upload consumes terminal pattern and writes actual provider");
     var plain=new appeng.menu.me.items.PatternEncodingTermMenu(72,player.getInventory(),normal);player.containerMenu=plain;normal.getLogic().getEncodedPatternInv().setItemDirect(0,pattern);
     var api=Class.forName("com.extendedae_plus.api.upload.IPatternUploadMenu");
     // Use a distinct pattern to avoid EAEP's intended duplicate suppression.
     var other=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT),1)),List.of(new GenericStack(AEItemKey.of(Items.EMERALD),1)));normal.getLogic().getEncodedPatternInv().setItemDirect(0,other);
     var outcome=util.getMethod("uploadFromEncodingMenuToNamedProvider",net.minecraft.server.level.ServerPlayer.class,api,net.minecraft.network.chat.Component.class).invoke(null,player,plain,first.getTerminalGroup().name());
     h.assertTrue(!outcome.toString().equals("FAILED")&&normal.getLogic().getEncodedPatternInv().getStackInSlot(0).isEmpty(),"EAEP actual named-group upload accepts machine group: "+outcome);
     h.assertTrue(java.util.stream.Stream.of(first,second).anyMatch(p->{var inv=p.getLogic().getPatternInv();for(int i=0;i<inv.size();i++)if(ItemStack.matches(inv.getStackInSlot(i),other))return true;return false;}),"EAEP upload reaches real ordinary or extended inlet slot");
     first.setName("Upload Custom");
     h.assertTrue(first.getTerminalGroup().name().getString().equals("Upload Custom"),"Player custom name takes precedence");
     first.getConfigManager().putSetting(appeng.api.config.Settings.PATTERN_ACCESS_TERMINAL,appeng.api.config.YesNo.NO);h.assertFalse(first.isVisibleInTerminal(),"Explicit terminal hide remains respected");
     System.out.println("PROVIDER UPLOAD PASSED hollow="+large);h.succeed();
    }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}finally{player.containerMenu=player.inventoryMenu;l.getServer().getPlayerList().remove(player);}
   });
  });
 }
}

