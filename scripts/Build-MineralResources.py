"""Registry data for the 0.9 resource and retort progression; no existing art is regenerated."""
from pathlib import Path
import json

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
NS='primitive_survival:'
MINERALS={'cassiterite':('주석석','Cassiterite'),'galena':('방연석','Galena'),'sphalerite':('섬아연석','Sphalerite'),'halite':('암염','Halite'),'cinnabar':('진사','Cinnabar')}
GEMS={'ruby':('루비','Ruby'),'sapphire':('사파이어','Sapphire'),'garnet':('석류석','Garnet'),'opal':('오팔','Opal')}
EXTRA={'zinc_nugget':('아연 조각','Zinc Nugget'),'zinc_ingot':('아연 주괴','Zinc Ingot'),'mercury_bottle':('수은 병','Bottled Mercury'),'ash':('잿가루','Ash'),'limestone_powder':('석회 가루','Limestone Powder'),'glass_batch':('유리 원료','Glass Batch'),'whetstone':('숫돌','Whetstone'),'metal_distiller':('금속 증류기','Metal Distiller')}
ITEMS={**MINERALS,**EXTRA}
for gem,(ko,en) in GEMS.items():
    ITEMS['rough_'+gem]=(ko+' 원석','Rough '+en)
    ITEMS[gem]=('세공한 '+ko,'Cut '+en)
BLOCKS={k+'_ore':(ko+' 광석',en+' Ore') for k,(ko,en) in {**MINERALS,**GEMS}.items()}
BLOCKS.update(quartz_vein=('석영 광맥','Quartz Vein'),fine_sandstone=('고운 사암','Fine-grained Sandstone'),metal_distiller=EXTRA['metal_distiller'])

def write(relative,value):
    path=RES/relative;path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')

def extend(relative,values):
    data=json.loads((RES/relative).read_text(encoding='utf-8-sig')) if (RES/relative).exists() else {'replace':False,'values':[]}
    data['values']+= [v for v in values if v not in data['values']];write(relative,data)

for item in ITEMS:
    write(f'assets/primitive_survival/items/{item}.json',{'model':{'type':'minecraft:model','model':NS+'item/'+item}})
    write(f'assets/primitive_survival/models/item/{item}.json',{'parent':'minecraft:item/generated','textures':{'layer0':NS+'item/'+item}})

for block in BLOCKS:
    write(f'assets/primitive_survival/blockstates/{block}.json',{'variants':{'':{'model':NS+'block/'+block}}})
    if block!='metal_distiller':
        write(f'assets/primitive_survival/models/block/{block}.json',{'parent':'minecraft:block/cube_all','textures':{'all':NS+'block/'+block}})
        write(f'assets/primitive_survival/items/{block}.json',{'model':{'type':'minecraft:model','model':NS+'block/'+block}})
    drop=block
    if block.endswith('_ore'):
        mineral=block[:-4];drop=('rough_'+mineral) if mineral in GEMS else mineral
    drop_id='minecraft:quartz' if block=='quartz_vein' else NS+drop
    # Correct-tool checks are performed by the native player/block mining path. Gems always drop rough.
    entry={'type':'minecraft:item','name':drop_id}
    pool={'rolls':1,'entries':[entry],'conditions':[{'condition':'minecraft:survives_explosion'}]}
    if block=='halite_ore':
        entry['modifier']={'type':'minecraft:set_count','count':{'type':'minecraft:uniform','min':4,'max':9}}
        pool.pop('conditions')
        pool['condition']={'type':'minecraft:survives_explosion'}
    write(f'data/primitive_survival/loot_table/blocks/{block}.json',{'type':'minecraft:block','pools':[pool]})

def cube(a,b,texture):
    return {'from':a,'to':b,'faces':{face:{'texture':'#'+texture} for face in ['north','south','east','west','up','down']}}
write('assets/primitive_survival/models/block/metal_distiller.json',{'textures':{'particle':NS+'block/distiller_clay','clay':NS+'block/distiller_clay','dark':NS+'block/distiller_inner'},'elements':[
    cube([1,0,1],[10,8,12],'clay'),cube([2,8,2],[9,11,11],'clay'),cube([4,11,4],[7,13,8],'clay'),
    cube([9,5,5],[15,8,9],'clay'),cube([13,2,5],[15,6,9],'clay'),cube([11,0,3],[16,2,12],'clay'),
    cube([11,2,3],[12,5,12],'clay'),cube([15,2,3],[16,5,12],'clay'),cube([12,2,3],[15,5,4],'clay'),cube([12,2,11],[15,5,12],'clay'),cube([12,2,4],[15,2.5,11],'dark')]})

solid=[NS+k for k in BLOCKS if k!='metal_distiller']
for name in ['blocks_motion_in_heightmap','blocks_motion_in_heightmap_no_leaves','mineable/pickaxe']:
    extend(f'data/minecraft/tags/block/{name}.json',solid+([NS+'metal_distiller'] if name=='mineable/pickaxe' else []))
# Stone-tier tools can mine the new mineral deposits; gems require iron tier.
extend('data/minecraft/tags/block/needs_stone_tool.json',[NS+k+'_ore' for k in MINERALS]+[NS+'quartz_vein'])
extend('data/minecraft/tags/block/needs_iron_tool.json',[NS+k+'_ore' for k in GEMS])

# Existing rules and their seeds/order are preserved; this new file appends independent deposit candidates.
rows=[('cassiterite_ore',-32,88,6,64,2,2),('galena_ore',-40,64,8,80,2,2),('sphalerite_ore',-40,64,8,80,2,2),
      ('halite_ore',-16,80,3,80,4,2),('cinnabar_ore',0,100,4,48,2,2),('quartz_vein',-40,112,4,80,2,1),
      ('fine_sandstone',0,100,4,96,5,1),('ruby_ore',-24,88,2,16,1,5),('sapphire_ore',-16,100,2,16,1,5),('garnet_ore',-32,80,2,24,1,4),('opal_ore',0,80,2,16,1,5)]
write('data/primitive_survival/geology/resources.json',{'veins':[dict(block=NS+b,min_y=lo,max_y=hi,attempts=a,length=l,radius=r,rarity=rare) for b,lo,hi,a,l,r,rare in rows]})

def recipe(name,materials,result,count=1,station='hand',tools=None,layout=None,**extra):
    row={'station':station,'category':'technology','materials':materials,'tools':[tools or {}],'result':{'item':result,'count':count},**extra}
    if layout is not None:row['layouts']=[[{'slot':slot,'ingredient':ingredient,'count':amount} for slot,ingredient,amount in layout]]
    write(f'data/primitive_survival/hand_recipes/{name}.json',row)

def material(item,count=1):return {'item':NS+item if ':' not in item else item,'count':count}
recipe('limestone_powder',[material('limestone')],NS+'limestone_powder',tools={'hammer':1},layout=[(4,0,1)],allow_translation=True)
recipe('whetstone',[material('fine_sandstone')],NS+'whetstone',tools={'hammer':1},layout=[(4,0,1)],allow_translation=True)
recipe('glass_batch',[{'items':['minecraft:sand','minecraft:red_sand','primitive_survival:black_sand'],'count':3},material('ash'),material('limestone_powder')],NS+'glass_batch',3,layout=[(3,0,3),(4,1,1),(5,2,1)])
recipe('glass_bottles',[material('glass_batch',3)],'minecraft:glass_bottle',3,station='large_hearth',layout=[(3,0,1),(5,0,1),(7,0,1)],duration=240)
recipe('metal_distiller',[material('minecraft:clay_ball',6),material('fired_pot')],NS+'metal_distiller',station='large_hearth',layout=[(0,0,1),(1,0,1),(2,0,1),(3,0,1),(4,1,1),(5,0,1),(7,0,1)],duration=300)
recipe('distill_zinc',[material('sphalerite')],NS+'zinc_nugget',station='large_hearth',layout=[(4,0,1)],duration=240,distillation='zinc')
recipe('distill_mercury',[material('cinnabar')],NS+'mercury_bottle',station='large_hearth',layout=[(4,0,1)],duration=240,distillation='mercury')
recipe('zinc_ingot',[material('zinc_nugget',9)],NS+'zinc_ingot',station='large_hearth',layout=[(i,0,1) for i in range(9)],duration=240)

ui={'primitive.distiller.bottles':('유리병 전용','Glass bottles'),'primitive.distiller.output':('증류 결과','Distillate'),'primitive.distiller.heat':('바로 아래 큰 화로에서 가열','Heat: large hearth below'),
    'primitive.distiller.required':('큰 화로 위 금속 증류기 필요 · 결과물은 증류기로 배출','Requires a distiller above the large hearth; output collects in the distiller'),
    'primitive.distiller.bottle_required':('증류기 유리병 전용 칸에 빈 유리병 1개 필요','Requires 1 empty glass bottle in the distiller bottle slot'),
    'primitive.status.distiller_required':('큰 화로 위 증류기가 필요합니다. 수은은 빈 유리병도 필요합니다.','Place a distiller above the large hearth. Mercury also needs an empty bottle.')}
for locale,column in [('ko_kr',0),('en_us',1)]:
    path=f'assets/primitive_survival/lang/{locale}.json';data=json.loads((RES/path).read_text(encoding='utf-8-sig'))
    data.update({'item.primitive_survival.'+k:v[column] for k,v in ITEMS.items()});data.update({'block.primitive_survival.'+k:v[column] for k,v in BLOCKS.items()});data.update({k:v[column] for k,v in ui.items()})
    write(path,data)

mix='primitive_survival.mixins.json';data=json.loads((RES/mix).read_text())
for name in ['LeavesStateMixin','LeavesPathMixin','LeavesStepMixin']:
    if name not in data['mixins']:data['mixins'].append(name)
write(mix,data)
print(f'MINERAL_RESOURCES_OK: {len(ITEMS)} item models, {len(BLOCKS)} blocks; vanilla quartz/bottles reused; gems rough-only drops')

# Finalize hosted block states after the base resource definitions are regenerated.
import runpy
runpy.run_path(str(ROOT/'scripts/Build-OreRevisionResources.py'))
