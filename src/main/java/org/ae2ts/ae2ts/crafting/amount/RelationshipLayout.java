package org.ae2ts.ae2ts.crafting.amount;

import java.util.*;

/** Deterministic layered layout. Feedback edges remain visible without forcing a circular layout. */
public final class RelationshipLayout {
 public static Map<Integer,double[]> arrange(int size,List<int[]> edges){
  var next=new ArrayList<Set<Integer>>();var previous=new ArrayList<Set<Integer>>();
  for(int i=0;i<size;i++){next.add(new TreeSet<>());previous.add(new TreeSet<>());}
  for(var edge:edges)if(edge[0]>=0&&edge[0]<size&&edge[1]>=0&&edge[1]<size&&edge[0]!=edge[1]&&next.get(edge[0]).add(edge[1]))previous.get(edge[1]).add(edge[0]);
  int[] degree=new int[size],layer=new int[size];boolean[] placed=new boolean[size];
  var ready=new PriorityQueue<Integer>();for(int i=0;i<size;i++){degree[i]=previous.get(i).size();if(degree[i]==0)ready.add(i);}
  int done=0;
  while(done<size){
   if(ready.isEmpty()){
    int best=-1;for(int i=0;i<size;i++)if(!placed[i]&&(best<0||degree[i]<degree[best]))best=i;
    ready.add(best); // Break only display ordering of a feedback edge; graph data is untouched.
   }
   int node=ready.remove();if(placed[node])continue;placed[node]=true;done++;
   for(int target:next.get(node))if(!placed[target]){layer[target]=Math.max(layer[target],layer[node]+1);if(--degree[target]==0)ready.add(target);}
  }
  var layers=new TreeMap<Integer,List<Integer>>();for(int i=0;i<size;i++)layers.computeIfAbsent(layer[i],k->new ArrayList<>()).add(i);
  double[] order=new double[size];for(var group:layers.values())for(int i=0;i<group.size();i++)order[group.get(i)]=i;
  // Barycentric sweeps reduce crossings while preserving stable tie ordering.
  for(int pass=0;pass<8;pass++){
   var groups=new ArrayList<>(layers.values());boolean forward=pass%2==0;if(!forward)Collections.reverse(groups);
   for(var group:groups){
    var scores=new HashMap<Integer,Double>();
    for(int node:group){double total=0;int count=0;for(int neighbor:forward?previous.get(node):next.get(node))if(layer[neighbor]!=layer[node]){total+=order[neighbor];count++;}scores.put(node,count==0?order[node]:total/count);}
    group.sort(Comparator.<Integer>comparingDouble(scores::get).thenComparingInt(i->i));
    for(int i=0;i<group.size();i++)order[group.get(i)]=i;
   }
  }
  var result=new HashMap<Integer,double[]>();double left=0;
  for(var entry:layers.entrySet()){
   var group=entry.getValue();int columns=Math.max(1,(group.size()+7)/8);
   for(int i=0;i<group.size();i++){
    int column=i/8,row=i%8,rows=Math.min(8,group.size()-column*8);
    result.put(group.get(i),new double[]{left+column*200.0,(row-(rows-1)/2.0)*116});
   }
   left+=columns*200.0+100;
  }
  for(var point:result.values())point[0]-=(left-300)/2;
  return result;
 }
 private RelationshipLayout(){}
}
