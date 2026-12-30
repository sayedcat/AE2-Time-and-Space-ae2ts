package org.ae2ts.ae2ts.machine;

import java.util.*;
import appeng.api.stacks.*;
import appeng.api.config.PowerUnit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class TierRecipeCatalog {
    public record Input(List<AEKey> keys,long count) { public Input{keys=List.copyOf(keys);} }
    public record Entry(ResourceLocation id,int tier,List<Input> inputs,List<GenericStack> outputs,int ticks,double energyAE,long time,boolean perCopyEnergy,List<GenericStack> fees){
        public Entry(ResourceLocation id,int tier,List<Input> inputs,List<GenericStack> outputs,int ticks,double energyAE,long time,boolean perCopyEnergy){this(id,tier,inputs,outputs,ticks,energyAE,time,perCopyEnergy,List.of());}
        public Entry(ResourceLocation id,int tier,List<Input> inputs,List<GenericStack> outputs,int ticks,double energyAE,long time){this(id,tier,inputs,outputs,ticks,energyAE,time,false);}
        public Entry {fees=List.copyOf(fees);if(!perCopyEnergy)energyAE=PowerUnit.FE.convertTo(PowerUnit.AE,MachineRecipeEnergy.reducedFE(PowerUnit.AE.convertTo(PowerUnit.FE,energyAE)));}
        public long maxCopies(int target){return MachineTier.maxParallelCopies(tier,target);}
        public int duration(int target){return MachineTier.duration(ticks,tier,target);}
        public KeyCounter allocate(KeyCounter stock,long copies){
            var used=new KeyCounter();
            try{for(var input:inputs){long left=Math.multiplyExact(input.count(),copies);
                for(var key:input.keys()){long got=Math.min(left,Math.max(0,stock.get(key)-used.get(key)));if(got>0)used.add(key,got);left-=got;if(left==0)break;}
                if(left>0)return allocateAlternatives(stock,copies);
            }}catch(ArithmeticException overflow){return null;}
            return used;
        }
        private KeyCounter allocateAlternatives(KeyCounter stock,long copies){
            for(var input:inputs){
                long need;try{need=Math.multiplyExact(input.count(),copies);}catch(ArithmeticException overflow){return null;}
                long remaining=need;
                for(var key:new LinkedHashSet<>(input.keys())){remaining-=Math.min(remaining,Math.max(0,stock.get(key)));if(remaining==0)break;}
                if(remaining>0)return null;
            }
            var keys=inputs.stream().flatMap(i->i.keys().stream()).distinct().filter(k->stock.get(k)>0).toList();
            int sink=1+inputs.size()+keys.size(),size=sink+1;
            var edges=new ArrayList<List<FlowEdge>>(size);for(int i=0;i<size;i++)edges.add(new ArrayList<>());
            try{
                for(int i=0;i<inputs.size();i++){
                    var input=inputs.get(i);long need=Math.multiplyExact(input.count(),copies);
                    connect(edges,0,i+1,need);
                    for(int k=0;k<keys.size();k++)if(input.keys().contains(keys.get(k)))connect(edges,i+1,1+inputs.size()+k,need);
                }
            }catch(ArithmeticException overflow){return null;}
            for(int k=0;k<keys.size();k++)connect(edges,1+inputs.size()+k,sink,stock.get(keys.get(k)));
            for(;;){
                var parent=new FlowEdge[size];var from=new int[size];Arrays.fill(from,-1);from[0]=0;
                var queue=new ArrayDeque<Integer>();queue.add(0);
                while(!queue.isEmpty()&&from[sink]<0){int at=queue.remove();for(var edge:edges.get(at))if(edge.left>0&&from[edge.to]<0){from[edge.to]=at;parent[edge.to]=edge;queue.add(edge.to);}}
                if(from[sink]<0)break;
                long amount=Long.MAX_VALUE;for(int at=sink;at!=0;at=from[at])amount=Math.min(amount,parent[at].left);
                for(int at=sink;at!=0;at=from[at]){var edge=parent[at];edge.left-=amount;edges.get(edge.to).get(edge.reverse).left+=amount;}
            }
            if(edges.get(0).stream().anyMatch(e->e.left>0))return null;
            var used=new KeyCounter();
            for(int k=0;k<keys.size();k++){
                var out=edges.get(1+inputs.size()+k);var edge=out.get(out.size()-1);long taken=stock.get(keys.get(k))-edge.left;
                if(taken>0)used.add(keys.get(k),taken);
            }
            return used;
        }
        private static final class FlowEdge {
            final int to,reverse;long left;
            FlowEdge(int to,int reverse,long left){this.to=to;this.reverse=reverse;this.left=left;}
        }
        private static void connect(List<List<FlowEdge>> edges,int from,int to,long amount){
            var forward=new FlowEdge(to,edges.get(to).size(),amount);var back=new FlowEdge(from,edges.get(from).size(),0);
            edges.get(from).add(forward);edges.get(to).add(back);
        }
        public long available(KeyCounter stock,long limit){
            long lo=0,hi=limit;
            // Bound the search by real stock before allocating counters. Saturate only this upper bound.
            for(var input:inputs){
                if(input.count()<=0)return 0;
                long total=0;for(var key:new HashSet<>(input.keys())){
                    long n=Math.max(0,stock.get(key));total=n>Long.MAX_VALUE-total?Long.MAX_VALUE:total+n;
                }
                hi=Math.min(hi,total/input.count());
            }
            while(lo<hi){long mid=lo+(hi-lo)/2+1;if(allocate(stock,mid)!=null)lo=mid;else hi=mid-1;}return lo;
        }
        public KeyCounter products(long copies){var out=new KeyCounter();for(var s:outputs){long n=Math.multiplyExact(s.amount(),copies);Math.addExact(out.get(s.what()),n);out.add(s.what(),n);}return out;}
        public boolean accepts(AEKey key){return inputs.stream().anyMatch(i->i.keys().contains(key));}
    }
    private record Snapshot(Map<ResourceLocation,RecipeHolder<?>> source,List<Entry> entries,List<List<Entry>> tiers,Map<ResourceLocation,Entry> byId){}
    private static final Map<Level,Snapshot> CACHE=new WeakHashMap<>();
    private static Input input(Ingredient ingredient,long count){return new Input(Arrays.stream(ingredient.getItems()).map(AEItemKey::of).map(k->(AEKey)k).toList(),count);}
    private static Input input(GenericStack stack){return new Input(stack.what() instanceof AEItemKey item?InterfaceRecipeForms.alternatives(item).stream().map(AEItemKey::of).map(k->(AEKey)k).toList():List.of(stack.what()),stack.amount());}
    public static synchronized List<Entry> all(Level level){
        var manager=level.getRecipeManager();
        // RecipeHolder equality only checks the ID. A reload can change amounts without changing IDs.
        var source=((org.ae2ts.ae2ts.mixin.InstantRecipeManagerAccessor)manager).ae2ts$instantRecipes();
        var cached=CACHE.get(level);if(cached!=null&&cached.source()==source)return cached.entries();
        var groups=List.of(manager.getAllRecipesFor(BatchRegistration.TYPE.get()),
                manager.getAllRecipesFor(org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.RECIPE_TYPE.get()),
                manager.getAllRecipesFor(org.ae2ts.ae2ts.injector.TimeInjectorRegistration.RECIPE_TYPE.get()),
                manager.getAllRecipesFor(org.ae2ts.ae2ts.factory.FactoryRegistration.TYPE.get()),
                manager.getAllRecipesFor(org.ae2ts.ae2ts.hollow.HollowRegistration.TYPE.get()));
        var recipes=groups.stream().flatMap(Collection::stream).toList();
        var out=new ArrayList<Entry>();
        for(var holder:recipes){var r=holder.value();
            if(r instanceof BatchRecipe b)out.add(new Entry(holder.id(),MachineTier.level(b.machine()),b.inputs().stream().map(i->input(i.ingredient(),i.count())).toList(),List.of(new GenericStack(AEItemKey.of(b.result()),b.result().getCount())),b.ticks(),PowerUnit.FE.convertTo(PowerUnit.AE,b.energy()),b.time()));
            else if(r instanceof org.ae2ts.ae2ts.engraver.TimeEngravingRecipe b)out.add(new Entry(holder.id(),2,List.of(input(b.ingredient(),1)),List.of(new GenericStack(AEItemKey.of(b.result()),b.result().getCount())),b.ticks(),PowerUnit.FE.convertTo(PowerUnit.AE,org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity.TASK_ENERGY_FE),0));
            else if(r instanceof org.ae2ts.ae2ts.injector.TimeInjectionRecipe b)out.add(new Entry(holder.id(),1,List.of(input(b.ingredient(),1)),List.of(new GenericStack(AEItemKey.of(b.result()),b.result().getCount())),b.ticks(),PowerUnit.FE.convertTo(PowerUnit.AE,org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity.TASK_ENERGY_FE),0));
            else if(r instanceof org.ae2ts.ae2ts.factory.FactoryRecipe b)out.add(network(holder.id(),4,b.inputs(),b.outputs(),b.ticks(),b.aeEnergy()));
            else if(r instanceof org.ae2ts.ae2ts.hollow.HollowRecipe b)out.add(network(holder.id(),5,b.inputs(),b.outputs(),b.ticks(),b.aeEnergy()));
        }
        out.sort(Comparator.<Entry>comparingInt(e->-e.tier()).thenComparing(e->e.id().toString()));
        var immutable=List.copyOf(out);var tiers=new ArrayList<List<Entry>>();var byId=new HashMap<ResourceLocation,Entry>();
        for(int tier=1;tier<=5;tier++){final int target=tier;tiers.add(immutable.stream().filter(e->e.tier()<=target).toList());}
        for(var e:immutable)byId.put(e.id(),e);
        CACHE.put(level,new Snapshot(source,immutable,List.copyOf(tiers),Map.copyOf(byId)));return immutable;
    }
    private static Entry network(ResourceLocation id,int tier,List<GenericStack> inputs,List<GenericStack> outputs,int ticks,double energy){long time=0;for(var s:inputs)if(s.what()==TimeKey.INSTANCE)time=Math.addExact(time,s.amount());return new Entry(id,tier,inputs.stream().filter(s->s.what()!=TimeKey.INSTANCE).map(TierRecipeCatalog::input).toList(),outputs,ticks,energy,time);}
    public static synchronized List<Entry> forTier(Level level,int tier){all(level);return CACHE.get(level).tiers().get(tier-1);}
    public static synchronized Entry find(Level level,ResourceLocation id){all(level);return CACHE.get(level).byId().get(id);}
    public static synchronized Map<ResourceLocation,Entry> byId(Level level){all(level);return CACHE.get(level).byId();}
    public static List<BatchRecipe> localViews(Level level,String machine){
        return localViews(level,machine,false);
    }
    public static List<BatchRecipe> localViews(Level level,String machine,boolean nativeOnly){int tier=MachineTier.level(machine);var views=new ArrayList<BatchRecipe>();
        for(var e:forTier(level,tier)){long n=1;var inputs=new ArrayList<BatchRecipe.Input>();boolean valid=true;
            if(nativeOnly&&e.tier()!=tier)continue;
            for(var in:e.inputs()){if(in.keys().stream().anyMatch(k->!(k instanceof AEItemKey))){valid=false;break;}inputs.add(new BatchRecipe.Input(Ingredient.of(in.keys().stream().map(k->((AEItemKey)k).toStack(1))),Math.toIntExact(in.count()*n)));}
            if(!valid||e.outputs().size()!=1||!(e.outputs().getFirst().what() instanceof AEItemKey item))continue;
            views.add(new BatchRecipe(machine,inputs,item.toStack(Math.toIntExact(e.outputs().getFirst().amount()*n)),e.duration(tier),PowerUnit.AE.convertTo(PowerUnit.FE,e.energyAE()),Math.multiplyExact(e.time(),n)));
        }return views;
    }
    private TierRecipeCatalog(){}
}
