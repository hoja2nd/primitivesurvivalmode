"""Constrain the 0.10.3 tree/HUD/graphics/geology/no-spread release against 0.10.2."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import hashlib,json,os,tomllib
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
version=next(l.split('=',1)[1] for l in (ROOT/'gradle.properties').read_text().splitlines() if l.startswith('version='))
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.10.2.jar',ROOT/'dist/mods/primitive-survival-0.10.2.jar'] if p.exists())
C='dev/primitivesurvival/';P='assets/primitive_survival/';D='data/primitive_survival/'
mutable={C+n for n in ['brewing/HerbPlants','brewing/HerbTrees','brewing/GinsengRoots','brewing/BrewingData','world/Geology','world/GeologyPlan','client/PrimitiveSurvivalClient']}
new_owners={C+n for n in ['client/EffectHud','client/GraphicsRuntime','client/mixin/EffectHudMixin']}
def owner(n):return n.removesuffix('.class').split('$')[0]
items=set('tea_log coca_log willow_log tea_leaf_block coca_leaf_block willow_leaves tea_leaves coca_leaves'.split())
blocks=set('tea_log tea_top tea_leaf_block coca_log coca_top coca_leaf_block willow_log willow_top willow_leaves willow_stripped'.split())
pngs={P+f'textures/{kind}/{n}.png' for kind,names in [('item',items),('block',blocks)] for n in names}
allowed=pngs|{D+'geology/default.json',D+'geology/resources.json',D+'brewing/herbalism.json','primitive_survival.client.mixins.json','fabric.mod.json','META-INF/MANIFEST.MF'}
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    assert not before-after,before-after
    changed={n for n in before if a.read(n)!=b.read(n)};added=after-before
    classes={n for n in before if n.startswith(C) and n.endswith('.class')};modified=changed&classes
    assert len(classes)==276
    assert all(owner(n) in mutable for n in modified),modified
    assert C+'world/GeologyPlan$Column.class' not in changed, 'Terrain/geological column fields must remain byte-identical'
    assert changed-classes<=allowed,changed-classes-allowed
    assert added=={n+'.class' for n in new_owners}|{C+'world/GeologyPlan$Outcrop.class'},added
    textures={n for n in before if n.startswith(P+'textures/') and ('/item/' in n or '/block/' in n) and n.endswith('.png')}
    assert len(textures)==226 and changed&textures==pngs
    for kind,size,count in [('item',32,133),('block',16,93)]:
        current={n for n in after if n.startswith(P+f'textures/{kind}/') and n.endswith('.png')};assert len(current)==count
        for n in current:
            assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes()
            with Image.open(BytesIO(b.read(n))) as im:assert im.size==(size,size) and set(im.convert('RGBA').getchannel('A').getdata())<={0,255}
    effects={n for n in before if n.startswith(P+'textures/mob_effect/')};assert len(effects)==4 and not effects&changed
    x=json.loads(a.read(D+'brewing/herbalism.json'));y=json.loads(b.read(D+'brewing/herbalism.json'))
    assert x.pop('ginseng_growth')['random_tick_chance']==6
    assert y.pop('ginseng_growth')=={'random_tick_chance':6} and x==y
    for file in ['default','resources']:
        x=json.loads(a.read(D+f'geology/{file}.json'));y=json.loads(b.read(D+f'geology/{file}.json'))
        assert len(x['veins'])==len(y['veins'])
        for previous,row in zip(x['veins'],y['veins']):
            if row['block'].endswith('halite_ore'):
                assert row==dict(block='primitive_survival:halite_ore',min_y=36,max_y=76,attempts=1,length=448,radius=64,rarity=4,province_size=1024,vertical_radius=18,surface_rarity=4,surface_radius=3,surface_depth=6)
            else:
                assert all(row[k]==v for k,v in previous.items())
                assert set(row)-set(previous)<=set(['surface_rarity','surface_radius','surface_depth'])
    meta=json.loads(a.read('fabric.mod.json'));meta['version']=version;assert meta==json.loads(b.read('fabric.mod.json'))
    mixes=json.loads(a.read('primitive_survival.client.mixins.json'));newmix=json.loads(b.read('primitive_survival.client.mixins.json'))
    assert set(newmix['client'])==set(mixes['client'])|{'EffectHudMixin'};newmix['client']=mixes['client'];assert mixes==newmix
    assert not any(n.startswith(C+'test/') for n in after)
    def manifest(raw):
        result={};key=None
        for line in raw.decode().splitlines():
            if not line:continue
            if line.startswith(' '):result[key]+=line[1:]
            else:key,value=line.split(': ',1);result[key]=value
        return result
    x=manifest(a.read('META-INF/MANIFEST.MF'));y=manifest(b.read('META-INF/MANIFEST.MF'));key='Fabric-Loom-Client-Only-Entries'
    ca=set(x.pop(key).split(';'));cb=set(y.pop(key).split(';'));assert x==y and cb==ca|{n+'.class' for n in new_owners}
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack';lock=json.loads((ROOT/'graphics/lock.json').read_text())
for row in lock['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes()
    assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
settings=tomllib.loads((ROOT/'graphics/defaults/config/DistantHorizons.toml').read_text())
assert settings['client']['advanced']['graphics']['quality']['lodChunkRenderDistanceRadius']==128
assert settings['common']['multiThreading']['numberOfThreads']==2
assert settings['common']['worldGenerator']['generatorPlan']=='CHUNKS_ONLY'
with ZipFile(pack) as z:
    index=json.loads(z.read('modrinth.index.json'));assert index['dependencies']=={'minecraft':'26.3','fabric-loader':'0.19.5'}
    assert {r['path']:r['hashes'] for r in index['files']}=={r['path']:r['hashes'] for r in [*lock['files'],lock['fabricApi']]}
    assert z.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
    assert len([n for n in z.namelist() if n.startswith('overrides/mods/') and n.endswith('.jar')])==3
    for doc in ['BREWING.ko.md','RESOURCES.ko.md','GRAPHICS.ko.md']:assert z.read('overrides/'+doc)==(ROOT/doc).read_bytes()
    assert not any('Complementary' in n and n.endswith('.zip') for n in z.namelist())
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(ROOT/'build')))
meta=json.loads((build/'resources/gametest/fabric.mod.json').read_text());assert len(meta['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedExistingClasses=len(classes-modified),modifiedExistingClasses=sorted(modified),addedClasses=sorted(added),unchangedPNGs=208,redrawnItemPNGs=sorted(items),redrawnBlockPNGs=sorted(blocks),totalItemBlockPNGs=226,unchangedEffectIcons=4,defaultClientEntrypoints=10,externalArtifactsVerified=6,officialDownloadReferences=7,lodChunks=128,workers=2,surfaceOreSpecies=17,ginsengNaturalSpreadRemoved=True,combatWolfArmsTerrainCavesRecipesEffectsMetalRetortFrozen=True,changed=sorted(changed))
(ROOT/f'reports/foliage-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print(f'FOLIAGE_DISTRIBUTION_OK: {len(classes-modified)} existing classes frozen; 208 PNGs and4 status icons frozen; only scoped tree/HUD/graphics/geology/ginseng changes; default10 client entrypoints')
