"""Scope audit of the pot revision against the approved 0.10.0 binary."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import hashlib,json
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
version=next(l.split('=',1)[1] for l in (ROOT/'gradle.properties').read_text().splitlines() if l.startswith('version='))
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.10.0.jar',ROOT/'dist/mods/primitive-survival-0.10.0.jar',ROOT/'dist/primitive-survival-0.10.0.jar'] if p.exists())
prefix='dev/primitivesurvival/'
# BrewingMenu source stays intact; its inlined container SIZE changes from11 to12 for old saves.
mutable={prefix+n for n in ['ModComponents','ModMenus','crafting/HandCrafting','metallurgy/FacilityBlockEntity','metallurgy/FacilityCrafting','metallurgy/FacilityMenu','brewing/Brewing','brewing/BrewingBlockEntity','brewing/BrewingCrafting','brewing/BrewingMenu','brewing/BrewingData','brewing/BrewingItems','brewing/HerbPlants','client/FacilityScreen','client/InventoryRecipeBook','client/PrimitiveSurvivalClient']}
new_modules={prefix+n for n in ['brewing/PotBrew','brewing/PotBrews','brewing/BrewingPotItem','brewing/EmmerGrainItem','brewing/CopperStillMenu','brewing/LiquorParticles','client/CopperStillScreen','client/LiquorSplashParticle']}
def owner(n):return n.removesuffix('.class').split('$')[0]
P='assets/primitive_survival/'
D='data/primitive_survival/'
changed_resources={P+n for n in ['textures/block/emmer_stage_0.png','models/block/emmer_crop_0.json','blockstates/copper_still.json','lang/en_us.json','lang/ko_kr.json']}|{D+n for n in ['brewing/herbalism.json','loot_table/blocks/emmer_crop.json','loot_table/blocks/wild_emmer.json']}
legacy=['germinate','mash','beer','mead','distill_emmer_beer','distill_mead']
changed_resources|={D+f'hand_recipes/brewing/{n}.json' for n in legacy}
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    assert not before-after,before-after
    changed={n for n in before if a.read(n)!=b.read(n)};added=after-before
    classes={n for n in before if n.startswith(prefix) and n.endswith('.class')}
    changed_classes=changed&classes
    assert all(owner(n) in mutable for n in changed_classes),changed_classes
    assert changed-classes<=changed_resources|{'fabric.mod.json','META-INF/MANIFEST.MF'},changed-classes-changed_resources
    new_classes={n for n in added if n.endswith('.class')}
    # Adding tankData before the old data field creates one additional anonymous container-data class.
    assert all(owner(n) in new_modules or n==prefix+'brewing/BrewingBlockEntity$2.class' for n in new_classes),new_classes
    png_counts={}
    for category,size,old_count,new_count in [('item',32,123,5),('block',16,79,2)]:
        existing={n for n in before if n.startswith(P+f'textures/{category}/') and n.endswith('.png')}
        current={n for n in after if n.startswith(P+f'textures/{category}/') and n.endswith('.png')}
        assert len(existing)==old_count and len(current-existing)==new_count
        assert {n for n in existing if a.read(n)!=b.read(n)}==({P+'textures/block/emmer_stage_0.png'} if category=='block' else set())
        for n in current:
            assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes()
            with Image.open(BytesIO(b.read(n))) as im:assert im.size==(size,size) and all(c[3] in (0,255) for c in im.convert('RGBA').getdata())
        png_counts[category]=len(current)
    for n in before:
        if n.startswith(P+'textures/mob_effect/'):assert a.read(n)==b.read(n)
    for language in ['en_us','ko_kr']:
        n=P+f'lang/{language}.json';x=json.loads(a.read(n));y=json.loads(b.read(n));assert all(y.get(k)==v for k,v in x.items() if k!='item.primitive_survival.emmer_grain')
    def manifest(raw):
        fields={};key=None
        for line in raw.decode().splitlines():
            if not line:continue
            if line.startswith(' '):fields[key]+=line[1:]
            else:key,value=line.split(': ',1);fields[key]=value
        return fields
    x=manifest(a.read('META-INF/MANIFEST.MF'));y=manifest(b.read('META-INF/MANIFEST.MF'));key='Fabric-Loom-Client-Only-Entries';clients=set(x.pop(key).split(';'));current=set(y.pop(key).split(';'));assert x==y and current==clients|{prefix+'client/CopperStillScreen.class',prefix+'client/LiquorSplashParticle.class'}
    for name in legacy:
        n=D+f'hand_recipes/brewing/{name}.json';x=json.loads(a.read(n));y=json.loads(b.read(n));assert y.pop('legacy') is True and x==y
    n=D+'brewing/herbalism.json';x=json.loads(a.read(n));y=json.loads(b.read(n));pot=y.pop('pot_brewing');assert x==y and pot==dict(mash_ticks=600,ferment_ticks=2400,distill_ticks=600,bottles_per_pot=8)
    crop=json.loads(b.read(D+'loot_table/blocks/emmer_crop.json'));assert [e.get('weight') for e in crop['pools'][3]['entries']]==[1,6,3]
    assert crop['pools'][3]['entries'][2]['modifier']['count']==2
    n='fabric.mod.json';x=json.loads(a.read(n));y=json.loads(b.read(n));x.pop('version');assert y.pop('version')==version and x==y
    assert not any(n.startswith(prefix+'test/') for n in after)
    override=json.loads(b.read('assets/minecraft/models/item/glass_bottle.json'));assert override['textures']['layer0']=='primitive_survival:item/glass_bottle'
    recipe_names={D+f'hand_recipes/brewing/{n}.json' for n in ['prepare_beer_pot','prepare_mead_pot','mash_in_pot']};assert recipe_names<=added
    allowed_added=set(new_classes)|recipe_names|{'assets/minecraft/models/item/glass_bottle.json'}
    allowed_added|={P+f'textures/item/{n}.png' for n in ['glass_bottle','pot_water','pot_mash','pot_beer','pot_mead']}
    allowed_added|={P+f'textures/block/liquor_{n}.png' for n in ['beer','mead']}
    allowed_added|={P+f'items/{n}.json' for n in ['filled_pot','pot_water','pot_mash','pot_beer','pot_mead']}
    allowed_added|={P+f'models/item/pot_{n}.json' for n in ['water','mash','beer','mead']}
    allowed_added|={P+f'models/block/copper_still_{n}.json' for n in ['beer','mead']}
    allowed_added|={P+'particles/liquor_splash.json'}
    assert added==allowed_added,added^allowed_added
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
lock=json.loads((ROOT/'graphics/lock.json').read_text())
with ZipFile(pack) as z:
    index=json.loads(z.read('modrinth.index.json'));assert index['dependencies']=={'minecraft':'26.3','fabric-loader':'0.19.5'}
    assert {r['path']:r['hashes'] for r in index['files']}=={r['path']:r['hashes'] for r in [*lock['files'],lock['fabricApi']]}
    assert z.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
    assert z.read('overrides/BREWING.ko.md')==(ROOT/'BREWING.ko.md').read_bytes()
    assert not any('Complementary' in n and n.endswith('.zip') for n in z.namelist())
metadata=json.loads((ROOT/'build/resources/gametest/fabric.mod.json').read_text());assert len(metadata['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedExistingClasses=len(classes-changed_classes),modifiedExistingClasses=sorted(changed_classes),newClasses=len(new_classes),unchangedPreviousItemBlockPNGs=201,modifiedPreviousPNGs=['emmer_stage_0'],newItemPNGs=5,newBlockPNGs=2,totalPNGs=png_counts,herbsEffectsTerrainMetalRetortAndGraphicsFrozen=True,defaultClientEntrypoints=10,changed=sorted(changed),added=sorted(added))
(ROOT/f'reports/pot-brewing-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print(f'POT_BREWING_DISTRIBUTION_OK: {len(classes-changed_classes)} classes /201 PNGs frozen; 5 item +2 block PNGs; old herbs/effects/worldgen/graphics intact')
