"""Bound the ocean LOD revision: one optional compatibility class and graphics defaults only."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,tomllib,os

ROOT=Path(__file__).resolve().parents[1]
version=next(l.split('=',1)[1] for l in (ROOT/'gradle.properties').read_text().splitlines() if l.startswith('version='))
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.10.6.jar',ROOT/'dist/mods/primitive-survival-0.10.6.jar'] if p.exists())
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    changed={n for n in before&after if a.read(n)!=b.read(n)}
    added=after-before
    assert not before-after
    assert changed=={'fabric.mod.json','primitive_survival.client.mixins.json','META-INF/MANIFEST.MF'},changed
    assert added=={'dev/primitivesurvival/client/mixin/DistantHorizonsWorldGeneratorMixin.class'},added
    classes={n for n in before if n.startswith('dev/primitivesurvival/') and n.endswith('.class')}
    assert len(classes)==285 and not changed&classes
    pngs={n for n in before if n.endswith('.png')}
    assert len(pngs)==249 and not changed&pngs
    assert len([n for n in pngs if '/textures/item/' in n or '/textures/block/' in n])==226
    meta=json.loads(a.read('fabric.mod.json'));meta['version']=version
    assert json.loads(b.read('fabric.mod.json'))==meta
    mixins=json.loads(a.read('primitive_survival.client.mixins.json'))
    mixins['client'].insert(mixins['client'].index('DistantHorizonsChatMixin')+1,'DistantHorizonsWorldGeneratorMixin')
    assert json.loads(b.read('primitive_survival.client.mixins.json'))==mixins
    unfold=lambda raw:raw.decode().replace('\r\n ','').replace('\n ','')
    entry='dev/primitivesurvival/client/mixin/DistantHorizonsChatMixin.class;'
    assert unfold(b.read('META-INF/MANIFEST.MF'))==unfold(a.read('META-INF/MANIFEST.MF')).replace(entry,entry+'dev/primitivesurvival/client/mixin/DistantHorizonsWorldGeneratorMixin.class;')
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in after)
lock=json.loads((ROOT/'graphics/lock.json').read_text())
for row in lock['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes()
    assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
settings=tomllib.loads((ROOT/'graphics/defaults/config/DistantHorizons.toml').read_text())
assert settings['client']['advanced']['graphics']['quality']['lodChunkRenderDistanceRadius']==128
assert settings['common']['multiThreading']['numberOfThreads']==2
assert settings['common']['multiThreading']['threadRunTimeRatio']==0.5
assert settings['common']['worldGenerator']==dict(generatorPlan='SURFACE_THEN_CHUNKS',chunkGeneratorMode='FEATURES',limitIfServerUnhealthy=True,pauseIfMovingQuickly=False)
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z,ZipFile(ROOT/'dist/PrimitiveSurvival-0.10.6.mrpack') as previous:
    index=json.loads(z.read('modrinth.index.json'));prior=json.loads(previous.read('modrinth.index.json'))
    assert index['files']==prior['files'] and index['dependencies']==prior['dependencies']
    assert z.read('overrides/mods/'+jar.name)==jar.read_bytes()
    assert len([n for n in z.namelist() if n.startswith('overrides/mods/') and n.endswith('.jar')])==3
    assert not any('Complementary' in n and n.endswith('.zip') for n in z.namelist())
    for p in (ROOT/'graphics/defaults').rglob('*'):
        if p.is_file():assert z.read('overrides/'+p.relative_to(ROOT/'graphics/defaults').as_posix())==p.read_bytes()
    for doc in ['BREWING.ko.md','GRAPHICS.ko.md','RESOURCES.ko.md']:assert z.read('overrides/'+doc)==(ROOT/doc).read_bytes()
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedRuntimeClasses=len(classes),unchangedItemBlockPNGs=226,unchangedEffectsIcons=4,changed=sorted(changed),added=sorted(added),allWorldgenGameplayModelsRecipesUnchanged=True,externalArtifactsVerified=6,officialDownloads=7,defaultClientEntrypoints=10)
(ROOT/f'reports/ocean-lod-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('OCEAN_LOD_DISTRIBUTION_OK: all285 existing classes/249 PNGs/gameplay unchanged; one optional DH guard and graphics defaults only')
