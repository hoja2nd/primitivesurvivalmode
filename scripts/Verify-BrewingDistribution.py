"""Audit 0.10.0 against the approved 0.9.5 distribution, including frozen pixels and legal downloads."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import hashlib,json,tomllib
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
version=next(l.split('=',1)[1] for l in (ROOT/'gradle.properties').read_text().splitlines() if l.startswith('version='))
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.9.5.jar',ROOT/'dist/mods/primitive-survival-0.9.5.jar',ROOT/'dist/primitive-survival-0.9.5.jar'] if p.exists())
mutable_classes={'dev/primitivesurvival/'+p+'.class' for p in ['ModComponents','ModMenus','PrimitiveSurvival','crafting/HandCrafting','crafting/RecipeCatalog','crafting/RecipeLayout','metallurgy/Facilities$FacilityBlock','client/InventoryRecipeBook','client/InventoryRecipeBook$Bookmark','client/InventoryRecipeBook$RecipeButton','client/PrimitiveSurvivalClient']}
tags={'data/minecraft/tags/block/'+p+'.json' for p in ['leaves','logs','mineable/axe','mineable/pickaxe']}
languages={f'assets/primitive_survival/lang/{l}.json' for l in ['en_us','ko_kr']}
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    assert not before-after,'No previous runtime entry may be removed'
    changed={n for n in before if a.read(n)!=b.read(n)};added=after-before
    classes={n for n in before if n.startswith('dev/primitivesurvival/') and n.endswith('.class')}
    changed_classes=changed&classes
    assert changed_classes<=mutable_classes,changed_classes-mutable_classes
    assert changed<=mutable_classes|tags|languages|{'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.mixins.json'},changed-(mutable_classes|tags|languages|{'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.mixins.json'})
    for path in tags:
        x=json.loads(a.read(path));y=json.loads(b.read(path));assert x['replace']==y['replace']==False
        assert set(x['values'])<=set(y['values']),'Existing harvest/foliage tags must remain intact'
        assert all('willow' in n or n.endswith(('copper_still','fermentation_vat')) for n in set(y['values'])-set(x['values']))
    for path in languages:
        x=json.loads(a.read(path));y=json.loads(b.read(path));assert all(y.get(k)==v for k,v in x.items()),'An old translation changed'
        assert y['block.minecraft.shelf_mushroom'] in ['영지버섯','Reishi Mushroom']
    for path in classes-changed_classes:assert a.read(path)==b.read(path)
    def manifest(raw):
        fields={};key=None
        for line in raw.decode().splitlines():
            if not line:continue
            if line.startswith(' '):fields[key]+=line[1:]
            else:key,value=line.split(': ',1);fields[key]=value
        return fields
    x=manifest(a.read('META-INF/MANIFEST.MF'));y=manifest(b.read('META-INF/MANIFEST.MF'));key='Fabric-Loom-Client-Only-Entries'
    old_clients=set(x.pop(key).split(';'));new_clients=set(y.pop(key).split(';'))
    assert x==y and new_clients==old_clients|{'dev/primitivesurvival/client/BrewingScreen.class'}
    new_classes={n for n in added if n.endswith('.class')}
    assert all(n.startswith('dev/primitivesurvival/brewing/') or n in {'dev/primitivesurvival/client/BrewingScreen.class','dev/primitivesurvival/mixin/HerbalDamageMixin.class','dev/primitivesurvival/mixin/HerbalPlayerDamageMixin.class'} for n in new_classes),new_classes
    for category,size,old_count,new_count in [('item',32,98,25),('block',16,58,21)]:
        existing={n for n in before if f'assets/primitive_survival/textures/{category}/' in n and n.endswith('.png')}
        current={n for n in after if f'assets/primitive_survival/textures/{category}/' in n and n.endswith('.png')}
        assert len(existing)==old_count and len(current-existing)==new_count
        assert all(a.read(n)==b.read(n) for n in existing),'Approved PNG bytes changed'
        for name in current:
            assert b.read(name)==(ROOT/'src/main/resources'/name).read_bytes()
            with Image.open(BytesIO(b.read(name))) as im:
                assert im.size==(size,size)
                assert all(c[3] in (0,255) for c in im.convert('RGBA').getdata())
    x=json.loads(a.read('fabric.mod.json'));y=json.loads(b.read('fabric.mod.json'));x.pop('version');assert y.pop('version')==version;assert x==y
    x=json.loads(a.read('primitive_survival.mixins.json'));y=json.loads(b.read('primitive_survival.mixins.json'));assert y.pop('mixins')==['HerbalDamageMixin','HerbalPlayerDamageMixin']+x.pop('mixins');assert x==y
    assert not any(n.startswith('dev/primitivesurvival/test/') or n=='primitive_survival.tests.mixins.json' for n in after)
    recipes=[n for n in added if n.startswith('data/primitive_survival/hand_recipes/brewing/')];assert len(recipes)==23
    assert 'data/primitive_survival/recipe/dry_emmer.json' in added
    icons={n for n in added if n.startswith('assets/primitive_survival/textures/mob_effect/') and n.endswith('.png')};assert len(icons)==4
    for name in icons:
        assert b.read(name)==(ROOT/'src/main/resources'/name).read_bytes()
        with Image.open(BytesIO(b.read(name))) as im:assert im.size==(18,18)
    assert not any(n.endswith('reishi.png') or n.endswith('/reishi.json') for n in added),'Native mushroom must not be duplicated'
lock=json.loads((ROOT/'graphics/lock.json').read_text())
for row in lock['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512'];assert row['downloads'][0].startswith('https://cdn.modrinth.com/data/')
settings=tomllib.loads((ROOT/'graphics/defaults/config/DistantHorizons.toml').read_text())
assert settings['client']['advanced']['graphics']['quality']['lodChunkRenderDistanceRadius']==128 and settings['common']['multiThreading']['numberOfThreads']==2
with ZipFile(ROOT/'.local/graphics/artifacts'/lock['shaderPack']) as shader:
    low=next(l for l in shader.read('shaders/shaders.properties').decode().splitlines() if l.strip().startswith('profile.LOW ')).split('=',1)[1].split()
    opts=dict(l.split('=',1) for l in (ROOT/f'graphics/defaults/shaderpacks/{lock["shaderPack"]}.txt').read_text().splitlines() if '=' in l and not l.startswith('#'));assert opts==dict(l.split('=',1) for l in low)
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z:
    index=json.loads(z.read('modrinth.index.json'));assert index['dependencies']=={'minecraft':'26.3','fabric-loader':'0.19.5'}
    expected=[*lock['files'],lock['fabricApi']];assert len(index['files'])==7 and {r['path']:r['hashes'] for r in index['files']}=={r['path']:r['hashes'] for r in expected}
    assert not any('Complementary' in n and n.endswith('.zip') for n in z.namelist())
    mods=[n for n in z.namelist() if n.startswith('overrides/mods/') and n.endswith('.jar')];assert len(mods)==3 and f'overrides/mods/{jar.name}' in mods
    assert z.read(f'overrides/mods/{jar.name}')==jar.read_bytes() and 'overrides/BREWING.ko.md' in z.namelist()
metadata=json.loads((ROOT/'build/resources/gametest/fabric.mod.json').read_text());assert len(metadata['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedExistingClasses=len(classes-changed_classes),modifiedExistingClasses=sorted(changed_classes),newClasses=len(new_classes),unchangedOldPNGs=156,newItemPNGs=25,newBlockPNGs=21,recipesAdded=24,nativeMushroomRetained=True,oldModelsRecipesWorldgenAndOtherClassesPreserved=True,officialDownloads=7,externalHashesVerified=6,originalShaderPreserved=True,defaultClientEntrypoints=10,changed=sorted(changed),added=sorted(added))
(ROOT/f'reports/brewing-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print(f'BREWING_DISTRIBUTION_OK: {len(classes-changed_classes)} prior classes and156 PNGs frozen; new25 item/21 block PNGs;24 recipes; licensed graphics unchanged')
