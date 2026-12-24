"""Compare the scheduler build with the saved release, without modifying either jar."""
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile

root = Path(__file__).resolve().parents[1]
before = root / 'build/wireless-scheduler-before.jar'
after = root / 'build/libs/ae2ts-1.0-SNAPSHOT.jar'
with ZipFile(before) as old, ZipFile(after) as new:
    old_names, new_names = set(old.namelist()), set(new.namelist())
    changed = sorted(n for n in old_names & new_names if old.read(n) != new.read(n))
    added, removed = sorted(new_names - old_names), sorted(old_names - new_names)
    expected_classes = {
        'org/ae2ts/ae2ts/Ae2ts',
        'org/ae2ts/ae2ts/block/StructureSchedulerItem',
        'org/ae2ts/ae2ts/block/SchedulerMaterials',
        'org/ae2ts/ae2ts/block/RecursiveTimeEntropyArrayStructure',
        'org/ae2ts/ae2ts/factory/FactoryScheduler',
        'org/ae2ts/ae2ts/hollow/HollowScheduler',
        'org/ae2ts/ae2ts/spatial/SpatialScheduler',
        'org/ae2ts/ae2ts/cosmiceye/CosmicEyeOperations',
    }
    expected_resources = {
        'assets/ae2ts/lang/zh_cn.json', 'assets/ae2ts/lang/en_us.json',
        'assets/ae2ts/ae2guide/structure_scheduler.md',
    }
    for name in changed + added + removed:
        if name.endswith('/'):
            continue
        allowed = name in expected_resources or (
            name.endswith('.class') and name[:-6].split('$')[0] in expected_classes)
        assert allowed, f'Unexpected package difference: {name}'
    assert not removed
    assert not any('GameTests' in n or 'ClientSmoke' in n for n in new_names)
    for lang in ['zh_cn', 'en_us']:
        name = f'assets/ae2ts/lang/{lang}.json'
        a, b = json.loads(old.read(name)), json.loads(new.read(name))
        assert all(b.get(k) == v for k, v in a.items()), 'Existing translations changed'
        assert len(b.keys() - a.keys()) == 4
    report = dict(changed=changed, added=added, removed=removed,
                  sha256=hashlib.sha256(after.read_bytes()).hexdigest(),
                  unrelated_bytes_unchanged=True, tests_packaged=False)
    (root / 'build/wireless-scheduler-package.json').write_text(
        json.dumps(report, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps(report, ensure_ascii=False, indent=2))
