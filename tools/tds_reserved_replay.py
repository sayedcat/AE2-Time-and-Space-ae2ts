"""Preserve growth recipes' shared startup stock during fixed-vector replay."""
import collections
from tds_scc_cycle_probe import components


def replay_reserved(keys, cols, executions, stock, root, amount, mode=0):
    # Build SCC graph with an explicit synthetic single primary per recipe.
    units = components(keys, cols)
    owner = {k: i for i, u in enumerate(units) for k in u}
    gains = []
    for _, _, ins, out in cols:
        unit = owner[next(iter(out))]
        gain = sum(q for k, q in out.items() if owner[k] == unit)-sum(q for k, q in ins.items() if owner[k] == unit)
        gains.append(gain)
    available, left, word = stock.copy(), executions[:], []
    watchers = collections.defaultdict(set)
    for j, (_, _, ins, out) in enumerate(cols):
        if executions[j]:
            for k in ins:
                watchers[k].add(j)
    order = sorted(range(len(cols)), key=lambda j: (owner[next(iter(cols[j][3]))], -gains[j], j))
    for round in range(10000):
        progressed = False
        for j in order:
            if not left[j]:
                continue
            _, _, ins, out = cols[j]
            batch = left[j]
            for k, q in ins.items():
                reserve = 0
                if out[k] < q:
                    for other in watchers[k]:
                        if other == j or not left[other]:
                            continue
                        # Higher growth priority retains one startup firing.
                        oi, oo = cols[other][2:]
                        if (gains[other] > max(0, gains[j]) if mode == 0 else
                                any(oo[t] > oi[t] and owner[t] == owner[k] for t in oo) and gains[other] > gains[j]):
                            reserve = max(reserve, oi[k])
                batch = min(batch, max(0, available[k]-reserve)//q)
            if batch:
                for k, q in ins.items():
                    assert available[k] >= q*batch
                    available[k] -= q*batch
                for k, q in out.items(): available[k] += q*batch
                left[j] -= batch; word.append((j, batch)); progressed = True
        if not progressed or not any(left):
            break
    return {'complete': not any(left) and available[root] >= stock[root]+amount,
            'schedule': word, 'left': left, 'available': available,
            'blocked': [j for j, n in enumerate(left) if n]}
