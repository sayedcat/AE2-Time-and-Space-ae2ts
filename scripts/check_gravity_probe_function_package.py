"""Verify the gravity probe's release scope and retain a package manifest."""
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile

root=Path(__file__).resolve().parents[1]
target=root/'build/libs/ae2ts-1.0-SNAPSHOT.jar'
with ZipFile(root/'build/gravity-probe-function-before.jar') as before, ZipFile(target) as after:
    a,b=set(before.namelist()),set(after.namelist())
    changed=sorted(n for n in a&b if before.read(n)!=after.read(n))
    added,removed=sorted(b-a),sorted(a-b)
    resources={'ae2ts.mixins.json','assets/ae2ts/lang/zh_cn.json','assets/ae2ts/lang/en_us.json',
               'assets/ae2ts/ae2guide/index.md','assets/ae2ts/ae2guide/gravity_probe.md',
               'data/ae2ts/recipe/progression/gravity_probe.json'}
    classes={'Item/ModItem','org/ae2ts/ae2ts/Ae2ts',
             'org/ae2ts/ae2ts/mixin/GravityProbePlayerMixin','org/ae2ts/ae2ts/mixin/GravityProbeFallMixin'}
    for n in changed+added:
        assert n in resources or n.endswith('/') or n.endswith('.class') and (
            n[:-6].split('$')[0] in classes or n.startswith('org/ae2ts/ae2ts/equipment/gravity/GravityProbe')),n
    assert not removed
    assert not any('GameTests' in n or 'ClientSmoke' in n for n in b)
    texture='assets/ae2ts/textures/item/gravity_probe.png'
    assert before.read(texture)==after.read(texture)
    for lang in ['zh_cn','en_us']:
        n=f'assets/ae2ts/lang/{lang}.json';old,new=json.loads(before.read(n)),json.loads(after.read(n))
        assert all(new.get(k)==v for k,v in old.items())
        assert len(new.keys()-old.keys())==3
    report=dict(changed=changed,added=added,removed=removed,selected_texture_unchanged=True,
                unrelated_entries_unchanged=True,tests_packaged=False,
                sha256=hashlib.sha256(target.read_bytes()).hexdigest())
    (root/'build/gravity-probe-function-package.json').write_text(json.dumps(report,indent=2),encoding='utf-8')
    print(json.dumps(report,indent=2))
