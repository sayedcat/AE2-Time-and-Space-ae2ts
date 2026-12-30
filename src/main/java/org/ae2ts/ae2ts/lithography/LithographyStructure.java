package org.ae2ts.ae2ts.lithography;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.block.SchedulerCatalog;

public final class LithographyStructure {
 public record Formed(BlockPos origin,Direction facing,BlockPos input){
  public BlockPos at(BlockPos p){return origin.offset(SchedulerCatalog.orient(p,facing));}
  public boolean contains(BlockPos p){return cells().stream().anyMatch(c->at(c.pos()).equals(p));}
 }
 public static List<SchedulerCatalog.Cell> cells(){return SchedulerCatalog.entries().stream().filter(e->e.name().equals("光刻机")).findFirst().orElseThrow().cells();}
 private static BlockPos inputOffset(){return cells().stream().filter(c->c.state().is(org.ae2ts.ae2ts.Ae2ts.SHIMMERING_BLOCK.get())).findFirst().orElseThrow().pos();}
 public static boolean matches(Level l,BlockPos origin,Direction f){
  for(var c:cells()){
   var p=origin.offset(SchedulerCatalog.orient(c.pos(),f));
   if(l.isOutsideBuildHeight(p)||!l.getWorldBorder().isWithinBounds(p)||!l.hasChunkAt(p)||!l.getBlockState(p).equals(SchedulerCatalog.orient(c.state(),f)))return false;
  }return true;
 }
 public static Formed find(Level l,BlockPos clicked){
  var actual=l.getBlockState(clicked);
  if(cells().stream().noneMatch(c->!c.state().isAir()&&c.state().is(actual.getBlock())))return null;
  for(var f:Direction.values())for(var cell:cells()){
   if(cell.state().isAir()||!SchedulerCatalog.orient(cell.state(),f).equals(actual))continue;
   var origin=clicked.subtract(SchedulerCatalog.orient(cell.pos(),f));
   var p=origin.offset(SchedulerCatalog.orient(inputOffset(),f));
   if(!l.isInWorldBounds(p)||!l.hasChunkAt(p)||!(l.getBlockEntity(p) instanceof LithographyInputEntity))continue;
   if(matches(l,origin,f))return new Formed(origin,f,p);
  }return null;
 }
 private LithographyStructure(){}
}
