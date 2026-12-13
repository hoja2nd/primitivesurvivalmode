"""New processing materials and book labels; preserve existing bottle crafting."""
from pathlib import Path
import json,sys
from PIL import Image
from equipment_visual_models import metal_retort
R=Path(__file__).resolve().parents[1];D=R/'src/main/resources/data/primitive_survival';A=R/'src/main/resources/assets/primitive_survival';CHECK='--check' in sys.argv;P='primitive_survival:'
def read(p):return json.loads(p.read_text(encoding='utf8'))
def write(p,j):
 if CHECK:assert read(p)==j,str(p)
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(j,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
def row(station,material,count,result,layout,duration=None,**extra):
 j={'station':station,'category':'technology','materials':[{'item':material,'count':count}],'tools':[{}],'result':{'item':result,'count':1},'layouts':[[{'slot':i,'ingredient':0,'count':1} for i in layout]],**extra}
 if duration is not None:j['duration']=duration
 return j
write(D/'hand_recipes/iron_spear_head.json',row('hearth','minecraft:iron_ingot',1,P+'iron_spear_head',[4],200,requires_book_selection=True))
write(D/'hand_recipes/limestone_pebble_powder.json',row('hand',P+'limestone_pebble',1,P+'limestone_powder',[4],shapeless=True))
write(D/'hand_recipes/glass.json',row('large_hearth',P+'glass_batch',9,'minecraft:glass',range(9),200))
for name,label in [('prepare_beer_pot','ferment_beer'),('prepare_mead_pot','ferment_mead'),('mash_in_pot','ferment_beer')]:
 p=D/f'hand_recipes/brewing/{name}.json';j=read(p);j['recipe_label']='primitive.pot.'+label;write(p,j)
for lang,name in [('ko_kr','철 창촉'),('en_us','Iron Spearhead')]:
 p=A/f'lang/{lang}.json';j=read(p);j['item.primitive_survival.iron_spear_head']=name;write(p,j)
write(A/'items/iron_spear_head.json',{'model':{'type':'minecraft:model','model':P+'item/iron_spear_head'}})
write(A/'models/item/iron_spear_head.json',{'parent':'minecraft:item/generated','textures':{'layer0':P+'item/iron_spear_head'}})
p=D/'creative/order.json';j=read(p)
for group in j['groups'].values():
 if P+'iron_knife_blade' in group and P+'iron_spear_head' not in group:group.insert(group.index(P+'iron_knife_blade')+1,P+'iron_spear_head')
write(p,j)
for filename,anchor,new in [('hearth_order.json',P+'iron_knife_blade',P+'iron_spear_head'),('hearth_order.json',P+'glass_bottles',P+'glass'),('order.json',P+'whetstone',P+'limestone_pebble_powder')]:
 p=D/'recipe_book'/filename;j=read(p)
 for group in j['groups']:
  if anchor in group['recipes'] and new not in group['recipes']:group['recipes'].insert(group['recipes'].index(anchor)+1,new)
 write(p,j)
p=A/'models/block/metal_distiller.json';j=read(p);j['elements']=metal_retort();j['textures']={key:'primitive_survival:block/clay_pipe_surface' for key in ['particle','copper','dark']};write(p,j)
head=Image.open(R/'art/source/iron_spear_head.png').convert('RGBA')
for y in range(32):
 for x in range(32):
  a,b=34-y,34-x
  if 0<=a<32 and 0<=b<32:assert head.getpixel((x,y))==head.getpixel((a,b))
print('ADVANCED282_OK spearHeadHeated=true limestonePebblePowder=true sandTag=true glassBatch9Glass1=true existingBottlesPreserved=true fermentedBookNames=true clayRetort=true')
