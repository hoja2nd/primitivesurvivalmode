"""0.14.0 block icons use their real models/sprites; lantern is a dish, wick and glass chimney."""
from pathlib import Path
from zipfile import ZipFile
from copy import deepcopy
import json

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
ASSETS=RES/'assets/primitive_survival'
def write(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
def item(name,model):write(ASSETS/f'items/{name}.json',{'model':{'type':'minecraft:model','model':model}})
def cube(a,b,texture,uv=None,**extra):
    return {'from':a,'to':b,'faces':{face:{'texture':'#'+texture,'uv':uv or [0,0,16,16]} for face in ['down','up','north','south','west','east']},**extra}

# Existing model/texture geometry is the source of truth for placeable block icons.
blocks=['small_hearth','large_hearth','metal_distiller','copper_still','fermentation_vat','pine_log','pine_leaves','pine_planks','tea_log','tea_leaf_block','coca_log','coca_leaf_block','willow_log','willow_leaves']
for name in blocks:
    if (ASSETS/f'blockstates/{name}.json').exists():item(name,'primitive_survival:block/'+name)
# Native sapling convention: generated flat sprite from the exact planted cross texture, no redraw/scale.
for name in ['pine_sapling','willow_sapling','tea_bush','coca_bush','wild_emmer','wild_chili']:
    model=json.loads((ASSETS/f'models/block/{name}.json').read_text('utf8'))
    sprite=model['textures']['cross']
    write(ASSETS/f'models/item/{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':sprite}})
    item(name,'primitive_survival:item/'+name)

# Pinned native26.3 composite bed: both halves reuse their actual world geometry.
native=None
for jar in sorted((ROOT/'.gradle/loom-cache/minecraftMaven').rglob('*.jar')):
    if jar.name.endswith('-sources.jar'):continue
    with ZipFile(jar) as z:
        if 'assets/minecraft/models/block/template_bed_head.json' in z.namelist():
            native={part:json.loads(z.read(f'assets/minecraft/models/block/template_bed_{part}.json')) for part in ['head','foot']}
            bed_item=json.loads(z.read('assets/minecraft/items/brown_bed.json'));break
assert native,'Prepare the pinned26.3 local Minecraft assets first'
for part in ['head','foot']:
    model=json.loads((ASSETS/f'models/block/fiber_bed_{part}.json').read_text('utf8'))
    model['elements']=deepcopy(native[part]['elements'])
    for element in model['elements']:
        if 'up' in element['faces']:element['faces']['up']['rotation']=90
    write(ASSETS/f'models/block/fiber_bed_{part}.json',model)
for part,entry in zip(['head','foot'],bed_item['model']['models']):entry['model']='primitive_survival:block/fiber_bed_'+part
write(ASSETS/'items/fiber_bed.json',bed_item)

path=ASSETS/'models/item/iron_pickaxe.json'
model=json.loads(path.read_text('utf8'));model.setdefault('display',{})['gui']={'rotation':[0,0,0],'translation':[0,-1.5,0],'scale':[1,1,1]};write(path,model)

elements=[cube([3,0,3],[13,1.5,13],'metal'),
          cube([3,1.5,3],[13,3,4],'metal'),cube([3,1.5,12],[13,3,13],'metal'),
          cube([3,1.5,4],[4,3,12],'metal'),cube([12,1.5,4],[13,3,12],'metal'),
          cube([4,1.5,4],[12,1.6,12],'dish'),cube([7.5,1.6,7.5],[8.5,4.2,8.5],'wick'),
          cube([4.5,3,4.5],[11.5,10.5,11.5],'glass'),cube([5.5,10.5,5.5],[10.5,11.5,10.5],'glass'),
          cube([6.5,11.5,6.5],[9.5,13,9.5],'glass'),
          cube([5.5,13,5.5],[10.5,13.6,6.3],'metal'),cube([5.5,13,9.7],[10.5,13.6,10.5],'metal'),
          cube([5.5,13,6.3],[6.3,13.6,9.7],'metal'),cube([9.7,13,6.3],[10.5,13.6,9.7],'metal'),
          cube([5,13.6,7.5],[6,14.5,8.5],'metal'),cube([10,13.6,7.5],[11,14.5,8.5],'metal'),cube([6,14.5,7.5],[10,15,8.5],'metal')]
textures={name:'primitive_survival:block/bronze_lantern_'+name for name in ['metal','glass','dish','wick']}
textures.update(particle=textures['metal'],flame='minecraft:block/fire_0')
for lit in [False,True]:
    model={'parent':'minecraft:block/block','ambientocclusion':False,'textures':textures,'elements':deepcopy(elements)}
    model['display']={key:{'rotation':[0,angle,0],'translation':[0,4,0],'scale':[.4,.4,.4]} for key,angle in [('firstperson_righthand',45),('firstperson_lefthand',225)]}
    if lit:
        model['elements'] += [
            {'from':[6.5,3.5,8],'to':[9.5,8,8],'shade':False,'light_emission':15,'faces':{f:{'texture':'#flame','uv':[0,0,16,16]} for f in ['north','south']}},
            {'from':[8,3.5,6.5],'to':[8,8,9.5],'shade':False,'light_emission':15,'faces':{f:{'texture':'#flame','uv':[0,0,16,16]} for f in ['east','west']}}]
    suffix='_lit' if lit else ''
    write(ASSETS/f'models/block/bronze_lantern{suffix}.json',model)
    hanging=deepcopy(model)
    for element in hanging['elements']:
        element['from'][1]+=1;element['to'][1]+=1
    write(ASSETS/f'models/block/bronze_lantern_hanging{suffix}.json',hanging)
    item('bronze_lantern'+suffix,'primitive_survival:block/bronze_lantern'+suffix)
write(ASSETS/'blockstates/bronze_lantern.json',{'variants':{f'hanging={str(hanging).lower()},lit={str(lit).lower()}':{'model':'primitive_survival:block/bronze_lantern'+('_hanging' if hanging else '')+('_lit' if lit else '')} for hanging in [False,True] for lit in [False,True]}})

metals=['copper_ingot','iron_ingot','gold_ingot','netherite_ingot','copper_nugget','iron_nugget','gold_nugget']
gems=['diamond','emerald','lapis_lazuli','quartz','amethyst_shard']
for name in metals+gems:
    write(RES/f'assets/minecraft/items/{name}.json',{'model':{'type':'minecraft:model','model':'primitive_survival:item/'+name}})
for name in metals+gems+['bronze_nugget']:
    write(ASSETS/f'models/item/{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':'primitive_survival:item/'+name}})
    if name=='bronze_nugget':item(name,'primitive_survival:item/'+name)

path=RES/'data/primitive_survival/creative/order.json';data=json.loads(path.read_text('utf8'))
for group,new in [('fire_and_pottery',['primitive_survival:bronze_lantern']),('metals',['minecraft:iron_ingot','minecraft:iron_nugget','minecraft:netherite_ingot','primitive_survival:bronze_nugget']),('gems',['minecraft:diamond','minecraft:emerald','minecraft:lapis_lazuli','minecraft:quartz','minecraft:amethyst_shard'])]:
    data['groups'][group]+=[name for name in new if name not in data['groups'][group]]
write(path,data)
print('LIGHTING_MODELS_OK real block icons, native bed composite with90deg halves, unchanged-pixel pickaxe GUI shift, bronze dish/wick/glass/flame lantern')
# Retain the current shared wick-flame descriptor after reproducing the accepted bronze body.
__import__('runpy').run_path(str(ROOT/'scripts/Build-BeltLanternResources.py'))
