"""Export actual largest SCC joint demand to the Java backend experiment."""
import collections
import json
import pathlib
import struct
import sys
from tds_joint_cycle_probe import counts, identity
from tds_scc_cycle_probe import components

sys.setrecursionlimit(30000)
d=json.loads(pathlib.Path(sys.argv[1]).read_text(encoding='utf-8-sig'))
p=json.loads(pathlib.Path(sys.argv[2]).read_text(encoding='utf-8'))['columns']
cols=[(c['patternIndex'],0,collections.Counter({tuple(r['key']):r['count'] for r in c['inputs']}),collections.Counter({tuple(r['key']):r['count'] for r in c['outputs']})) for c in p]
keys=sorted({k for _,_,i,o in cols for k in list(i)+list(o)})
members=set(max(components(keys,cols),key=len));keys=sorted(members);rows={k:i for i,k in enumerate(keys)}
js=[j for j,c in enumerate(cols) if next(iter(c[3])) in members]
demand=collections.Counter()
for j,(_,_,ins,out) in enumerate(cols):
    if j in js:continue
    for k,q in ins.items():
        if k in members:demand[k]+=q*p[j]['count']
    for k,q in out.items():
        if k in members:demand[k]-=q*p[j]['count']
# Encode demand as a final recipe consuming all requested internal material
# and producing one synthetic root, preserving the backend input protocol.
stock=counts(d['stock'])
with open(sys.argv[3],'wb') as f:
    f.write(struct.pack('>iii',len(keys)+1,len(js)+1,len(keys)))
    for k in keys:f.write(struct.pack('>q',stock[k]+max(0,-demand[k])))
    f.write(struct.pack('>q',0))
    for j in js:
        net=cols[j][3].copy();net.subtract(cols[j][2]);net={k:q for k,q in net.items() if q and k in members}
        f.write(struct.pack('>i',len(net)))
        for k,q in net.items():f.write(struct.pack('>iq',rows[k],q))
    f.write(struct.pack('>i',sum(q>0 for q in demand.values())+1))
    for k,q in demand.items():
        if q>0:f.write(struct.pack('>iq',rows[k],-q))
    f.write(struct.pack('>iq',len(keys),1))
print('SCC',len(keys),'recipes',len(js),'demandKinds',len(demand))
