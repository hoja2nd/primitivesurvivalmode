"""Compile only the requested forging, bronze equipment and book groups."""
from pathlib import Path
import json,sys
from weapon_283_data import patches,additions,P
R=Path(__file__).resolve().parents[1];D=R/'src/main/resources/data/primitive_survival';A=R/'src/main/resources/assets/primitive_survival';CHECK='--check' in sys.argv
def read(p):return json.loads(p.read_text(encoding='utf-8'))
def put(p,j):
 if CHECK:assert p.exists() and read(p)==j,p
 elif p.exists() and read(p)==j:return
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(j,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
existing={str(p.relative_to(D/'hand_recipes')).replace('\\','/').removesuffix('.json'):read(p) for p in (D/'hand_recipes').rglob('*.json')}
for name,row in (patches()|additions(existing)).items():put(D/f'hand_recipes/{name}.json',row)
names={'meteoric_iron_knife_blade':('운철 단검 날','Meteoric Iron Dagger Blade'),'meteoric_iron_longsword_blade':('운철 장검 날','Meteoric Iron Longsword Blade'),'bronze_spear_head':('청동 창촉','Bronze Spearhead'),'bronze_spear':('청동 창','Bronze Spear'),'bronze_axe_head':('청동 도끼 머리','Bronze Axe Head'),'bronze_axe':('청동 도끼','Bronze Axe')}
for name in names:
 if name!='bronze_spear':put(A/f'items/{name}.json',{'model':{'type':'minecraft:model','model':P+'item/'+name}})
 parent=P+'item/handheld_reversed' if name=='bronze_axe' else 'minecraft:item/handheld' if name=='bronze_spear' else 'minecraft:item/generated'
 # Copy the iron tool's exact model transforms/parents, changing its texture only.
 if name in ['bronze_axe','bronze_spear']:
  j=read(R/f'src/main/resources/assets/minecraft/models/item/iron_{name.split("_")[1]}.json') if (R/f'src/main/resources/assets/minecraft/models/item/iron_{name.split("_")[1]}.json').exists() else read(A/f'models/item/iron_{name.split("_")[1]}.json');j['textures']={'layer0':P+'item/'+name}
 else:j={'parent':parent,'textures':{'layer0':P+'item/'+name}}
 put(A/f'models/item/{name}.json',j)
native=read(R/'src/main/resources/assets/minecraft/items/iron_spear.json')
put(A/'items/bronze_spear.json',json.loads(json.dumps(native).replace('primitive_survival:item/iron_spear','primitive_survival:item/bronze_spear')))
j=read(A/'models/item/iron_spear_in_hand.json');j['textures']={'layer0':P+'item/bronze_spear'};put(A/'models/item/bronze_spear_in_hand.json',j)
for lang,index in [('ko_kr',0),('en_us',1)]:
 p=A/f'lang/{lang}.json';j=read(p)
 for name,labels in names.items():j['item.primitive_survival.'+name]=labels[index]
 j['primitive.category.cooking']='요리' if index==0 else 'Cooking';put(p,j)
for file,values in [('tools/axe',['bronze_axe']),('wooden_tool_remains',['bronze_axe','bronze_spear']),('sharpenable',['bronze_axe','bronze_spear'])]:
 p=D/f'tags/item/{file}.json';j=read(p)
 for name in values:
  if P+name not in j['values']:j['values'].append(P+name)
 put(p,j)
p=R/'src/main/resources/data/minecraft/tags/item/axes.json';j=read(p) if p.exists() else {'replace':False,'values':[]}
if P+'bronze_axe' not in j['values']:j['values'].append(P+'bronze_axe')
put(p,j)
p=D/'creative/order.json';j=read(p)
for anchor,items in [('primitive_survival:iron_spear_head',['bronze_spear_head']),('minecraft:iron_spear',['bronze_spear']),('primitive_survival:iron_axe_head',['bronze_axe_head']),('minecraft:iron_axe',['bronze_axe']),('primitive_survival:meteoric_iron_knife',['meteoric_iron_knife_blade']),('primitive_survival:meteoric_iron_longsword',['meteoric_iron_longsword_blade'])]:
 for group in j['groups'].values():
  if anchor in group:
   for name in items:
    if P+name not in group:group.insert(group.index(anchor)+1,P+name)
put(p,j)
p=D/'recipe_book/order.json';j=read(p)
for group in j['interchangeable_variants']:
 if group['label']=='primitive.recipe.javelin' and P+'bronze_javelin' not in group['recipes']:group['recipes'].append(P+'bronze_javelin')
 if group['label']=='primitive.recipe.sharpen':
  for name in ['bronze_axe','bronze_spear']:
   id=P+'sharpening/primitive_survival/'+name
   if id not in group['recipes']:group['recipes'].append(id)
for group in j['groups']:
 if P+'iron_spear' not in group['recipes'] and P+'stone_spear' in group['recipes']:group['recipes'] += [P+'iron_spear',P+'bronze_spear',P+'bronze_axe']
 if group['name']=='metalworking_and_iron_equipment':
  for name in ['bronze_axe','bronze_spear']:
   id=P+'sharpening/primitive_survival/'+name
   if id not in group['recipes']:group['recipes'].append(id)
put(p,j)
p=D/'recipe_book/hearth_order.json';j=read(p)
for group in j['groups']:
 ids=group['recipes']
 if P+'iron_knife_blade' in ids:
  for id in [P+n for n in ['meteoric_iron_knife_blade','meteoric_iron_longsword_blade','bronze_spear_head','bronze_axe_head','weapons/iron_longsword','weapons/bronze_longsword','weapons/bronze_knife']]:
   if id not in ids:ids.append(id)
put(p,j)
print('WEAPONS283_OK forgedBlades2=true directWeapons3=true bronzeSpearAxe=true javelins6=true sharpen10=true cookingCategory=true')
