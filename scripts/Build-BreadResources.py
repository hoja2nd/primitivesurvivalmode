"""Bread recipes and two directly authored32px items; existing art stays untouched."""
from pathlib import Path
import json,sys
CHECK="--check" in sys.argv
from PIL import Image,ImageDraw

ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources';D=RES/'data/primitive_survival';A=RES/'assets/primitive_survival'
def write(path,obj):
    if CHECK:
        assert json.loads(path.read_text(encoding='utf8'))==obj,path
        return
    path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n',encoding='utf8',newline='\n')
ingredients=['primitive_survival:roasted_emmer','primitive_survival:sunflower_seeds','primitive_survival:roasted_sunflower_seeds','primitive_survival:chili','primitive_survival:roasted_chili','primitive_survival:roasted_pumpkin','minecraft:egg','minecraft:brown_egg','minecraft:blue_egg','minecraft:kelp','minecraft:dried_kelp','minecraft:seagrass','primitive_survival:dried_seagrass','minecraft:cocoa_beans','primitive_survival:roasted_cocoa_beans','primitive_survival:honeycomb_piece','minecraft:sugar','primitive_survival:emmer_grain','primitive_survival:halite','minecraft:sweet_berries','minecraft:glow_berries','primitive_survival:ginseng','primitive_survival:animal_fat']
write(D/'food/bread.json',dict(nutrition=5,saturation=6,ingredients=ingredients))
write(D/'tags/item/bread_ingredients.json',dict(replace=False,values=ingredients))
def recipe(name,materials,result,operation=None,station='hand',**extra):
    row=dict(station=station,category='materials' if station=='hand' else 'smelting',duration=200 if station=='hearth' else 1,materials=materials,tools=[{}],result=dict(item=result,count=1));row.update(extra)
    if operation:row['operation']=operation
    write(D/f'hand_recipes/food/{name}.json',row)
recipe('mill_emmer',[dict(item='primitive_survival:emmer_grain',count=1)],'primitive_survival:emmer_flour',tools=[dict(hammer=1)],shapeless=True)
recipe('bread_dough',[dict(item='primitive_survival:emmer_flour',count=1),dict(item='primitive_survival:water_clay_bowl',count=1)],'primitive_survival:bread_dough','bread_dough',shapeless=True)
recipe('bread_mix',[dict(item='primitive_survival:bread_dough',count=1),dict(tag='primitive_survival:bread_ingredients',count=1)],'primitive_survival:bread_dough','bread_mix',layouts=[[dict(slot=4,ingredient=0,count=1),dict(slot=1,ingredient=1,count=1)]])
recipe('bread_bake',[dict(item='primitive_survival:bread_dough',count=1)],'minecraft:bread','bread_bake','hearth')
profiles=json.loads((D/'food/ingredients.json').read_text(encoding='utf8'));profiles['ingredients']['primitive_survival:halite']['saturation']=2;write(D/'food/ingredients.json',profiles)
for lang,words in [('ko_kr',['에머밀 가루','빵 반죽','추가 재료: %s/8']),('en_us',['Emmer Flour','Bread Dough','Additions: %s/8'])]:
    path=A/f'lang/{lang}.json';data=json.loads(path.read_text(encoding='utf8'));data.update({'item.primitive_survival.emmer_flour':words[0],'item.primitive_survival.bread_dough':words[1],'primitive.bread.ingredients':words[2]});write(path,data)
path=D/'creative/order.json';order=json.loads(path.read_text(encoding='utf8'));foods=order['groups']['food']
for value in ['primitive_survival:emmer_flour','primitive_survival:bread_dough','minecraft:bread']:
    if value not in foods:foods.append(value)
write(path,order)

from pixel_art.bread import item_designs
designs=item_designs()
flour=designs["emmer_flour"].im;dough=designs["bread_dough"].im
grids={};preview=Image.new('RGBA',(320,176),'#30343a');pd=ImageDraw.Draw(preview)
for index,(name,im) in enumerate([('emmer_flour',flour),('bread_dough',dough)]):
    assert im.size==(32,32) and {p[3] for p in im.get_flattened_data()}=={0,255}
    path=A/f'textures/item/{name}.png'
    if CHECK:
        with Image.open(path) as actual:assert actual.size==im.size and actual.convert('RGBA').tobytes()==im.tobytes(),path
    else:im.save(path)
    write(A/f'models/item/{name}.json',dict(parent='minecraft:item/generated',textures=dict(layer0=f'primitive_survival:item/{name}')))
    write(A/f'items/{name}.json',dict(model=dict(type='minecraft:model',model=f'primitive_survival:item/{name}')))
    colors=sorted(set(im.get_flattened_data()));grids[name]=dict(colors=[list(c) for c in colors],rows=[[colors.index(im.getpixel((x,y))) for x in range(32)] for y in range(32)])
    preview.alpha_composite(im.resize((128,128),Image.Resampling.NEAREST),(16+index*160,12));pd.text((16+index*160,150),name,fill='white')
write(ROOT/'art/pixels/bread2851.json',grids);out=ROOT/'art/previews/bread2851.png';out.parent.mkdir(parents=True,exist_ok=True);None if CHECK else preview.save(out)
print('BREAD_RESOURCES_OK: two new32px items,23 additions,4 recipes, salt saturation2')
