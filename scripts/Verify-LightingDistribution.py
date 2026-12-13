"""Check the exact authorized 0.14.0 surface against the shipped 0.13.9 baseline."""
from pathlib import Path
from zipfile import ZipFile
import hashlib
import json
import os

root=Path(__file__).resolve().parents[1]
version=next(x.split('=',1)[1] for x in (root/'gradle.properties').read_text().splitlines() if x.startswith('version='))
jar=root/f'dist/mods/primitive-survival-{version}.jar'
baseline=root/'dist/previous-mods/primitive-survival-0.13.9.jar'
if not baseline.exists():baseline=root/'dist/mods/primitive-survival-0.13.9.jar'
items='tin_ingot lead_ingot bronze_ingot brass_ingot gold_ingot copper_ingot iron_ingot zinc_ingot netherite_ingot copper_nugget iron_nugget gold_nugget tin_nugget lead_nugget zinc_nugget bronze_nugget iron_piece rough_ruby ruby rough_sapphire sapphire rough_garnet garnet rough_opal opal diamond emerald lapis_lazuli quartz amethyst_shard halite galena cassiterite whetstone'.split()
icons='small_hearth large_hearth metal_distiller copper_still fermentation_vat pine_log pine_leaves pine_planks tea_log tea_leaf_block coca_log coca_leaf_block willow_log willow_leaves pine_sapling willow_sapling tea_bush coca_bush wild_emmer wild_chili fiber_bed'.split()
native='copper_ingot iron_ingot gold_ingot netherite_ingot copper_nugget iron_nugget gold_nugget diamond emerald lapis_lazuli quartz amethyst_shard'.split()
new_recipes='bronze_ingot_from_nuggets bronze_lantern bronze_nuggets lantern_refuel light_lantern_ember light_lantern_flame'.split()
prefix='assets/primitive_survival/'
allowed={prefix+'textures/item/'+n+'.png' for n in items}
allowed|={prefix+'textures/block/bronze_lantern_'+n+'.png' for n in ['metal','dish','wick','glass']}
allowed|={prefix+'items/'+n+'.json' for n in icons+['bronze_nugget','bronze_lantern','bronze_lantern_lit']}
allowed|={prefix+'models/item/'+n+'.json' for n in native+['bronze_nugget','iron_pickaxe','pine_sapling','willow_sapling','tea_bush','coca_bush','wild_emmer','wild_chili']}
allowed|={'assets/minecraft/items/'+n+'.json' for n in native}
allowed|={prefix+'models/block/'+n+'.json' for n in ['fiber_bed_head','fiber_bed_foot','bronze_lantern','bronze_lantern_lit','bronze_lantern_hanging','bronze_lantern_hanging_lit']}
allowed|={prefix+'blockstates/bronze_lantern.json',prefix+'lang/en_us.json',prefix+'lang/ko_kr.json','fabric.mod.json','META-INF/MANIFEST.MF','data/primitive_survival/lighting/'}
data='data/primitive_survival/'
allowed|={data+'hand_recipes/'+n+'.json' for n in new_recipes+['bed','torch','light_torch_torch','light_torch_ember']}
allowed|={data+n for n in ['lighting/rules.json','loot_table/blocks/bronze_lantern.json','recipe_book/order.json','creative/order.json','tags/item/tools/ignition.json']}
allowed.add('data/minecraft/tags/block/mineable/pickaxe.json')
class_names='ModComponents PrimitiveSurvival crafting/HandCrafting crafting/RecipeCatalog crafting/RecipeLayout crafting/RecipeInputs crafting/ToolFunctions fire/Torches fire/Lanterns fire/LightingRules metallurgy/Minerals mixin/TorchEntityMixin world/Geology client/DynamicTorchLights client/HeldLightParticles client/InventoryRecipeBook client/PrimitiveSurvivalClient'.split()
def approved_class(name):
    return any(name=='dev/primitivesurvival/'+n+'.class' or name.startswith('dev/primitivesurvival/'+n+'$') for n in class_names)
with ZipFile(baseline) as a,ZipFile(jar) as b:
    old,new=set(a.namelist()),set(b.namelist());assert old<=new,'No existing registry/resource file is removed'
    changed={n for n in old if a.read(n)!=b.read(n)};added=new-old
    assert all(n in allowed or approved_class(n) for n in changed|added),sorted(n for n in changed|added if n not in allowed and not approved_class(n))
    def manifest(raw):
        lines=[]
        for line in raw.decode().splitlines():
            if not line:continue
            if line.startswith(' '):lines[-1]+=line[1:]
            else:lines.append(line)
        return dict(line.split(': ',1) for line in lines)
    previous,current=manifest(a.read('META-INF/MANIFEST.MF')),manifest(b.read('META-INF/MANIFEST.MF'))
    key='Fabric-Loom-Client-Only-Entries';entries=previous[key].split(';')+['dev/primitivesurvival/client/HeldLightParticles.class'];assert set(current[key].split(';'))==set(entries)
    previous.pop(key);current.pop(key);assert previous==current,'Only new client class is added to Loom manifest'
    for name in ['torch','light_torch_torch','light_torch_ember']:
        path=data+'hand_recipes/'+name+'.json';previous,current=json.loads(a.read(path)),json.loads(b.read(path));current.pop('book_method');current.pop('book_variants',None);assert current==previous,'Torch quantities/tools/wear unchanged'
    path=data+'hand_recipes/bed.json';previous,current=json.loads(a.read(path)),json.loads(b.read(path));previous.pop('layouts');current.pop('layouts');assert current==previous,'Bed materials/tools unchanged'
    for path in [data+'tags/item/tools/ignition.json','data/minecraft/tags/block/mineable/pickaxe.json']:
        previous,current=json.loads(a.read(path)),json.loads(b.read(path));current['values'].remove('primitive_survival:bronze_lantern');assert previous==current
    for locale in ['ko_kr','en_us']:
        path=prefix+'lang/'+locale+'.json';previous,current=json.loads(a.read(path)),json.loads(b.read(path));assert previous.keys()<=current.keys()
        renamed={'block.primitive_survival.'+n for n in ['pine_leaves','willow_leaves','tea_leaf_block','coca_leaf_block']}|{'item.primitive_survival.halite'}
        assert all(v==current[k] for k,v in previous.items() if k not in renamed)
    path=data+'recipe_book/order.json';previous,current=json.loads(a.read(path)),json.loads(b.read(path));
    for group in current['groups']:group['recipes']=[n for n in group['recipes'] if n not in {'primitive_survival:'+r for r in new_recipes}]
    assert previous==current,'Existing progression/coatings-last unchanged'
    path=data+'creative/order.json';previous,current=json.loads(a.read(path)),json.loads(b.read(path));assert previous['groups'].keys()==current['groups'].keys()
    for key,values in previous['groups'].items():assert current['groups'][key][:len(values)]==values
    metadata=json.loads(a.read('fabric.mod.json'));metadata['version']=version;assert metadata==json.loads(b.read('fabric.mod.json'))
    frozen_png={n for n in old if n.endswith('.png') and n not in allowed};assert all(a.read(n)==b.read(n) for n in frozen_png)
    assert a.read(prefix+'textures/item/iron_pickaxe.png')==b.read(prefix+'textures/item/iron_pickaxe.png'),'Pickaxe pixels exact'
    assert a.read(prefix+'textures/block/fiber_bed_mat.png')==b.read(prefix+'textures/block/fiber_bed_mat.png'),'Bed pixels exact, rotation only'
    for part in ['head','foot']:
        model=json.loads(b.read(prefix+'models/block/fiber_bed_'+part+'.json'));assert all(e['faces']['up']['rotation']==90 for e in model['elements'] if 'up' in e['faces'])
    for name in icons:
        icon=json.loads(b.read(prefix+'items/'+name+'.json'))
        if name not in ['fiber_bed','pine_sapling','willow_sapling','tea_bush','coca_bush','wild_emmer','wild_chili']:assert icon['model']['model']=='primitive_survival:block/'+name
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in new)
    runtime={n for n in old if n.startswith('dev/primitivesurvival/') and n.endswith('.class')}
    report=dict(changedRuntimeClasses=sorted(changed&runtime),addedRuntimeClasses=sorted(n for n in added if n.endswith('.class')),unchangedRuntimeClasses=len(runtime-changed),unchangedPNGs=len(frozen_png),changedOrAddedFiles=sorted(changed|added),pickaxePixelsExact=True,bedPixelsExact=True,existingTorchRecipesMaterialsToolsWearExact=True,allOtherRecipesWorldgenWildlifeGraphicsAndResourcesExact=True)
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root/'dist/PrimitiveSurvival-0.13.9.mrpack') as a,ZipFile(pack) as b:
    previous,current=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert previous['files']==current['files'] and previous['dependencies']==current['dependencies']
    assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
    old_core='overrides/mods/primitive-survival-0.13.9.jar';new_core='overrides/mods/'+jar.name
    old_files=set(a.namelist())-{old_core,'modrinth.index.json'};new_files=set(b.namelist())-{new_core,'modrinth.index.json'}
    assert old_files==new_files and all(a.read(n)==b.read(n) for n in old_files),'Every external mod, source, config and other pack file is byte-identical'
    for file in (root/'graphics/defaults').rglob('*'):
        if file.is_file():
            name='overrides/'+file.relative_to(root/'graphics/defaults').as_posix();assert a.read(name)==b.read(name)==file.read_bytes()
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',root/'build'));assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report.update(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),defaultClientEntrypoints=10,externalDownloads=len(current['files']))
(root/f'reports/lighting-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('LIGHTING_DISTRIBUTION_OK: exact protected pixels, old crafting quantities/wear, all other systems and external graphics artifacts preserved')
