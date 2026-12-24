"""Limit the ECO loading fix to its two adapters and mixin registration."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
root=Path(__file__).resolve().parents[1]
jar=root/'build/libs/ae2ts-1.0-SNAPSHOT.jar'
with ZipFile(root/'build/eco-conflict-before.jar') as a,ZipFile(jar) as b:
    old,new=set(a.namelist()),set(b.namelist())
    changed=sorted(n for n in old&new if a.read(n)!=b.read(n))
    added,removed=sorted(new-old),sorted(old-new)
    assert changed==['ae2ts.mixins.json','org/ae2ts/ae2ts/mixin/HyperReactionMixin.class'],changed
    assert added==['org/ae2ts/ae2ts/mixin/HyperEcoRecipeMixin.class'],added
    assert not removed
    before,after=json.loads(a.read('ae2ts.mixins.json')),json.loads(b.read('ae2ts.mixins.json'))
    after['mixins'].remove('HyperEcoRecipeMixin');assert before==after
    result=dict(changed=changed,added=added,removed=removed,all_other_entries_identical=True,tests_packaged=False,
                sha256=hashlib.sha256(jar.read_bytes()).hexdigest())
    (root/'build/eco-conflict-package.json').write_text(json.dumps(result,indent=2),encoding='utf-8')
    print(json.dumps(result,indent=2))
