"""Native asset reuse and data for 0.22.0; no old pixel asset is rewritten."""
from pathlib import Path
import json,sys
ROOT=Path(__file__).resolve().parents[1];R=ROOT/'src/main/resources';CHECK='--check' in sys.argv
def write(path,data):
    if CHECK:assert json.loads(path.read_text(encoding='utf8'))==data,str(path)
    else:path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
write(R/'assets/primitive_survival/items/unfired_large_pot.json',{'model':{'type':'minecraft:special','base':'minecraft:item/decorated_pot','model':{'type':'primitive_survival:unfired_large_pot'}}})
write(R/'assets/primitive_survival/models/item/unfired_large_pot.json',{'parent':'minecraft:item/decorated_pot'})
for kind,base in [('tribesman','villager'),('neanderthal','piglin_brute')]:write(R/f'assets/primitive_survival/items/{kind}_spawn_egg.json',{'model':{'type':'minecraft:model','model':f'minecraft:item/{base}_spawn_egg'}})
write(R/'data/primitive_survival/hand_recipes/unfired_large_pot.json',{'duration':200,'result':{'item':'primitive_survival:unfired_large_pot','count':1},'materials':[{'item':'minecraft:clay_ball','count':7}],'tools':[{}],'category':'technology','station':'hand','layouts':[[{'slot':i,'ingredient':0,'count':1} for i in [0,2,3,5,6,7,8]]]})
write(R/'data/primitive_survival/recipe/large_pot.json',{'type':'minecraft:smelting','ingredient':'primitive_survival:unfired_large_pot','result':{'id':'minecraft:decorated_pot'},'category':'blocks','cookingtime':200,'experience':.1})
for lang in ['ko_kr','en_us']:
    path=R/f'assets/primitive_survival/lang/{lang}.json';data=json.loads(path.read_text(encoding='utf8'));ko=lang=='ko_kr'
    data.update({'block.minecraft.decorated_pot':'큰 토기' if ko else 'Large Clay Pot','item.primitive_survival.unfired_large_pot':'굽지 않은 큰 토기' if ko else 'Unfired Large Clay Pot','item.primitive_survival.tribesman_spawn_egg':'부족민 생성 알' if ko else 'Tribesperson Spawn Egg','item.primitive_survival.neanderthal_spawn_egg':'야만인 생성 알' if ko else 'Neanderthal Spawn Egg'})
    write(path,data)
for path,key,after,new in [(R/'data/primitive_survival/recipe_book/order.json','groups','primitive_survival:clay_pot','primitive_survival:unfired_large_pot'),(R/'data/primitive_survival/recipe_book/hearth_order.json','groups','primitive_survival:fired_pot','primitive_survival:hearth/primitive_survival/large_pot')]:
    data=json.loads(path.read_text());
    for group in data[key]:
        if after in group['recipes'] and new not in group['recipes']:group['recipes'].insert(group['recipes'].index(after)+1,new)
    write(path,data)
path=R/'data/primitive_survival/creative/order.json';data=json.loads(path.read_text());
for group in data['groups'].values():
    if 'primitive_survival:fired_pot' in group:
        for value in ['primitive_survival:unfired_large_pot','minecraft:decorated_pot']:
            if value not in group:group.insert(group.index('primitive_survival:fired_pot')+1,value)
data['groups']['tribal_spawn_eggs']=['primitive_survival:tribesman_spawn_egg','primitive_survival:pale_tribesman_spawn_egg','primitive_survival:neanderthal_spawn_egg'];write(path,data)
# First-person only: use the same rigid body/flame transform. Third-person stays byte-identical.
display={hand:{'rotation':[0,-90 if hand.endswith('righthand') else 90,45 if hand.endswith('righthand') else -45],'translation':[1.13,3.2,1.13],'scale':[.68,.68,.68]} for hand in ['firstperson_righthand','firstperson_lefthand']}
write(R/'assets/primitive_survival/models/item/torch_first_person.json',{'parent':'primitive_survival:item/torch_burnt','display':display})
path=R/'assets/primitive_survival/items/torch.json';data=json.loads(path.read_text());data['model']['cases'][0]['model']['models'][0]['model']='primitive_survival:item/torch_first_person';write(path,data)
path=R/'assets/primitive_survival/models/item/torch_flame.json';data=json.loads(path.read_text());data['display'].update(display);write(path,data)
print('CAMP_REFINEMENT_DATA_OK native pot/egg assets, seven-clay fixed layout, smelting, first-person-only torch')
