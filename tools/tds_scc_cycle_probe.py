"""Independent SCC experiment: integer flow per component, exact final replay."""
import collections
import json
import pathlib
import sys
import time

from tds_joint_cycle_probe import load, replay


def components(keys, columns):
    graph = {k: set() for k in keys}
    for _, _, ins, out in columns:
        primary = next(iter(out))
        graph[primary].update(ins)
    serial, low, stack, active, units = {}, {}, [], set(), []
    def visit(k):
        serial[k] = low[k] = len(serial)
        stack.append(k); active.add(k)
        for dep in sorted(graph[k]):
            if dep not in serial:
                visit(dep); low[k] = min(low[k],low[dep])
            elif dep in active:
                low[k] = min(low[k],serial[dep])
        if serial[k] == low[k]:
            unit = []
            while True:
                dep = stack.pop(); active.remove(dep); unit.append(dep)
                if dep == k: break
            units.append(unit)
    for k in keys:
        if k not in serial: visit(k)
    return units


def run(snapshot, output):
    sys.path.insert(0,str(pathlib.Path('build/ae2e-lp-deps').resolve()))
    import numpy as np
    from scipy.optimize import Bounds,LinearConstraint,milp,linprog
    from scipy.sparse import coo_matrix,eye,hstack
    start=time.perf_counter()
    data, stock, root, keys, columns, sha = load(snapshot)
    units=components(keys,columns)
    owner={k:i for i,u in enumerate(units) for k in u}
    recipes=collections.defaultdict(list)
    for j,(_,_,ins,out) in enumerate(columns): recipes[owner[next(iter(out))]].append(j)
    demand=collections.Counter({root:data['root']['count']})
    # Downstream positive byproducts may supply later units. Final global replay
    # verifies availability; this bookkeeping alone never proves schedulability.
    remaining_stock=stock.copy(); remaining_stock[root]=0
    executions=[0]*len(columns)
    missing=collections.Counter()
    diagnostics=[]
    for ui in reversed(range(len(units))):
        unit=units[ui]; members=set(unit)
        needs={k:demand[k] for k in unit if demand[k]>0}
        if not needs:continue
        js=recipes[ui]
        if not js:
            for k,n in needs.items():
                used=min(n,remaining_stock[k]);remaining_stock[k]-=used
                if n>used: missing[k]+=n-used
            continue
        row={k:i for i,k in enumerate(unit)}
        rows=[];cols=[];values=[]
        for v,j in enumerate(js):
            _,_,ins,out=columns[j]
            net=out.copy();net.subtract(ins)
            for k,n in net.items():
                if k in members and n:
                    rows.append(row[k]);cols.append(v);values.append(float(n))
        matrix=coo_matrix((values,(rows,cols)),shape=(len(unit),len(js))).tocsc()
        matrix=hstack([matrix,eye(len(unit),format='csc')],format='csc')
        upper=np.r_[np.full(len(js),np.inf),[float(remaining_stock[k]) for k in unit]]
        lower=np.array([demand[k] for k in unit],dtype=float)
        cost=np.r_[np.ones(len(js)),np.zeros(len(unit))]
        integrality=np.r_[np.ones(len(js)),np.zeros(len(unit))]
        # LP selects a joint route first. Integral lower bounds then preserve
        # that route while repairing batch rounding, rather than branching over
        # all possible loop combinations as a full integer model would.
        lp=linprog(cost,A_ub=-matrix,b_ub=-lower,
                   bounds=list(zip(np.zeros(len(cost)),upper)),method='highs')
        floor=np.zeros(len(cost))
        if lp.x is not None:
            floor[:len(js)]=np.ceil(lp.x[:len(js)]-1e-7)
        if len(unit)>32 and lp.x is not None:
            # Monotone integer batch closure: each LP repair may only add
            # executions. Exact integer checks decide when rounding is sound.
            result=lp
            for repair in range(128):
                balance={k:remaining_stock[k]-demand[k] for k in unit}
                for j,n in zip(js,floor[:len(js)]):
                    _,_,ins,out=columns[j];n=int(n)
                    for k,q in ins.items():
                        if k in members:balance[k]-=q*n
                    for k,q in out.items():
                        if k in members:balance[k]+=q*n
                if all(n>=0 for n in balance.values()):
                    result.x=floor.copy();break
                result=linprog(cost,A_ub=-matrix,b_ub=-lower,
                               bounds=list(zip(floor,upper)),method='highs')
                if result.x is None:break
                newer=np.ceil(result.x[:len(js)]-1e-7)
                if np.array_equal(newer,floor[:len(js)]):
                    result.x=None;result.message='LP integer rounding stalled';break
                floor[:len(js)]=np.maximum(floor[:len(js)],newer)
            else:
                result.x=None;result.message='Integer batch repair exhausted 128 rounds'
        else:
            result=milp(cost,integrality=integrality,bounds=Bounds(floor,upper),
                        constraints=LinearConstraint(matrix,lower,np.inf),
                        options={'time_limit':5.0,'mip_rel_gap':0.0})
        # Zero net catalyst coefficients hide their first physical use. Require
        # retained seed for every selected self-return input, then repair route.
        seed_requirements=collections.Counter()
        for bootstrap in range(16):
            if result.x is None:break
            changed=False
            for j,n in zip(js,result.x[:len(js)]):
                if n<.5:continue
                _,_,ins,out=columns[j]
                for k,q in ins.items():
                    if k in members and out[k]>=q and seed_requirements[k]<q:
                        seed_requirements[k]=q;changed=True
            if not changed:break
            seeded_lower=np.array([demand[k]+seed_requirements[k] for k in unit],dtype=float)
            floor=np.r_[np.ceil(result.x[:len(js)]-1e-7),np.zeros(len(unit))]
            for repair in range(128):
                exact_seed={k:remaining_stock[k]-demand[k]-seed_requirements[k] for k in unit}
                for j,n in zip(js,floor[:len(js)]):
                    _,_,ins,out=columns[j];n=int(n)
                    for k,q in ins.items():
                        if k in members:exact_seed[k]-=q*n
                    for k,q in out.items():
                        if k in members:exact_seed[k]+=q*n
                if all(n>=0 for n in exact_seed.values()):
                    result.x=floor.copy();break
                result=linprog(cost,A_ub=-matrix,b_ub=-seeded_lower,
                               bounds=list(zip(floor,upper)),method='highs')
                if result.x is None:break
                newer=np.ceil(result.x[:len(js)]-1e-7)
                if np.array_equal(newer,floor[:len(js)]):
                    result.x=None;result.message='Seed batch rounding stalled';break
                floor[:len(js)]=np.maximum(floor[:len(js)],newer)
            else:
                result.x=None;result.message='Seed repair exhausted 128 rounds'
        if result.x is None:
            diagnostics.append({'unit':ui,'keys':len(unit),'status':int(result.status),'message':result.message})
            # Explicit diagnostic supply for unresolvable internal units.
            for k,n in needs.items():
                used=min(n,remaining_stock[k]);remaining_stock[k]-=used
                if n>used:missing[k]+=n-used
            continue
        chosen=[int(round(x)) for x in result.x[:len(js)]]
        exact=collections.Counter({k:remaining_stock[k]-demand[k] for k in unit})
        for j,n in zip(js,chosen):
            if not n:continue
            executions[j]+=n
            _,_,ins,out=columns[j]
            for k,q in ins.items():
                if k in members:exact[k]-=q*n
                else:demand[k]+=q*n
            for k,q in out.items():
                if k in members:exact[k]+=q*n
                else:remaining_stock[k]+=q*n
        for k,n in exact.items():
            if n<0:
                missing[k]+=-n
                diagnostics.append({'unit':ui,'integerAuditShortage':k,'count':-n})
            remaining_stock[k]=max(0,n)
        if len(unit)>1:diagnostics.append({'unit':ui,'keys':len(unit),'activePatterns':sum(n>0 for n in chosen),'operations':sum(chosen),'status':int(result.status)})
    gain={j:sum(q for k,q in out.items() if owner.get(k)==owner[next(iter(out))])-
          sum(q for k,q in ins.items() if owner.get(k)==owner[next(iter(out))])
          for j,(_,_,ins,out) in enumerate(columns)}
    order=sorted(range(len(columns)),key=lambda j:(owner[next(iter(columns[j][3]))],-gain[j],j))
    reservations={}
    for j,(_,_,ins,out) in enumerate(columns):
        ui=owner[next(iter(out))]
        if gain[j]<=0:
            reservations[j]=[p for p in recipes[ui] if gain[p]>0 and set(ins)&set(columns[p][2])]
    augmented=stock.copy();augmented.update(missing)
    strategies=[('input-order',None,None),('dependency-gain',order,None),('seed-reserved',order,reservations)]
    selected_units=components(keys,[c for c,n in zip(columns,executions) if n])
    selected_owner={k:i for i,u in enumerate(selected_units) for k in u}
    selected_gain={j:sum(q for k,q in out.items() if selected_owner[k]==selected_owner[next(iter(out))])-
                   sum(q for k,q in ins.items() if selected_owner[k]==selected_owner[next(iter(out))])
                   for j,(_,_,ins,out) in enumerate(columns)}
    selected_order=sorted(range(len(columns)),key=lambda j:(selected_owner[next(iter(columns[j][3]))],-selected_gain[j],j))
    strategies.append(('selected-component-gain',selected_order,None))
    def best_replay(supply):
        trials=[(name,replay(columns,executions,supply,root,data['root']['count'],order=o,reservations=r)) for name,o,r in strategies]
        trials.extend((name+'-fair-start',replay(columns,executions,supply,root,data['root']['count'],order=o,reservations=r,fair_start=True)) for name,o,r in strategies if r is None)
        return min(trials,key=lambda t:(not t[1]['complete'],sum(t[1]['left']),len(t[1]['blocked'])))
    physical_name,physical=best_replay(stock)
    hypothetical_name,hypothetical=best_replay(augmented)
    # Diagnostic only: explicitly add the smallest one-operation startup gap
    # for a blocked internal recipe and replay from scratch. This probes seed
    # sensitivity, without claiming a sufficient/minimal seed set or that the
    # exported stock supplies it. Final target itself cannot be supplied.
    seed_supply=collections.Counter()
    seeded=hypothetical
    for startup_round in range(128):
        if seeded['complete']:break
        choices=[]
        for blocked in seeded['blocked']:
            j=blocked['column']
            if root in columns[j][3]:continue
            gaps={tuple(x['key']):x['needForOne']-x['available'] for x in blocked['missingForOne']}
            if gaps:choices.append((len(gaps),sum(gaps.values()),j,gaps))
        if not choices:break
        _,_,_,gaps=min(choices,key=lambda x:x[:3])
        seed_supply.update(gaps)
        supplied=augmented.copy();supplied.update(seed_supply)
        seeded=replay(columns,executions,supplied,root,data['root']['count'])
    balance=augmented.copy()
    for n,(_,_,ins,out) in zip(executions,columns):
        for k,q in ins.items():balance[k]-=q*n
        for k,q in out.items():balance[k]+=q*n
    exact_deficits=[{'key':k,'count':-n} for k,n in balance.items() if n<0]
    assert not exact_deficits, 'Candidate must conserve materials after explicitly reported missing supply'
    assert balance[root]>=stock[root]+data['root']['count']
    output.mkdir(parents=True,exist_ok=True)
    report={'snapshotSHA256':sha,'elapsedSeconds':time.perf_counter()-start,
            'method':'independent SCC LP, integer batch repair, exact integer bootstrap replay',
            'productionPlannerChanged':False,'sccUnits':len(units),
            'identity':'id+meta+literal NBT; no cross-version normalization',
            'returns':'explicit byproducts; no inferred input-slot remainders',
            'infiniteStockInference':False,
            'solverLibrary':'SciPy/HiGHS; independent implementation, not AE2E runtime',
            'cyclicUnits':sum(len(u)>1 for u in units),
            'activePatterns':sum(n>0 for n in executions),'operations':sum(executions),
            'integerConservationWithReportedSupply':True,
            'replayStrategies':[name for name,_,_ in strategies]+[name+'-fair-start' for name,_,r in strategies if r is None],
            'missing':[{'key':k,'count':n} for k,n in missing.items() if n],
            'physicalReplay':{'strategy':physical_name,'complete':physical['complete'],'segments':len(physical['schedule']),'rounds':physical['rounds'],'blocked':physical['blocked']},
            'hypotheticalReplay':{'strategy':hypothetical_name,'complete':hypothetical['complete'],'segments':len(hypothetical['schedule']),'rounds':hypothetical['rounds'],'blocked':hypothetical['blocked']},
            'diagnosticSeedSupply':[{'key':k,'count':n} for k,n in seed_supply.items()],
            'seedSupplementedReplay':{'complete':seeded['complete'],'segments':len(seeded['schedule']),'rounds':seeded['rounds'],'blocked':seeded['blocked']},
            'units':diagnostics}
    (output/'results.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
    plan={'snapshotSHA256':sha,'executions':[{'column':j,'patternIndex':columns[j][0],'variantIndex':columns[j][1],'count':n} for j,n in enumerate(executions) if n],
          'physicalSchedule':physical['schedule'],'hypotheticalSchedule':hypothetical['schedule'],
          'seedSupplementedSchedule':seeded['schedule']}
    (output/'candidate-plan.json').write_text(json.dumps(plan,ensure_ascii=False,indent=2),encoding='utf-8')
    print(json.dumps({k:v for k,v in report.items() if k not in ['missing','physicalReplay','hypotheticalReplay','units','diagnosticSeedSupply','seedSupplementedReplay']}))
    print('missing kinds',len(missing),'physical',physical['complete'],'supplied',hypothetical['complete'],'blocked',len(hypothetical['blocked']),flush=True)
    print('diagnostic seed kinds',len(seed_supply),'seed supplemented complete',seeded['complete'],flush=True)


if __name__=='__main__':
    sys.setrecursionlimit(30000)
    run(pathlib.Path(sys.argv[1]),pathlib.Path(sys.argv[2]))
