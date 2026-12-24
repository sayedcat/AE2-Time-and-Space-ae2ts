package org.ae2ts.ae2ts.neural;

import java.util.*;

public final class StorageGraphLayout {
    private StorageGraph graph=StorageGraph.EMPTY;
    private double[][] positions=new double[0][];
    private int[] groups=new int[0];
    public StorageGraph graph(){return graph;}
    public double[] position(int node){return positions[node];}
    public void update(StorageGraph next){
        var old=new HashMap<Object,double[]>();for(int i=0;i<graph.nodes().size();i++)old.put(graph.nodes().get(i).identity(),positions[i]);
        graph=next;int n=next.nodes().size();positions=new double[n][];groups=new int[n];
        for(int i=0;i<n;i++)groups[i]=i;
        for(var link:next.links())union(link.storage(),link.resource());
        var components=new LinkedHashMap<Integer,List<Integer>>();
        for(int i=0;i<n;i++)components.computeIfAbsent(root(i),k->new ArrayList<>()).add(i);
        int group=0;
        for(var component:components.values()){
            var stores=component.stream().filter(i->next.nodes().get(i).storage()).toList();
            var resources=component.stream().filter(i->!next.nodes().get(i).storage()).toList();
            double baseX=group%4*600,baseY=group/4*600;group++;
            for(int i=0;i<stores.size();i++){double angle=2*Math.PI*i/Math.max(1,stores.size());positions[stores.get(i)]=new double[]{baseX+Math.cos(angle)*120,baseY+Math.sin(angle)*120};}
            for(int i=0;i<resources.size();i++){double angle=2*Math.PI*i/Math.max(1,resources.size());double radius=240+60*(i/24);positions[resources.get(i)]=new double[]{baseX+Math.cos(angle)*radius,baseY+Math.sin(angle)*radius};}
        }
        for(int i=0;i<n;i++){var previous=old.get(next.nodes().get(i).identity());if(previous!=null)positions[i]=previous;}
        // A newly mounted source must not land on a node whose dragged position was retained.
        var occupied=new HashMap<Long,List<double[]>>();
        for(int i=0;i<n;i++)if(old.containsKey(next.nodes().get(i).identity()))reserve(occupied,positions[i]);
        for(int i=0;i<n;i++)if(!old.containsKey(next.nodes().get(i).identity())){
            int attempts=0;boolean collision;
            do{collision=occupied(occupied,positions[i]);
                if(collision){positions[i][0]+=110;if(++attempts%6==0){positions[i][0]-=660;positions[i][1]+=110;}}
            }while(collision&&attempts<Math.min(n+12,256));
            reserve(occupied,positions[i]);
        }
    }
    private static long cell(int x,int y){return ((long)x<<32)|(y&0xffffffffL);}
    private static void reserve(Map<Long,List<double[]>> occupied,double[] at){occupied.computeIfAbsent(cell((int)Math.floor(at[0]/100),(int)Math.floor(at[1]/100)),k->new ArrayList<>()).add(at);}
    private static boolean occupied(Map<Long,List<double[]>> occupied,double[] at){
        int x=(int)Math.floor(at[0]/100),y=(int)Math.floor(at[1]/100);
        for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(var other:occupied.getOrDefault(cell(x+dx,y+dy),List.of()))
            if(Math.hypot(at[0]-other[0],at[1]-other[1])<100)return true;
        return false;
    }
    private int root(int node){while(groups[node]!=node){groups[node]=groups[groups[node]];node=groups[node];}return node;}
    private void union(int a,int b){int x=root(a),y=root(b);if(x!=y)groups[y]=x;}
    public void move(int node,double dx,double dy){
        if(node<0||node>=groups.length||!Double.isFinite(dx)||!Double.isFinite(dy))return;
        int group=root(node);for(int i=0;i<positions.length;i++)if(root(i)==group){positions[i][0]+=dx;positions[i][1]+=dy;}
    }
    public void reset(){var current=graph;graph=StorageGraph.EMPTY;positions=new double[0][];update(current);}
}
