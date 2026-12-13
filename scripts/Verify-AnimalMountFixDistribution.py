"""Require 0.20.1 to change only animal combat, bucking safety and their documentation."""
from pathlib import Path
from zipfile import ZipFile
import hashlib
import json

ROOT = Path(__file__).resolve().parents[1]
OLD, VERSION = '0.20.0', '0.20.1'
FAMILIES = {'dev/primitivesurvival/entities/AnimalBrain', 'dev/primitivesurvival/mounts/MountState'}


def main():
    previous = ROOT / f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not previous.exists():
        previous = ROOT / f'dist/mods/primitive-survival-{OLD}.jar'
    jar = ROOT / f'dist/mods/primitive-survival-{VERSION}.jar'
    with ZipFile(previous) as a, ZipFile(jar) as b:
        before, after = ({n for n in z.namelist() if not n.endswith('/')} for z in (a, b))
        assert before == after, sorted(before ^ after)
        changed = {n for n in before if a.read(n) != b.read(n)}
        allowed = lambda n: n in {'fabric.mod.json', 'META-INF/MANIFEST.MF'} or n.endswith('.class') and n[:-6].split('$')[0] in FAMILIES
        assert all(allowed(n) for n in changed), sorted(n for n in changed if not allowed(n))
        x, y = (json.loads(z.read('fabric.mod.json')) for z in (a, b))
        assert x.pop('version') == OLD and y.pop('version') == VERSION and x == y
        pngs = sum(n.endswith('.png') for n in before)
        assert all(n not in changed for n in before if n.endswith('.png') or n.startswith('data/'))
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
        frozen_classes = sum(n.endswith('.class') and n not in changed for n in before)
    pack = ROOT / f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT / f'dist/PrimitiveSurvival-{OLD}.mrpack') as a, ZipFile(pack) as b:
        x, y = (json.loads(z.read('modrinth.index.json')) for z in (a, b))
        assert x['files'] == y['files'] and x['dependencies'] == y['dependencies']
        skip = {'modrinth.index.json', 'overrides/BETA1.ko.md'}
        before = set(a.namelist()) - skip - {f'overrides/mods/primitive-survival-{OLD}.jar'}
        after = set(b.namelist()) - skip - {f'overrides/mods/primitive-survival-{VERSION}.jar'}
        assert before == after and all(a.read(n) == b.read(n) for n in before)
        assert b.read('overrides/BETA1.ko.md') == (ROOT / 'BETA1.ko.md').read_bytes()
        assert b.read('overrides/mods/' + jar.name) == jar.read_bytes()
    report = dict(version=VERSION, changed=sorted(changed), unchangedPNGs=pngs,
                  unchangedOtherClasses=frozen_classes, allDataRecipesStatsAndWorldgenExact=True,
                  externalPackPayloadExact=True, jarBytes=jar.stat().st_size,
                  jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),
                  packBytes=pack.stat().st_size, packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT / f'reports/animal-mount-fix-distribution-{VERSION}.json').write_text(json.dumps(report, indent=2) + '\n', encoding='utf8')
    print('ANIMAL_MOUNT_FIX_DISTRIBUTION_OK', json.dumps(report))


if __name__ == '__main__':
    main()
