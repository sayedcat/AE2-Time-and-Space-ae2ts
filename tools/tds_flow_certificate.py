"""Find and independently verify an exact material-price impossibility proof.

For nonnegative prices, if every recipe has nonpositive net price, the
initial stock price bounds the price of any physically reachable inventory.
Only Fraction-verified inequalities constitute a certificate.
"""
import collections
from fractions import Fraction
import json
import pathlib
import sys
from tds_joint_cycle_probe import counts, identity, variants
from tds_global_flow_probe import load_all


def run(snapshot, output):
    sys.path.insert(0, str(pathlib.Path('build/ae2e-lp-deps').resolve()))
    import numpy as np
    from scipy.optimize import linprog
    from scipy.sparse import coo_matrix, diags
    d = json.loads(snapshot.read_text(encoding='utf-8-sig'))
    keys, cols = load_all(d)
    stock, root = counts(d['stock']), identity(d['root'])
    rows = {k: i for i, k in enumerate(keys)}
    rr, cc, vv, nets = [], [], [], []
    for j, (_, _, ins, out) in enumerate(cols):
        net = out.copy(); net.subtract(ins); nets.append(net)
        for k, q in net.items():
            if q:
                rr.append(j); cc.append(rows[k]); vv.append(float(q))
    matrix = coo_matrix((vv, (rr, cc)), shape=(len(cols), len(keys))).tocsc()
    # Zero-pricing abundant material is a restriction on candidate proofs,
    # never an assumption of infinite stock or a sufficiency argument.
    bounds = [(0, 0) if stock[k] > 10**10 else (0, None) for k in keys]
    bounds[rows[root]] = (1, 1)
    cost = np.array([float(stock[k]) for k in keys])
    report = {'verified': False, 'scope': 'all indexed outputs and exported alternatives'}
    for scaled in (False, True):
        scale = np.maximum(1, np.asarray(abs(matrix).max(axis=1).toarray()).ravel()) if scaled else np.ones(len(cols))
        r = linprog(cost, A_ub=diags(1/scale) @ matrix, b_ub=np.zeros(len(cols)),
                    bounds=bounds, method='highs', options={'time_limit': 20, 'dual_feasibility_tolerance': 1e-9, 'primal_feasibility_tolerance': 1e-9})
        print('DUAL', scaled, r.status, r.message, r.fun, flush=True)
        if r.x is None:
            continue
        for denominator in (10**6, 10**9, 10**12, 10**15):
            prices = {k: Fraction(float(n)).limit_denominator(denominator) for k, n in zip(keys, r.x) if n > 0}
            # Independently audit EVERY snapshot recipe, including ones outside
            # the optimization's backwards closure.
            audit = []
            for i, pattern in enumerate(d['patterns']):
                out = counts(pattern['outputs'] + pattern.get('returns', []))
                for ins in variants(pattern):
                    net = out.copy(); net.subtract(ins)
                    audit.append((i, net))
            violations = [(i, sum(prices.get(k, 0)*q for k, q in net.items())) for i, net in audit]
            violations = [(i, n) for i, n in violations if n > 0]
            before = sum(stock[k]*p for k, p in prices.items())
            goal = (stock[root]+d['root']['count'])*prices.get(root, 0)
            print('EXACT', denominator, 'positive recipe deltas', len(violations), 'initial', float(before), 'required', float(goal), flush=True)
            if not violations and before < goal and all(p >= 0 for p in prices.values()):
                report.update(verified=True, initialPrice=str(before), requiredPrice=str(goal),
                              prices=[{'key': k, 'price': str(p), 'stock': stock[k]} for k, p in prices.items()],
                              checkedRecipeVariants=len(audit))
                break
        if report['verified']:
            break
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')


if __name__ == '__main__':
    run(pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2]))
