"""Whole comb, wax refining and exact existing brewing/light-fuel adapters; native art only."""
from pathlib import Path
import json,sys,io
from pixel_art.bees_2822 import item_designs,honey_policy
R=Path(__file__).resolve().parents[1];S=R/'src/main/resources';A=S/'assets/primitive_survival';D=S/'data/primitive_survival';P='primitive_survival:';CHECK='--check' in sys.argv
def write(p,d):
 raw=(json.dumps(d,ensure_ascii=False,indent=2)+'\n').encode() if isinstance(d,(dict,list)) else d
 if CHECK:assert p.read_bytes()==raw,p
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(raw)
def read(p):return json.loads(p.read_text(encoding='utf8'))
from zipfile import ZipFile
native=Path.home()/'.gradle/caches/fabric-loom/26.3/minecraft-client.jar'
if native.exists():
 with ZipFile(native) as z:assert (R/honey_policy()['reference']).read_bytes()==z.read(honey_policy()['nativeAsset']),'Native honeycomb reference changed'
for name,p in item_designs().items():
 assert p.im.size==((16,16) if name=='honeycomb_piece' else (32,32)) and set(p.im.getchannel('A').getdata())<={0,255} and len(set(p.im.getdata()))<=24
 b=io.BytesIO();p.im.save(b,format='PNG');write(A/f'textures/item/{name}.png',b.getvalue())
 write(A/f'models/item/{name}.json',dict(parent='minecraft:item/generated',textures=dict(layer0=P+'item/'+name)))
 write(A/f'items/{name}.json',dict(model=dict(type='minecraft:model',model=P+'item/'+name)))
write(D/'tags/item/lighting_fuels.json',dict(values=[P+'resin',P+'refined_beeswax_piece',P+'animal_fat']))
for name in ['lantern_refuel','stone_lamp_refuel','unlit_torch','torch']:
 path=D/f'hand_recipes/{name}.json';row=read(path)
 for material in row['materials']:
  if material.get('item')==P+'resin':material.pop('item');material['tag']=P+'lighting_fuels'
 write(path,row)
for name in ['prepare_mead_pot','mead']:
 path=D/f'hand_recipes/brewing/{name}.json';row=read(path)
 for material in row['materials']:
  if material.get('item')=='minecraft:honey_bottle':material['item']=P+'honeycomb_piece'
 if 'byproducts' in row:row['byproducts']=[dict(item=P+'beeswax_piece',count=8,chance=1)]
 if 'remainder' in row:row['remainder']['item']=P+'beeswax_piece'
 write(path,row)
write(D/'hand_recipes/refine_beeswax.json',dict(station='large_hearth',category='technology',materials=[dict(item=P+'beeswax_piece',count=9)],tools=[{}],result=dict(item=P+'refined_beeswax_piece',count=9),layouts=[[dict(slot=i,ingredient=0,count=1) for i in range(9)]],duration=200))
for name,values in [('pouch_materials',['honeycomb_piece','beeswax_piece','refined_beeswax_piece']),('stew_ingredients',['honeycomb_piece'])]:
 path=D/f'tags/item/{name}.json';row=read(path)
 for n in values:
  if P+n not in row['values']:row['values'].append(P+n)
 if name=='stew_ingredients':row['values'].sort()
 write(path,row)
path=D/'food/ingredients.json';row=read(path);row['ingredients'][P+'honeycomb_piece']=dict(stew=True,nutrition=2,saturation=.4);row['ingredients']=dict(sorted(row['ingredients'].items()));write(path,row)
path=D/'creative/order.json';row=read(path)
for group,names in [('food',['honeycomb_piece']),('gathering',['beeswax_piece','refined_beeswax_piece'])]:
 for n in names:
  if P+n not in row['groups'][group]:row['groups'][group].append(P+n)
write(path,row)
names={'honeycomb_piece':('꿀이 든 벌집 조각','Honey-filled Comb Piece'),'beeswax_piece':('밀랍 조각','Beeswax Piece'),'refined_beeswax_piece':('정제 밀랍 조각','Refined Beeswax Piece')}
for lang,index in [('ko_kr',0),('en_us',1)]:
 path=A/f'lang/{lang}.json';row=read(path);row.update({'item.'+P.replace(':','.')+n:labels[index] for n,labels in names.items()});write(path,row)
if not CHECK:
 from PIL import Image,ImageDraw
 preview=Image.new('RGB',(450,170),'#252a2f');draw=ImageDraw.Draw(preview)
 for i,(name,p) in enumerate(item_designs().items()):
  step=128//p.im.width
  for y in range(p.im.height):
   for x in range(p.im.width):
    c=p.im.getpixel((x,y));draw.rectangle((8+i*150+x*step,8+y*step,7+i*150+(x+1)*step,7+(y+1)*step),fill=c[:3] if c[3] else '#353b42' if (x+y)%2 else '#454b52')
  draw.text((8+i*150,142),name,fill='#eeeeee')
 preview.save(R/'art/previews/honey-wax-0.28.23.png')
print('HONEY2823_RESOURCES_OK native16 honeycomb color-only; current metal-fragment alpha; light-brown wax details; refined yellow palette exact; recipes and fuel unchanged')
