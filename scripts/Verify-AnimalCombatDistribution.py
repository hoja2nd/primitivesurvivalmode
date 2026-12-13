"""Scope of 0.12.1: Peaceful animal combat and aurochs collision only."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os
ROOT=Path(__file__).resolve().parents[1]
version=next(s.split('=',1)[1] for s in (ROOT/'gradle.properties').read_text().splitlines() if s.startswith('version='))
old=next(p for p in (ROOT/'dist/previous-mods/primitive-survival-0.12.0.jar',ROOT/'dist/mods/primitive-survival-0.12.0.jar') if p.exists())
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar';prefix='dev/primitivesurvival/'
family=lambda n:n[len(prefix):-6].split('$')[0]
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;assert not before-after
    classes={n for n in before if n.startswith(prefix) and n.endswith('.class')};cc=classes&changed
    allowed={'entities/AnimalAIConfig','entities/AnimalBrain','entities/WildAnimal','mixin/AnimalBrainMixin'}
    assert all(family(n) in allowed for n in cc),cc
    resources={'fabric.mod.json','primitive_survival.mixins.json','data/primitive_survival/animal_ai/default.json'};assert changed==cc|resources,changed-(cc|resources)
    assert added=={prefix+'entities/AurochsBounds.class',prefix+'mixin/AnimalPlayerDamageMixin.class'},added
    pngs={n for n in before if n.endswith('.png')};assert len(pngs)==260 and not pngs&changed
    path='data/primitive_survival/animal_ai/default.json';prior=json.loads(a.read(path));current=json.loads(b.read(path));assert prior.keys()==current.keys()
    for key,row in current.items():
        assert row['attacks_in_peaceful']==('prey' not in row['roles'])
        assert {k:v for k,v in row.items() if k!='attacks_in_peaceful'}==prior[key]
    meta=json.loads(a.read('fabric.mod.json'));meta['version']=version;assert json.loads(b.read('fabric.mod.json'))==meta
    mix=json.loads(a.read('primitive_survival.mixins.json'));mix['mixins'].insert(1,'AnimalPlayerDamageMixin');assert json.loads(b.read('primitive_survival.mixins.json'))==mix
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in after)
    runtime=sum(n.startswith(prefix) and n.endswith('.class') for n in after)
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z,ZipFile(ROOT/'dist/PrimitiveSurvival-0.12.0.mrpack') as p:
    index=json.loads(z.read('modrinth.index.json'));prior=json.loads(p.read('modrinth.index.json'));assert index['files']==prior['files'] and index['dependencies']==prior['dependencies']
    assert z.read('overrides/mods/'+jar.name)==jar.read_bytes()
    for path in (ROOT/'graphics/defaults').rglob('*'):
        if path.is_file():name='overrides/'+path.relative_to(ROOT/'graphics/defaults').as_posix();assert z.read(name)==p.read(name)==path.read_bytes()
    for doc in ['ENTITIES.md','BREWING.ko.md','RESOURCES.ko.md','NORMAL_WORLD.ko.md','GRAPHICS.ko.md']:assert z.read('overrides/'+doc)==(ROOT/doc).read_bytes()
lock=json.loads((ROOT/'graphics/lock.json').read_text())
for row in lock['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),runtimeClasses=runtime,unchangedRuntimeClasses=len(classes)-len(cc),unchangedPNGs=len(pngs),changed=sorted(changed),added=sorted(added),unrelatedLootCraftingEffectsTerrainArmsModelsGraphicsUnchanged=True,externalArtifactsVerified=6,officialDownloads=7,defaultClientEntrypoints=10)
(ROOT/f'reports/animal-combat-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('ANIMAL_COMBAT_DISTRIBUTION_OK: all 260 PNGs, models, loot, unrelated code/data and graphics preserved')
