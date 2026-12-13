"""0.10.1 pot workflow, additive models and exact emmer harvest probabilities."""
import json
def build(root):
    data=root/'src/main/resources/data/primitive_survival';assets=root/'src/main/resources/assets/primitive_survival'
    def write(path,value):
        path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    p='primitive_survival:'
    path=data/'brewing/herbalism.json';config=json.loads(path.read_text(encoding='utf-8'));config['pot_brewing']=dict(mash_ticks=600,ferment_ticks=2400,vinegar_time_multiplier=10,distill_ticks=600,bottles_per_pot=8);write(path,config)
    for name in ['germinate','mash','beer','mead','distill_emmer_beer','distill_mead']:
        path=data/f'hand_recipes/brewing/{name}.json';row=json.loads(path.read_text(encoding='utf-8'));row['legacy']=True;write(path,row)
    for name,ingredient,stage in [('prepare_beer_pot',p+'emmer_malt','mash'),('prepare_mead_pot',p+'honeycomb_piece','ferment_mead')]:
        row=dict(station='hand',category='technology',materials=[dict(item=p+'filled_pot',count=1),dict(item=ingredient,count=8)],tools=[{}],result=dict(item=p+'filled_pot',count=1),layouts=[[dict(slot=4,ingredient=0,count=1)]+[dict(slot=i,ingredient=1,count=1) for i in range(9) if i!=4]],pot_stage=stage,pot_slots={'4':'water'})
        if stage=='ferment_mead':row['byproducts']=[dict(item=p+'beeswax_piece',count=8,chance=1)]
        write(data/f'hand_recipes/brewing/{name}.json',row)
    write(data/'hand_recipes/brewing/mash_in_pot.json',dict(station='small_hearth',category='technology',materials=[dict(item=p+'filled_pot',count=1)],tools=[{}],result=dict(item=p+'filled_pot',count=1),layouts=[[dict(slot=4,ingredient=0,count=1)]],pot_slots={'4':'mash'},pot_stage='ferment_beer',duration=600,recipe_label='primitive.pot.mash_recipe'))
    def state(age):return dict(type='minecraft:match_block',blocks=p+'emmer_crop',state=dict(age=str(age)))
    def pool(item,count=1,condition=None):
        entry=dict(type='minecraft:item',name=item)
        if count!=1:entry['modifier']=dict(type='minecraft:set_count',count=count)
        out=dict(rolls=1,entries=[entry])
        if condition:out['condition']=condition
        return out
    # Native weighted alternatives are exact: 1/10 empty, 6/10 one kernel, 3/10 two.
    grain=dict(rolls=1,entries=[dict(type='minecraft:empty',weight=1),dict(type='minecraft:item',name=p+'emmer_grain',weight=6),dict(type='minecraft:item',name=p+'emmer_grain',weight=3,modifier=dict(type='minecraft:set_count',count=2))])
    mature=grain.copy();mature['condition']=state(7)
    write(data/'loot_table/blocks/emmer_crop.json',dict(type='minecraft:block',pools=[pool(p+'emmer_grain',condition=state(0)),pool(p+'emmer_malt',condition=state(1)),pool(p+'plant_fiber',condition=state(7)),mature]))
    write(data/'loot_table/blocks/wild_emmer.json',dict(type='minecraft:block',pools=[pool(p+'plant_fiber'),grain]))
    for kind in ['water','mash','beer','mead']:
        write(assets/f'models/item/pot_{kind}.json',dict(parent='minecraft:item/generated',textures=dict(layer0=p+f'item/pot_{kind}')))
        write(assets/f'items/pot_{kind}.json',dict(model=dict(type='minecraft:model',model=p+f'item/pot_{kind}')))
    write(assets/'items/filled_pot.json',dict(model=dict(type='minecraft:model',model=p+'item/pot_water')))
    write(assets/'models/block/emmer_crop_0.json',dict(textures=dict(particle=p+'block/emmer_stage_0',crop=p+'block/emmer_stage_0'),elements=[{'from':[0,.1,0],'to':[16,.1,16],'faces':{'up':dict(texture='#crop',uv=[0,0,16,16]),'down':dict(texture='#crop',uv=[0,0,16,16])}}]))
    # Native glass bottle keeps its registry/components. Only the icon model is redirected.
    write(assets.parent/'minecraft/models/item/glass_bottle.json',dict(parent='minecraft:item/generated',textures=dict(layer0=p+'item/glass_bottle')))
    base=json.loads((assets/'models/block/copper_still.json').read_text(encoding='utf-8'))
    for kind in ['beer','mead']:
        model=json.loads(json.dumps(base));model['textures']['liquid']=p+f'block/liquor_{kind}'
        model['elements'].append({'from':[3,3,1.98],'to':[8,8,1.99],'faces':{'north':dict(texture='#liquid')}})
        write(assets/f'models/block/copper_still_{kind}.json',model)
    write(assets/'blockstates/copper_still.json',dict(variants={f'liquor={i}':dict(model=p+'block/copper_still'+('' if i==0 else '_beer' if i==1 else '_mead')) for i in range(3)}))
    write(assets/'particles/liquor_splash.json',dict(textures=['minecraft:splash_0','minecraft:splash_1','minecraft:splash_2','minecraft:splash_3']))
    translations={
      'primitive.pot.water':('물을 담은 토기','Water-filled Pot'),'primitive.pot.mash':('맥아를 담은 토기','Malt-filled Pot'),
      'primitive.pot.ferment_beer':('발효 중인 에머밀 맥즙','Fermenting Emmer Pot'),'primitive.pot.ferment_mead':('발효 중인 벌꿀주','Fermenting Mead Pot'),
      'primitive.pot.beer':('토기에 담긴 에머밀 맥주','Emmer Beer in a Pot'),'primitive.pot.mead':('토기에 담긴 벌꿀주','Mead in a Pot'),
      'primitive.pot.mash_progress':('당화: %s / %s틱','Saccharification: %s / %s ticks'),'primitive.pot.ferment_progress':('발효: %s / %s틱','Fermentation: %s / %s ticks'),
      'primitive.pot.small_hearth':('작은 화로의 열이 필요합니다','Requires heat from a small hearth'),
      'primitive.pot.mash_gauge':('당화','Mash'),'primitive.pot.ferment_gauge':('발효','Ferment'),
      'primitive.pot.mash_recipe':('에머밀 당화·발효','Emmer Mashing and Fermentation'),
      'primitive.still.glass':('유리병 전용','Glass bottles'),'primitive.still.pour':('아랫칸에 술 토기를 놓아 붓기','Place a liquor pot in the lower slot'),
      'primitive.still.empty':('술이 비어 있음','No liquor'),'primitive.still.amount':('남은 술: %s병 분량','Liquor left: %s bottles'),
      'primitive.still.beer':('에머밀 맥주','Emmer beer'),'primitive.still.mead':('벌꿀주','Mead'),
      'item.primitive_survival.emmer_grain':('에머밀','Emmer'),'item.primitive_survival.filled_pot':('물을 담은 토기','Water-filled Pot')}
    for language,index in [('ko_kr',0),('en_us',1)]:
        path=assets/f'lang/{language}.json';d=json.loads(path.read_text(encoding='utf-8'));d.update({k:v[index] for k,v in translations.items()});write(path,d)
    print('POT_BREWING_RESOURCES_OK: 8-ingredient pots; exact10/60/30 harvest; native empty bottle override')
