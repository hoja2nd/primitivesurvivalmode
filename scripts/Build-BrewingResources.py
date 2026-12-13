"""Reproducible recipe/worldgen/model/localization data; no image generation."""
from pathlib import Path
import json,itertools
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
AS=RES/'assets/primitive_survival'
DATA=RES/'data/primitive_survival'
def write(path,value):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
def effect(name,ticks=1200,amplifier=0):return dict(id=name,ticks=ticks,amplifier=amplifier)
P='primitive_survival:'
write(DATA/'brewing/effect_scales.json',dict(herbal_attack_speed=.05,herbal_speed=.05,herbal_strength=1))
H={
 'chili':dict(item=P+'chili',family='stimulant',effects=[effect(P+'herbal_attack_speed',amplifier=2)]),
 'tea':dict(item=P+'tea_leaves',family='stimulant',effects=[effect(P+'herbal_speed',amplifier=2)]),
 'coca':dict(item=P+'coca_leaves',family='stimulant',effects=[effect(P+'herbal_strength'),effect(P+'herbal_speed'),effect(P+'herbal_attack_speed')]),
 'ginseng':dict(item=P+'ginseng',family='restorative',effects=[effect('minecraft:regeneration',1200)]),
 'willow':dict(item=P+'willow_bark',family='restorative',effects=[effect(P+'damage_delay')]),
 'reishi':dict(item='minecraft:shelf_mushroom',family='restorative',effects=[effect('minecraft:absorption')])}
def habitat(species,biomes,rarity,min_y=-64,max_y=200,**kw):return dict(species=species,biomes=['minecraft:'+b for b in biomes],rarity=rarity,min_y=min_y,max_y=max_y,**kw)
habitats={
 'emmer':habitat('Triticum turgidum subsp. dicoccoides',['plains','sunflower_plains','meadow','forest'],2,max_y=160),
 'chili':habitat('Capsicum annuum var. aviculare (syn. glabriusculum)',['savanna','savanna_plateau','sparse_jungle'],3,max_y=160),
 'tea':habitat('Camellia sinensis wild populations',['jungle','bamboo_jungle','sparse_jungle'],3,min_y=80,max_y=220),
 'coca':habitat('Erythroxylum gracilipes (wild coca relative)',['jungle','bamboo_jungle'],4,min_y=65,max_y=200),
 'ginseng':habitat('Panax ginseng',['forest','birch_forest','old_growth_birch_forest','dark_forest'],4,shade=True,max_y=180),
 'willow':habitat('Salix alba',['river','swamp','plains','forest'],6,water_radius=4,max_y=100),
 'reishi':habitat('Ganoderma lucidum species complex',['forest','birch_forest','old_growth_birch_forest','dark_forest','swamp'],3,shade=True,max_y=180)}
write(DATA/'brewing/herbalism.json',dict(herbs=H,habitats=habitats,damage_delay_ticks=100,caps={P+'herbal_attack_speed':2,P+'herbal_speed':2,P+'herbal_strength':0,P+'damage_delay':0,'minecraft:regeneration':0,'minecraft:absorption':0}))
def recipe(name,station,materials,result,slots,duration=None,**extras):
    row=dict(station=station,category='technology',materials=[dict(item=item,count=count) for item,count in materials],tools=[{}],result=dict(item=result,count=1),layouts=[[dict(slot=slot,ingredient=i,count=count) for i,(slot,(_,count)) in enumerate(zip(slots,materials))]])
    if duration is not None:row['duration']=duration
    row.update(extras);write(DATA/f'hand_recipes/brewing/{name}.json',row)
recipe('fermentation_vat','hand',[('minecraft:clay_ball',6),(P+'rope',1),(P+'fired_pot',1)],P+'fermentation_vat',[0,1,4])
# Six clay in separate cells, lid rope and fired pot. Item counts stay one per pattern cell.
vat=json.loads((DATA/'hand_recipes/brewing/fermentation_vat.json').read_text(encoding='utf-8'))
vat['layouts']=[[dict(slot=s,ingredient=0,count=1) for s in [0,2,3,5,6,8]]+[dict(slot=1,ingredient=1,count=1),dict(slot=4,ingredient=2,count=1)]]
write(DATA/'hand_recipes/brewing/fermentation_vat.json',vat)
recipe('copper_still','hand',[('minecraft:copper_ingot',5),(P+'fired_pot',1)],P+'copper_still',[0,8])
still=json.loads((DATA/'hand_recipes/brewing/copper_still.json').read_text(encoding='utf-8'));still['layouts']=[[dict(slot=s,ingredient=0,count=1) for s in [0,1,3,4,5]]+[dict(slot=8,ingredient=1,count=1)]];write(DATA/'hand_recipes/brewing/copper_still.json',still)
recipe('germinate','fermentation_vat',[(P+'emmer_grain',1),('minecraft:potion',1)],P+'sprouted_emmer',[3,5],1200,water_slots=[5],remainder=dict(item='minecraft:glass_bottle',count=1))
recipe('mash','fermentation_vat',[(P+'emmer_malt',1),('minecraft:potion',1)],P+'emmer_wort',[3,5],600,water_slots=[5],heat=True)
recipe('beer','fermentation_vat',[(P+'emmer_wort',1)],P+'emmer_beer',[4],2400)
recipe('mead','fermentation_vat',[(P+'honeycomb_piece',1),('minecraft:potion',1)],P+'mead',[3,5],2400,water_slots=[5],remainder=dict(item=P+'beeswax_piece',count=1))
for base in ['emmer_beer','mead']:recipe('distill_'+base,'copper_still',[(P+base,1)],P+'neutral_spirit',[4],600,heat=True)
for family,herbs in [('stimulant',['chili','tea','coca']),('restorative',['ginseng','willow','reishi'])]:
    for n in range(1,4):
        for subset in itertools.combinations(herbs,n):
            recipe('infuse_'+'_'.join(subset),'fermentation_vat',[(P+'neutral_spirit',1)]+[(H[k]['item'],1) for k in subset],P+family+'_liquor',[4,0,1,2][:n+1],600,herbs=list(subset))
recipe('ultimate','hand',[(P+'stimulant_liquor',1),(P+'restorative_liquor',1)],P+'ultimate_potion',[3,5],herbs=list(H),full_blends={'3':['chili','tea','coca'],'5':['ginseng','willow','reishi']})
write(DATA/'recipe/dry_emmer.json',{'type':'minecraft:smelting','category':'misc','ingredient':P+'sprouted_emmer','result':{'id':P+'emmer_malt'},'experience':.1,'cookingtime':200})
write(DATA/'worldgen/feature/wild_herbs.json',{'type':P+'wild_herbs'})
write(DATA/'worldgen/placed_feature/wild_herbs.json',dict(feature=P+'wild_herbs',placement=[{'type':'minecraft:count','count':12},{'type':'minecraft:in_square'},{'type':'minecraft:heightmap','heightmap':'MOTION_BLOCKING'},{'type':'minecraft:biome'}]))
def pool(item,count=1,condition=None):
    entry={'type':'minecraft:item','name':item}
    if count!=1:entry['modifier']={'type':'minecraft:set_count','count':count}
    p=dict(rolls=1,entries=[entry])
    if condition:p['condition']=condition
    return p
def loot(name,pools):write(DATA/f'loot_table/blocks/{name}.json',dict(type='minecraft:block',pools=pools))
loot('wild_emmer',[pool(P+'emmer_seeds',2),pool(P+'emmer_grain')])
loot('emmer_crop',[pool(P+'emmer_seeds'),pool(P+'emmer_seeds',2,{'type':'minecraft:match_block','blocks':P+'emmer_crop','state':{'age':'7'}}),pool(P+'emmer_grain',2,{'type':'minecraft:match_block','blocks':P+'emmer_crop','state':{'age':'7'}})])
for name,item in [('wild_chili','chili'),('tea_bush','tea_leaves'),('coca_bush','coca_leaves'),('wild_ginseng','ginseng')]:loot(name,[pool(P+item,2)])
for b in ['fermentation_vat','copper_still']:loot(b,[pool(P+b)])
loot('willow_log',[pool('minecraft:oak_log'),pool(P+'willow_bark',1,{'type':'minecraft:match_block','blocks':P+'willow_log','state':{'bark':'true'}})])
loot('willow_leaves',[])
for tag,values in [('logs',[P+'willow_log']),('logs_that_burn',[P+'willow_log']),('leaves',[P+'willow_leaves']),('mineable/axe',[P+'willow_log']),('mineable/pickaxe',[P+'copper_still',P+'fermentation_vat'])]:
    path=DATA/f'../minecraft/tags/block/{tag}.json'
    old=json.loads(path.read_text(encoding='utf-8-sig')) if path.exists() else dict(replace=False,values=[])
    old['values']=list(dict.fromkeys(old['values']+values));write(path,old)
plants=['wild_emmer','wild_chili','tea_bush','coca_bush','wild_ginseng']
items=['emmer_seeds','emmer_grain','sprouted_emmer','emmer_malt','emmer_wort','emmer_beer','mead','neutral_spirit','stimulant_liquor','restorative_liquor','ultimate_potion','chili','tea_leaves','coca_leaves','ginseng','willow_bark']+plants+['willow_log','willow_leaves','fermentation_vat','copper_still']
for name in items:
    write(AS/f'models/item/{name}.json',dict(parent='minecraft:item/generated',textures={'layer0':P+'item/'+name}))
    write(AS/f'items/{name}.json',dict(model={'type':'minecraft:model','model':P+'item/'+name}))
for name in plants:
    write(AS/f'models/block/{name}.json',dict(parent='minecraft:block/cross',textures={'cross':P+'block/'+name}))
    write(AS/f'blockstates/{name}.json',dict(variants={'':dict(model=P+'block/'+name)}))
for age in range(8):write(AS/f'models/block/emmer_crop_{age}.json',dict(parent='minecraft:block/crop',textures={'crop':P+f'block/emmer_stage_{age}'}))
write(AS/'blockstates/emmer_crop.json',dict(variants={f'age={age}':dict(model=P+f'block/emmer_crop_{age}') for age in range(8)}))
write(AS/'models/block/willow_leaves.json',dict(parent='minecraft:block/leaves',textures={'all':P+'block/willow_leaves'}))
write(AS/'blockstates/willow_leaves.json',dict(variants={'':dict(model=P+'block/willow_leaves')}))
for bark in ['true','false']:
    name='willow_log' if bark=='true' else 'willow_stripped'
    write(AS/f'models/block/{name}.json',dict(parent='minecraft:block/cube_column',textures={'end':P+'block/'+('stripped_willow_log_top' if name=='willow_stripped' else 'willow_top'),'side':P+'block/'+name}))
write(AS/'blockstates/willow_log.json',dict(variants={f'axis={axis},bark={bark}':dict(model=P+'block/'+('willow_log' if bark=='true' else 'willow_stripped'),**({'x':90} if axis=='z' else {'x':90,'y':90} if axis=='x' else {})) for axis in ['x','y','z'] for bark in ['true','false']}))
def box(a,b,texture):return dict(from_=a,to=b,faces={d:dict(texture='#'+texture) for d in ['north','south','east','west','up','down']})
def model(name,textures,boxes):
    elements=[]
    for a,b,t in boxes:
        element=box(a,b,t);element['from']=element.pop('from_');elements.append(element)
    write(AS/f'models/block/{name}.json',dict(textures={**textures,'particle':next(iter(textures.values()))},elements=elements))
    write(AS/f'blockstates/{name}.json',dict(variants={'':dict(model=P+'block/'+name)}))
model('fermentation_vat',{'clay':P+'block/vat_clay','lid':P+'block/vat_lid'},[([1,0,1],[15,12,15],'clay'),([0,11,0],[16,14,16],'lid'),([6,14,6],[10,16,10],'clay')])
model('copper_still',{'copper':P+'block/still_copper','dark':P+'block/still_dark'},[([1,0,2],[10,10,14],'copper'),([2,10,3],[9,12,13],'copper'),([5,12,6],[8,16,10],'copper'),([8,10,6],[14,12,10],'copper'),([12,4,6],[15,11,10],'copper'),([11,0,3],[16,4,13],'dark'),([11,4,3],[16,8,5],'dark'),([11,4,11],[16,8,13],'dark'),([11,4,5],[12,8,11],'dark'),([15,4,5],[16,8,11],'dark')])
from pixel_art.brewing import effect_designs
effect_grids={}
for name,p in effect_designs().items():
    for path in [AS/f'textures/mob_effect/{name}.png',ROOT/f'art/effect-source/{name}.png']:
        path.parent.mkdir(parents=True,exist_ok=True);p.im.save(path)
    colors=sorted(set(p.im.getdata()));symbols={c:'.0123456789'[i] for i,c in enumerate(colors)}
    effect_grids[name]=dict(width=18,height=18,source='scripts/pixel_art/brewing.py',structure=p.note,palette={symbols[c]:'#'+''.join(f'{v:02x}' for v in c) for c in colors},rows=[''.join(symbols[p.im.getpixel((x,y))] for x in range(18)) for y in range(18)])
write(ROOT/'art/pixels/brewing-effects.json',effect_grids)
ko=dict(zip(items,['에머밀 씨앗','에머밀 낟알','발아 에머밀','에머밀 맥아','에머밀 맥즙','에머밀 맥주','벌꿀주','주정','각성주','회복주','궁극의 물약','고추','차나무 잎','코카잎','인삼','버드나무 껍질','야생 에머밀','야생 고추','야생 차나무','야생 코카 관목','야생 인삼','버드나무 원목','버드나무 잎','발효 용기','술 증류기']))
en=dict(zip(items,['Emmer Seeds','Emmer Grain','Sprouted Emmer','Emmer Malt','Emmer Wort','Emmer Beer','Mead','Neutral Spirit','Stimulant Liquor','Restorative Liquor','Ultimate Potion','Chili','Tea Leaves','Coca Leaves','Ginseng','Willow Bark','Wild Emmer','Wild Chili','Wild Tea Bush','Wild Coca Bush','Wild Ginseng','Willow Log','Willow Leaves','Fermentation Vat','Liquor Still']))
for lang,names in [('ko_kr',ko),('en_us',en)]:
    path=AS/f'lang/{lang}.json';old=json.loads(path.read_text(encoding='utf-8-sig'))
    for item,name in names.items():old['item.primitive_survival.'+item]=name;old['block.primitive_survival.'+item]=name
    old['block.primitive_survival.emmer_crop']='에머밀' if lang=='ko_kr' else 'Emmer'
    old['block.minecraft.shelf_mushroom']='영지버섯' if lang=='ko_kr' else 'Reishi Mushroom'
    for herb,name in zip(H,['고추','차나무 잎','코카잎','인삼','버드나무 껍질','영지버섯'] if lang=='ko_kr' else ['Chili','Tea Leaves','Coca Leaves','Ginseng','Willow Bark','Reishi']):old['primitive.herb.'+herb]=name
    texts={
     'effect.primitive_survival.herbal_attack_speed':('약초: 공격 속도','Herbal Attack Speed'),
     'effect.primitive_survival.herbal_speed':('약초: 이동 속도','Herbal Movement Speed'),
     'effect.primitive_survival.herbal_strength':('약초: 공격 대미지','Herbal Attack Damage'),
     'effect.primitive_survival.damage_delay':('피해 지연','Delayed Damage'),
     'primitive.brewing.no_herbs':('약초가 침출되지 않은 병','No infused herbs'),
     'primitive.brewing.debt_warning':('지연된 피해는 반드시 나중에 적용됩니다.','Deferred damage must be paid, even after this effect ends.'),
     'primitive.brewing.containers':('빈 병 회수','Empty bottles'),
     'primitive.brewing.status.0':('제작법에 맞게 재료를 배치하세요','Arrange the recipe ingredients'),
     'primitive.brewing.status.1':('제조 중','Processing'),
     'primitive.brewing.status.2':('아래에 켜진 화덕 또는 모닥불 필요','Needs a lit hearth or campfire below'),
     'primitive.brewing.status.3':('완성품 또는 빈 병 칸을 비우세요','Clear the product or empty-bottle slot'),
     'primitive.brewing.remaining':('남은 게임 시간: %s초','Remaining game time: %ss'),
     'primitive.brewing.time':('제조 시간: 게임 내 %s초','Processing time: %s game seconds')}
    old.update({k:v[0 if lang=='ko_kr' else 1] for k,v in texts.items()});write(path,old)
print('BREWING_RESOURCES_OK: 23 process/crafting recipes, native mushroom retained, additive world decoration')
from pot_brewing_resources import build as build_pots
build_pots(ROOT)
from herbal_revision_resources import build as build_revision
build_revision(ROOT)
