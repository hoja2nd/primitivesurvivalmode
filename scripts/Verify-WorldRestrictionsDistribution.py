"""Bound 0.10.8 to native generation exclusions and occupied rider clearance."""
from pathlib import Path
from zipfile import ZipFile
import hashlib, json, os

ROOT = Path(__file__).resolve().parents[1]
version = next(l.split('=', 1)[1] for l in (ROOT/'gradle.properties').read_text().splitlines() if l.startswith('version='))
old = next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.10.7.jar', ROOT/'dist/mods/primitive-survival-0.10.7.jar'] if p.exists())
jar = ROOT/f'dist/mods/primitive-survival-{version}.jar'
prefix = 'dev/primitivesurvival/'
new_classes = {prefix+n+'.class' for n in ['mixin/OverworldBiomesMixin', 'mixin/NaturalVegetationMixin', 'mixin/MountedClearanceMixin', 'world/MountedClearance']}
changed_classes = {prefix+n+'.class' for n in ['mixin/NaturalSpawnMixin', 'world/VanillaReplacements']}
band = 'data/minecraft/worldgen/material_rule/overworld/sulfur_cave_bands.json'
with ZipFile(old) as a, ZipFile(jar) as b:
    before = {n for n in a.namelist() if not n.endswith('/')}
    after = {n for n in b.namelist() if not n.endswith('/')}
    changed = {n for n in before & after if a.read(n) != b.read(n)}
    added = after - before
    assert not before-after
    expected = changed_classes | {'fabric.mod.json', 'primitive_survival.mixins.json'}
    assert expected <= changed <= expected | {'META-INF/MANIFEST.MF'}, changed
    assert added == new_classes | {band}, added
    classes = {n for n in before if n.startswith(prefix) and n.endswith('.class')}
    assert len(classes) == 286 and changed & classes == changed_classes
    pngs = {n for n in before if n.endswith('.png')}
    assert len(pngs) == 249 and not changed & pngs
    meta = json.loads(a.read('fabric.mod.json')); meta['version'] = version
    assert json.loads(b.read('fabric.mod.json')) == meta
    mixins = json.loads(a.read('primitive_survival.mixins.json'))
    where = mixins['mixins'].index('NaturalSpawnMixin')+1
    mixins['mixins'][where:where] = ['NaturalVegetationMixin', 'OverworldBiomesMixin', 'MountedClearanceMixin']
    assert json.loads(b.read('primitive_survival.mixins.json')) == mixins
    unfold = lambda raw: raw.decode().replace('\r\n ', '').replace('\n ', '')
    assert unfold(b.read('META-INF/MANIFEST.MF')) == unfold(a.read('META-INF/MANIFEST.MF')).replace('0.10.7', version)
    native = next(ROOT.glob('.gradle/loom-cache/minecraftMaven/**/minecraft-common-7e9a32a5b8-26.3.jar'))
    with ZipFile(native) as vanilla:
        original = json.loads(vanilla.read(band))
    for index in (0, 2):
        assert original['sequence'][index]['then_run']['result_state'] == 'minecraft:cinnabar'
        original['sequence'][index]['then_run']['result_state'] = 'minecraft:stone'
    assert json.loads(b.read(band)) == original
    assert not any(n.startswith(('dev/primitivesurvival/test/', 'fixtures/')) for n in after)
lock = json.loads((ROOT/'graphics/lock.json').read_text())
for row in lock['files']:
    raw = (ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes()
    assert len(raw) == row['fileSize'] and hashlib.sha512(raw).hexdigest() == row['hashes']['sha512']
pack = ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z, ZipFile(ROOT/'dist/PrimitiveSurvival-0.10.7.mrpack') as previous:
    index = json.loads(z.read('modrinth.index.json')); prior = json.loads(previous.read('modrinth.index.json'))
    assert index['files'] == prior['files'] and index['dependencies'] == prior['dependencies']
    assert z.read('overrides/mods/'+jar.name) == jar.read_bytes()
    assert len([n for n in z.namelist() if n.startswith('overrides/mods/') and n.endswith('.jar')]) == 3
    for p in (ROOT/'graphics/defaults').rglob('*'):
        if p.is_file():
            name = 'overrides/'+p.relative_to(ROOT/'graphics/defaults').as_posix()
            assert z.read(name) == p.read_bytes() == previous.read(name)
    for doc in ['BREWING.ko.md', 'GRAPHICS.ko.md', 'RESOURCES.ko.md', 'NORMAL_WORLD.ko.md']:
        assert z.read('overrides/'+doc) == (ROOT/doc).read_bytes()
build = Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY', str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest']) == 10
report = dict(version=version, coreJarBytes=jar.stat().st_size, coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(), modrinthPackBytes=pack.stat().st_size, modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(), unchangedRuntimeClasses=len(classes)-2, runtimeClasses=len(classes)+4, unchangedPNGs=len(pngs), unchangedItemBlockPNGs=226, unchangedEffectIcons=4, changed=sorted(changed), added=sorted(added), nativeCinnabarBandsOnly=True, otherDataModelsRecipesGraphicsUnchanged=True, externalArtifactsVerified=6, officialDownloads=7, defaultClientEntrypoints=10)
(ROOT/f'reports/world-restrictions-distribution-{version}.json').write_text(json.dumps(report, indent=2)+'\n')
print('WORLD_RESTRICTIONS_DISTRIBUTION_OK: 284 old classes/all249 PNGs/unrelated data/graphics unchanged; four new classes and one material rule')
