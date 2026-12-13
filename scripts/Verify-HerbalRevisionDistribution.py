"""Audit the authorized 0.10.2 revision against the approved 0.10.1 distribution."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import hashlib,json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
version=next(l.split('=',1)[1] for l in (ROOT/'gradle.properties').read_text().splitlines() if l.startswith('version='))
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.10.1.jar',ROOT/'dist/mods/primitive-survival-0.10.1.jar',ROOT/'dist/primitive-survival-0.10.1.jar'] if p.exists())
C='dev/primitivesurvival/';P='assets/primitive_survival/';D='data/primitive_survival/'
mutable={C+n for n in ['ModItems','brewing/BrewingBlockEntity','brewing/BrewingData','brewing/BrewingItems','brewing/BrewingPotItem','brewing/DelayedDamage','brewing/EmmerGrainItem','brewing/HerbPlants','brewing/HerbalDrinkItem','brewing/PotBrews','crafting/RecipeCatalog','world/Geology','world/VanillaReplacements']}
new_owners={C+n for n in ['CreativeCatalog','brewing/GinsengRoots','brewing/HerbTrees','client/DelayedHearts','client/mixin/DelayedHeartsMixin']}
def owner(n):return n.removesuffix('.class').split('$')[0]
redrawn_items=set('chili coca_bush coca_leaves copper_still emmer_beer emmer_grain emmer_malt emmer_seeds emmer_wort fermentation_vat ginseng mead neutral_spirit restorative_liquor sprouted_emmer stimulant_liquor tea_bush tea_leaves ultimate_potion wild_chili wild_emmer wild_ginseng willow_bark willow_leaves willow_log pot_water pot_mash pot_beer pot_mead'.split())
redrawn_blocks=set('emmer_stage_0 tea_bush coca_bush willow_leaves willow_log willow_top'.split())
new_items=set('tea_log coca_log tea_leaf_block coca_leaf_block willow_sapling'.split())
new_blocks=set('tea_log tea_top tea_leaf_block coca_log coca_top coca_leaf_block willow_sapling ginseng_stage_0 ginseng_stage_1 ginseng_stage_2 ginseng_stage_3 ginseng_crown'.split())
changed_resources={P+f'textures/{kind}/{n}.png' for kind,names in [('item',redrawn_items),('block',redrawn_blocks)] for n in names}
changed_resources|={P+n for n in ['blockstates/emmer_crop.json','blockstates/wild_ginseng.json','lang/en_us.json','lang/ko_kr.json','items/filled_pot.json']}
changed_resources|={P+f'{folder}/pot_{kind}.json' for folder in ['items','models/item'] for kind in ['water','mash','beer','mead']}
changed_resources|={D+n for n in ['brewing/herbalism.json','geology/default.json','geology/resources.json','hand_recipes/brewing/fermentation_vat.json']}
changed_resources|={D+f'loot_table/blocks/{n}.json' for n in ['tea_bush','coca_bush','wild_ginseng','willow_leaves']}
changed_resources|={'data/minecraft/tags/'+p+'.json' for p in ['block/leaves','block/logs','block/logs_that_burn','block/mineable/axe','item/logs']}
changed_resources|={D+f'hand_recipes/brewing/infuse_{n}.json' for n in ['chili','tea','coca','chili_tea','chili_coca','tea_coca','chili_tea_coca','ginseng','willow','reishi','ginseng_willow','ginseng_reishi','willow_reishi','ginseng_willow_reishi']}
changed_resources|={'primitive_survival.client.mixins.json','fabric.mod.json','META-INF/MANIFEST.MF'}
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    assert not before-after,before-after
    changed={n for n in before if a.read(n)!=b.read(n)};added=after-before
    classes={n for n in before if n.startswith(C) and n.endswith('.class')};modified_classes=changed&classes
    assert all(owner(n) in mutable for n in modified_classes),modified_classes
    assert changed-classes<=changed_resources,changed-classes-changed_resources
    new_classes={n for n in added if n.endswith('.class')}
    assert all(owner(n) in new_owners for n in new_classes),new_classes
    allowed_added=set(new_classes)
    allowed_added|={P+f'textures/{kind}/{n}.png' for kind,names in [('item',new_items),('block',new_blocks)] for n in names}
    allowed_added|={P+f'{folder}/{n}.json' for folder in ['items','models/item'] for n in new_items}
    block_models=new_items|{'ginseng_soil'}|{f'ginseng_stage_{i}' for i in range(4)}
    allowed_added|={P+f'models/block/{n}.json' for n in block_models}
    allowed_added|={P+f'blockstates/{n}.json' for n in new_items|{'ginseng_soil'}}
    allowed_added|={D+f'loot_table/blocks/{n}.json' for n in new_items|{'ginseng_soil'}}
    allowed_added|={D+f'worldgen/feature/{kind}_tree.json' for kind in ['tea','coca','willow']}
    allowed_added|={D+f'hand_recipes/{kind}_planks.json' for kind in ['tea','coca']}
    allowed_added|={D+'creative/order.json',D+'damage_type/delayed_damage.json'}
    allowed_added|={'data/minecraft/tags/'+p+'.json' for p in ['block/dirt','block/mineable/shovel','block/saplings','item/leaves','item/logs_that_burn','item/saplings']}
    assert added==allowed_added,added^allowed_added
    for kind,size,count,names,new_names in [('item',32,133,redrawn_items,new_items),('block',16,93,redrawn_blocks,new_blocks)]:
        existing={n for n in before if n.startswith(P+f'textures/{kind}/') and n.endswith('.png')};current={n for n in after if n.startswith(P+f'textures/{kind}/') and n.endswith('.png')}
        assert len(current)==count and current-existing=={P+f'textures/{kind}/{n}.png' for n in new_names}
        assert changed&existing=={P+f'textures/{kind}/{n}.png' for n in names}
        for n in current:
            assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes()
            with Image.open(BytesIO(b.read(n))) as im:assert im.size==(size,size) and all(c[3] in (0,255) for c in im.convert('RGBA').getdata())
    for n in before:
        if n.startswith(P+'textures/mob_effect/'):assert a.read(n)==b.read(n)
    changed_names={'block.primitive_survival.tea_bush','block.primitive_survival.coca_bush','primitive.pot.ferment_beer'}
    for language in ['en_us','ko_kr']:
        n=P+f'lang/{language}.json';x=json.loads(a.read(n));y=json.loads(b.read(n));assert all(y.get(k)==v for k,v in x.items() if k not in changed_names)
    cfg=json.loads(b.read(D+'brewing/herbalism.json'));oldcfg=json.loads(a.read(D+'brewing/herbalism.json'))
    for key in oldcfg:
        if key=='habitats':
            x=oldcfg[key];y=cfg[key];x['willow']['rarity']=18;assert x==y
        else:assert oldcfg[key]==cfg[key],key
    assert cfg['ginseng_growth']==dict(random_tick_chance=6,flower_ticks=2400,spread_ticks=24000,spread_radius=3,density_radius=6,max_density=6)
    for n in changed:
        if '/infuse_' in n:
            x=json.loads(a.read(n));y=json.loads(b.read(n));assert y.pop('legacy_station')=='fermentation_vat';assert y['station']=='hand';y['station']='fermentation_vat';assert x==y
        if '/geology/' in n:
            x=json.loads(a.read(n));y=json.loads(b.read(n));assert len(x['veins'])==len(y['veins'])
            for oldrow,row in zip(x['veins'],y['veins']):assert all(row[k]==v for k,v in oldrow.items() if k not in ['attempts','rarity'])
        if n.startswith('data/minecraft/tags/'):
            x=json.loads(a.read(n));y=json.loads(b.read(n));assert x['replace']==y['replace'] and set(x['values'])<=set(y['values'])
    for kind in ['water','mash','beer','mead']:assert b.read(P+f'textures/item/pot_{kind}.png')==b.read(P+'textures/item/fired_pot.png')
    metadata=json.loads(b.read('fabric.mod.json'));oldmeta=json.loads(a.read('fabric.mod.json'));oldmeta['version']=version;assert metadata==oldmeta
    assert not any(n.startswith(C+'test/') for n in after)
    mixes=json.loads(b.read('primitive_survival.client.mixins.json'));oldmix=json.loads(a.read('primitive_survival.client.mixins.json'));assert mixes['client']==['DelayedHeartsMixin']+oldmix['client'];mixes['client']=oldmix['client'];assert mixes==oldmix
    def manifest(raw):
        result={};key=None
        for line in raw.decode().splitlines():
            if not line:continue
            if line.startswith(' '):result[key]+=line[1:]
            else:key,value=line.split(': ',1);result[key]=value
        return result
    x=manifest(a.read('META-INF/MANIFEST.MF'));y=manifest(b.read('META-INF/MANIFEST.MF'));key='Fabric-Loom-Client-Only-Entries';oldclient=set(x.pop(key).split(';'));newclient=set(y.pop(key).split(';'));assert x==y and newclient==oldclient|{C+'client/DelayedHearts.class',C+'client/mixin/DelayedHeartsMixin.class'}
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack';lock=json.loads((ROOT/'graphics/lock.json').read_text())
with ZipFile(pack) as z:
    index=json.loads(z.read('modrinth.index.json'));assert index['dependencies']=={'minecraft':'26.3','fabric-loader':'0.19.5'}
    assert {r['path']:r['hashes'] for r in index['files']}=={r['path']:r['hashes'] for r in [*lock['files'],lock['fabricApi']]}
    assert z.read(f'overrides/mods/{jar.name}')==jar.read_bytes();assert z.read('overrides/BREWING.ko.md')==(ROOT/'BREWING.ko.md').read_bytes()
    assert not any('Complementary' in n and n.endswith('.zip') for n in z.namelist())
testmeta=json.loads((ROOT/'build/resources/gametest/fabric.mod.json').read_text());assert len(testmeta['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedExistingClasses=len(classes-modified_classes),modifiedExistingClasses=sorted(modified_classes),newClasses=len(new_classes),unchangedPreviousPNGs=209-len(redrawn_items)-len(redrawn_blocks),redrawnItemPNGs=sorted(redrawn_items),redrawnBlockPNGs=sorted(redrawn_blocks),newItemPNGs=5,newBlockPNGs=12,totalItemBlockPNGs=226,unchangedEffectsIcons=4,terrainCavesArmsMetalRetortGraphicsPreserved=True,defaultClientEntrypoints=10,changed=sorted(changed),added=sorted(added))
(ROOT/f'reports/herbal-revision-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print(f'HERBAL_REVISION_DISTRIBUTION_OK: {len(classes-modified_classes)} existing classes /{report["unchangedPreviousPNGs"]} previous PNGs frozen; 133 item +93 block PNGs; unrelated terrain/caves/arms/retort/graphics preserved')
