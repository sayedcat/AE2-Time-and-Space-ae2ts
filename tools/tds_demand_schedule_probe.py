"""Demand-first integer replay of a fixed firing vector, with route rollback."""
import collections
import json
import pathlib
import sys
from tds_joint_cycle_probe import counts, identity


def schedule(columns, executions, stock, root, amount, limit=200000):
    available, left = stock.copy(), list(executions)
    producers = collections.defaultdict(list)
    for j, (_, _, ins, out) in enumerate(columns):
        for k in out:
            if out[k] > ins[k]:
                producers[k].append(j)
    word, visits, failure = [], 0, None

    def ensure(key, required, path):
        nonlocal visits, failure
        visits += 1
        if visits > limit or len(path) > 500:
            return False
        while available[key] < required:
            if key in path:
                failure = (key, required, available[key], 'cycle')
                return False
            made = False
            candidates = sorted(producers[key], key=lambda j: (
                sum(available[k] < q for k, q in columns[j][2].items()), j))
            for j in candidates:
                if not left[j]:
                    continue
                _, _, ins, out = columns[j]
                saved_available, saved_left, saved_word = available.copy(), left[:], len(word)
                reserved = collections.Counter()
                ready = True
                for k, q in ins.items():
                    if not ensure(k, q, path | {key}):
                        ready = False
                        break
                    available[k] -= q; reserved[k] += q
                if not ready:
                    available.clear(); available.update(saved_available)
                    left[:] = saved_left; del word[saved_word:]
                    continue
                available.update(reserved)
                batch = min(left[j], max(1, (required-available[key]+out[key]-ins[key]-1)//(out[key]-ins[key])),
                            min((available[k]//q for k, q in ins.items()), default=left[j]))
                if batch <= 0:
                    raise AssertionError('Ensured recipe not runnable')
                for k, q in ins.items():
                    assert available[k] >= q*batch
                    available[k] -= q*batch
                for k, q in out.items():
                    available[k] += q*batch
                left[j] -= batch; word.append((j, batch)); made = True
                break
            if not made:
                failure = failure or (key, required, available[key], 'no producer')
                return False
        return True

    goal = stock[root]+amount
    done = ensure(root, goal, set())
    # Unused firings are unnecessary if the target has already been produced.
    return {'complete': done and available[root] >= goal, 'schedule': word,
            'visits': visits, 'remainingKinds': sum(n > 0 for n in left),
            'failure': failure, 'targetAvailable': available[root]}


if __name__ == '__main__':
    sys.setrecursionlimit(10000)
    data = json.loads(pathlib.Path(sys.argv[1]).read_text(encoding='utf-8-sig'))
    plan = json.loads(pathlib.Path(sys.argv[2]).read_text(encoding='utf-8'))
    cols = [(p['patternIndex'], p['variantIndex'], collections.Counter({tuple(r['key']): r['count'] for r in p['inputs']}),
             collections.Counter({tuple(r['key']): r['count'] for r in p['outputs']})) for p in plan['columns']]
    report = json.loads(pathlib.Path(sys.argv[3]).read_text(encoding='utf-8'))
    stock = counts(data['stock'])
    stock.update({tuple(r['key']): r['count'] for r in report['assumedExternalSupply']})
    result = schedule(cols, [p['count'] for p in plan['columns']], stock, identity(data['root']), data['root']['count'])
    out = pathlib.Path(sys.argv[4]); out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
    print({k: v for k, v in result.items() if k != 'schedule'})
