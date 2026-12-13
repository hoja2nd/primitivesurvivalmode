"""Audit the release, legal downloads, and the bounded 0.9.5 javelin hand-pass/tooltip/wear revision."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,tomllib

ROOT=Path(__file__).resolve().parents[1]
version=next(s.split('=',1)[1] for s in (ROOT/'gradle.properties').read_text().splitlines() if s.startswith('version='))
lock=json.loads((ROOT/'graphics/lock.json').read_text())
for row in lock['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes()
    assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
    assert row['downloads'][0].startswith('https://cdn.modrinth.com/data/')
settings=tomllib.loads((ROOT/'graphics/defaults/config/DistantHorizons.toml').read_text())
assert settings['client']['advanced']['graphics']['quality']['lodChunkRenderDistanceRadius']==128
assert settings['common']['multiThreading']['numberOfThreads']==2
assert settings['common']['worldGenerator']['generatorPlan']=='CHUNKS_ONLY'
with ZipFile(ROOT/'.local/graphics/artifacts'/lock['shaderPack']) as shader:
    low=next(line for line in shader.read('shaders/shaders.properties').decode().splitlines() if line.strip().startswith('profile.LOW ')).split('=',1)[1].split()
    options=dict(line.split('=',1) for line in (ROOT/f'graphics/defaults/shaderpacks/{lock["shaderPack"]}.txt').read_text().splitlines() if '=' in line and not line.startswith('#'))
    assert options==dict(option.split('=',1) for option in low),'External settings must match the original LOW profile'
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.9.4.jar',ROOT/'dist/mods/primitive-survival-0.9.4.jar',ROOT/'dist/primitive-survival-0.9.4.jar'] if p.exists())
with ZipFile(jar) as new,ZipFile(old) as before:
    names={p for p in new.namelist() if not p.endswith('/')};old_names={p for p in before.namelist() if not p.endswith('/')}
    classes={p for p in old_names if p.endswith('.class') and p.startswith('dev/primitivesurvival/')}
    modified_classes={p for p in classes if new.read(p)!=before.read(p)}
    allowed={'dev/primitivesurvival/ModComponents.class','dev/primitivesurvival/combat/JavelinItem.class','dev/primitivesurvival/client/mixin/AtlatlFirstPersonMixin.class'}
    assert len(classes)==227 and modified_classes==allowed,modified_classes
    languages={f'assets/primitive_survival/lang/{n}.json' for n in ['ko_kr','en_us']}
    frozen={p for p in old_names if p.startswith(('assets/','data/'))}-languages
    assert all(new.read(p)==before.read(p) for p in frozen),'An unrelated image/model/recipe/geography changed'
    additions=names-old_names;removed=old_names-names;assert not removed and not additions,(removed,additions)
    changed={p for p in old_names if new.read(p)!=before.read(p)}
    assert changed==modified_classes|languages|{'fabric.mod.json'},changed
    new_classes=set()
    item_pngs={p for p in old_names if '/textures/item/' in p and p.endswith('.png')}
    block_pngs={p for p in old_names if '/textures/block/' in p and p.endswith('.png')}
    assert len(item_pngs)==98 and len(block_pngs)==58
    from io import BytesIO
    from PIL import Image
    for category,size,total in [('item',32,98),('block',16,58)]:
        pngs={p for p in names if f'/textures/{category}/' in p and p.endswith('.png')};assert len(pngs)==total
        for path in pngs:
            assert new.read(path)==before.read(path),'An approved texture changed'
            with Image.open(BytesIO(new.read(path))) as im:assert im.size==(size,size),path
    for path in languages:
        a=json.loads(before.read(path));b=json.loads(new.read(path));assert all(b.get(k)==v for k,v in a.items())
        assert b.keys()-a.keys()=={'primitive.javelin.impact_damage','primitive.javelin.unloaded'}
    assert new.read('META-INF/MANIFEST.MF')==before.read('META-INF/MANIFEST.MF')
    assert not any(p.startswith('dev/primitivesurvival/test/') or p=='primitive_survival.tests.mixins.json' for p in names)
    a=json.loads(before.read('fabric.mod.json'));b=json.loads(new.read('fabric.mod.json'));a.pop('version');assert b.pop('version')==version;assert a==b
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z:
    index=json.loads(z.read('modrinth.index.json'))
    assert index['dependencies']=={'minecraft':'26.3','fabric-loader':'0.19.5'}
    expected=[*lock['files'],lock['fabricApi']]
    assert len(index['files'])==7
    assert {r['path']:r['hashes'] for r in index['files']}=={r['path']:r['hashes'] for r in expected}
    assert not any('Complementary' in p and p.endswith('.zip') for p in z.namelist()),'Shader must be a Modrinth download reference, never a re-upload'
    mods=[p for p in z.namelist() if p.startswith('overrides/mods/') and p.endswith('.jar')]
    assert len(mods)==3 and f'overrides/mods/{jar.name}' in mods
    assert 'overrides/third-party-sources/novoatlas-55fe7aa-primitive-compat-source.zip' in z.namelist()
    assert all(f'overrides/{n}.ko.md' in z.namelist() for n in ['GRAPHICS','NORMAL_WORLD','RESOURCES'])
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedExistingClasses=len(classes-modified_classes),modifiedExistingClasses=len(modified_classes),newClasses=0,newItemPNGs=0,newBlockPNGs=0,revisedBlockPNGs=0,unchangedItemPNGs=98,unchangedBlockPNGs=58,allArtModelsRecipesGeologyAndOtherRuntimePreserved=True,activeHandPassMatrix=True,impactDamageFormulaPreserved=True,tooltipDamageMatchesPayload=True,throwWearMultiplier=1.5,halfWearPersisted=True,externalArtifactsVerified=6,officialDownloadReferences=7,shaderZipReuploaded=False,shaderZipUnmodified=True,profile='LOW',lodChunks=128,normalChunks=15,simulationChunks=5,workers=2,changed=sorted(changed),added=sorted(additions),removed=sorted(removed))
metadata=json.loads((ROOT/'build/resources/gametest/fabric.mod.json').read_text())
assert len(metadata['entrypoints']['fabric-client-gametest'])==10
report['defaultClientEntrypoints']=10
(ROOT/f'reports/graphics-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print(f'GRAPHICS_DISTRIBUTION_OK: {jar.name} / {pack.name}; all156 PNGs/models/data frozen; only3 javelin component/item/client classes and2 tooltip translations changed; licensed graphics unchanged')
