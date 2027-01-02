package org.ae2ts.ae2ts;
import Item.ModItem;
import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.api.networking.security.IActionSource;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.*;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MotherCompatGameTests {
 private record Pair(Block block,AEItemKey item){}
 private static final Map<String,String> CRYSTAL_SCIENCE = Map.of(
     "nether_quartz", "minecraft:quartz",
     "charged_certus_quartz", "ae2:charged_certus_quartz_crystal",
     "energized_fluix", "neoecoae:energized_fluix_crystal",
     "fluix", "ae2:fluix_crystal",
     "ender_quartz", "ae2cs:ender_quartz",
     "quantum", "ae2cs:quantum_crystal",
     "redstone", "appflux:redstone_crystal",
     "resonating", "ae2cs:resonating_crystal",
     "link", "ae2cs:link_crystal",
     "meteor", "ae2cs:meteor_crystal");

 private static List<Pair> crystalSciencePairs(GameTestHelper h) {
  var pairs = new ArrayList<Pair>();
  if (!net.neoforged.fml.ModList.get().isLoaded("ae2cs")) return pairs;
  CRYSTAL_SCIENCE.forEach((name, output) -> {
   var id = ResourceLocation.parse("ae2cs:" + name + "_budding_rock");
   var product = ResourceLocation.parse(output);
   if ((name.equals("redstone") || name.equals("energized_fluix"))
       && !net.neoforged.fml.ModList.get().isLoaded(product.getNamespace())) return;
   h.assertTrue(BuiltInRegistries.BLOCK.containsKey(id), "Missing Crystal Science mother " + id);
   h.assertTrue(BuiltInRegistries.ITEM.containsKey(product), "Missing cluster product " + product);
   pairs.add(new Pair(BuiltInRegistries.BLOCK.get(id), AEItemKey.of(BuiltInRegistries.ITEM.get(product))));
  });
  return pairs;
 }

 @GameTest(template="empty",batch="motherMappings")
 public static void crystalScienceRecipesFollowInstalledProducts(GameTestHelper h) {
  var expected = crystalSciencePairs(h);
  var recipes = InterfaceProductionRecipes.all(h.getLevel()).stream()
      .filter(holder -> holder.id().getNamespace().equals("ae2ts")
          && holder.id().getPath().startsWith("interface_production/mother_ae2cs_"))
      .map(holder -> holder.value()).toList();
  h.assertTrue(recipes.size() == expected.size() * 3, "Unexpected Crystal Science recipe count " + recipes.size());
  for (var pair : expected) {
   var matches = recipes.stream().filter(r -> r.target(pair.block().defaultBlockState())).toList();
   h.assertTrue(matches.size() == 3 && matches.stream().map(InterfaceProductionRecipe::tier).distinct().count() == 3
       && matches.stream().allMatch(r -> r.kind().equals("mother") && r.form().equals("part")
           && r.interval() == 10 && r.markerPerItem() == 0 && r.products(List.of()).equals(List.of(pair.item()))),
       "Expected three production tiers and a single matching JEI output for " + pair.block());
  }
  h.succeed();
 }

 private static List<Pair> pairs(GameTestHelper h){
  var list=crystalSciencePairs(h);
  String[][] groups={
   {"data_energistics","data_dust","budding_data_crystal_1","budding_data_crystal_2","budding_data_crystal_3","budding_data_crystal_4"},
   {"molecularmanipulator","star_marrow_crystal","flawless_star_marrow_parent_rock","flawed_star_marrow_parent_rock","damaged_star_marrow_parent_rock","heavily_damaged_star_marrow_parent_rock"},
   {"extendedae","entro_crystal","entro_budding_fully","entro_budding_mostly","entro_budding_half","entro_budding_hardly"},
   {"extendedae_plus","lattra_crystal","lattra_budding_fully","lattra_budding_mostly","lattra_budding_half","lattra_budding_hardly"},
   {"neoecoae","energized_crystal","flawless_budding_energized_crystal","flawed_budding_energized_crystal","chipped_budding_energized_crystal","damaged_budding_energized_crystal"},
   {"neoecoprototype","grette_crystal","flawless_budding_grette","flawed_budding_grette","chipped_budding_grette","damaged_budding_grette"},
   {"ae2lt","overload_crystal","flawless_budding_overload_crystal","flawed_budding_overload_crystal","cracked_budding_overload_crystal","damaged_budding_overload_crystal"},
   {"ae2_gvt","paradox_crystal","almost_flawless_budding_paradox","flawed_budding_paradox","chipped_budding_paradox","damaged_budding_paradox"},
   {"ae2_gvt","gravity_crystal","black_hole"},
   {"ae2_gvt","antigravity_crystal","white_hole"}};
  for(var group:groups){
   if(!net.neoforged.fml.ModList.get().isLoaded(group[0]))continue;
   var product=ResourceLocation.parse(group[0]+":"+group[1]);h.assertTrue(BuiltInRegistries.ITEM.containsKey(product),"Real optional product exists "+product);
   for(int i=2;i<group.length;i++){var id=ResourceLocation.parse(group[0]+":"+group[i]);h.assertTrue(BuiltInRegistries.BLOCK.containsKey(id),"Real optional mother exists "+id);list.add(new Pair(BuiltInRegistries.BLOCK.get(id),AEItemKey.of(BuiltInRegistries.ITEM.get(product))));}
  }
  list.add(new Pair(SpatialCrystalRegistration.MOTHER_ROCK.get(),AEItemKey.of(SpatialCrystalRegistration.CRYSTAL.get())));return list;
 }
 private static long buffered(TimeTechInterfacePart part,AEKey key){long count=0;for(int i=0;i<part.getReturnInventory().size();i++)if(key.equals(part.getReturnInventory().getKey(i)))count+=part.getReturnInventory().getAmount(i);return count;}
 private static void atBoundary(GameTestHelper h,Runnable action){long delay=Math.floorMod(-h.getLevel().getGameTime(),10);h.runAfterDelay(delay==0?10:delay,action);}
 @GameTest(template="empty",batch="motherMappings") public static void realRegistryMappingsAndUnsupportedBlocks(GameTestHelper h){
  for(var pair:pairs(h))h.assertTrue(pair.item().equals(TimePartAttachedProduction.motherProduct(h.getLevel(),pair.block().defaultBlockState())),"Exact registered mother output "+BuiltInRegistries.BLOCK.getKey(pair.block()));
  var grette = InterfaceProductionRecipes.all(h.getLevel()).stream()
      .filter(r -> r.id().toString().startsWith("ae2ts:interface_production/mother_neoecoprototype_"))
      .map(r -> r.value()).toList();
  boolean ecp = net.neoforged.fml.ModList.get().isLoaded("neoecoprototype");
  h.assertTrue(grette.size() == (ecp ? 3 : 0), "Grette recipes follow ECP availability");
  for (var recipe : grette) {
   h.assertTrue(recipe.targets().size() == 4 && recipe.form().equals("part") && recipe.interval() == 10
       && recipe.results().equals(List.of("neoecoprototype:grette_crystal")), "Four Grette mothers yield only crystals");
  }
  if(net.neoforged.fml.ModList.get().isLoaded("data_energistics"))h.assertTrue(TimePartAttachedProduction.motherProduct(h.getLevel(),BuiltInRegistries.BLOCK.get(ResourceLocation.parse("data_energistics:budding_data_crystal_0")).defaultBlockState())==null,"Inactive data mother excluded");
  for(var block:List.of(Blocks.STONE,Blocks.DIAMOND_BLOCK,Blocks.AMETHYST_BLOCK))h.assertTrue(TimePartAttachedProduction.motherProduct(h.getLevel(),block.defaultBlockState())==null,"Ordinary named crystal/mineral blocks never guessed");h.succeed();
 }
 @GameTest(template="empty",batch="motherPaid0",timeoutTicks=180) public static void actualTimePartAllLoadedMothersExactFee(GameTestHelper h){paid(h,0,30_000,1000);}
 @GameTest(template="empty",batch="motherPaid1",timeoutTicks=180) public static void actualCatchupPartAllLoadedMothersExactFee(GameTestHelper h){paid(h,1,300_000,100_000);}
 @GameTest(template="empty",batch="motherPaid2",timeoutTicks=180) public static void actualSurpassPartAllLoadedMothersExactFee(GameTestHelper h){paid(h,2,1_000_000,5_000_000);}
 private static void paid(GameTestHelper h,int tier,long fee,long yield){
  var part=TimeAttachedProductionGameTests.setup(h,tier,false);TimeAttachedProductionGameTests.rejectBoth(part);
  var l=h.getLevel();var target=h.absolutePos(new BlockPos(2,2,1));
  h.runAfterDelay(80,()->atBoundary(h,()->{
   var markers=new KeyCounter();var marker=AEItemKey.of(Items.COBBLESTONE);
   part.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
    public Component getDescription(){return Component.literal("Finite mother marker source");}
    public void getAvailableStacks(KeyCounter out){out.addAll(markers);}
    public long extract(AEKey k,long n,Actionable a,IActionSource s){long got=Math.min(n,markers.get(k));if(a==Actionable.MODULATE)markers.remove(k,got);return got;}
   }));
   part.timeLogic().getConfig().setStack(8,new GenericStack(marker,1));
   long original=l.getGameTime(),initial=original;
   try{
    for(var pair:pairs(h)){
     part.timeLogic().getConfig().clear();
     if(TimePartAttachedProduction.requiresMarker(pair.block().defaultBlockState()))part.timeLogic().getConfig().setStack(8,new GenericStack(marker,1));
     l.setBlock(target,pair.block().defaultBlockState(),3);part.getReturnInventory().clear();part.attachedProduction().clear();
     markers.set(marker,yield*1000);
     var inv=TimeAttachedProductionGameTests.network(part);var source=part.timeLogic().source();inv.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,source);
     TimeAttachedProductionGameTests.fund(part,fee-1);h.assertTrue(TimeAttachedProductionGameTests.balance(part)==fee-1,"Fixture funding accepted before production "+pair.block());l.getServer().getWorldData().overworldData().setGameTime(initial);
     part.attachedProduction().tick();h.assertTrue(TimeAttachedProductionGameTests.balance(part)==fee-1&&part.getReturnInventory().isEmpty(),"Short1mB never consumes or produces "+pair.block());
     TimeAttachedProductionGameTests.fund(part,1);l.getServer().getWorldData().overworldData().setGameTime(initial+10);
     part.attachedProduction().tick();part.attachedProduction().tick();
     h.assertTrue(TimeAttachedProductionGameTests.balance(part)==0&&buffered(part,pair.item())==yield,"Real attached production exact tier batch and one fee "+pair.block());
     h.assertTrue(markers.get(marker)==(TimePartAttachedProduction.requiresMarker(pair.block().defaultBlockState())?0:yield*1000),"Only Gravity Tech paid production consumes marker quantity");
     h.assertTrue(l.getBlockState(target).is(pair.block()),"Mother block preserved after paid production");
     var nbt=new net.minecraft.nbt.CompoundTag();part.writeToNBT(nbt,l.registryAccess());
     part.getReturnInventory().clear();part.getReturnInventory().readFromChildTag(nbt,"Ae2tsReturnBuffer",l.registryAccess());h.assertTrue(buffered(part,pair.item())==yield,"Exact real product persists in part return-buffer NBT");
     initial+=20;
    }
   }finally{l.getServer().getWorldData().overworldData().setGameTime(original);l.removeBlock(target,false);}
   h.succeed();
  }));
 }
 @GameTest(template="empty", batch="motherThreshold", timeoutTicks=180)
 public static void motherReplenishmentRequiresSurplusAndKeepsTime(GameTestHelper h) {
  var part = TimeAttachedProductionGameTests.setup(h, 2, false);
  TimeAttachedProductionGameTests.rejectBoth(part);
  part.setInfinityMode(true);
  var drive = (appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
  drive.getInternalInventory().setItemDirect(0, ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
  var level = h.getLevel();
  var target = h.absolutePos(new BlockPos(2,2,1));
  h.runAfterDelay(80, () -> atBoundary(h, () -> {
   var stock = new KeyCounter();
   var storage = new MEStorage() {
    public Component getDescription() { return Component.literal("Mother output"); }
    public void getAvailableStacks(KeyCounter out) { out.addAll(stock); }
    public long insert(AEKey key, long n, Actionable action, IActionSource source) {
     if (!(key instanceof AEItemKey)) return 0;
     long accepted = Math.min(n, Long.MAX_VALUE - stock.get(key));
     if (action == Actionable.MODULATE) stock.add(key, accepted);
     return accepted;
    }
   };
   part.timeLogic().grid().getStorageService().addGlobalStorageProvider(m -> m.mount(storage));
   long threshold = TimeInfinityOreProduction.TIME_THRESHOLD_MB;
   TimeAttachedProductionGameTests.fund(part, threshold);
   var targets = pairs(h);
   for (var pair : targets) {
    level.setBlock(target, pair.block().defaultBlockState(), 3);
    part.attachedProduction().clear();
    h.assertTrue(part.attachedProduction().hasTarget(), "Mother must take priority over ores " + pair.block());
    part.attachedProduction().tick();
    h.assertTrue(stock.isEmpty() && part.getReturnInventory().isEmpty()
        && TimeAttachedProductionGameTests.balance(part) == threshold, "No production at threshold " + pair.block());
   }
   TimeAttachedProductionGameTests.fund(part, 1);
   for (var pair : targets) {
    stock.clear();
    stock.set(pair.item(), 7);
    level.setBlock(target, pair.block().defaultBlockState(), 3);
    part.attachedProduction().clear();
    part.attachedProduction().tick();
    h.assertTrue(stock.get(pair.item()) == Long.MAX_VALUE && part.getReturnInventory().isEmpty()
        && TimeAttachedProductionGameTests.balance(part) == threshold + 1, "Fill without payment " + pair.block());
   }
   h.succeed();
  }));
 }
 @GameTest(template="empty",batch="motherInfinite",timeoutTicks=180) public static void actualInfinitePartAllLoadedMothersUsesAcceptedCapacity(GameTestHelper h){
  var part=TimeAttachedProductionGameTests.setup(h,2,false);TimeAttachedProductionGameTests.rejectBoth(part);part.setInfinityMode(true);
  var l=h.getLevel();var target=h.absolutePos(new BlockPos(2,2,1));var stock=new KeyCounter();
  var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));drive.getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
  h.runAfterDelay(80,()->atBoundary(h,()->{
   var storage=new MEStorage(){public Component getDescription(){return Component.literal("Limited capacity mother output");}
    public long insert(AEKey key,long n,Actionable action,IActionSource source){long amount=Math.min(n,Math.max(0,123-stock.get(key)));if(action==Actionable.MODULATE)stock.add(key,amount);return amount;}
    public void getAvailableStacks(KeyCounter out){out.addAll(stock);}};
   part.timeLogic().grid().getStorageService().addGlobalStorageProvider(m->m.mount(storage));
   long original=l.getGameTime(),initial=original;try{
    for(var pair:pairs(h)){stock.clear();l.setBlock(target,pair.block().defaultBlockState(),3);part.getReturnInventory().clear();part.attachedProduction().clear();l.getServer().getWorldData().overworldData().setGameTime(initial);
     part.attachedProduction().tick();h.assertTrue(stock.get(pair.item())==123&&part.getReturnInventory().isEmpty(),"Infinity only generates real accepted room "+pair.block());
     l.getServer().getWorldData().overworldData().setGameTime(initial+10);part.attachedProduction().tick();h.assertTrue(stock.get(pair.item())==123&&part.getReturnInventory().isEmpty(),"Full network never buffers phantom overflow");initial+=20;
    }
   }finally{l.getServer().getWorldData().overworldData().setGameTime(original);l.removeBlock(target,false);}
   h.succeed();
  }));
 }
 @GameTest(template="empty",batch="motherReload") public static void dataPackSingleAndArraySchemasReplaceAtomically(GameTestHelper h){
  try{
   var cls=TimeMotherRockProducts.class;var field=cls.getDeclaredField("products");field.setAccessible(true);var saved=field.get(null);
   var apply=cls.getDeclaredMethod("apply",Map.class,net.minecraft.server.packs.resources.ResourceManager.class,net.minecraft.util.profiling.ProfilerFiller.class);apply.setAccessible(true);
   try{
    var listener=new TimeMotherRockProducts();var json=com.google.gson.JsonParser.parseString("{\"block\":\"minecraft:stone\",\"product\":\"minecraft:diamond\"}");
    apply.invoke(listener,Map.of(ResourceLocation.parse("fixture:single"),json),null,null);h.assertTrue(TimeMotherRockProducts.product(Blocks.STONE).equals(AEItemKey.of(Items.DIAMOND)),"Original single-block datapack schema preserved");
    json=com.google.gson.JsonParser.parseString("{\"blocks\":[\"minecraft:stone\",\"minecraft:cobblestone\"],\"product\":\"minecraft:emerald\"}");
    apply.invoke(listener,Map.of(ResourceLocation.parse("fixture:many"),json),null,null);h.assertTrue(TimeMotherRockProducts.product(Blocks.STONE).equals(AEItemKey.of(Items.EMERALD))&&TimeMotherRockProducts.product(Blocks.COBBLESTONE).equals(AEItemKey.of(Items.EMERALD)),"Multi-block data contract loaded");
    json=com.google.gson.JsonParser.parseString("{\"optional\":true,\"blocks\":[\"absent:mother\"],\"product\":\"absent:gem\"}");apply.invoke(listener,Map.of(ResourceLocation.parse("fixture:absent"),json),null,null);
    h.assertTrue(TimeMotherRockProducts.product(Blocks.STONE)==null,"Missing optional mod clears stale mappings without guessed fallback");
   }finally{field.set(null,saved);}
  }catch(ReflectiveOperationException e){throw new RuntimeException(e);}h.succeed();
 }
}
