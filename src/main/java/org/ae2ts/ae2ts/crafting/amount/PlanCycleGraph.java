package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import net.minecraft.network.RegistryFriendlyByteBuf;
import java.util.*;

/** Bounded, read-only relationship data for the selected plan, never a crafting instruction. */
public record PlanCycleGraph(boolean cyclic,boolean truncated,List<AEKey> materials,List<Recipe> recipes) {
    public static final PlanCycleGraph EMPTY=new PlanCycleGraph(false,false,List.of(),List.of());
    public static final int MAX_MATERIALS=512,MAX_RECIPES=256,MAX_LINKS=2048;
    public record Link(int material,String amount,boolean alternative){}
    public record Recipe(String executions,List<Link> inputs,List<Link> outputs,boolean cyclic,appeng.api.stacks.AEItemKey pattern,boolean multiTarget){
        public Recipe(String executions,List<Link> inputs,List<Link> outputs,boolean cyclic){this(executions,inputs,outputs,cyclic,null,false);}
        public Recipe(String executions,List<Link> inputs,List<Link> outputs,boolean cyclic,appeng.api.stacks.AEItemKey pattern){this(executions,inputs,outputs,cyclic,pattern,false);}
        public Recipe {inputs=List.copyOf(inputs);outputs=List.copyOf(outputs);}
    }
    public PlanCycleGraph {materials=List.copyOf(materials);recipes=List.copyOf(recipes);}
    private record Raw(IPatternDetails pattern,ExactCount times,Map<AEKey,ExactCount> inputs,Map<AEKey,ExactCount> outputs,Set<AEKey> alternatives){}
    public static PlanCycleGraph from(appeng.api.networking.crafting.ICraftingPlan plan){
        var tasks=new LinkedHashMap<IPatternDetails,ExactCount>();plan.patternTimes().forEach((p,n)->tasks.put(p,ExactCount.of(n)));
        return from(new ExactCraftingPlan(plan.finalOutput().what(),ExactCount.of(plan.finalOutput().amount()),ExactCount.of(Math.max(0,plan.bytes())),counts(plan.usedItems()),counts(plan.missingItems()),counts(plan.emittedItems()),tasks,Map.of(),false));
    }
    private static Map<AEKey,ExactCount> counts(appeng.api.stacks.KeyCounter keys){
        var counts=new HashMap<AEKey,ExactCount>();
        for(var e:keys)if(e.getLongValue()>0)counts.put(e.getKey(),ExactCount.of(e.getLongValue()));
        return counts;
    }
    public static PlanCycleGraph from(ExactCraftingPlan plan){
        return from(plan,key->List.of());
    }
    public static PlanCycleGraph from(ExactCraftingPlan plan,
            java.util.function.Function<AEKey,? extends Collection<IPatternDetails>> producers){
        var tasks=new LinkedHashMap<>(plan.tasks());
        var definitions=new HashSet<appeng.api.stacks.AEItemKey>();
        var products=new LinkedHashSet<AEKey>();products.add(plan.output());
        for(var p:plan.tasks().keySet()){definitions.add(p.getDefinition());for(var out:p.getOutputs())products.add(out.what());}
        var plannedInputs=new HashSet<>(products);
        plannedInputs.addAll(plan.used().keySet());
        plannedInputs.addAll(plan.missing().keySet());
        plannedInputs.addAll(plan.emitted().keySet());
        plannedInputs.addAll(plan.infiniteKeys());
        boolean extrasTruncated=false;int queries=0;
        outer:for(var product:products){
            if(queries++>=MAX_MATERIALS){extrasTruncated=true;break;}
            for(var p:producers.apply(product)){
                if(p.getOutputs().stream().noneMatch(out->out.what().equals(product))||!definitions.add(p.getDefinition()))continue;
                if(tasks.size()>=MAX_RECIPES){extrasTruncated=true;break outer;}
                tasks.put(p,ExactCount.ZERO);
            }
        }
        var raw=new ArrayList<Raw>();var keys=new LinkedHashMap<AEKey,Integer>();boolean truncated=false;
        for(var entry:tasks.entrySet()){
            if(raw.size()>=4096){truncated=true;break;}
            var in=new LinkedHashMap<AEKey,ExactCount>();var out=new LinkedHashMap<AEKey,ExactCount>();var alternatives=new HashSet<AEKey>();
            for(var input:entry.getKey().getInputs()){
                // AE lists the encoded ingredient first, followed by every valid tag substitute.
                // A zero-use branch has no allocation. Show its encoded input only.
                var candidates=input.getPossibleInputs();
                if(candidates.length==0)continue;
                var options=entry.getValue().isZero()?List.of(candidates[0]):
                        Arrays.stream(candidates).filter(s->plannedInputs.contains(s.what())).distinct().toList();
                if(options.isEmpty())options=List.of(candidates[0]);
                for(var s:options){
                    in.merge(s.what(),ExactCount.of(s.amount()).multiply(input.getMultiplier()),ExactCount::add);
                    if(options.size()>1)alternatives.add(s.what());
                    var ret=input.getRemainingKey(s.what());if(ret!=null)out.merge(ret,ExactCount.of(input.getMultiplier()),ExactCount::add);
                }
            }
            for(var s:entry.getKey().getOutputs())out.merge(s.what(),ExactCount.of(s.amount()),ExactCount::add);
            if(entry.getValue().isZero())out.keySet().retainAll(products);
            for(var k:in.keySet())keys.computeIfAbsent(k,x->keys.size());for(var k:out.keySet())keys.computeIfAbsent(k,x->keys.size());
            raw.add(new Raw(entry.getKey(),entry.getValue(),in,out,alternatives));
            if(keys.size()>16384){truncated=true;break;}
        }
        // Bipartite SCCs avoid a quadratic cross-product of recipe inputs and outputs.
        int n=keys.size()+raw.size();var edges=new ArrayList<List<Integer>>(n);var reverse=new ArrayList<List<Integer>>(n);
        for(int i=0;i<n;i++){edges.add(new ArrayList<>());reverse.add(new ArrayList<>());}
        for(int i=0;i<raw.size();i++){
            if(raw.get(i).times.isZero())continue;
            int r=keys.size()+i;for(var k:raw.get(i).inputs.keySet()){int m=keys.get(k);edges.get(m).add(r);reverse.get(r).add(m);}
            for(var k:raw.get(i).outputs.keySet()){int m=keys.get(k);edges.get(r).add(m);reverse.get(m).add(r);}
        }
        var seen=new boolean[n];var order=new ArrayList<Integer>();record Walk(int node,boolean exit){}
        for(int i=0;i<n;i++)if(!seen[i]){
            var stack=new ArrayDeque<Walk>();stack.push(new Walk(i,false));
            while(!stack.isEmpty()){var w=stack.pop();if(w.exit){order.add(w.node);continue;}if(seen[w.node])continue;seen[w.node]=true;stack.push(new Walk(w.node,true));for(int j:edges.get(w.node))if(!seen[j])stack.push(new Walk(j,false));}
        }
        var component=new int[n];Arrays.fill(component,-1);var sizes=new ArrayList<Integer>();
        for(int i=order.size()-1;i>=0;i--){int start=order.get(i);if(component[start]>=0)continue;int id=sizes.size(),size=0;var stack=new ArrayDeque<Integer>();stack.push(start);component[start]=id;
            while(!stack.isEmpty()){int v=stack.pop();size++;for(int j:reverse.get(v))if(component[j]<0){component[j]=id;stack.push(j);}}sizes.add(size);
        }
        boolean cyclic=false;for(int i=0;i<raw.size();i++)cyclic|=sizes.get(component[keys.size()+i])>1;
        var materials=new LinkedHashMap<AEKey,Integer>();var recipes=new ArrayList<Recipe>();int links=0;
        for(int ri=0;ri<raw.size();ri++){
            var r=raw.get(ri);
            var required=new LinkedHashSet<AEKey>();required.addAll(r.inputs.keySet());required.addAll(r.outputs.keySet());
            long fresh=required.stream().filter(k->!materials.containsKey(k)).count();
            if(recipes.size()>=MAX_RECIPES||materials.size()+fresh>MAX_MATERIALS||links+r.inputs.size()+r.outputs.size()>MAX_LINKS){truncated=true;continue;}
            for(var k:required)materials.computeIfAbsent(k,x->materials.size());
            var in=new ArrayList<Link>();var out=new ArrayList<Link>();
            r.inputs.forEach((k,a)->in.add(new Link(materials.get(k),label(a),r.alternatives.contains(k))));
            r.outputs.forEach((k,a)->out.add(new Link(materials.get(k),label(a),false)));
            recipes.add(new Recipe(label(r.times),in,out,sizes.get(component[keys.size()+ri])>1,r.pattern.getDefinition(),r.pattern.getOutputs().stream().map(s->s.what()).distinct().limit(2).count()>1));links+=in.size()+out.size();
        }
        for(var key:plan.missing().keySet())if(materials.size()<MAX_MATERIALS)materials.computeIfAbsent(key,k->materials.size());
        if(materials.size()<MAX_MATERIALS)materials.computeIfAbsent(plan.output(),k->materials.size());
        return new PlanCycleGraph(cyclic,truncated||extrasTruncated,new ArrayList<>(materials.keySet()),recipes);
    }
    private static String label(ExactCount count){var text=count.display();return text.length()>250?text.substring(0,249)+"…":text;}
    public void write(RegistryFriendlyByteBuf b){
        b.writeByte(128);b.writeBoolean(cyclic);b.writeBoolean(truncated);b.writeVarInt(materials.size());for(var k:materials)AEKey.writeKey(b,k);
        b.writeVarInt(recipes.size());for(var r:recipes){b.writeUtf(r.executions,256);b.writeBoolean(r.cyclic);AEKey.writeOptionalKey(b,r.pattern);b.writeBoolean(r.multiTarget);writeLinks(b,r.inputs);writeLinks(b,r.outputs);}
    }
    private static void writeLinks(RegistryFriendlyByteBuf b,List<Link> links){b.writeVarInt(links.size());for(var l:links){b.writeVarInt(l.material);b.writeUtf(l.amount,256);b.writeBoolean(l.alternative);}}
    public static PlanCycleGraph read(RegistryFriendlyByteBuf b){
        int marker=b.readUnsignedByte();boolean current=marker==128,identities=current||marker==127;boolean cyclic=identities?b.readBoolean():marker!=0,truncated=b.readBoolean();int n=b.readVarInt();if(n<0||n>MAX_MATERIALS)throw new IllegalArgumentException("Cycle graph material limit");
        var materials=new ArrayList<AEKey>();for(int i=0;i<n;i++)materials.add(Objects.requireNonNull(AEKey.readKey(b)));
        int count=b.readVarInt();if(count<0||count>MAX_RECIPES)throw new IllegalArgumentException("Cycle graph recipe limit");
        var recipes=new ArrayList<Recipe>();int links=0;
        for(int i=0;i<count;i++){var times=b.readUtf(256);boolean c=b.readBoolean();var pattern=identities?(appeng.api.stacks.AEItemKey)AEKey.readOptionalKey(b):null;boolean multiTarget=current&&b.readBoolean();var in=readLinks(b,n);var out=readLinks(b,n);links+=in.size()+out.size();if(links>MAX_LINKS)throw new IllegalArgumentException("Cycle graph link limit");recipes.add(new Recipe(times,in,out,c,pattern,multiTarget));}
        return new PlanCycleGraph(cyclic,truncated,materials,recipes);
    }
    private static List<Link> readLinks(RegistryFriendlyByteBuf b,int size){int n=b.readVarInt();if(n<0||n>MAX_LINKS)throw new IllegalArgumentException("Cycle graph links");var out=new ArrayList<Link>();for(int i=0;i<n;i++){int index=b.readVarInt();if(index<0||index>=size)throw new IllegalArgumentException("Cycle graph material index");out.add(new Link(index,b.readUtf(256),b.readBoolean()));}return out;}
}
