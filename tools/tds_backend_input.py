import collections
import json
import pathlib
import struct
import sys
from tds_joint_cycle_probe import counts, identity

d=json.loads(pathlib.Path(sys.argv[1]).read_text(encoding='utf-8-sig'))
p=json.loads(pathlib.Path(sys.argv[2]).read_text(encoding='utf-8'))['columns']
r=json.loads(pathlib.Path(sys.argv[3]).read_text(encoding='utf-8'))
stock=counts(d['stock']);stock.update({tuple(x['key']):x['count'] for x in r['assumedExternalSupply']})
keys=sorted({tuple(x['key']) for c in p for x in c['inputs']+c['outputs']});rows={k:i for i,k in enumerate(keys)}
with open(sys.argv[4],'wb') as f:
    f.write(struct.pack('>iii',len(keys),len(p),rows[identity(d['root'])]))
    for k in keys:f.write(struct.pack('>q',0 if k==identity(d['root']) else min(stock[k],2**63-1)))
    for c in p:
        net=collections.Counter({tuple(x['key']):x['count'] for x in c['outputs']})
        net.subtract({tuple(x['key']):x['count'] for x in c['inputs']});net={k:n for k,n in net.items() if n}
        f.write(struct.pack('>i',len(net)))
        for k,n in net.items():f.write(struct.pack('>iq',rows[k],n))
