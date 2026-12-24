"""Necessary qualitative startup test; quantities are deliberately relaxed.

An unreachable target in this over-approximation cannot have a physical
integer schedule. A reachable target does not prove enough finite stock.
"""
import collections
import json
import pathlib
import sys
from tds_joint_cycle_probe import counts, identity, variants


def closure(data):
    available = set(counts(data['stock']))
    recipes = []
    for i, pattern in enumerate(data['patterns']):
        outputs = set(counts(pattern['outputs'] + pattern.get('returns', [])))
        for inputs in variants(pattern):
            recipes.append((i, set(inputs), outputs))
    remaining = list(recipes)
    activated = set()
    while True:
        next_remaining = []
        changed = False
        for i, inputs, outputs in remaining:
            if inputs <= available:
                activated.add(i)
                changed |= not outputs <= available
                available.update(outputs)
            else:
                next_remaining.append((i, inputs, outputs))
        remaining = next_remaining
        if not changed:
            break
    root = identity(data['root'])
    producers = collections.defaultdict(list)
    for i, inputs, outputs in recipes:
        for k in outputs:
            producers[k].append((i, inputs))
    seen, pending, frontier = set(), [root], []
    while pending:
        k = pending.pop()
        if k in seen or k in available:
            continue
        seen.add(k)
        candidates = producers[k]
        if not candidates:
            frontier.append(k)
        for _, inputs in candidates:
            pending.extend(inputs - available)
    return {'targetQualitativelyReachable': root in available,
            'availableKinds': len(available), 'activatedPatterns': len(activated),
            'blockedPatterns': len({i for i, _, _ in remaining}),
            'unreachableDependencyKinds': len(seen),
            'absentUnproducibleLeaves': sorted(frontier),
            'proofScope': 'presence relaxation with all patterns, outputs, returns and exported slot variants; no finite-count sufficiency claim'}


if __name__ == '__main__':
    data = json.loads(pathlib.Path(sys.argv[1]).read_text(encoding='utf-8-sig'))
    result = closure(data)
    out = pathlib.Path(sys.argv[2]); out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps(result, ensure_ascii=False))
