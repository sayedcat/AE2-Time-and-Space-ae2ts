package org.ae2ts.ae2ts.worldgen;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.Ae2ts;
import Item.ModItem;

public final class EdenLoot {
 public record Reward(String id,int weight){}
 // Descending likelihood: Certus is common; time is rare. Missing addons are skipped.
 public static final List<Reward> REWARDS=List.of(
  new Reward("ae2:quartz_block",512),new Reward("ae2:fluix_block",256),
  new Reward("neoecoae:energized_crystal_block",128),new Reward("neoecoae:energized_fluix_crystal_block",64),
  new Reward("extendedae:entro_block",32),new Reward("ae2cs:redstone_crystal_block",16),
  new Reward("ae2cs:resonating_crystal_block",8),new Reward("ae2lt:overload_crystal_block",4),
  new Reward("ae2_gvt:gravity_block",2),new Reward("ae2ts:time_crystal_block",1));
 public static int count(RandomSource r){int n=r.nextInt(100);return n<65?1+r.nextInt(4):n<93?5+r.nextInt(6):11+r.nextInt(10);}
 public static List<Reward> available(){return REWARDS.stream().filter(r->BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(r.id()))).toList();}
 public static void fill(Container chest,long seed,boolean root){
  chest.clearContent();
  if(root){for(int i=0;i<27;i++)chest.setItem(i,new ItemStack(i==13?ModItem.TRUTH_FRUIT.get():Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get(),1));return;}
  var r=RandomSource.create(seed);var rewards=available();
  int total=rewards.stream().mapToInt(Reward::weight).sum();if(total==0)return;
  var slots=new ArrayList<Integer>();for(int i=0;i<27;i++)slots.add(i);
  int stacks=2+r.nextInt(7);
  for(int n=0;n<stacks;n++){
   int roll=r.nextInt(total);Reward chosen=rewards.getFirst();
   for(var reward:rewards){roll-=reward.weight();if(roll<0){chosen=reward;break;}}
   Item item=BuiltInRegistries.ITEM.get(ResourceLocation.parse(chosen.id()));
   chest.setItem(slots.remove(r.nextInt(slots.size())),new ItemStack(item,count(r)));
  }
  chest.setChanged();
 }
 private EdenLoot(){}
}
