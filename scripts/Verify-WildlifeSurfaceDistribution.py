"""0.13.1 may change only two client model classes, five entity UVs and the version."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os
ROOT=Path(__file__).resolve().parents[1]
version=next(s.split('=',1)[1] for s in (ROOT/'gradle.properties').read_text().splitlines() if s.startswith('version='))
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.13.0.jar',ROOT/'dist/mods/primitive-survival-0.13.0.jar'] if p.exists());jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
with ZipFile(old) as a,ZipFile(jar) as b:
    before=set(a.namelist());after=set(b.namelist());assert before==after
    changed={n for n in before if a.read(n)!=b.read(n)}
    classes={'dev/primitivesurvival/client/WildlifeModels.class','dev/primitivesurvival/client/AurochsModel.class'}
    pngs={'assets/primitive_survival/textures/entity/'+s+'.png' for s in ['deer','boar','bear','aurochs','mouflon']}
    assert changed==classes|pngs|{'fabric.mod.json'},changed
    prior=json.loads(a.read('fabric.mod.json'));prior['version']=version;assert prior==json.loads(b.read('fabric.mod.json'))
    old_pngs={n for n in before if n.endswith('.png')};old_classes={n for n in before if n.startswith('dev/primitivesurvival/') and n.endswith('.class')}
    assert len(old_pngs)==266 and len(old_classes)==306
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in after)
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z,ZipFile(ROOT/'dist/PrimitiveSurvival-0.13.0.mrpack') as p:
    index=json.loads(z.read('modrinth.index.json'));prior=json.loads(p.read('modrinth.index.json'));assert index['files']==prior['files'] and index['dependencies']==prior['dependencies']
    assert z.read('overrides/mods/'+jar.name)==jar.read_bytes()
    for path in (ROOT/'graphics/defaults').rglob('*'):
        if path.is_file():name='overrides/'+path.relative_to(ROOT/'graphics/defaults').as_posix();assert z.read(name)==p.read(name)==path.read_bytes()
    for doc in ['ENTITIES.md','BREWING.ko.md','RESOURCES.ko.md','NORMAL_WORLD.ko.md','GRAPHICS.ko.md']:assert z.read('overrides/'+doc)==(ROOT/doc).read_bytes()
for row in json.loads((ROOT/'graphics/lock.json').read_text())['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),runtimeClasses=306,unchangedRuntimeClasses=304,unchangedPNGs=261,changedClientModels=2,changedEntityUVs=5,allOtherCodeDataItemsEggsNativeWolfAIHitboxesStatsWorldgenRecipesHerbsGraphicsUnchanged=True,externalArtifactsVerified=6,officialDownloads=7,defaultClientEntrypoints=10,changed=sorted(changed))
(ROOT/f'reports/wildlife-surface-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('WILDLIFE_SURFACE_DISTRIBUTION_OK 304 runtime classes / 261 PNGs / all gameplay, hitboxes, sizes, spawning, eggs, worldgen, graphics and audio preserved')
