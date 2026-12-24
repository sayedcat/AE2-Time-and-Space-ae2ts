"""All-output producer closure, finite-stock LP candidate and exact replay.

Independent research tool. Floating point feasibility is never accepted as
proof; successful output requires exact integer replay from original stock.
"""
import collections
import json
import math
import pathlib
import sys
import time
from tds_joint_cycle_probe import counts, identity, variants, replay
from tds_compressed_replay import replay_compressed


def load_all(data):
    by_output = collections.defaultdict(list)
    patterns = []
    for i, p in enumerate(data['patterns']):
        outputs = counts(p['outputs'] + p.get('returns', []))
        for inputs in variants(p):
            j = len(patterns)
            patterns.append((i, 0, inputs, outputs))
            for k in outputs:
                by_output[k].append(j)
    seen, selected, pending = set(), set(), [identity(data['root'])]
    while pending:
        k = pending.pop()
        if k in seen:
            continue
        seen.add(k)
        for j in by_output[k]:
            if j not in selected:
                selected.add(j)
                pending.extend(patterns[j][2])
    cols = [patterns[j] for j in sorted(selected)]
    keys = sorted(seen | {k for _, _, _, out in cols for k in out})
    return keys, cols


def run(snapshot, output, simulate=False):
    sys.path.insert(0, str(pathlib.Path('build/ae2e-lp-deps').resolve()))
    import numpy as np
    from scipy.optimize import linprog
    from scipy.sparse import coo_matrix, eye, hstack, diags
    start = time.perf_counter()
    data = json.loads(snapshot.read_text(encoding='utf-8-sig'))
    stock, root = counts(data['stock']), identity(data['root'])
    keys, cols = load_all(data)
    rows = {k: i for i, k in enumerate(keys)}
    rr, cc, vv = [], [], []
    for j, (_, _, ins, out) in enumerate(cols):
        net = out.copy(); net.subtract(ins)
        for k, q in net.items():
            if q:
                rr.append(rows[k]); cc.append(j); vv.append(float(q))
    matrix = coo_matrix((vv, (rr, cc)), shape=(len(keys), len(cols))).tocsc()
    model = hstack([matrix, eye(len(keys), format='csc')], format='csc')
    need = np.zeros(len(keys)); need[rows[root]] = data['root']['count']
    upper = np.r_[np.full(len(cols), np.inf), [0 if k == root else float(stock[k]) for k in keys]]
    produced = {k for _, _, _, out in cols for k in out}
    if simulate:
        for k in keys:
            if k not in produced and k != root:
                upper[len(cols)+rows[k]] = np.inf
    cost = np.r_[np.ones(len(cols)), np.zeros(len(keys))]
    scales = np.maximum(1, np.asarray(abs(matrix).max(axis=1).toarray()).ravel())
    scaled = diags(1/scales) @ model
    floor = np.zeros(len(cost)); diagnostics = []
    # First-arrival provenance is an acyclic qualitative bootstrap witness.
    # If a chosen firing vector omits that route, include its first firings;
    # integer conservation must still pay all of their finite inputs.
    present = {k for k in keys if stock[k] > 0 or (simulate and k not in produced)}
    provenance = {}
    for startup_round in range(len(keys)):
        changed = False
        for j, (_, _, ins, out) in enumerate(cols):
            if set(ins) <= present:
                for k in out:
                    if k not in present:
                        present.add(k); provenance[k] = j; changed = True
        if not changed:
            break
    result = None
    print('ALL_OUTPUT_MODEL', len(keys), len(cols), flush=True)
    for repair in range(128):
        result = linprog(cost, A_ub=-scaled, b_ub=-need/scales,
                         bounds=list(zip(floor, upper)), method='highs',
                         options={'time_limit': 20, 'presolve': False})
        if result.x is None:
            print('FAILED', repair, result.message, flush=True)
            break
        executions = [max(int(math.ceil(x-1e-6)), int(floor[j])) for j, x in enumerate(result.x[:len(cols)])]
        if simulate and '--retain-seeds' in sys.argv:
            seed_changed = False
            for n, (_, _, ins, _) in zip(executions, cols):
                if not n:
                    continue
                for k, q in ins.items():
                    if k in produced and k != root and need[rows[k]] < q:
                        need[rows[k]] = q; seed_changed = True
            if seed_changed:
                floor[:len(cols)] = np.maximum(floor[:len(cols)], executions)
                continue
        if simulate and '--bootstrap-routes' in sys.argv:
            # Demand propagation over provenance includes zero-net catalysts.
            pending = [k for n, (_, _, ins, _) in zip(executions, cols) if n for k in ins]
            visited = set()
            while pending:
                k = pending.pop()
                if k in visited or stock[k] > 0 or k not in provenance:
                    continue
                visited.add(k); j = provenance[k]
                executions[j] = max(1, executions[j])
                pending.extend(cols[j][2])
        balance = stock.copy()
        for n, (_, _, ins, out) in zip(executions, cols):
            if n:
                for k, q in ins.items(): balance[k] -= n*q
                for k, q in out.items(): balance[k] += n*q
        deficits = {k: max(0, int(need[rows[k]])+(stock[root] if k == root else 0)-balance[k]) for k in keys if not simulate or k in produced}
        deficits = {k: n for k, n in deficits.items() if n}
        diagnostics.append({'round': repair, 'operations': sum(executions), 'deficitKinds': len(deficits)})
        print('ROUND', repair, 'active', sum(n > 0 for n in executions), 'deficits', len(deficits), flush=True)
        if not deficits:
            break
        newer = np.array(executions, dtype=float)
        if np.array_equal(newer, floor[:len(cols)]):
            print('ROUNDING_STALLED', flush=True)
            break
        floor[:len(cols)] = np.maximum(floor[:len(cols)], newer)
    report = {'allOutputsIndexed': True, 'columns': len(cols), 'keys': len(keys),
              'solverStatus': int(result.status), 'solverMessage': result.message,
              'rounds': diagnostics, 'complete': False,
              'conditionalExternalSupply': simulate}
    output.mkdir(parents=True, exist_ok=True)
    if result.x is None:
        # Diagnostic relaxation only. Show which finite external supplies the
        # flow model lacks; never use these as real inventory for acceptance.
        produced = {k for _, _, _, out in cols for k in out}
        leaf_rows = [rows[k] for k in keys if k not in produced and k != root]
        extra = eye(len(keys), format='csc')[:, leaf_rows]
        relaxed_model = hstack([model, extra], format='csc')
        relaxed = linprog(np.r_[np.zeros(len(cost)), np.ones(len(leaf_rows))],
                          A_ub=-(diags(1/scales) @ relaxed_model), b_ub=-need/scales,
                          bounds=list(zip(np.zeros(len(cost)), upper)) + [(0, None)]*len(leaf_rows),
                          method='highs', options={'presolve': True, 'time_limit': 30})
        report['relaxedStatus'] = int(relaxed.status)
        report['relaxedMessage'] = relaxed.message
        if relaxed.x is not None:
            report['hypotheticalLeafSupply'] = [{'key': keys[r], 'count': float(n)}
                for r, n in zip(leaf_rows, relaxed.x[len(cost):]) if n > 1e-7]
            print('RELAXED_LEAVES', len(report['hypotheticalLeafSupply']), flush=True)
    if result.x is not None:
        report['integerDeficits'] = [{'key': k, 'count': n} for k, n in deficits.items()]
        plan = {'columns': [{'patternIndex': i, 'variantIndex': v, 'count': n,
                            'inputs': [{'key': k, 'count': q} for k, q in ins.items()],
                            'outputs': [{'key': k, 'count': q} for k, q in out.items()]}
                           for n, (i, v, ins, out) in zip(executions, cols)]}
        supplied = stock.copy()
        if simulate:
            shortages = {k: -n for k, n in balance.items() if n < 0 and k not in produced}
            supplied.update(shortages)
            report['assumedExternalSupply'] = [{'key': k, 'count': n} for k, n in shortages.items()]
        (output/'candidate-plan.json').write_text(json.dumps(plan, ensure_ascii=False, indent=2), encoding='utf-8')
        (output/'supply.json').write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
        trials = []
        for fair in ((False,) if '--skip-fair' in sys.argv else (False, True)):
            w = replay_compressed(cols, executions, supplied, root, data['root']['count']) if '--compressed' in sys.argv else replay(cols, executions, supplied, root, data['root']['count'], fair_start=fair)
            trials.append({'fairStart': fair, 'complete': w['complete'], 'segments': len(w['schedule']), 'blocked': w['blocked']})
            if w['complete']:
                report['complete'] = True
                plan['schedule'] = w['schedule']
        report['replays'] = trials
        (output/'candidate-plan.json').write_text(json.dumps(plan, ensure_ascii=False, indent=2), encoding='utf-8')
    report['elapsedSeconds'] = time.perf_counter()-start
    (output/'results.json').write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
    print('RESULT', report['complete'], report['elapsedSeconds'], flush=True)


if __name__ == '__main__':
    run(pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]), '--simulate' in sys.argv)
