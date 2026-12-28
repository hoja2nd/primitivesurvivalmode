"""Current trees, non-spreading buried ginseng, geology and creative ordering."""
import json

def build(root):
    data=root/'src/main/resources/data/primitive_survival';assets=root/'src/main/resources/assets/primitive_survival';p='primitive_survival:'
    def write(path,value):path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    def read(path):return json.loads(path.read_text(encoding='utf-8'))
    cfg=read(data/'brewing/herbalism.json');cfg['trees']={'tea':dict(min_height=5,height_variation=2,radius=3),'coca':dict(min_height=4,height_variation=2,radius=3),'willow':dict(min_height=15,height_variation=3,radius=7,droop_depth=6)};cfg['ginseng_growth']=dict(random_tick_chance=6);cfg['habitats']['willow']['rarity']=18;write(data/'brewing/herbalism.json',cfg)
    build_geology(root)
    path=data/'hand_recipes/brewing/fermentation_vat.json';row=read(path);row['station']='retired';write(path,row)
    for path in (data/'hand_recipes/brewing').glob('infuse_*.json'):
        row=read(path);row['station']='hand';row['legacy_station']='fermentation_vat';write(path,row)
    for kind in ['water','mash','beer','mead']:
        write(assets/f'models/item/pot_{kind}.json',dict(parent=p+'item/fired_pot'))
        write(assets/f'items/pot_{kind}.json',dict(model=dict(type='minecraft:model',model=p+'item/fired_pot')))
    write(assets/'items/filled_pot.json',dict(model=dict(type='minecraft:model',model=p+'item/fired_pot')))
    write(assets/'blockstates/emmer_crop.json',dict(variants={f'age={age}':([dict(model=p+'block/emmer_crop_0',y=y) for y in [0,90,180,270]] if age==0 else dict(model=p+f'block/emmer_crop_{age}')) for age in range(8)}))
    def item(name):
        write(assets/f'models/item/{name}.json',dict(parent='minecraft:item/generated',textures=dict(layer0=p+'item/'+name)));write(assets/f'items/{name}.json',dict(model=dict(type='minecraft:model',model=p+'item/'+name)))
    def cube(name,top=None):
        write(assets/f'models/block/{name}.json',dict(parent='minecraft:block/cube_column',textures=dict(end=p+'block/'+top,side=p+'block/'+name)) if top else dict(parent='minecraft:block/leaves',textures=dict(all=p+'block/'+name)))
        write(assets/f'blockstates/{name}.json',dict(variants={f'axis={axis}':dict(model=p+'block/'+name,**({'x':90,'y':90} if axis=='x' else {'x':90} if axis=='z' else {})) for axis in ['x','y','z']}) if top else dict(variants={'':dict(model=p+'block/'+name)}));item(name)
    def pool(name,chance=None,count=None,condition=None):
        entry=dict(type='minecraft:item',name=name)
        if count:entry['modifier']=dict(type='minecraft:set_count',count=count)
        result=dict(rolls=1,entries=[entry]);conditions=[]
        if chance is not None:conditions.append(dict(type='minecraft:random_chance',chance=chance))
        if condition:conditions.append(condition)
        if conditions:result['condition']=conditions[0] if len(conditions)==1 else dict(type='minecraft:all_of',terms=conditions)
        return result
    def loot(name,pools):write(data/f'loot_table/blocks/{name}.json',dict(type='minecraft:block',pools=pools))
    for kind in ['tea','coca','willow']:
        sapling=kind+'_bush' if kind!='willow' else 'willow_sapling';leaf=kind+'_leaf_block' if kind!='willow' else 'willow_leaves'
        write(data/f'worldgen/feature/{kind}_tree.json',dict(type=p+'herbal_tree',kind=kind))
        write(assets/f'models/block/{sapling}.json',dict(parent='minecraft:block/cross',textures=dict(cross=p+'block/'+sapling)))
        write(assets/f'blockstates/{sapling}.json',dict(variants={'':dict(model=p+'block/'+sapling)}));item(sapling);loot(sapling,[pool(p+sapling)])
        if kind!='willow':cube(kind+'_log',kind+'_top');cube(leaf)
        loot(leaf,([pool(p+kind+'_leaves')] if kind!='willow' else [])+[pool(p+sapling,chance=.05 if kind!='willow' else .025)])
        if kind!='willow':
            loot(kind+'_log',[pool(p+kind+'_log')]);row=read(data/'hand_recipes/oak_planks.json');row['materials'][0]['item']=p+kind+'_log';row['result']['item']=p+kind+'_planks';write(data/f'hand_recipes/{kind}_planks.json',row)
    # Never harvest the root by cutting foliage. The soil carries the persistent crop age.
    loot('wild_ginseng',[])
    immature=dict(type='minecraft:match_block',blocks=p+'ginseng_soil',state=dict(age='3'))
    loot('ginseng_soil',[pool('minecraft:dirt'),pool(p+'ginseng',condition=immature)])
    faces={face:dict(texture='#dirt',cullface=face) for face in ['down','up','north','south','west','east']}
    cube_element={'from':[0,0,0],'to':[16,16,16],'faces':faces}
    crown_elements=[{'from':lo,'to':hi,'faces':{face:dict(uv=[0,0,16,16],texture='#crown') for face in ['down','up','north','south','east','west']}} for lo,hi in [([6,16,6],[10,18,10]),([7,18,7],[9,19,9])]]
    write(assets/'models/block/ginseng_soil.json',dict(textures=dict(dirt='minecraft:block/dirt',particle='minecraft:block/dirt',crown=p+'block/ginseng_crown'),elements=[cube_element]+crown_elements))
    write(assets/'blockstates/ginseng_soil.json',dict(variants={'':dict(model=p+'block/ginseng_soil')}))
    write(assets/'blockstates/wild_ginseng.json',dict(variants={f'age={age}':dict(model=p+f'block/ginseng_stage_{age}') for age in range(4)}))
    for age in range(4):write(assets/f'models/block/ginseng_stage_{age}.json',dict(parent='minecraft:block/cross',textures=dict(cross=p+f'block/ginseng_stage_{age}')))
    # Native harvesting/decay/path and leaf-collision rules automatically include the new species.
    for category,tag,values in [('block','logs',['tea_log','coca_log']),('block','logs_that_burn',['tea_log','coca_log']),('block','leaves',['tea_leaf_block','coca_leaf_block']),('block','saplings',['tea_bush','coca_bush','willow_sapling']),('block','mineable/axe',['tea_log','coca_log']),('block','mineable/shovel',['ginseng_soil']),('block','dirt',['ginseng_soil']),('item','logs',['tea_log','coca_log']),('item','logs_that_burn',['tea_log','coca_log']),('item','leaves',['tea_leaf_block','coca_leaf_block']),('item','saplings',['tea_bush','coca_bush','willow_sapling'])]:
        path=data.parent/f'minecraft/tags/{category}/{tag}.json';row=read(path) if path.exists() else dict(replace=False,values=[]);row['values']=list(dict.fromkeys(row['values']+[p+n for n in values]));write(path,row)
    write(data/'damage_type/delayed_damage.json',dict(message_id='primitive_survival.delayed_damage',scaling='never',exhaustion=0.0,effects='hurt'))
    names={'block.primitive_survival.tea_bush':('차나무 묘목','Tea Sapling'),'block.primitive_survival.coca_bush':('코카나무 묘목','Coca Sapling'),'block.primitive_survival.willow_sapling':('버드나무 묘목','Willow Sapling'),'block.primitive_survival.tea_log':('차나무 원목','Tea Log'),'block.primitive_survival.coca_log':('코카나무 원목','Coca Log'),'block.primitive_survival.tea_leaf_block':('차나무 잎','Tea Foliage'),'block.primitive_survival.coca_leaf_block':('코카나무 잎','Coca Foliage'),'block.primitive_survival.ginseng_soil':('인삼이 뿌리내린 흙','Ginseng-rooted Dirt'),'primitive.pot.ferment_beer':('발효 중인 에머밀 맥주','Fermenting Emmer Beer'),'primitive.ginseng.harvest':('뿌리 아래 흙을 캐서 수확','Dig the soil beneath the root to harvest'),'death.attack.primitive_survival.delayed_damage':('%1$s님이 지연 피해로 사망했습니다','%1$s died from delayed damage'),'death.attack.primitive_survival.delayed_damage.player':('%1$s님이 %2$s님과 싸우다가 지연 피해로 사망했습니다','%1$s died from delayed damage while fighting %2$s')}
    for language,index in [('ko_kr',0),('en_us',1)]:path=assets/f'lang/{language}.json';row=read(path);row.update({k:v[index] for k,v in names.items()});write(path,row)
    groups={
      'gathering':['small_branch','branch','thick_branch','plant_fiber','rope','resin','antler','sunflower_seeds'],
      'stone_materials':['stone_pebble','chert_pebble','shale_pebble','hornfels_pebble','quartzite_pebble','granite_pebble','basalt_pebble','limestone_pebble','sandstone_pebble','obsidian_pebble','chert_flake','hornfels_flake','quartzite_flake','obsidian_flake','whetstone'],
      'tools':['stone_knife','stone_hammer','stone_axe','obsidian_knife','obsidian_axe','iron_knife','iron_hammer','minecraft:iron_axe','minecraft:iron_pickaxe','bow_drill','unfired_sand_separator','sand_separator'],
      'weapons':['minecraft:wooden_spear','fire_hardened_spear','stone_spear','obsidian_spear','minecraft:iron_spear','atlatl','wooden_javelin','fire_hardened_javelin','stone_javelin','obsidian_javelin','iron_javelin','primitive_shield'],
      'fire_and_pottery':['kindling','ember','unlit_torch','torch','clay_bowl','fired_bowl','clay_pot','fired_pot','filled_pot','small_hearth','large_hearth','bellows','metal_distiller'],
      'metals':['hematite','hematite_powder','iron_sand','iron_bloom','iron_piece','metal_nail','iron_knife_blade','iron_hammer_head','iron_pickaxe_head','iron_axe_head','placer_gold','minecraft:copper_nugget','minecraft:copper_ingot','minecraft:gold_nugget','minecraft:gold_ingot','cassiterite','galena','sphalerite','halite','cinnabar','zinc_nugget','zinc_ingot','mercury_bottle','ash','limestone_powder','glass_batch','minecraft:glass_bottle'],
      'gems':['rough_ruby','rough_sapphire','rough_garnet','rough_opal'],
      'crops_and_herbs':['wild_emmer','emmer_grain','emmer_malt','wild_chili','chili','tea_bush','tea_log','tea_leaf_block','tea_leaves','coca_bush','coca_log','coca_leaf_block','coca_leaves','ginseng','willow_sapling','willow_log','willow_leaves','willow_bark','minecraft:shelf_mushroom'],
      'brewing':['copper_still','neutral_spirit','stimulant_liquor','restorative_liquor','ultimate_potion'],
      'food':['venison','cooked_venison','game_meat','cooked_game_meat','seafood_meat','cooked_seafood_meat','water_clay_bowl','stew']+[row[0] for row in __import__('stew_280_data').ROASTS],
      'wood_and_stone':['pine_sapling','pine_log','pine_leaves','pine_planks','fiber_bed','basalt','chert','granite','hornfels','limestone','quartzite','sandstone','shale','obsidian','black_sand','fine_sandstone','geyser','hematite_ore','cassiterite_ore','galena_ore','sphalerite_ore','halite_ore','cinnabar_ore','ruby_ore','sapphire_ore','garnet_ore','opal_ore','quartz_vein']}
    write(data/'creative/order.json',dict(groups={k:[n if ':' in n else p+n for n in v] for k,v in groups.items()},retired=[p+n for n in ['emmer_seeds','sprouted_emmer','emmer_wort','fermentation_vat','emmer_beer','mead','wild_ginseng','ruby','sapphire','garnet','opal']]))
    print('HERBAL_REVISION_RESOURCES_OK: woody trees, buried ginseng, hand infusions, grouped creative catalog')


def build_geology(root):
    data=root/'src/main/resources/data/primitive_survival'
    def read(path):return json.loads(path.read_text(encoding='utf-8'))
    def write(path,value):path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    # Retain candidate discovery bands; compact-pocket caps limit connected mineable yield.
    balance={'gold_ore':(-36,48,8,112,3,1),'lapis_ore':(-36,64,8,112,3,1),
             'diamond_ore':(-36,32,4,64,2,1),'emerald_ore':(-24,112,4,64,2,1),
             'cassiterite_ore':(-36,96,8,112,3,1),'galena_ore':(-36,80,8,112,3,1),
             'sphalerite_ore':(-36,80,8,112,3,1),'cinnabar_ore':(-32,100,8,96,3,1),
             'quartz_vein':(-36,112,8,112,3,1),'ruby_ore':(-24,88,8,96,2,1),
             'sapphire_ore':(-24,100,8,96,2,1),'garnet_ore':(-32,80,8,96,2,1),'opal_ore':(-24,80,8,96,2,1)}
    surface={'hematite_ore':(4,2,4),'copper_ore':(4,2,4),'coal_ore':(8,2,3),'gold_ore':(8,2,4),'lapis_ore':(8,2,4),'diamond_ore':(32,1,3),'emerald_ore':(32,1,3),'cassiterite_ore':(6,2,4),'galena_ore':(6,2,4),'sphalerite_ore':(6,2,4),'cinnabar_ore':(8,2,4),'quartz_vein':(6,2,4),'ruby_ore':(32,1,3),'sapphire_ore':(32,1,3),'garnet_ore':(24,1,3),'opal_ore':(32,1,3),'halite_ore':(4,3,6)}
    for file in ['default','resources']:
        path=data/f'geology/{file}.json';row=read(path)
        for ore in row['veins']:
            name=ore['block'].split(':')[1]
            if name in balance:
                values=balance[name];ore.update(zip(['min_y','max_y','attempts','length','radius','rarity'],values))
            if name=='halite_ore':ore.update(min_y=24,max_y=76,attempts=1,length=512,radius=72,rarity=3,province_size=1024,vertical_radius=9,exposure_vertical_radius=18)
            if name in surface:
                rarity,radius,depth=surface[name];ore.update(surface_rarity=rarity,surface_radius=radius,surface_depth=depth)
            caps={'hematite_ore':16,'copper_ore':16,'coal_ore':24,'gold_ore':6,'lapis_ore':8,'cassiterite_ore':8,'galena_ore':8,'sphalerite_ore':8,'cinnabar_ore':6,'quartz_vein':12,**{x+'_ore':2 for x in ['diamond','emerald','ruby','sapphire','garnet','opal']}}
            if name in caps:ore['max_blocks']=caps[name]
            if caps.get(name)==2:ore['gem']=True
        write(path,row)
