package org.ae2ts.ae2ts.neural;

import appeng.api.stacks.AEKey;
import java.util.*;

public record StorageGraph(List<Node> nodes,List<Link> links,boolean online,boolean truncated) {
    public static final int MAX_NODES=32768,MAX_LINKS=131072;
    public static final StorageGraph EMPTY=new StorageGraph(List.of(),List.of(),false,false);
    public record Node(String source,AEKey icon,String name,String location,boolean storage) {
        public Node {Objects.requireNonNull(icon);Objects.requireNonNull(source);Objects.requireNonNull(name);Objects.requireNonNull(location);name=name.substring(0,Math.min(256,name.length()));}
        public Object identity(){return storage?source:icon;}
    }
    public record Link(int storage,int resource,long amount){}
    public StorageGraph {
        nodes=List.copyOf(nodes);links=List.copyOf(links);
        if(nodes.size()>MAX_NODES||links.size()>MAX_LINKS)throw new IllegalArgumentException("Storage graph size");
        for(var link:links)if(link.storage<0||link.resource<0||link.storage>=nodes.size()||link.resource>=nodes.size()
                ||!nodes.get(link.storage).storage||nodes.get(link.resource).storage||link.amount<=0)throw new IllegalArgumentException("Storage graph edge");
    }
}
