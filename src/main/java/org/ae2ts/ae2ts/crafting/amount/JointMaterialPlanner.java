package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import java.math.BigInteger;
import java.util.*;
import org.ae2ts.internal.ojalgo.optimisation.ExpressionsBasedModel;

final class JointMaterialPlanner {
    record Recipe(IPatternDetails pattern,Map<AEKey,BigInteger> in,Map<AEKey,BigInteger> out){}
    record Result(Map<AEKey,BigInteger> used,Map<AEKey,BigInteger> emitted,
                  Map<AEKey,BigInteger> surplus,Map<IPatternDetails,BigInteger> tasks,
                  List<ExactSchedule.Part> schedule){}
    private final ExactCraftingPlanner.Source source;
    private final Runnable check;
    private final long deadline;
    private final List<Recipe> recipes=new ArrayList<>();
    private final Map<AEKey,List<Integer>> producers=new LinkedHashMap<>();
    private final Map<AEKey,BigInteger> stock=new LinkedHashMap<>();
    private BigInteger[] diagnosticCounts;
    private int blockedCount;
    private int replayAttempts;
    private boolean seedBlocked;
    private BigInteger blockedOperations=BigInteger.ZERO;
    private Set<Integer> blockedRecipes=Set.of();
    String diagnostics() {
        return "jointRecipes=" + recipes.size() + " jointBlocked=" + blockedCount
                + " blockedRecipes=" + blockedRecipes.size() + " blockedOperations=" + blockedOperations
                + " jointReplays=" + replayAttempts + " jointSeedBlocked=" + seedBlocked;
    }
    JointMaterialPlanner(ExactCraftingPlanner.Source source,Runnable check,long deadline){this.source=source;this.check=check;this.deadline=deadline;}
    Result plan(AEKey root,BigInteger amount){
        var index=new LinkedHashMap<AEKey,List<IPatternDetails>>();
        for(var p:source.allPatterns())for(var out:p.getOutputs())index.computeIfAbsent(out.what(),x->new ArrayList<>()).add(p);
        var pending=new ArrayDeque<AEKey>();pending.add(root);var seen=new HashSet<AEKey>();var found=Collections.newSetFromMap(new IdentityHashMap<IPatternDetails,Boolean>());
        while(!pending.isEmpty()){
            check.run();var key=pending.remove();if(!seen.add(key))continue;
            stock.put(key,BigInteger.valueOf(source.available(key)));
            if(source.canEmit(key))continue;
            for(var pattern:index.isEmpty()?source.patterns(key):index.getOrDefault(key,List.of())){
                if(found.add(pattern)){
                    var in=new LinkedHashMap<AEKey,BigInteger>();var out=new LinkedHashMap<AEKey,BigInteger>();boolean exact=true;
                    for(var input:pattern.getInputs()){
                        var candidates=source.templates(input);
                        if(candidates.length!=1||candidates[0].amount()<=0||input.getMultiplier()<=0||!source.isValid(input,candidates[0].what())){exact=false;break;}
                        var s=candidates[0];in.merge(s.what(),BigInteger.valueOf(s.amount()).multiply(BigInteger.valueOf(input.getMultiplier())),BigInteger::add);
                        var returned=source.remaining(input,s.what());if(returned!=null)out.merge(returned,BigInteger.valueOf(input.getMultiplier()),BigInteger::add);
                    }
                    if(!exact)continue; // Unsupported alternatives remain available to the established fallback.
                    for(var s:pattern.getOutputs()){if(s.amount()<=0)return null;out.merge(s.what(),BigInteger.valueOf(s.amount()),BigInteger::add);}
                    int recipeIndex=recipes.size();recipes.add(new Recipe(pattern,in,out));
                    for(var k:out.keySet()){stock.putIfAbsent(k,BigInteger.valueOf(source.available(k)));producers.computeIfAbsent(k,x->new ArrayList<>()).add(recipeIndex);}
                    pending.addAll(in.keySet());
                }
            }
        }
        if(recipes.size()<32)return null;
        var graph=new LinkedHashMap<AEKey,Set<AEKey>>();stock.keySet().forEach(k->graph.put(k,new LinkedHashSet<>()));
        for(var r:recipes){
            var primary=r.pattern.getPrimaryOutput().what();graph.get(primary).addAll(r.in.keySet());
            // outputs so a demand for a secondary product selects that firing.
            for(var k:r.out.keySet())if(!k.equals(primary)){graph.get(primary).add(k);graph.get(k).add(primary);}
        }
        var units=components(graph);if(units.stream().noneMatch(u->u.size()>16))return null;
        var owner=new HashMap<AEKey,Integer>();for(int i=0;i<units.size();i++)for(var k:units.get(i))owner.put(k,i);
        // A recipe belongs to its primary-output SCC. Multi-output cross-component
        // supply is accounted below, then physical replay checks its availability.
        var groups=new HashMap<Integer,List<Integer>>();
        for(int j=0;j<recipes.size();j++)groups.computeIfAbsent(owner.get(recipes.get(j).pattern.getPrimaryOutput().what()),x->new ArrayList<>()).add(j);
        var demand=new LinkedHashMap<AEKey,BigInteger>();demand.put(root,amount);
        var remaining=new LinkedHashMap<>(stock);remaining.put(root,BigInteger.ZERO);
        var counts=new BigInteger[recipes.size()];Arrays.fill(counts,BigInteger.ZERO);
        var emit=new LinkedHashMap<AEKey,BigInteger>();
        // components() emits dependent inputs first; aggregate all downstream
        // withdrawals before solving a shared component exactly once.
        for(int ui=units.size()-1;ui>=0;ui--){
            check.run();var unit=units.get(ui);boolean needed=unit.stream().anyMatch(k->demand.getOrDefault(k,BigInteger.ZERO).signum()>0);if(!needed)continue;
            var js=groups.getOrDefault(ui,List.of());
            if(js.isEmpty()){
                for(var k:unit){var n=demand.getOrDefault(k,BigInteger.ZERO).subtract(remaining.getOrDefault(k,BigInteger.ZERO)).max(BigInteger.ZERO);
                    if(n.signum()>0){if(!source.canEmit(k)){if(Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_UNFUNDED "+k+" need="+n);return null;}emit.merge(k,n,BigInteger::add);}
                    remaining.put(k,remaining.getOrDefault(k,BigInteger.ZERO).subtract(demand.getOrDefault(k,BigInteger.ZERO)).max(BigInteger.ZERO));}
                continue;
            }
            if(Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_COMPONENT keys="+unit.size()+" recipes="+js.size());
            var n=solve(unit,js,demand,remaining);if(n==null){if(Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_SOLVE_REJECT keys="+unit.size());return null;}
            var balance=new LinkedHashMap<AEKey,BigInteger>();for(var k:unit)balance.put(k,remaining.getOrDefault(k,BigInteger.ZERO).subtract(demand.getOrDefault(k,BigInteger.ZERO)));
            var members=new HashSet<>(unit);
            for(int v=0;v<js.size();v++)if(n[v].signum()>0){int j=js.get(v);counts[j]=n[v];var r=recipes.get(j);
                for(var e:r.in.entrySet())if(members.contains(e.getKey()))balance.merge(e.getKey(),e.getValue().multiply(n[v]).negate(),BigInteger::add);else demand.merge(e.getKey(),e.getValue().multiply(n[v]),BigInteger::add);
                for(var e:r.out.entrySet())if(members.contains(e.getKey()))balance.merge(e.getKey(),e.getValue().multiply(n[v]),BigInteger::add);else remaining.merge(e.getKey(),e.getValue().multiply(n[v]),BigInteger::add);
            }
            if(balance.values().stream().anyMatch(x->x.signum()<0)){if(Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_NEGATIVE_COMPONENT keys="+unit.size());return null;}
            remaining.putAll(balance);
        }
        var supplied=new LinkedHashMap<>(stock);emit.forEach((k,n)->supplied.merge(k,n,BigInteger::add));
        diagnosticCounts=counts.clone();
        if(Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_COUNTS_READY active="+Arrays.stream(counts).filter(n->n.signum()>0).count());
        var random=new Random(1739);var order=new ArrayList<Integer>();for(int j=0;j<counts.length;j++)if(counts[j].signum()>0)order.add(j);
        if(!hasStartupSupply(order,supplied,counts)){
            seedBlocked=true;
            return null;
        }
        var gains=new BigInteger[counts.length];for(int j=0;j<counts.length;j++){var r=recipes.get(j);int group=owner.get(r.pattern.getPrimaryOutput().what());var gain=BigInteger.ZERO;for(var e:r.out.entrySet())if(owner.get(e.getKey())==group)gain=gain.add(e.getValue());for(var e:r.in.entrySet())if(owner.get(e.getKey())==group)gain=gain.subtract(e.getValue());gains[j]=gain;}
        List<Integer> bestOrder=null;int bestBlocked=Integer.MAX_VALUE;BigInteger bestOperations=null;Set<Integer> focus=Set.of();
        for(int attempt=0;attempt<2048;attempt++){
            check.run();var shuffled=new ArrayList<>(order);Collections.shuffle(shuffled,random);
            if(attempt%4==0)shuffled.sort(Comparator.comparingInt(j->owner.get(recipes.get(j).pattern.getPrimaryOutput().what())));
            if(attempt%4==1)shuffled.sort(Comparator.<Integer>comparingInt(j->owner.get(recipes.get(j).pattern.getPrimaryOutput().what())).thenComparing(j->gains[j],Comparator.reverseOrder()));
            if(attempt>64&&attempt%3!=0&&bestOrder!=null){shuffled=new ArrayList<>(bestOrder);var focused=new ArrayList<>(focus);for(int swap=0;swap<1+attempt%17;swap++){int a=focused.isEmpty()?random.nextInt(shuffled.size()):shuffled.indexOf(focused.get(random.nextInt(focused.size())));Collections.swap(shuffled,a,random.nextInt(shuffled.size()));}}
            replayAttempts++;
            var result=replay(root,amount,counts,supplied,shuffled);if(result!=null)return result;
            if(blockedCount<bestBlocked||(blockedCount==bestBlocked&&(bestOperations==null||blockedOperations.compareTo(bestOperations)<0))){bestBlocked=blockedCount;bestOperations=blockedOperations;bestOrder=List.copyOf(shuffled);focus=blockedRecipes;if(Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_BEST blocked="+bestBlocked+" attempt="+attempt);}
            if(Boolean.getBoolean("ae2ts.jointPlannerTrace")&&attempt%16==0)System.out.println("JOINT_ORDER attempt="+attempt);
        }
        return null;
    }
    private BigInteger[] solve(List<AEKey> unit,List<Integer> js,Map<AEKey,BigInteger> demand,Map<AEKey,BigInteger> available){
        if(unit.size()==1&&js.size()==1){
            var k=unit.getFirst();var r=recipes.get(js.getFirst());var need=demand.getOrDefault(k,BigInteger.ZERO).subtract(available.getOrDefault(k,BigInteger.ZERO)).max(BigInteger.ZERO);
            var gain=r.out.getOrDefault(k,BigInteger.ZERO).subtract(r.in.getOrDefault(k,BigInteger.ZERO));
            if(need.signum()==0)return new BigInteger[]{BigInteger.ZERO};if(gain.signum()<=0)return null;
            return new BigInteger[]{need.add(gain).subtract(BigInteger.ONE).divide(gain)};
        }
        var floor=new BigInteger[js.size()];Arrays.fill(floor,BigInteger.ZERO);
        for(int round=0;round<128;round++){
            check.run();var model=new ExpressionsBasedModel();
            try{
                model.options.feasibility=org.ae2ts.internal.ojalgo.type.context.NumberContext.of(14,10);
                model.options.solution=org.ae2ts.internal.ojalgo.type.context.NumberContext.of(16,12);
                model.options.time_abort=Math.max(1,(deadline-System.nanoTime())/1_000_000);model.options.sparse=true;
                var constraints=new LinkedHashMap<AEKey,org.ae2ts.internal.ojalgo.optimisation.Expression>();
                for(var k:unit)constraints.put(k,model.addExpression().lower(demand.getOrDefault(k,BigInteger.ZERO)));
                for(int v=0;v<js.size();v++){
                    var variable=model.addVariable().lower(floor[v]).weight(1);var r=recipes.get(js.get(v));
                    for(var k:unit){var delta=r.out.getOrDefault(k,BigInteger.ZERO).subtract(r.in.getOrDefault(k,BigInteger.ZERO));if(delta.signum()!=0)constraints.get(k).set(variable,delta);}
                }
                for(var k:unit){var n=available.getOrDefault(k,BigInteger.ZERO);if(n.signum()>0)constraints.get(k).set(model.addVariable().lower(0).upper(n),1);}
                var solution=model.minimise();check.run();if(!solution.getState().isFeasible()){if(Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_BACKEND "+solution.getState()+" round="+round);return null;}
                if(unit.size()>32&&Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_REPAIR round="+round+" objective="+solution.getValue());
                var counts=new BigInteger[js.size()];boolean changed=false;
                for(int v=0;v<counts.length;v++){
                    double value=solution.doubleValue(v);if(!Double.isFinite(value)||value<-.001)return null;
                    counts[v]=java.math.BigDecimal.valueOf(Math.max(0,value-1e-7)).setScale(0,java.math.RoundingMode.CEILING).toBigIntegerExact().max(floor[v]);changed|=!counts[v].equals(floor[v]);
                }
                // Finish near-integral numerical solutions with integer-only
                // deficit propagation, avoiding another LP for one lost unit.
                var exact=new LinkedHashMap<AEKey,BigInteger>();
                for(var k:unit)exact.put(k,available.getOrDefault(k,BigInteger.ZERO).subtract(demand.getOrDefault(k,BigInteger.ZERO)));
                for(int v=0;v<counts.length;v++){var r=recipes.get(js.get(v));for(var k:unit)exact.merge(k,r.out.getOrDefault(k,BigInteger.ZERO).subtract(r.in.getOrDefault(k,BigInteger.ZERO)).multiply(counts[v]),BigInteger::add);}
                for(int repair=0;repair<4096;repair++){
                    check.run();AEKey deficit=null;for(var k:unit)if(exact.get(k).signum()<0){deficit=k;break;}
                    if(deficit==null)return counts;
                    int selected=-1;BigInteger best=null;
                    for(int v=0;v<counts.length;v++){var r=recipes.get(js.get(v));var gain=r.out.getOrDefault(deficit,BigInteger.ZERO).subtract(r.in.getOrDefault(deficit,BigInteger.ZERO));if(gain.signum()>0&&(best==null||gain.compareTo(best)>0)){selected=v;best=gain;}}
                    if(selected<0)break;
                    var extra=exact.get(deficit).negate().add(best).subtract(BigInteger.ONE).divide(best);counts[selected]=counts[selected].add(extra);changed=true;
                    var r=recipes.get(js.get(selected));for(var k:unit)exact.merge(k,r.out.getOrDefault(k,BigInteger.ZERO).subtract(r.in.getOrDefault(k,BigInteger.ZERO)).multiply(extra),BigInteger::add);
                }
                boolean valid=true;
                for(var k:unit){var balance=available.getOrDefault(k,BigInteger.ZERO).subtract(demand.getOrDefault(k,BigInteger.ZERO));
                    for(int v=0;v<counts.length;v++){var r=recipes.get(js.get(v));balance=balance.add(r.out.getOrDefault(k,BigInteger.ZERO).subtract(r.in.getOrDefault(k,BigInteger.ZERO)).multiply(counts[v]));}
                    if(balance.signum()<0){
                        valid=false;
                        for(int v=0;v<counts.length;v++){var r=recipes.get(js.get(v));var gain=r.out.getOrDefault(k,BigInteger.ZERO).subtract(r.in.getOrDefault(k,BigInteger.ZERO));
                            if(gain.signum()>0){counts[v]=counts[v].add(balance.negate().add(gain).subtract(BigInteger.ONE).divide(gain));changed=true;break;}}
                    }
                }
                if(valid)return counts;if(!changed){if(Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_ROUNDING_STALLED round="+round);return null;}floor=counts;
            }finally{model.dispose();}
        }
        if(Boolean.getBoolean("ae2ts.jointPlannerTrace"))System.out.println("JOINT_ROUNDING_LIMIT");return null;
    }
    // Necessary condition only. Grant every reachable recipe all of its output
    // without spending inputs. If even this upper bound cannot fund the first
    // firing, shuffling the same firings cannot possibly supply a seed.
    private boolean hasStartupSupply(List<Integer> order,Map<AEKey,BigInteger> supplied,BigInteger[] counts){
        var upper=new HashMap<>(supplied);
        var waiting=new HashMap<AEKey,List<Integer>>();
        var pending=new ArrayDeque<>(order);
        var left=counts.clone();
        while(!pending.isEmpty()){
            check.run();
            int j=pending.removeFirst();var recipe=recipes.get(j);
            AEKey blocked=null;
            for(var e:recipe.in.entrySet())if(upper.getOrDefault(e.getKey(),BigInteger.ZERO).compareTo(e.getValue())<0){
                blocked=e.getKey();break;
            }
            if(blocked!=null){
                waiting.computeIfAbsent(blocked,k->new ArrayList<>()).add(j);
                continue;
            }
            left[j]=BigInteger.ZERO;
            for(var e:recipe.out.entrySet()){
                upper.merge(e.getKey(),e.getValue().multiply(counts[j]),BigInteger::add);
                var dependents=waiting.remove(e.getKey());
                if(dependents!=null)pending.addAll(dependents);
            }
        }
        if(waiting.isEmpty())return true;
        setBlocked(left);return false;
    }

    private record Firing(Recipe recipe,BigInteger count){}
    private Result replay(AEKey root,BigInteger amount,BigInteger[] counts,Map<AEKey,BigInteger> supplied,List<Integer> order){
        var held=new LinkedHashMap<>(supplied);var left=counts.clone();var firings=new ArrayList<Firing>();
        for(int round=0;round<512;round++){
            check.run();boolean progress=false;
            for(int j:order){if(left[j].signum()==0)continue;var r=recipes.get(j);var n=left[j];
                for(var e:r.in.entrySet()){
                    var first=held.getOrDefault(e.getKey(),BigInteger.ZERO).subtract(e.getValue());
                    if(first.signum()<0){n=BigInteger.ZERO;break;}
                    var drain=e.getValue().subtract(r.out.getOrDefault(e.getKey(),BigInteger.ZERO));
                    if(drain.signum()>0)n=n.min(first.divide(drain).add(BigInteger.ONE));
                }
                if(n.signum()==0)continue;final var batch=n;
                r.in.forEach((k,q)->held.merge(k,q.multiply(batch).negate(),BigInteger::add));r.out.forEach((k,q)->held.merge(k,q.multiply(batch),BigInteger::add));
                left[j]=left[j].subtract(n);firings.add(new Firing(r,n));progress=true;
            }
            if(Arrays.stream(left).allMatch(n->n.signum()==0)){
                if(held.getOrDefault(root,BigInteger.ZERO).compareTo(stock.getOrDefault(root,BigInteger.ZERO).add(amount))<0)return null;
                var prefix=new LinkedHashMap<AEKey,BigInteger>();var used=new LinkedHashMap<AEKey,BigInteger>();
                var sequence=new ArrayList<ExactSchedule.Part>();
                for(var part:firings){var r=part.recipe;var n=part.count;
                    boolean serial=false;
                    for(var e:r.in.entrySet()){
                        var returned=r.out.getOrDefault(e.getKey(),BigInteger.ZERO);
                        var drain=e.getValue().subtract(returned).max(BigInteger.ZERO);
                        var need=e.getValue().add(drain.multiply(n.subtract(BigInteger.ONE)));
                        var previous=prefix.getOrDefault(e.getKey(),BigInteger.ZERO);
                        used.merge(e.getKey(),need.subtract(previous).max(BigInteger.ZERO),BigInteger::max);
                        prefix.put(e.getKey(),previous.subtract(e.getValue().multiply(n)));
                        serial|=returned.signum()>0&&n.compareTo(BigInteger.ONE)>0;
                    }
                    sequence.add(serial?ExactSchedule.repeat(List.of(ExactSchedule.step(r.pattern,ExactCount.ONE)),ExactCount.of(n))
                            :ExactSchedule.step(r.pattern,ExactCount.of(n)));
                    r.out.forEach((k,q)->prefix.merge(k,q.multiply(n),BigInteger::add));
                }
                var emitted=new LinkedHashMap<AEKey,BigInteger>();var surplus=new LinkedHashMap<AEKey,BigInteger>();
                for(var k:prefix.keySet()){
                    var required=used.getOrDefault(k,BigInteger.ZERO);var stored=required.min(stock.getOrDefault(k,BigInteger.ZERO));
                    used.put(k,stored);var external=required.subtract(stored);if(external.signum()>0){if(!source.canEmit(k))return null;emitted.put(k,external);}
                    var extra=prefix.get(k).add(required).subtract(k.equals(root)?amount:BigInteger.ZERO);if(extra.signum()<0)return null;if(extra.signum()>0)surplus.put(k,extra);
                }
                used.values().removeIf(n->n.signum()==0);var tasks=new LinkedHashMap<IPatternDetails,BigInteger>();for(int j:order)tasks.merge(recipes.get(j).pattern,counts[j],BigInteger::add);
                return new Result(used,emitted,surplus,tasks,List.copyOf(sequence));
            }
            if(!progress){setBlocked(left);return null;}
        }
        setBlocked(left);return null;
    }
    private void setBlocked(BigInteger[] left){
        blockedCount=(int)Arrays.stream(left).filter(n->n.signum()>0).count();blockedOperations=Arrays.stream(left).reduce(BigInteger.ZERO,BigInteger::add);
        var focus=new LinkedHashSet<Integer>();for(int j=0;j<left.length;j++)if(left[j].signum()>0){focus.add(j);for(var k:recipes.get(j).in.keySet())for(int producer:producers.getOrDefault(k,List.of()))if(diagnosticCounts[producer].signum()>0)focus.add(producer);}blockedRecipes=Collections.unmodifiableSet(focus);
    }
    private List<List<AEKey>> components(Map<AEKey,Set<AEKey>> graph){
        var reverse=new LinkedHashMap<AEKey,Set<AEKey>>();graph.keySet().forEach(k->reverse.put(k,new LinkedHashSet<>()));graph.forEach((k,deps)->deps.forEach(d->reverse.get(d).add(k)));
        record Walk(AEKey key,boolean exit){}var seen=new HashSet<AEKey>();var finish=new ArrayList<AEKey>();
        for(var k:graph.keySet()){var stack=new ArrayDeque<Walk>();stack.push(new Walk(k,false));while(!stack.isEmpty()){check.run();var w=stack.pop();if(w.exit){finish.add(w.key);continue;}if(!seen.add(w.key))continue;stack.push(new Walk(w.key,true));for(var d:graph.get(w.key))if(!seen.contains(d))stack.push(new Walk(d,false));}}
        seen.clear();var units=new ArrayList<List<AEKey>>();
        for(int i=finish.size()-1;i>=0;i--){var k=finish.get(i);if(seen.contains(k))continue;var unit=new ArrayList<AEKey>();var stack=new ArrayDeque<AEKey>();stack.push(k);while(!stack.isEmpty()){var n=stack.pop();if(!seen.add(n))continue;unit.add(n);reverse.get(n).forEach(stack::push);}units.add(unit);}
        Collections.reverse(units);return units;
    }
}
