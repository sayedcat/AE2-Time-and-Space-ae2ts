package org.ae2ts.ae2ts;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.*;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.magic.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import java.util.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeMagicGameTests {
 public static final BlockPos P=new BlockPos(12,6,12);
 public static ResourceLocation id(String id){return ResourceLocation.parse(id);}
 public static Block block(String id){return BuiltInRegistries.BLOCK.get(id(id));}
 public record Fixture(TimeMagicHost host,IPatternDetails pattern,KeyCounter[] inputs,ItemStack output,int kind){}
 public static void interact(net.minecraft.server.level.ServerPlayer p,BlockPos pos){net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p,net.minecraft.world.InteractionHand.MAIN_HAND,pos,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),Direction.UP,pos,false)));}
 public static Fixture setup(GameTestHelper h,int kind,boolean extended){
  String name=switch(kind){case 0->"ars_nouveau:enchanting_apparatus";case 1->"malum:spirit_altar";default->"occultism:golden_sacrificial_bowl";};
  var pool=new KeyCounter();ItemStack output;
  if(kind==0){
   h.setBlock(P.below(),block("ars_nouveau:arcane_core"));h.setBlock(P.offset(2,0,0),block("ars_nouveau:arcane_pedestal"));
   var center=new ItemStack(Items.PAINTING);var extra=new ItemStack(BuiltInRegistries.ITEM.get(id("ars_nouveau:starbuncle_shards")));
   var input=new com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput(center,List.of(extra),null);
   var r=com.hollingsworth.arsnouveau.common.crafting.recipes.IEnchantingRecipe.getRecipe(h.getLevel(),input);output=r.value().assemble(input,h.getLevel().registryAccess());pool.add(AEItemKey.of(center),1);pool.add(AEItemKey.of(extra),1);
  }else if(kind==1){
   var r=h.getLevel().getRecipeManager().getAllRecipesFor(com.sammy.malum.registry.common.recipe.MalumRecipeTypes.SPIRIT_INFUSION.get()).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).filter(x->!x.extraInputs.isEmpty()&&x.extraInputs.size()<=4&&x.spirits.size()<=4&&!x.carryOverComponentData).findFirst().orElseThrow();
   var center=r.input.getItems()[0];pool.add(AEItemKey.of(center),r.input.count());for(var spirit:r.spirits)pool.add(AEItemKey.of(spirit.asItemStack()),spirit.count());int i=0;
   for(var extra:r.extraInputs){pool.add(AEItemKey.of(extra.getItems()[0]),extra.count());h.setBlock(P.offset(2+i%2,0,2+i/2),block("malum:runewood_item_pedestal"));i++;}
   output=r.getOutput(h.getLevel(),center);
  }else{
   var r=(com.klikli_dev.occultism.crafting.recipe.RitualRecipe)h.getLevel().getRecipeManager().byKey(id("occultism:ritual/craft_fragile_soul_gem")).orElseThrow().value();
   r.getPentacle().place(h.getLevel(),h.absolutePos(P),Rotation.NONE);pool.add(AEItemKey.of(r.getActivationItemStack()[0]),1);int i=0;
   for(var ingredient:r.getIngredients()){pool.add(AEItemKey.of(ingredient.getItems()[0]),1);var pos=P.offset(-2+i*2,0,0);if(pos.equals(P))pos=P.offset(0,0,2);h.setBlock(pos,block("occultism:sacrificial_bowl"));i++;}
   output=r.getResultItem(h.getLevel().registryAccess()).copy();
  }
  h.setBlock(P,block(name));var host=(TimeMagicHost)h.getBlockEntity(P);
  var player=GameTestPlayers.create(h);try{
   player.setShiftKeyDown(true);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.MOLECULAR_SCISSORS.toStack());interact(player,host.getBlockEntity().getBlockPos());h.assertTrue(host.ae2ts$timeMagic().infiltrated,"Scissors infiltrates original block entity");
   player.setShiftKeyDown(false);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,(extended?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).toStack());interact(player,host.getBlockEntity().getBlockPos());h.assertTrue(host.ae2ts$timeMagic().installed(),"Real provider embedded");
  }finally{player.connection.disconnect(Component.literal("done"));}
  var encoded=PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(pool.spliterator(),false).map(e->new GenericStack(e.getKey(),e.getLongValue())).toList(),List.of(new GenericStack(AEItemKey.of(output),output.getCount())));
  host.getLogic().getPatternInv().setItemDirect(host.ae2ts$timeMagic().capacity()-1,encoded);host.getLogic().updatePatterns();h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());
  return new Fixture(host,PatternDetailsHelper.decodePattern(encoded,h.getLevel()),new KeyCounter[]{pool},output,kind);
 }
 public static long returned(Fixture f){var inv=f.host.getLogic().getReturnInv();long n=0;for(int i=0;i<inv.size();i++)if(AEItemKey.of(f.output).equals(inv.getKey(i)))n+=inv.getAmount(i);return n;}
 private static int duration(int kind){return kind==0?210:kind==1?900:4000;}
 private static void once(GameTestHelper h,int kind){var f=setup(h,kind,kind==1);h.runAtTickTime(100,()->{
  h.assertTrue(f.host.getActionableNode()!=null&&f.host.getActionableNode().isActive(),"Native provider network powered");
  h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Genuine recipe dispatch "+f.host.ae2ts$timeMagic().status);
  h.assertTrue(returned(f)==0,"No product invented at dispatch");
  h.runAfterDelay(1,()->h.assertTrue(returned(f)==0&&f.host.ae2ts$timeMagic().task,"Automatic native recipe no longer completes in one tick"));
  h.runAfterDelay(kind==0?209:kind==1?299:19,()->h.assertTrue(returned(f)==0,"Original native duration is preserved"));
  if(kind==0)h.runAfterDelay(210,()->h.assertTrue(returned(f)==f.output.getCount(),"Automatic apparatus completes at native 210 ticks"));
  if(kind==1)h.runAfterDelay(40,()->{var c=(com.sammy.malum.common.block.curiosities.spirit_altar.SpiritAltarBlockEntity)f.host;h.assertTrue(c.progress==40&&c.extrasInventory.isEmpty(),"Native altar advances one tick and preserves staged pedestal consumption");});
  if(kind==2)h.runAfterDelay(40,()->{var c=(com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity)f.host;h.assertTrue(c.currentTime==2&&c.ritualActive,"Native tier-one ritual advances one recipe second per twenty ticks");});
  h.succeedWhen(()->{h.assertTrue(returned(f)==f.output.getCount()&&!f.host.ae2ts$timeMagic().task,"Native recipe eventually completes "+f.host.ae2ts$timeMagic().status+" return="+returned(f));h.assertTrue(f.inputs[0].isEmpty(),"Real input batch consumed");});
 });}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void arsNativeDuration(GameTestHelper h){once(h,0);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void malumNativeDuration(GameTestHelper h){once(h,1);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void occultNativeDuration(GameTestHelper h){once(h,2);}
 private static void menu(GameTestHelper h,int kind){var f=setup(h,kind,true);h.runAtTickTime(100,()->{var p=GameTestPlayers.create(h);try{
  var pos=f.host.getBlockEntity().getBlockPos();p.teleportTo(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND));interact(p,pos);
  h.assertTrue(p.containerMenu instanceof TimeMagicMenu,"Held-item ordinary right click opens pattern management");var m=(TimeMagicMenu)p.containerMenu;h.assertTrue(m.stillValid(p),"Pattern menu remains valid across native container checks");h.assertTrue(m.pages()==2&&m.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN).size()==72,"Extended provider has 72 slots");var slots=m.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN);var last=slots.get(71).getItem().copy();m.clicked(slots.get(71).index,0,net.minecraft.world.inventory.ClickType.PICKUP,p);h.assertTrue(ItemStack.matches(last,slots.get(71).getItem()),"Hidden slots protected");m.selectPage(1);h.assertTrue(slots.get(71).isActive()&&!slots.getFirst().isActive(),"Correct page slots activate");p.closeContainer();
  h.getLevel().destroyBlock(pos,true,p);var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(2));h.assertTrue(drops.stream().filter(i->i.getItem().is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get())).mapToInt(i->i.getItem().getCount()).sum()==1,"Mining returns actual provider exactly once");h.assertTrue(drops.stream().anyMatch(i->i.getItem().is(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem())),"Encoded pattern preserved");h.succeed();
 }finally{p.connection.disconnect(Component.literal("done"));}});}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void arsDirectUiPaginationMining(GameTestHelper h){menu(h,0);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void malumDirectUiPaginationMining(GameTestHelper h){menu(h,1);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void occultDirectUiPaginationMining(GameTestHelper h){menu(h,2);}
 private static void reload(GameTestHelper h,int kind){var f=setup(h,kind,true);h.runAtTickTime(100,()->{
  h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Native dispatch before reload "+f.host.ae2ts$timeMagic().status);h.setBlock(P.above(),Blocks.AIR);
  var core=f.host.getBlockEntity();var tag=core.saveWithFullMetadata(h.getLevel().registryAccess());var copy=net.minecraft.world.level.block.entity.BlockEntity.loadStatic(core.getBlockPos(),core.getBlockState(),tag,h.getLevel().registryAccess());h.getLevel().removeBlockEntity(core.getBlockPos());h.getLevel().setBlockEntity(copy);var host=(TimeMagicHost)copy;var next=new Fixture(host,f.pattern,f.inputs,f.output,kind);
  h.assertTrue(host.ae2ts$timeMagic().task&&host.ae2ts$timeMagic().capacity()==72,"Native NBT retains task and extended provider");h.runAfterDelay(30,()->{h.assertTrue(returned(next)==0,"Offline task paused");h.setBlock(P.above(),AEBlocks.CREATIVE_ENERGY_CELL.block());h.succeedWhen(()->h.assertTrue(returned(next)==f.output.getCount()&&!host.ae2ts$timeMagic().task,"Reloaded actual inputs finish once "+host.ae2ts$timeMagic().status));});
 });}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void arsNbtOfflineResume(GameTestHelper h){reload(h,0);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void malumNbtOfflineResume(GameTestHelper h){reload(h,1);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void occultNbtOfflineResume(GameTestHelper h){reload(h,2);}
 private static void full(GameTestHelper h,int kind){var f=setup(h,kind,false);h.runAtTickTime(100,()->{var inv=f.host.getLogic().getReturnInv();for(int i=0;i<inv.size();i++)inv.setStack(i,new GenericStack(AEItemKey.of(Items.DIRT),64));h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Can start with full return");h.runAfterDelay(duration(kind),()->{h.assertTrue(f.host.ae2ts$timeMagic().completed&&f.host.ae2ts$timeMagic().task,"Native-duration output buffered once: "+f.host.ae2ts$timeMagic().status);h.runAfterDelay(10,()->{inv.setStack(0,null);h.runAfterDelay(1,()->{h.assertTrue(returned(f)==f.output.getCount()&&!f.host.ae2ts$timeMagic().task,"Full return resumes without duplicate");h.succeed();});});});});}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void arsFullReturn(GameTestHelper h){full(h,0);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void malumFullReturn(GameTestHelper h){full(h,1);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void occultFullReturn(GameTestHelper h){full(h,2);}

 public static final class Store implements MEStorage {
  public final KeyCounter items=new KeyCounter();public Component getDescription(){return Component.literal("Magic native test storage");}
  public void getAvailableStacks(KeyCounter out){out.addAll(items);}public long insert(AEKey k,long n,Actionable mode,IActionSource src){if(mode==Actionable.MODULATE)items.add(k,n);return n;}
  public long extract(AEKey k,long n,Actionable mode,IActionSource src){long a=Math.min(n,items.get(k));if(mode==Actionable.MODULATE)items.remove(k,a);return a;}
 }
 private static void cpu(GameTestHelper h,int kind){var f=setup(h,kind,false);h.setBlock(P.above(2),AEBlocks.CRAFTING_STORAGE_1K.block());h.runAtTickTime(100,()->{
  var store=new Store();store.items.addAll(f.inputs[0]);f.host.getActionableNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(store));var service=f.host.getActionableNode().getGrid().getCraftingService();var cpu=service.getCpus().stream().findFirst().orElseThrow();
  var plan=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(f.output),f.output.getCount()),64,false,false,f.inputs[0],new KeyCounter(),new KeyCounter(),Map.of(f.pattern,1L));
  h.assertTrue(service.submitJob(plan,null,cpu,false,new appeng.me.helpers.MachineSource(f.host)).successful(),"Real AE CPU submits native order");h.succeedWhen(()->{h.assertTrue(!cpu.isBusy()&&store.items.get(AEItemKey.of(f.output))==f.output.getCount(),"Real native output completes AE CPU order");for(var e:f.inputs[0])h.assertTrue(store.items.get(e.getKey())==0,"Native ingredients consumed once");});
 });}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void arsRealCpu(GameTestHelper h){cpu(h,0);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void malumRealCpu(GameTestHelper h){cpu(h,1);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void occultRealCpu(GameTestHelper h){cpu(h,2);}
 private static void reject(GameTestHelper h,int kind){var f=setup(h,kind,false);h.runAtTickTime(100,()->{
  var before=new KeyCounter();before.addAll(f.inputs[0]);var first=f.inputs[0].iterator().next();f.inputs[0].remove(first.getKey(),1);h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Missing actual ingredient rejects dispatch");h.assertFalse(f.host.ae2ts$timeMagic().task,"Rejected batch creates no owned task");f.inputs[0].clear();f.inputs[0].addAll(before);
  if(kind==0){var pos=P.below();var old=h.getBlockState(pos);h.setBlock(pos,Blocks.AIR);h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Missing arcane core rejects atomically");h.setBlock(pos,old);((com.hollingsworth.arsnouveau.common.block.tile.ArcanePedestalTile)h.getBlockEntity(P.offset(2,0,0))).setStack(new ItemStack(Items.DIRT));}
  else if(kind==1)((com.sammy.malum.common.block.curiosities.spirit_altar.SpiritAltarBlockEntity)f.host).inventory.setStackInSlot(0,new ItemStack(Items.DIRT));
  else ((com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity)f.host).itemStackHandler.setStackInSlot(0,new ItemStack(Items.DIRT));
  h.assertFalse(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Occupied device or pedestal preserves foreign material");for(var e:before)h.assertTrue(f.inputs[0].get(e.getKey())==e.getLongValue(),"Reject preserves exact input batch");h.succeed();
 });}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void arsReject(GameTestHelper h){reject(h,0);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void malumReject(GameTestHelper h){reject(h,1);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void occultReject(GameTestHelper h){reject(h,2);}
 private static void manual(GameTestHelper h,int kind){var f=setup(h,kind,false);h.runAtTickTime(100,()->{
  h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Native manual fixture material distribution");f.host.ae2ts$timeMagic().task=false;
  h.runAfterDelay(1,()->{h.assertTrue(returned(f)==0&&f.host.ae2ts$timeMagic().pending.isEmpty(),"Unowned ordinary native reaction retains original duration");
   if(kind==0)h.assertTrue(((com.hollingsworth.arsnouveau.common.block.tile.EnchantingApparatusTile)f.host).isCrafting,"Ordinary apparatus still crafting");
   if(kind==1)h.assertTrue(!((com.sammy.malum.common.block.curiosities.spirit_altar.SpiritAltarBlockEntity)f.host).inventory.isEmpty(),"Ordinary altar has not consumed material");
   if(kind==2)h.assertTrue(((com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity)f.host).ritualActive,"Ordinary ritual still active");h.succeed();});
 });}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void arsManualDuration(GameTestHelper h){manual(h,0);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void malumManualDuration(GameTestHelper h){manual(h,1);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void occultManualDuration(GameTestHelper h){manual(h,2);}
 @GameTest(template="fusion_empty",timeoutTicks=5000) public static void arsSourceCostAndEnchantedComponents(GameTestHelper h){
  var f=setup(h,0,false);var recipes=com.hollingsworth.arsnouveau.api.ArsNouveauAPI.getInstance().getEnchantingApparatusRecipes(h.getLevel());
  var r=recipes.stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).filter(x->x instanceof com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantmentRecipe e&&e.enchantLevel==1&&e.sourceCost()>0&&!(e instanceof com.hollingsworth.arsnouveau.common.crafting.recipes.ReactiveEnchantmentRecipe)&&e.pedestalItems().size()<=8).map(x->(com.hollingsworth.arsnouveau.common.crafting.recipes.EnchantmentRecipe)x).findFirst().orElseThrow();
  for(int i=0;i<r.pedestalItems().size();i++)h.setBlock(P.offset(2,i/3,i%3),block("ars_nouveau:arcane_pedestal"));
  var ingredients=new ArrayList<ItemStack>();var pool=new KeyCounter();pool.add(AEItemKey.of(Items.BOOK),1);for(var ingredient:r.pedestalItems()){var stack=ingredient.getItems()[0].copyWithCount(1);ingredients.add(stack);pool.add(AEItemKey.of(stack),1);}
  var output=r.assemble(new com.hollingsworth.arsnouveau.common.crafting.recipes.ApparatusRecipeInput(new ItemStack(Items.BOOK),ingredients,null),h.getLevel().registryAccess());
  var encoded=PatternDetailsHelper.encodeProcessingPattern(java.util.stream.StreamSupport.stream(pool.spliterator(),false).map(e->new GenericStack(e.getKey(),e.getLongValue())).toList(),List.of(new GenericStack(AEItemKey.of(output),1)));f.host.getLogic().getPatternInv().setItemDirect(0,encoded);f.host.getLogic().updatePatterns();var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
  h.setBlock(P.offset(-2,0,0),block("ars_nouveau:source_jar"));var jar=(com.hollingsworth.arsnouveau.common.block.tile.SourceJarTile)h.getBlockEntity(P.offset(-2,0,0));
  h.runAtTickTime(100,()->{var inputs=new KeyCounter[]{pool};h.assertFalse(f.host.getLogic().pushPattern(pattern,inputs),"Insufficient real source refuses batch without spending ingredients");h.assertFalse(pool.isEmpty(),"No materials lost when source absent");jar.setSource(r.sourceCost()+100);h.assertTrue(f.host.getLogic().pushPattern(pattern,inputs),"Actual enchanting recipe starts with real source "+f.host.ae2ts$timeMagic().status);h.assertTrue(jar.getSource()==100,"Exact native source cost deducted once");var next=new Fixture(f.host,pattern,inputs,output,0);h.runAfterDelay(210,()->{h.assertTrue(returned(next)==1,"Actual enchanted result components match pattern at native 210t");h.assertTrue(jar.getSource()==100,"Completion does not charge source twice");h.succeed();});});
 }

}
