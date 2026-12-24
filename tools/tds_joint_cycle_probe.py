"""Experimental joint material-flow solve plus independent integer replay.

Inspired by AE2Enhanced's documented SCC/LP/bootstrap architecture; implemented
independently, without importing its GPL source. This is an offline diagnostic,
not the production AE2TS planner or an emulation of Minecraft 1.12 crafting.
"""
import argparse
import collections
import hashlib
import itertools
import json
import math
import pathlib
import sys
import time


def identity(row):
    return row['id'], row.get('meta', 0), row.get('nbt', '')


def counts(rows):
    out = collections.Counter()
    for row in rows:
        assert isinstance(row['count'], int) and row['count'] > 0
        out[identity(row)] += row['count']
    return out


def variants(pattern):
    """Preserve exported slot alternatives, with one integer column per choice."""
    if 'substitutes' not in pattern or 'rawSlots' not in pattern:
        return [counts(pattern['inputs'])]
    slots = []
    for i, row in enumerate(pattern['rawSlots']):
        if row is None:
            continue
        choices = {identity(row): row}
        for alt in pattern['substitutes'].get(str(i), []):
            choices.setdefault(identity(alt), alt)
        slots.append(list(choices.values()))
    if math.prod(map(len, slots)) > 4096:
        raise ValueError('Exported substitute combinations exceed experimental limit')
    return [counts(choice) for choice in itertools.product(*slots)]


def load(path):
    raw = path.read_bytes()
    data = json.loads(raw.decode('utf-8-sig'))
    stock = counts(data['stock'])
    by_output = collections.defaultdict(list)
    for i, pattern in enumerate(data['patterns']):
        by_output[identity(pattern['outputs'][0])].append(i)
    root = identity(data['root'])
    pending = [root]
    seen, selected = set(), set()
    columns = []
    while pending:
        key = pending.pop()
        if key in seen:
            continue
        seen.add(key)
        for i in by_output[key]:
            if i in selected:
                continue
            selected.add(i)
            pattern = data['patterns'][i]
            output = counts(pattern['outputs'] + pattern.get('returns', []))
            for v, inputs in enumerate(variants(pattern)):
                columns.append((i, v, inputs, output))
                pending.extend(inputs)
    keys = sorted(seen | {k for _, _, _, output in columns for k in output})
    return data, stock, root, keys, columns, hashlib.sha256(raw).hexdigest()


def replay(columns, executions, stock, root, target, segment_limit=1000000,
           order=None, reservations=None, fair_start=False):
    """Actual integer operations only; never supply absent external material."""
    available = stock.copy()
    left = list(executions)
    schedule = []
    used = collections.Counter()
    order = list(range(len(columns))) if order is None else order
    active = [j for j in order if left[j]]
    rounds = 0
    while active and len(schedule) < segment_limit:
        progressed = False
        for j in active:
            if not left[j]:
                continue
            _, _, inputs, output = columns[j]
            reserve = collections.Counter()
            if reservations:
                for producer in reservations.get(j, []):
                    if left[producer]:
                        for k,n in columns[producer][2].items():
                            reserve[k]=max(reserve[k],n)
            batch = min([left[j]] + [max(0,available[k]-reserve[k]) // n for k, n in inputs.items()])
            if fair_start:
                batch=min(batch,1 << min(40,rounds//8))
            if not batch:
                continue
            # Record physical availability before every input extraction.
            for key, count in inputs.items():
                need = count * batch
                assert available[key] >= need
                available[key] -= need
                used[key] += need
            for key, count in output.items():
                available[key] += count * batch
            left[j] -= batch
            schedule.append((j, batch))
            progressed = True
        active = [j for j in active if left[j]]
        rounds += 1
        if not progressed:
            break
    blocked = []
    for j in active:
        missing = [{'key': k, 'needForOne': n, 'available': available[k]}
                   for k, n in columns[j][2].items() if available[k] < n]
        blocked.append({'column': j, 'patternIndex': columns[j][0],
                        'remaining': left[j], 'missingForOne': missing})
    goal = stock[root] + target
    return {'complete': not active and available[root] >= goal,
            'schedule': schedule, 'blocked': blocked, 'left': left,
            'rounds': rounds, 'available': available, 'goal': goal}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('snapshot', type=pathlib.Path)
    ap.add_argument('--deps', type=pathlib.Path, default=pathlib.Path('build/ae2e-lp-deps'))
    ap.add_argument('--output', type=pathlib.Path, default=pathlib.Path('build/tds-joint-cycle'))
    ap.add_argument('--seconds', type=float, default=30)
    ap.add_argument('--continuous', action='store_true')
    args = ap.parse_args()
    sys.path.insert(0, str(args.deps.resolve()))
    import numpy as np
    from scipy.optimize import Bounds, LinearConstraint, milp, linprog
    from scipy.sparse import coo_matrix, eye, hstack
    started = time.perf_counter()
    data, stock, root, keys, columns, sha = load(args.snapshot)
    row_of = {k: i for i, k in enumerate(keys)}
    row_indices, col_indices, values = [], [], []
    for j, (_, _, inputs, output) in enumerate(columns):
        net = output.copy()
        net.subtract(inputs)
        for k, n in net.items():
            if n:
                row_indices.append(row_of[k]); col_indices.append(j); values.append(float(n))
    lower = np.zeros(len(keys))
    lower[row_of[root]] = data['root']['count']
    matrix = coo_matrix((values, (row_indices, col_indices)),
                        shape=(len(keys), len(columns))).tocsc()
    # Stock is bounded extraction variables rather than enormous RHS constants.
    # This avoids numerical cancellation between ~long-max stock and tiny goals.
    supply_bounds = np.array([0 if k == root else float(stock[k]) for k in keys])
    material_matrix = hstack([matrix,eye(len(keys),format='csc')],format='csc')
    base_upper = np.r_[np.full(len(columns),np.inf),supply_bounds]
    base_cost = np.r_[np.ones(len(columns)),np.zeros(len(keys))]
    report = {'snapshotSHA256': sha, 'patterns': len(data['patterns']),
              'reachableColumns': len(columns), 'resourceRows': len(keys),
              'identity': 'id+meta+literal NBT', 'returns': 'explicit byproducts',
              'infiniteStockInference': False, 'solver': 'SciPy/HiGHS '+('LP with batch rounding' if args.continuous else 'integer material flow'),
              'reference': 'AE2Enhanced documented LP + bootstrap architecture',
              'stockRepresentation': 'bounded extraction variables; exact replay validates original stock', 'attempts': []}
    print('MODEL', len(keys), len(columns), flush=True)
    def solve(cost, matrix, upper):
        if args.continuous:
            return linprog(cost,A_ub=-matrix,b_ub=-lower,
                           bounds=list(zip(np.zeros(len(cost)),upper)),
                           method='highs',options={'time_limit':args.seconds})
        return milp(cost, integrality=np.r_[np.ones(len(columns)),np.zeros(len(cost)-len(columns))],
                    bounds=Bounds(0,upper),constraints=LinearConstraint(matrix,lower,np.inf),
                    options={'time_limit':args.seconds,'mip_rel_gap':0.0})
    result = solve(base_cost,material_matrix,base_upper)
    if result.x is not None: result.x = result.x[:len(columns)]
    attempt = {'solverStatus': int(result.status), 'solverMessage': result.message}
    if result.x is None:
        # Diagnostic relaxation: expose hypothetical shortages explicitly. Such
        # supply is never passed off as real stock or a successful construction.
        augmented = hstack([material_matrix, eye(len(keys), format='csc')], format='csc')
        cost = np.r_[np.zeros(len(base_cost)), np.ones(len(keys))]
        produced_keys = {k for _,_,_,out in columns for k in out}
        supply_upper = np.array([0 if k in produced_keys else np.inf for k in keys])
        relaxed = solve(cost,augmented,np.r_[base_upper,supply_upper])
        attempt['shortageSolveStatus'] = int(relaxed.status)
        attempt['shortageSolveMessage'] = relaxed.message
        if relaxed.x is None:
            continuous = linprog(cost,A_ub=-augmented,b_ub=-lower,
                                 bounds=list(zip(np.zeros(len(cost)),
                                     np.r_[base_upper,supply_upper])),
                                 method='highs',options={'time_limit':args.seconds})
            attempt['continuousStatus'] = int(continuous.status)
            attempt['continuousMessage'] = continuous.message
        if relaxed.x is not None:
            deficit = relaxed.x[len(base_cost):]
            attempt['hypotheticalSupply'] = [{'key': k, 'count': int(round(n))}
                                             for k,n in zip(keys,deficit) if n > .5]
            print('SHORTAGE kinds=',len(attempt['hypotheticalSupply']), flush=True)
            # Lock selected explicit shortage quantities and minimize recipe
            # count to reveal an executable partial/simulated dependency plan.
            bounds_upper = np.r_[base_upper, np.ceil(deficit+1e-7)]
            # Do not open new shortage keys due to tolerance rounding.
            bounds_upper[len(base_upper):][deficit < 1e-7] = 0
            refined = solve(np.r_[base_cost,np.zeros(len(keys))],augmented,bounds_upper)
            attempt['refinementStatus'] = int(refined.status)
            if refined.x is not None:
                result.x = refined.x[:len(columns)]
    if result.x is not None:
        execution = [int(math.ceil(x-1e-7)) if args.continuous else int(round(x)) for x in result.x]
        # Solver floating-point output is a candidate only, never proof.
        balance = stock.copy()
        for n, (_, _, inputs, output) in zip(execution, columns):
            for k, q in inputs.items(): balance[k] -= n*q
            for k, q in output.items(): balance[k] += n*q
        deficits = [{'key': k, 'missing': -n} for k, n in balance.items() if n < 0]
        attempt.update(activePatterns=sum(n > 0 for n in execution),
                       operations=sum(execution), integerBalanceDeficits=deficits,
                       targetNetGain=balance[root]-stock[root])
        if balance[root] >= stock[root]+data['root']['count']:
            witness = replay(columns, execution, stock, root, data['root']['count'])
            attempt.update(replayComplete=witness['complete'],
                           replaySegments=len(witness['schedule']), replayRounds=witness['rounds'],
                           blocked=witness['blocked'])
            args.output.mkdir(parents=True, exist_ok=True)
            plan = {'snapshotSHA256': sha, 'columns': [
                {'patternIndex': i, 'variantIndex': v, 'executions': n,
                 'inputs': [{'key': k, 'count': q} for k, q in inputs.items()],
                 'outputs': [{'key': k, 'count': q} for k, q in output.items()]}
                for n, (i, v, inputs, output) in zip(execution, columns)],
                'schedule': witness['schedule']}
            (args.output/'candidate-plan.json').write_text(json.dumps(plan,ensure_ascii=False,indent=2),encoding='utf-8')
    report['attempts'].append(attempt)
    report['elapsedSeconds'] = time.perf_counter()-started
    args.output.mkdir(parents=True, exist_ok=True)
    (args.output/'results.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf-8')
    print(json.dumps({k:v for k,v in attempt.items() if k not in ['blocked','hypotheticalSupply','integerBalanceDeficits']},ensure_ascii=False),flush=True)


if __name__ == '__main__':
    main()
