"""Exact repeat compression for integer firing-vector replay."""
import collections


def replay_compressed(columns, executions, stock, root, target, order=None, max_rounds=20000):
    available, left = stock.copy(), executions[:]
    order = list(range(len(columns))) if order is None else order
    schedule, fired = [], collections.Counter()
    repeats = 0
    history = []
    for round in range(max_rounds):
        before = available.copy()
        segment, count = [], collections.Counter()
        prefix, required = collections.Counter(), collections.Counter()
        for j in order:
            if not left[j]:
                continue
            _, _, ins, out = columns[j]
            n = min([left[j]] + [available[k]//q for k, q in ins.items()])
            if not n:
                continue
            for k, q in ins.items():
                assert available[k] >= q*n
                available[k] -= q*n
                prefix[k] -= q*n
                required[k] = max(required[k], -prefix[k])
            for k, q in out.items():
                available[k] += q*n; prefix[k] += q*n
            segment.append((j, n)); count[j] += n; left[j] -= n
        if not segment:
            break
        additional = min(left[j]//n for j, n in count.items())
        for k, q in required.items():
            if available[k] < q:
                additional = 0
                break
            if prefix[k] < 0:
                additional = min(additional, (available[k]-q)//(-prefix[k])+1)
        if additional:
            for k, q in prefix.items(): available[k] += q*additional
            for j, n in count.items(): left[j] -= n*additional
            repeats += additional
        repeat = additional+1
        schedule.append({'steps': segment, 'repeat': repeat})
        for j, n in count.items(): fired[j] += n*repeat
        history.append(tuple(segment) if repeat == 1 else None)
        if len(history) > 64:
            history.pop(0)
        # Alternating multi-round routes can have negative stock delta in
        # every individual round. Detect a whole repeated word instead.
        for period in range(2, min(16, len(history)//2)+1):
            tail = history[-period:]
            if None in tail or tail != history[-2*period:-period]:
                continue
            steps = [step for row in tail for step in row]
            delta, seed, totals = collections.Counter(), collections.Counter(), collections.Counter()
            for j, n in steps:
                totals[j] += n
                for k, q in columns[j][2].items():
                    delta[k] -= q*n; seed[k] = max(seed[k], -delta[k])
                for k, q in columns[j][3].items(): delta[k] += q*n
            extra = min(left[j]//n for j, n in totals.items())
            for k, q in seed.items():
                if available[k] < q:
                    extra = 0; break
                if delta[k] < 0:
                    extra = min(extra, (available[k]-q)//(-delta[k])+1)
            if extra:
                for k, q in delta.items(): available[k] += q*extra
                for j, n in totals.items(): left[j] -= n*extra; fired[j] += n*extra
                schedule.append({'steps': steps, 'repeat': extra})
                repeats += extra
                history.clear()
                break
        if not any(left):
            break
    assert all(n >= 0 for n in available.values())
    assert all(fired[j]+left[j] == n for j, n in enumerate(executions))
    # Independent final material audit, using Python integers throughout.
    audit = stock.copy()
    for j, n in fired.items():
        _, _, ins, out = columns[j]
        for k, q in ins.items(): audit[k] -= q*n
        for k, q in out.items(): audit[k] += q*n
    assert audit == available
    return {'complete': not any(left) and available[root] >= stock[root]+target,
            'schedule': schedule, 'left': left, 'available': available,
            'rounds': round+1, 'compressedRepeats': repeats,
            'blocked': [{'column': j, 'patternIndex': columns[j][0], 'remaining': n,
                         'missingForOne': [{'key': k, 'needForOne': q, 'available': available[k]}
                                           for k, q in columns[j][2].items() if available[k] < q]}
                        for j, n in enumerate(left) if n]}
