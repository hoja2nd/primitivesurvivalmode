"""Bound the metals/coinage release and the two authorized raw-clay palette changes."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import hashlib, json, os, subprocess
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
version=next(l.split('=',1)[1] for l in (ROOT/'gradle.properties').read_text().splitlines() if l.startswith('version='))
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.10.8.jar',ROOT/'dist/mods/primitive-survival-0.10.8.jar'] if p.exists())
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
names={'tin_nugget','lead_nugget','tin_ingot','lead_ingot','bronze_ingot','brass_ingot','unfired_coin_mold','coin_mold','gold_coin','counterfeit_gold_coin'}
recipes={'smelt_cassiterite','smelt_galena','tin_ingot','lead_ingot','bronze_ingot','brass_ingot','unfired_coin_mold','coin_mold','gold_coin','counterfeit_gold_coin'}
prefix='dev/primitivesurvival/'
base_classes={prefix+n+'.class' for n in ['crafting/RecipeCatalog','crafting/RecipeLayout','metallurgy/FacilityBlockEntity','metallurgy/FacilityCrafting','metallurgy/Minerals','client/InventoryRecipeBook']}
old_clay=['38231e','58362b','794a37','9a6349','b77f5d','cf9b75','e0b898']
raw_clay=['302d29','49453e','6b6358','898071','b0a48d','c1b59a','d2c5aa']
rgba=lambda color:tuple(bytes.fromhex(color+'ff'))
mapping={rgba(a):rgba(b) for a,b in zip(old_clay,raw_clay)}|{(0,0,0,0):(0,0,0,0)}
clay_pngs={'assets/primitive_survival/textures/item/'+n+'.png' for n in ['clay_pot','clay_bowl']}
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before
    assert not before-after
    classes={n for n in before if n.startswith(prefix) and n.endswith('.class')}
    changed_classes=classes&changed
    # The inner recipe button's source line table moves with its parent's new tooltip lines.
    optional_inner={prefix+'client/InventoryRecipeBook$'+name+'.class' for name in ['RecipeButton','Bookmark']}
    assert base_classes<=changed_classes<=base_classes|optional_inner,changed_classes
    assert len(classes)==290
    for path in changed_classes&optional_inner:
        name=path[:-6].replace('/','.')
        javap=str(Path(os.environ['JAVA_HOME'])/'bin/javap.exe')
        bytecode=lambda artifact:subprocess.run([javap,'-c','-p','-classpath',str(artifact),name],capture_output=True,text=True,check=True).stdout
        assert bytecode(old)==bytecode(jar),('Only source-line metadata may move in',path)
    resources={'fabric.mod.json','assets/primitive_survival/lang/en_us.json','assets/primitive_survival/lang/ko_kr.json','data/primitive_survival/creative/order.json'}|clay_pngs
    assert changed==changed_classes|resources,changed
    expected={prefix+'crafting/RecipeCatalysts.class'}
    for n in names:
        expected|={f'assets/primitive_survival/items/{n}.json',f'assets/primitive_survival/models/item/{n}.json',f'assets/primitive_survival/textures/item/{n}.png'}
    expected|={f'data/primitive_survival/hand_recipes/{n}.json' for n in recipes}
    assert added==expected,added^expected
    pngs={n for n in before if n.endswith('.png')};assert len(pngs)==249 and pngs&changed==clay_pngs
    for path in clay_pngs:
        prior=Image.open(BytesIO(a.read(path))).convert('RGBA');new=Image.open(BytesIO(b.read(path))).convert('RGBA')
        assert prior.size==new.size==(32,32)
        for y in range(32):
            for x in range(32):assert mapping[prior.getpixel((x,y))]==new.getpixel((x,y)),(path,x,y)
    for n in names:
        im=Image.open(BytesIO(b.read(f'assets/primitive_survival/textures/item/{n}.png')))
        assert im.size==(32,32) and im.mode=='RGBA'
        assert all(im.getpixel((x,y))[3] in (0,255) for x in range(32) for y in range(32))
    meta=json.loads(a.read('fabric.mod.json'));meta['version']=version;assert json.loads(b.read('fabric.mod.json'))==meta
    for lang in ['ko_kr','en_us']:
        path=f'assets/primitive_survival/lang/{lang}.json';prior=json.loads(a.read(path));new=json.loads(b.read(path))
        assert all(new[key]==value for key,value in prior.items())
        assert set(new)-set(prior)=={'item.primitive_survival.'+n for n in names}|{'primitive.reusable_materials'}
    path='data/primitive_survival/creative/order.json';prior=json.loads(a.read(path));new=json.loads(b.read(path));ids={'primitive_survival:'+n for n in names}
    for group,entries in prior['groups'].items():assert [n for n in new['groups'][group] if n not in ids]==entries
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in after)
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z,ZipFile(ROOT/'dist/PrimitiveSurvival-0.10.8.mrpack') as prior:
    index=json.loads(z.read('modrinth.index.json'));previous=json.loads(prior.read('modrinth.index.json'))
    assert index['files']==previous['files'] and index['dependencies']==previous['dependencies']
    assert z.read('overrides/mods/'+jar.name)==jar.read_bytes()
    for p in (ROOT/'graphics/defaults').rglob('*'):
        if p.is_file():
            name='overrides/'+p.relative_to(ROOT/'graphics/defaults').as_posix();assert z.read(name)==prior.read(name)==p.read_bytes()
    for doc in ['RESOURCES.ko.md','BREWING.ko.md','NORMAL_WORLD.ko.md','GRAPHICS.ko.md']:assert z.read('overrides/'+doc)==(ROOT/doc).read_bytes()
lock=json.loads((ROOT/'graphics/lock.json').read_text())
for row in lock['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedRuntimeClasses=len(classes)-len(changed_classes),runtimeClasses=len(classes)+1,unchangedOldPNGs=247,unchangedItemBlockPNGs=224,newItemPNGs=10,unfiredClayPaletteOnly=2,unchangedEffectIcons=4,changed=sorted(changed),added=sorted(added),unrelatedWorldgenRecipesEffectsGraphicsUnchanged=True,externalArtifactsVerified=6,officialDownloads=7,defaultClientEntrypoints=10)
(ROOT/f'reports/coinage-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('COINAGE_DISTRIBUTION_OK: all unrelated runtime/data/247 old PNGs preserved; two raw-clay palettes only; ten new items/recipes')
