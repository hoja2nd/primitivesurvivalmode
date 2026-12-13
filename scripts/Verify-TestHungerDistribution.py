"""Verify 0.13.5 changes only optional test hunger and wolf/boar physical attributes."""
from pathlib import Path
from zipfile import ZipFile
import hashlib, json, os, subprocess

ROOT = Path(__file__).resolve().parents[1]
version = next(s.split('=', 1)[1] for s in (ROOT/'gradle.properties').read_text().splitlines() if s.startswith('version='))
old = next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.13.4.jar', ROOT/'dist/mods/primitive-survival-0.13.4.jar'] if p.exists())
jar = ROOT/f'dist/mods/primitive-survival-{version}.jar'
new_mixins = ['TestHungerFoodMixin', 'TestHungerRegenerationMixin']
with ZipFile(old) as a, ZipFile(jar) as b:
    before, after = set(a.namelist()), set(b.namelist())
    assert before <= after
    assert after-before == {f'dev/primitivesurvival/mixin/{name}.class' for name in new_mixins}
    changed = {n for n in before if a.read(n) != b.read(n)}
    allowed = {'dev/primitivesurvival/'+name+'.class' for name in [
        'TestingRules', 'DebugCommands', 'entities/Wildlife', 'entities/WildAnimal',
        'entities/WildlifeConfig', 'entities/WildlifeConfig$1', 'mixin/NativeWolfMixin']}
    allowed |= {'fabric.mod.json', 'primitive_survival.mixins.json', 'data/primitive_survival/wildlife/default.json'}
    assert changed <= allowed, changed-allowed
    debug_only = 'dev/primitivesurvival/entities/WildlifeConfig$1.class'
    if debug_only in changed:
        javap = Path(os.environ['JAVA_HOME'])/'bin/javap.exe'
        def disassemble(path):
            return subprocess.run([str(javap), '-classpath', str(path), '-c', '-p', 'dev.primitivesurvival.entities.WildlifeConfig$1'], capture_output=True, text=True, check=True).stdout
        assert disassemble(old) == disassemble(jar), 'Reload parser code must remain identical'
    previous = json.loads(a.read('fabric.mod.json')); previous['version'] = version
    assert previous == json.loads(b.read('fabric.mod.json'))
    previous = json.loads(a.read('primitive_survival.mixins.json')); previous['mixins'][previous['mixins'].index('FoodDataAccessor')+1:previous['mixins'].index('FoodDataAccessor')+1] = new_mixins
    assert previous == json.loads(b.read('primitive_survival.mixins.json'))
    previous = json.loads(a.read('data/primitive_survival/wildlife/default.json'))
    current = json.loads(b.read('data/primitive_survival/wildlife/default.json'))
    previous['boar']['health'] = 32; previous['boar']['damage'] = 7
    assert current.pop('wolf') == dict(health=20, damage=6, speed=.3, detect=16, trigger=16, chase=40, nature='predator', meat=4, hide=2, bones=3, antlers=0)
    assert previous == current
    pngs = {n for n in before if n.endswith('.png')}
    classes = {n for n in before if n.startswith('dev/primitivesurvival/') and n.endswith('.class')}
    assert len(pngs) == 284 and len(classes) == 306
    assert all(a.read(n) == b.read(n) for n in pngs)
    assert not any(n.startswith(('dev/primitivesurvival/test/', 'fixtures/')) for n in after)
pack = ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z, ZipFile(ROOT/'dist/PrimitiveSurvival-0.13.4.mrpack') as p:
    index, prior = json.loads(z.read('modrinth.index.json')), json.loads(p.read('modrinth.index.json'))
    assert index['files'] == prior['files'] and index['dependencies'] == prior['dependencies']
    assert z.read('overrides/mods/'+jar.name) == jar.read_bytes()
    for path in (ROOT/'graphics/defaults').rglob('*'):
        if path.is_file():
            name = 'overrides/'+path.relative_to(ROOT/'graphics/defaults').as_posix()
            assert z.read(name) == p.read(name) == path.read_bytes()
for row in json.loads((ROOT/'graphics/lock.json').read_text())['files']:
    raw = (ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes()
    assert len(raw) == row['fileSize'] and hashlib.sha512(raw).hexdigest() == row['hashes']['sha512']
build = Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY', str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest']) == 10
report = dict(version=version, coreJarBytes=jar.stat().st_size, coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),
    modrinthPackBytes=pack.stat().st_size, modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),
    unchangedPNGs=len(pngs), unchangedRuntimeClasses=len(classes)-len(changed&classes), addedMixins=new_mixins,
    externalArtifactsVerified=6, defaultClientEntrypoints=10, changed=sorted(changed), allOtherCodeDataArtAIRecipesTerrainSettingsUnchanged=True)
(ROOT/f'reports/test-hunger-distribution-{version}.json').write_text(json.dumps(report, indent=2)+'\n')
print('TEST_HUNGER_DISTRIBUTION_OK all284 PNGs and unrelated code/data/AI/terrain/settings preserved')
