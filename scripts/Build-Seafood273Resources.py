"""Additive seafood/campfire resources; no rewriting of unrelated artwork or recipes."""
from pathlib import Path
import json,sys
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets/primitive_survival';D=R/'src/main/resources/data/primitive_survival';CHECK='--check' in sys.argv
def read(p):return json.loads(p.read_text(encoding='utf8'))
def write(p,j):
 if CHECK:assert read(p)==j,str(p)
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(j,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
for n in ['seafood_meat','cooked_seafood_meat']:
 write(A/f'models/item/{n}.json',{'parent':'minecraft:item/generated','textures':{'layer0':'primitive_survival:item/'+n}})
 write(A/f'items/{n}.json',{'model':{'type':'minecraft:model','model':'primitive_survival:item/'+n}})
for locale,names in [('ko_kr',['해산물 고기','구운 해산물 고기']),('en_us',['Seafood Meat','Cooked Seafood Meat'])]:
 p=A/f'lang/{locale}.json';j=read(p)
 for n,name in zip(['seafood_meat','cooked_seafood_meat'],names):j['item.primitive_survival.'+n]=name
 write(p,j)
p=D/'creative/order.json';j=read(p)
for n in ['seafood_meat','cooked_seafood_meat']:
 if 'primitive_survival:'+n not in j['groups']['food']:j['groups']['food'].append('primitive_survival:'+n)
write(p,j)
for n in ['game_meat','venison','seafood_meat']:
 row={'type':'minecraft:campfire_cooking','cookingtime':600,'experience':.35,'category':'food','ingredient':'primitive_survival:'+n,'result':{'id':'primitive_survival:cooked_'+n}}
 write(D/f'recipe/campfire_{n}.json',row)
 if n=='seafood_meat':write(D/f'recipe/cook_{n}.json',{**row,'type':'minecraft:smelting','cookingtime':200})
print('SEAFOOD273_RESOURCES_OK foods2; nativeCampfire3; smelting1; original fish loot untouched')
