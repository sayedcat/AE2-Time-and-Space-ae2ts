"""Search reproducible order heuristics, accepting exact compressed replay only."""
import collections
import json
import pathlib
import random
import sys
from tds_compressed_replay import replay_compressed
from tds_joint_cycle_probe import counts, identity
from tds_scc_cycle_probe import components


if __name__ == '__main__':
    sys.setrecursionlimit(30000)
    data = json.loads(pathlib.Path(sys.argv[1]).read_text(encoding='utf-8-sig'))
    path = pathlib.Path(sys.argv[2])
    ps = json.loads((path/'candidate-plan.json').read_text(encoding='utf-8'))['columns']
    report = json.loads((path/('supply.json' if (path/'supply.json').exists() else 'results.json')).read_text(encoding='utf-8'))
    cols = [(p['patternIndex'], p['variantIndex'], collections.Counter({tuple(r['key']): r['count'] for r in p['inputs']}),
             collections.Counter({tuple(r['key']): r['count'] for r in p['outputs']})) for p in ps]
    stock = counts(data['stock']); stock.update({tuple(r['key']): r['count'] for r in report['assumedExternalSupply']})
    keys = sorted({k for _, _, ins, out in cols for k in list(ins)+list(out)})
    units = components(keys, cols); owner = {k: i for i, u in enumerate(units) for k in u}
    gain = [sum(q for k, q in out.items() if owner[k] == owner[next(iter(out))])-sum(q for k, q in ins.items() if owner[k] == owner[next(iter(out))]) for _, _, ins, out in cols]
    rng = random.Random(1739)
    best = None
    best_order = None
    output = pathlib.Path(sys.argv[3]); output.mkdir(parents=True, exist_ok=True)
    for attempt in range(int(sys.argv[4]) if len(sys.argv)>4 else 300):
        rank = [rng.random() for _ in cols]
        if attempt % 4 == 0:
            order = sorted(range(len(cols)), key=lambda j: (owner[next(iter(cols[j][3]))], rank[j]))
        elif attempt % 4 == 1:
            order = sorted(range(len(cols)), key=lambda j: (owner[next(iter(cols[j][3]))], -gain[j], rank[j]))
        else:
            order = sorted(range(len(cols)), key=lambda j: rank[j])
        if attempt > 300 and attempt % 3 and best_order is not None:
            order = best_order[:]
            for _ in range(1+attempt%13):
                a, b = rng.randrange(len(order)), rng.randrange(len(order))
                order[a], order[b] = order[b], order[a]
        w = replay_compressed(cols, [p['count'] for p in ps], stock, identity(data['root']), data['root']['count'], order=order, max_rounds=500)
        score = (len(w['blocked']), sum(w['left']))
        if best is None or score < best:
            best = score
            best_order = order[:]
            print('BEST', attempt, w['complete'], score, 'rounds', w['rounds'], flush=True)
            result = {k: v for k, v in w.items() if k != 'available'}
            result.update(attempt=attempt, order=order)
            (output/'results.json').write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
        if w['complete']:
            break
