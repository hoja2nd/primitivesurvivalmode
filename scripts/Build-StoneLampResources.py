"""Reproducible stone dish model; --models-only preserves all non-model resource bytes."""
from pathlib import Path
import copy,json,sys
ROOT=Path(__file__).resolve().parents[1];R=ROOT/'src/main/resources';A=R/'assets/primitive_survival';D=R/'data/primitive_survival';CHECK='--check' in sys.argv;MODELS_ONLY='--models-only' in sys.argv
def read(p):return json.loads(p.read_text(encoding='utf8'))
def write(p,data):
    if MODELS_ONLY and p not in {A/f'models/block/stone_lamp{suffix}.json' for suffix in ('','_filled','_lit')}:return
    if CHECK:assert read(p)==data,str(p)
    else:p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
def ident(n):return 'primitive_survival:'+n
def box(a,b,texture,emission=0):return {'from':a,'to':b,'faces':{f:{'texture':'#'+texture,'uv':[0,0,16,16]} for f in ['up','down','north','south','east','west']},**({'light_emission':emission,'shade':False} if emission else {})}
pieces=[box([4,0,4],[12,1,12],'stone'),box([3,1,4],[13,2,12],'stone'),box([4,1,3],[12,2,4],'stone'),box([4,1,12],[12,2,13],'stone'),box([2,2,5],[3.5,5,11],'stone'),box([12.5,2,5],[14,5,11],'stone'),box([5,2,2],[11,5,3.5],'stone'),box([5,2,12.5],[11,5,14],'stone')]
for x,z,angle in [(4.25,4.25,45),(11.75,4.25,-45),(4.25,11.75,-45),(11.75,11.75,45)]:
    rim=box([x-2.12,2,z-.75],[x+2.12,5.02,z+.75],'stone');rim['rotation']={'origin':[x,3.5,z],'axis':'y','angle':angle};pieces.append(rim)
pieces += [box([4,2,4],[12,3.5,12],'resin'),box([7.65,3.5,5.1],[8.35,4.8,6.2],'wick')]
display={'gui':{'rotation':[30,225,0],'translation':[0,3,0],'scale':[.8]*3},'ground':{'translation':[0,3,0],'scale':[.55]*3},'firstperson_righthand':{'rotation':[0,0,0],'translation':[0,4.8,0],'scale':[.6]*3},'firstperson_lefthand':{'rotation':[0,0,0],'translation':[0,4.8,0],'scale':[.6]*3},'thirdperson_righthand':{'rotation':[0,0,0],'translation':[0,4.8,0],'scale':[.6]*3},'thirdperson_lefthand':{'rotation':[0,0,0],'translation':[0,4.8,0],'scale':[.6]*3}}
for suffix in ['', '_filled', '_lit']:
    lit=suffix=='_lit';n='stone_lamp'+suffix;elements=copy.deepcopy(pieces)
    if not suffix:
        elements=[e for e in elements if e['faces']['up']['texture']!='#resin']
        elements[-1]['from'][1]=1
    for element in elements:
        for key in ['from','to']:
            element[key]=[round((v*.8 if axis==1 else 8+(v-8)*.8),4) for axis,v in enumerate(element[key])]
        if 'rotation' in element:element['rotation']['origin']=[round((v*.8 if axis==1 else 8+(v-8)*.8),4) for axis,v in enumerate(element['rotation']['origin'])]
    data={'parent':'minecraft:block/block','ambientocclusion':False,'textures':{'stone':ident('block/stone_lamp_stone'),'resin':ident('block/stone_lamp_resin'),'wick':ident('block/bronze_lantern_wick'),'particle':ident('block/stone_lamp_stone'),'flame':'minecraft:block/fire_0'},'elements':elements,'display':display}
    write(A/f'models/block/{n}.json',data)
    body={'type':'minecraft:model','model':ident('block/'+n)}
    if lit:
        def composite(first):return {'type':'minecraft:composite','models':[body,{'type':'minecraft:special','base':ident('item/stone_lamp_flame'),'model':{'type':ident('stone_lamp_flame'),'first_person':first}}]}
        descriptor={'type':'minecraft:select','property':'minecraft:display_context','cases':[{'when':['firstperson_righthand','firstperson_lefthand'],'model':composite(True)}],'fallback':composite(False)}
    else:descriptor=body
    write(A/f'items/{n}.json',{'model':descriptor})
write(A/'models/item/stone_lamp_flame.json',{'parent':'minecraft:block/block','textures':{'particle':ident('block/stone_lamp_stone')},'elements':[],'display':display})
write(A/'blockstates/stone_lamp.json',{'variants':{f'lit={str(lit).lower()},fueled={str(fueled).lower()}':{'model':ident('block/stone_lamp'+('_lit' if lit else '_filled' if fueled else ''))} for lit in [False,True] for fueled in [False,True]}})
loot=json.loads(json.dumps(read(D/'loot_table/blocks/bronze_lantern.json')).replace('bronze_lantern','stone_lamp'));write(D/'loot_table/blocks/stone_lamp.json',loot)
write(D/'tags/item/lamp_stones.json',{'values':[ident('sandstone_pebble'),ident('shale_pebble'),ident('red_sandstone_pebble')]})
write(D/'hand_recipes/stone_lamp.json',{'category':'technology','station':'hand','duration':200,'materials':[{'tag':ident('lamp_stones'),'count':1},{'item':ident('rope'),'count':1}],'tools':[{'knife':1}],'result':{'item':ident('stone_lamp'),'count':1},'shapeless':True})
for old,new in [('lantern_refuel','stone_lamp_refuel'),('light_lantern_ember','light_stone_lamp_ember'),('light_lantern_flame','light_stone_lamp_flame')]:
    recipe=json.loads(json.dumps(read(D/f'hand_recipes/{old}.json')).replace('bronze_lantern','stone_lamp'))
    recipe.pop('book_hidden',None)
    write(D/f'hand_recipes/{new}.json',recipe)
for path in [D/'tags/item/tools/ignition.json',D/'creative/order.json',D/'recipe_book/order.json']:
    data=read(path)
    groups=[data['values']] if 'values' in data else data['groups'].values() if isinstance(data['groups'],dict) else [g['recipes'] for g in data['groups']]
    for values in groups:
        if ident('bronze_lantern') in values:
            for old,new in [('bronze_lantern','stone_lamp'),('lantern_refuel','stone_lamp_refuel'),('light_lantern_ember','light_stone_lamp_ember'),('light_lantern_flame','light_stone_lamp_flame')]:
                if ident(old) in values and ident(new) not in values:values.insert(values.index(ident(old))+1,ident(new))
    write(path,data)
for lang,name in [('ko_kr','등잔'),('en_us','Stone Oil Lamp')]:
    path=A/f'lang/{lang}.json';data=read(path);data['block.primitive_survival.stone_lamp']=name;write(path,data)
print('STONE_LAMP_RESOURCES_OK native bowl item/block, resin fuel, two alternative rocks and knife, ignition/refill and preserved fuel loot')
