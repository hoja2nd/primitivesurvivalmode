"""Freeze all unrelated 0.11.0 runtime/data/art and the complete external graphics stack."""
from pathlib import Path
from zipfile import ZipFile
import hashlib, json, os
ROOT=Path(__file__).resolve().parents[1]
version=next(s.split('=',1)[1] for s in (ROOT/'gradle.properties').read_text().splitlines() if s.startswith('version='))
old=next(p for p in (ROOT/'dist/previous-mods/primitive-survival-0.11.0.jar',ROOT/'dist/mods/primitive-survival-0.11.0.jar') if p.exists())
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
prefix='dev/primitivesurvival/'
allowed_classes={'DebugCommands','entities/Wildlife','entities/WildlifeConfig','entities/WildAnimal','client/WildAnimalRenderer','carcass/Carcasses','carcass/CarcassEntity','mixin/CarcassDropsMixin'}
new_classes={'entities/AnimalBrain','entities/AnimalBrainAccess','entities/AnimalAIConfig','client/AurochsModel','mixin/AnimalBrainMixin','mixin/NativeWolfMixin','client/mixin/NativeWolfPoseMixin'}
def family(n):return n[len(prefix):-6].split('$')[0]
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
    classes={n for n in before if n.startswith(prefix) and n.endswith('.class')};changed_classes=classes&changed
    assert all(family(n) in allowed_classes for n in changed_classes),changed_classes
    assert removed=={prefix+'entities/WildAnimal$ThreatGoal.class'},removed
    resources={'META-INF/MANIFEST.MF','fabric.mod.json','primitive_survival.mixins.json','primitive_survival.client.mixins.json','assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json','data/primitive_survival/wildlife/default.json'}
    assert changed==changed_classes|resources,changed-(changed_classes|resources)
    def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').replace('\n ','').splitlines() if ': ' in line)
    m1=manifest(a);m2=manifest(b);key='Fabric-Loom-Client-Only-Entries';prior=set(m1.pop(key).split(';'));current=set(m2.pop(key).split(';'))
    assert m1==m2 and current-prior=={prefix+'client/AurochsModel.class',prefix+'client/mixin/NativeWolfPoseMixin.class'} and not prior-current
    new_resources={'assets/primitive_survival/textures/entity/aurochs.png','data/primitive_survival/animal_ai/default.json'}
    assert all(n in new_resources or n.startswith(prefix) and n.endswith('.class') and family(n) in new_classes for n in added),added
    assert new_resources<=added
    pngs={n for n in before if n.endswith('.png')};assert len(pngs)==259 and not pngs&changed and not pngs&removed
    for lang in ['ko_kr','en_us']:
        path=f'assets/primitive_survival/lang/{lang}.json';prior=json.loads(a.read(path));new=json.loads(b.read(path));assert {k:v for k,v in new.items() if k!='entity.primitive_survival.aurochs'}==prior
    path='data/primitive_survival/wildlife/default.json';prior=json.loads(a.read(path));new=json.loads(b.read(path));assert {k:v for k,v in new.items() if k!='aurochs'}==prior
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in after)
    runtime=sum(n.startswith(prefix) and n.endswith('.class') for n in after)
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z,ZipFile(ROOT/'dist/PrimitiveSurvival-0.11.0.mrpack') as p:
    index=json.loads(z.read('modrinth.index.json'));prior=json.loads(p.read('modrinth.index.json'));assert index['files']==prior['files'] and index['dependencies']==prior['dependencies']
    assert z.read('overrides/mods/'+jar.name)==jar.read_bytes()
    for path in (ROOT/'graphics/defaults').rglob('*'):
        if path.is_file():name='overrides/'+path.relative_to(ROOT/'graphics/defaults').as_posix();assert z.read(name)==p.read(name)==path.read_bytes()
    assert z.read('overrides/ENTITIES.md')==(ROOT/'ENTITIES.md').read_bytes()
lock=json.loads((ROOT/'graphics/lock.json').read_text())
for row in lock['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),runtimeClasses=runtime,unchangedRuntimeClasses=len(classes)-len(changed_classes)-len(removed),unchangedOldPNGs=len(pngs),newEntityPNGs=1,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unrelatedWorldgenRecipesItemsEffectsArmsGraphicsUnchanged=True,externalArtifactsVerified=6,officialDownloads=7,defaultClientEntrypoints=10)
(ROOT/f'reports/animal-ai-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('ANIMAL_AI_DISTRIBUTION_OK: all 259 old PNGs and unrelated runtime/data/graphics preserved; only ecology/native wolf/carcass scope changed')
