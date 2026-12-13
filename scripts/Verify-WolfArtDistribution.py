"""The 0.13.3 wolf artwork adds only eighteen native texture overrides and the version."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os
ROOT=Path(__file__).resolve().parents[1]
version=next(s.split('=',1)[1] for s in (ROOT/'gradle.properties').read_text().splitlines() if s.startswith('version='))
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.13.2.jar',ROOT/'dist/mods/primitive-survival-0.13.2.jar'] if p.exists())
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
art=json.loads((ROOT/'art/pixels/wolf-0.13.3/manifest.json').read_text())
pngs={'assets/minecraft/textures/entity/wolf/'+name for name in art['textures']};assert len(pngs)==18
with ZipFile(old) as a,ZipFile(jar) as b:
    before=set(a.namelist());after=set(b.namelist())
    directories={'assets/minecraft/textures/','assets/minecraft/textures/entity/','assets/minecraft/textures/entity/wolf/'}
    assert after-before==pngs|directories and not before-after
    assert all(b.getinfo(n).is_dir() and b.read(n)==b'' for n in directories)
    changed={n for n in before if a.read(n)!=b.read(n)};assert changed=={'fabric.mod.json'},changed
    previous=json.loads(a.read('fabric.mod.json'));previous['version']=version;assert previous==json.loads(b.read('fabric.mod.json'))
    classes={n for n in before if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(classes)==306
    prior_pngs={n for n in before if n.endswith('.png')};assert len(prior_pngs)==266
    assert all(a.read(n)==b.read(n) for n in classes|prior_pngs)
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in after)
    for name in pngs:assert b.read(name)==(ROOT/'src/main/resources'/name).read_bytes()
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z,ZipFile(ROOT/'dist/PrimitiveSurvival-0.13.2.mrpack') as p:
    index=json.loads(z.read('modrinth.index.json'));prior=json.loads(p.read('modrinth.index.json'));assert index['files']==prior['files'] and index['dependencies']==prior['dependencies']
    assert z.read('overrides/mods/'+jar.name)==jar.read_bytes()
    for path in (ROOT/'graphics/defaults').rglob('*'):
        if path.is_file():name='overrides/'+path.relative_to(ROOT/'graphics/defaults').as_posix();assert z.read(name)==p.read(name)==path.read_bytes()
    for doc in ['ENTITIES.md','BREWING.ko.md','RESOURCES.ko.md','NORMAL_WORLD.ko.md','GRAPHICS.ko.md']:assert z.read('overrides/'+doc)==(ROOT/doc).read_bytes()
for row in json.loads((ROOT/'graphics/lock.json').read_text())['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedRuntimeClasses=len(classes),unchangedPreviousPNGs=len(prior_pngs),newNativeWolfPNGs=len(pngs),added=sorted(pngs),changed=sorted(changed),allPreviousAnimalsModelsAIHitboxesStatsSpawnsRecipesWorldsGraphicsAudioPreserved=True,externalArtifactsVerified=6,defaultClientEntrypoints=10)
(ROOT/f'reports/wolf-art-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('WOLF_ART_DISTRIBUTION_OK 306 runtime classes and all 266 previous PNGs byte-identical; only 18 native wolf overrides/version added')
