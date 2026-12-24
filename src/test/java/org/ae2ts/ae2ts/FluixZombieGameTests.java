package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.entity.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class FluixZombieGameTests {
 private static FluixInfectedZombie mob(GameTestHelper h){return FluixZombieRegistration.ZOMBIE.get().create(h.getLevel());}
 private static final ResourceKey<LootTable> LOOT=ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.parse("ae2ts:entities/fluix_infected_zombie"));
 private static Item crystal(){return appeng.core.definitions.AEItems.FLUIX_CRYSTAL.asItem();}
 private static List<String> goals(Object entity,String field){
  var selector=(net.minecraft.world.entity.ai.goal.GoalSelector)MachineReflection.get(entity,field);
  return selector.getAvailableGoals().stream().map(g->g.getPriority()+":"+g.getGoal().getClass().getName()).sorted().toList();
 }
 @GameTest(template="empty") public static void registeredZombieHasNativeGoalsAttributesAndDimensions(GameTestHelper h){
  var actual=mob(h);var vanilla=EntityType.ZOMBIE.create(h.getLevel());
  h.assertTrue(actual.getType()==FluixZombieRegistration.ZOMBIE.get()&&actual.getClass().getSuperclass()==Zombie.class,"Real distinct entity directly inherits zombie");
  for(var attr:List.of(Attributes.MAX_HEALTH,Attributes.MOVEMENT_SPEED,Attributes.ATTACK_DAMAGE,Attributes.ARMOR,Attributes.FOLLOW_RANGE,Attributes.SPAWN_REINFORCEMENTS_CHANCE))
   h.assertTrue(actual.getAttributeValue(attr)==vanilla.getAttributeValue(attr),"Native attribute retained: "+attr);
  h.assertTrue(goals(actual,"goalSelector").equals(goals(vanilla,"goalSelector"))&&goals(actual,"targetSelector").equals(goals(vanilla,"targetSelector")),"Exact native AI goal classes and priorities");
  h.assertTrue(actual.getBbWidth()==vanilla.getBbWidth()&&actual.getBbHeight()==vanilla.getBbHeight(),"Adult native hitbox");actual.setBaby(true);vanilla.setBaby(true);
  h.assertTrue(actual.getBbHeight()==vanilla.getBbHeight()&&actual.isBaby(),"Native baby behavior and dimensions");
  h.assertTrue(actual.getLootTable().equals(LOOT)&&actual.getType().is(net.minecraft.tags.EntityTypeTags.UNDEAD),"Custom drop table and native undead tag");h.succeed();
 }
 @GameTest(template="empty") public static void allBiomesCopyOnlyLocalZombieWeightsAndPackSizes(GameTestHelper h){
  int with=0,without=0;
  for(var biome:h.getLevel().registryAccess().registryOrThrow(Registries.BIOME)){
   var list=biome.getMobSettings().getMobs(MobCategory.MONSTER).unwrap();
   var vanilla=list.stream().filter(e->e.type==EntityType.ZOMBIE).toList();var infected=list.stream().filter(e->e.type==FluixZombieRegistration.ZOMBIE.get()).toList();
   h.assertTrue(infected.size()==vanilla.size(),"Spawn entry count mirrors actual local zombies");
   for(int i=0;i<vanilla.size();i++){var a=vanilla.get(i);var b=infected.get(i);h.assertTrue(a.getWeight().asInt()==b.getWeight().asInt()&&a.minCount==b.minCount&&a.maxCount==b.maxCount,"Exact local zombie spawn weight and pack limits");}
   if(vanilla.isEmpty())without++;else with++;
  }
  h.assertTrue(with>0&&without>0,"Real registries include eligible and ineligible biomes");h.succeed();
 }
 @GameTest(template="empty") public static void spawnPredicatesMirrorNativeZombieForIdenticalRandomSeeds(GameTestHelper h){
  var type=FluixZombieRegistration.ZOMBIE.get();
  h.assertTrue(SpawnPlacements.getPlacementType(type)==SpawnPlacements.getPlacementType(EntityType.ZOMBIE)&&SpawnPlacements.getHeightmapType(type)==SpawnPlacements.getHeightmapType(EntityType.ZOMBIE),"Native ground placement and heightmap");
  for(var pos:List.of(h.absolutePos(new BlockPos(1,1,1)),h.absolutePos(new BlockPos(1,8,1))))for(var reason:List.of(MobSpawnType.NATURAL,MobSpawnType.SPAWNER))for(int i=0;i<80;i++){
   boolean a=SpawnPlacements.checkSpawnRules(type,h.getLevel(),reason,pos,net.minecraft.util.RandomSource.create(i));
   boolean b=SpawnPlacements.checkSpawnRules(EntityType.ZOMBIE,h.getLevel(),reason,pos,net.minecraft.util.RandomSource.create(i));h.assertTrue(a==b,"Spawn predicate exactly delegates native zombie rules");
  }h.succeed();
 }
 @GameTest(template="empty") public static void lootHasRequestedIndependentWeightedCounts(GameTestHelper h){
  var actual=mob(h);var params=new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.THIS_ENTITY,actual).withParameter(LootContextParams.ORIGIN,actual.position()).withParameter(LootContextParams.DAMAGE_SOURCE,h.getLevel().damageSources().generic()).create(LootContextParamSets.ENTITY);
  var table=h.getLevel().getServer().reloadableRegistries().getLootTable(LOOT);h.assertTrue(table!=LootTable.EMPTY,"Actual JSON loot table loaded");
  int[] flesh=new int[4],crystals=new int[4];int[][] joint=new int[4][4];var rng=net.minecraft.util.RandomSource.create(20261120);int samples=20000;
  for(int i=0;i<samples;i++){
   int f=0,c=0;for(var stack:table.getRandomItems(params,rng)){if(stack.is(Items.ROTTEN_FLESH))f+=stack.getCount();else if(stack.is(crystal()))c+=stack.getCount();else throw new AssertionError("Unexpected base loot: "+stack);}
   h.assertTrue(f>=0&&f<=3&&c>=1&&c<=4,"Strict user quantity limits");flesh[f]++;crystals[c-1]++;joint[f][c-1]++;
  }
  double[] weights={.35,.30,.20,.15};for(int i=0;i<4;i++){
   h.assertTrue(Math.abs(flesh[i]/(double)samples-weights[i])<.015&&Math.abs(crystals[i]/(double)samples-weights[i])<.015,"Requested probability for amount index "+i+": "+flesh[i]+" / "+crystals[i]);
   for(int j=0;j<4;j++)h.assertTrue(Math.abs(joint[i][j]/(double)samples-weights[i]*weights[j])<.012,"Independent loot rolls");
  }h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=100) public static void realDeathDropsCrystalsAndNeverAddsOldZombieTable(GameTestHelper h){
  h.setBlock(1,1,1,Blocks.STONE);var actual=mob(h);actual.moveTo(h.absolutePos(new BlockPos(1,2,1)).getCenter());h.getLevel().addFreshEntity(actual);
  h.assertTrue(actual.hurt(h.getLevel().damageSources().genericKill(),1000),"Actual mob dies");
  int c=0,f=0;for(var item:h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,actual.getBoundingBox().inflate(3))){var stack=item.getItem();if(stack.is(crystal()))c+=stack.getCount();else if(stack.is(Items.ROTTEN_FLESH))f+=stack.getCount();else throw new AssertionError("Unexpected unarmed death loot: "+stack);}
  h.assertTrue(c>=1&&c<=4&&f<=3,"Real death invokes correct table");actual.discard();h.succeed();
 }
 @GameTest(template="empty") public static void eggCreatesActualEntityAndNativeNbtRetainsVariant(GameTestHelper h){
  var egg=FluixZombieRegistration.EGG.get();var stack=egg.getDefaultInstance();h.assertTrue(egg.getType(stack)==FluixZombieRegistration.ZOMBIE.get()&&SpawnEggItem.byId(FluixZombieRegistration.ZOMBIE.get())==egg,"Real registered spawn egg type mapping");
  var pos=h.absolutePos(new BlockPos(1,2,1));var entity=FluixZombieRegistration.ZOMBIE.get().spawn(h.getLevel(),stack,null,pos,MobSpawnType.SPAWN_EGG,false,false);
  h.assertTrue(entity instanceof FluixInfectedZombie,"Native egg spawn creates infected entity");entity.setBaby(true);entity.setCanPickUpLoot(true);
  var tag=new net.minecraft.nbt.CompoundTag();h.assertTrue(entity.save(tag),"Actual entity serialization");
  var loaded=EntityType.loadEntityRecursive(tag,h.getLevel(),e->e);h.assertTrue(loaded instanceof FluixInfectedZombie z&&z.isBaby()&&z.canPickUpLoot(),"Native NBT retains registered identity and zombie state");entity.discard();loaded.discard();h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=100) public static void nativeAiTargetsAndAttacksSurvivalPlayer(GameTestHelper h){
  h.getLevel().getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
  var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);var pos=h.absolutePos(new BlockPos(1,2,1));player.setPos(pos.getCenter());
  var actual=mob(h);actual.moveTo(pos.getCenter().add(1,0,0));actual.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));h.getLevel().addFreshEntity(actual);
  actual.targetSelector.tick();h.assertTrue(actual.getTarget()==player,"Native nearest-player goal selects real survival player");
  // New server players have native login damage protection. Let it expire before combat assertion.
  actual.setNoAi(true);
  h.runAfterDelay(65,()->{
   actual.moveTo(player.position().add(1,0,0));player.invulnerableTime=0;
   float health=player.getHealth();h.assertTrue(actual.doHurtTarget(player)&&player.getHealth()<health,"Native zombie melee damages target after login protection expires");
   actual.discard();player.connection.disconnect(net.minecraft.network.chat.Component.literal("test complete"));h.succeed();
  });
 }
}
