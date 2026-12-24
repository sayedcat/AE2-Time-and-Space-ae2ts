"""Independent exact prefix proof for an exported compressed schedule."""
import collections
import hashlib
import json
import pathlib
import sys


def verify(snapshot, plan_path, supply_path, schedule_path):
    raw = snapshot.read_bytes(); data = json.loads(raw.decode('utf-8-sig'))
    plan = json.loads(plan_path.read_text(encoding='utf-8'))['columns']
    supplies = json.loads(supply_path.read_text(encoding='utf-8'))['assumedExternalSupply']
    schedule = json.loads(schedule_path.read_text(encoding='utf-8'))['schedule']
    key = lambda x: (x['id'], x.get('meta', 0), x.get('nbt', ''))
    stock = collections.Counter()
    for row in data['stock']: stock[key(row)] += row['count']
    root = key(data['root']); original = stock.copy()
    for row in supplies:
        assert row['count'] > 0
        stock[tuple(row['key'])] += row['count']
    counts = collections.Counter(); physical_steps = 0
    for segment in schedule:
        repeat = segment['repeat']; assert isinstance(repeat, int) and repeat > 0
        net, seed = collections.Counter(), collections.Counter()
        for j, n in segment['steps']:
            assert isinstance(n, int) and n > 0
            column = plan[j]; pattern = data['patterns'][column['patternIndex']]
            # The candidate's exact exported inputs must be an allowed variant.
            from tds_joint_cycle_probe import variants
            ins = collections.Counter({tuple(r['key']): r['count'] for r in column['inputs']})
            assert ins in variants(pattern)
            out = collections.Counter()
            for row in pattern['outputs'] + pattern.get('returns', []): out[key(row)] += row['count']
            assert out == collections.Counter({tuple(r['key']): r['count'] for r in column['outputs']})
            for k, q in ins.items():
                net[k] -= q*n; seed[k] = max(seed[k], -net[k])
            for k, q in out.items(): net[k] += q*n
            counts[j] += n*repeat; physical_steps += n*repeat
        for k, q in seed.items():
            required = q + max(0, -net[k])*(repeat-1)
            assert stock[k] >= required, (k, stock[k], required)
        for k, q in net.items(): stock[k] += q*repeat
        assert all(n >= 0 for n in stock.values())
    assert all(counts[j] == p['count'] for j, p in enumerate(plan))
    assert stock[root] >= original[root]+data['root']['count']
    return {'complete': True, 'conditionalExternalSupply': True,
            'snapshotSHA256': hashlib.sha256(raw).hexdigest(),
            'externalKinds': len(supplies), 'activePatterns': sum(p['count'] > 0 for p in plan),
            'operations': physical_steps, 'segments': len(schedule),
            'targetNetGain': stock[root]-original[root],
            'verified': 'snapshot recipe variants and returns, every integer prefix, all task counts, repeated-prefix lower bounds and final target'}


if __name__ == '__main__':
    result = verify(*map(pathlib.Path, sys.argv[1:5]))
    pathlib.Path(sys.argv[5]).write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps(result, ensure_ascii=False))
