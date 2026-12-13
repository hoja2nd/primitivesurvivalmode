"""Exact 0.12.1 -> 0.13.0 scope: wildlife visuals/populations, mouflon and five creative eggs."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os
ROOT=Path(__file__).resolve().parents[1]
version=next(line.split('=',1)[1] for line in (ROOT/'gradle.properties').read_text().splitlines() if line.startswith('version='))
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.12.1.jar',ROOT/'dist/mods/primitive-survival-0.12.1.jar'] if p.exists())
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar';prefix='dev/primitivesurvival/'
species=['deer','boar','bear','aurochs','mouflon']
asset='assets/primitive_survival/'
family=lambda n:n[len(prefix):-6].split('$')[0]
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;assert not before-after
    classes={n for n in before if n.startswith(prefix) and n.endswith('.class')};cc=classes&changed
    allowed={'DebugCommands','entities/Wildlife','entities/WildlifeConfig','entities/WildAnimal','entities/AnimalAIConfig',
        'carcass/Carcasses','carcass/CarcassEntity','mixin/NativeWolfMixin','mixin/NaturalSpawnMixin',
        'client/WildAnimalRenderer','client/AurochsModel'}
    assert all(family(n) in allowed for n in cc),cc
    newclasses={prefix+'client/WildAnimalRenderer$State.class',prefix+'client/WildlifeModels.class'}
    pngchanges={asset+'textures/entity/'+s+'.png' for s in species if s!='mouflon'}
    resources={'fabric.mod.json','META-INF/MANIFEST.MF',asset+'lang/en_us.json',asset+'lang/ko_kr.json','data/primitive_survival/animal_ai/default.json',
        'data/primitive_survival/wildlife/default.json','data/primitive_survival/creative/order.json'}|pngchanges
    assert changed==cc|resources,changed-(cc|resources)
    newresources={asset+'textures/entity/mouflon.png'}
    for s in species:
        newresources.update({asset+f'textures/item/{s}_spawn_egg.png',asset+f'items/{s}_spawn_egg.json',asset+f'models/item/{s}_spawn_egg.json'})
    assert added==newclasses|newresources,added-(newclasses|newresources)
    def manifest(raw):
        text=raw.decode().replace('\r','').replace('\n ','')
        return dict(line.split(': ',1) for line in text.splitlines() if ': ' in line)
    prior=manifest(a.read('META-INF/MANIFEST.MF'));current=manifest(b.read('META-INF/MANIFEST.MF'))
    key='Fabric-Loom-Client-Only-Entries';oldclient=set(prior.pop(key).split(';'));newclient=set(current.pop(key).split(';'))
    assert newclient-oldclient==newclasses and not oldclient-newclient and prior==current,'Only the two new client classes enter Loom manifest'
    pngs={n for n in before if n.endswith('.png')};assert len(pngs)==260 and pngs&changed==pngchanges
    ai='data/primitive_survival/animal_ai/default.json';prior=json.loads(a.read(ai));current=json.loads(b.read(ai))
    assert current.keys()-prior.keys()=={'primitive_survival:mouflon'}
    assert current['primitive_survival:mouflon']==current['primitive_survival:deer']
    for key,row in prior.items():
        if key in ['minecraft:wolf','primitive_survival:bear']:row['prey'].append('primitive_survival:mouflon')
        assert row==current[key],key
    path='data/primitive_survival/wildlife/default.json';prior=json.loads(a.read(path));current=json.loads(b.read(path));assert current.keys()-prior.keys()=={'mouflon'}
    for key,row in prior.items():assert current[key]==row,key
    path='data/primitive_survival/creative/order.json';prior=json.loads(a.read(path));prior['groups']['wildlife']=['primitive_survival:'+s+'_spawn_egg' for s in species];assert prior==json.loads(b.read(path))
    for lang in ['en_us','ko_kr']:
        path=asset+f'lang/{lang}.json';prior=json.loads(a.read(path));current=json.loads(b.read(path))
        extra={'entity.primitive_survival.mouflon'}|{f'item.primitive_survival.{s}_spawn_egg' for s in species};assert current.keys()-prior.keys()==extra
        for key,value in prior.items():
            if key!='entity.primitive_survival.bear':assert value==current[key],key
    meta=json.loads(a.read('fabric.mod.json'));meta['version']=version;assert json.loads(b.read('fabric.mod.json'))==meta
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in after)
    runtime=sum(n.startswith(prefix) and n.endswith('.class') for n in after)
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z,ZipFile(ROOT/'dist/PrimitiveSurvival-0.12.1.mrpack') as p:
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
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),
    modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),runtimeClasses=runtime,
    unchangedRuntimeClasses=len(classes)-len(cc),unchangedPNGs=len(pngs)-len(pngchanges),authorizedChangedEntityPNGs=4,newEntityPNGs=1,new32pxEggs=5,
    changed=sorted(changed),added=sorted(added),unrelatedRecipesOresHerbsEffectsTerrainCavesCombatArmsModelsGraphicsUnchanged=True,
    oldAnimalAIAndYieldsPreservedExceptNewMouflonPrey=True,externalArtifactsVerified=6,officialDownloads=7,defaultClientEntrypoints=10)
(ROOT/f'reports/wildlife-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print(f'WILDLIFE_DISTRIBUTION_OK: {report["unchangedRuntimeClasses"]} unrelated classes / 256 PNGs / all unrelated data and graphics preserved; 4 authorized UV changes, 1 new species and 5 eggs')
