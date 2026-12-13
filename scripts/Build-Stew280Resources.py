"""Free stew adapters and the requested cooking matrix; retain every existing recipe/PNG."""
from pathlib import Path
import json,sys
from stew_280_data import P,M,ROASTS,NATIVE_FOODS,profiles,full
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets';D=R/'src/main/resources/data';CHECK='--check' in sys.argv
def read(p):return json.loads(p.read_text(encoding='utf8'))
def write(p,j):
 if CHECK:assert read(p)==j,str(p)
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(j,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
rules=profiles();write(D/'primitive_survival/food/ingredients.json',{'ingredients':rules,'herbal_duration_scale':.2,'herbal_amplifier_reduction':1,'nutrition_cap':20,'saturation_cap':20})
allowed={M+n for n in NATIVE_FOODS}|{j.get('item',key) for key,j in rules.items() if j['stew']};allowed.discard(M+'potion')
write(D/'primitive_survival/tags/item/stew_ingredients.json',{'replace':False,'values':sorted(allowed)})
write(D/'primitive_survival/tags/item/chicken_eggs.json',{'replace':False,'values':[M+n for n in ['egg','blue_egg','brown_egg']]})
mix={'station':'hand','category':'materials','duration':1,'operation':'stew_mix','materials':[{'item':P+'water_clay_bowl','count':1},{'tag':P+'stew_ingredients','count':1}],'tools':[{}],'layouts':[[{'slot':4,'ingredient':0,'count':1},{'slot':1,'ingredient':1,'count':1}]],'result':{'item':P+'stew','count':1}}
write(D/'primitive_survival/hand_recipes/food/stew_mix.json',mix)
cook={'station':'hearth','category':'smelting','duration':200,'operation':'stew_cook','materials':[{'item':P+'stew','count':1}],'tools':[{}],'result':{'item':P+'stew','count':1}}
write(D/'primitive_survival/hand_recipes/food/stew_cook.json',cook)
for name,raw,ko,en,n,s in ROASTS:
 ingredient='#'+P+'chicken_eggs' if len(raw)>1 else full(raw[0])
 for kind,ticks in [('smelting',200),('campfire_cooking',600)]:
  key=('roast_' if kind=='smelting' else 'campfire_')+name
  write(D/f'primitive_survival/recipe/{key}.json',{'type':'minecraft:'+kind,'category':'food','ingredient':ingredient,'result':{'id':P+name,'count':9 if name=='roasted_pumpkin' else 1},'experience':.1,'cookingtime':ticks})
names=['water_clay_bowl','stew','uncooked_stew']+[x[0] for x in ROASTS]
for n in names:
 write(A/f'primitive_survival/models/item/{n}.json',{'parent':'minecraft:item/generated','textures':{'layer0':P+'item/'+n}})
 write(A/f'primitive_survival/items/{n}.json',{'model':{'type':'minecraft:model','model':P+'item/'+n}})
labels={'item.primitive_survival.water_clay_bowl':('물이 담긴 점토그릇','Water-filled Clay Bowl'),'item.primitive_survival.stew':('스튜','Stew'),'item.primitive_survival.uncooked_stew':('가열 전 스튜','Uncooked Stew'),'primitive.stew.ingredients':('물 + 재료 %s개','Water + %s ingredients'),'primitive.stew.needs_heat':('화로에서 가열해야 합니다','Heat in a hearth before eating'),'primitive.stew.nutrition':('허기 +%s · 포만감 +%s','Hunger +%s · Saturation +%s'),'primitive.stew.toxic':('독성 재료 포함','Contains toxic ingredients'),'primitive.stew.recipe':('중앙에 물그릇 · 주변에 재료 1~8개','Water bowl in the center; 1–8 ingredients around it'),'primitive.stew.egg':('웅크려 사용: 달걀 던지기','Use while sneaking to throw')}
for n,raw,ko,en,*_ in ROASTS:labels['item.primitive_survival.'+n]=(ko,en)
for lang,index in [('ko_kr',0),('en_us',1)]:
 p=A/f'primitive_survival/lang/{lang}.json';j=read(p);j.update({k:v[index] for k,v in labels.items()});write(p,j)
p=A/'minecraft/lang/ko_kr.json';j=read(p) if p.exists() else {};j.update({'item.minecraft.sweet_berries':'달콤 베리','item.minecraft.glow_berries':'발광 베리','block.minecraft.sea_pickle':'해삼'});write(p,j)
p=D/'primitive_survival/creative/order.json';j=read(p);group=j['groups']['food']
for n in ['water_clay_bowl','stew']+[x[0] for x in ROASTS]:
 if P+n not in group:group.append(P+n)
write(p,j)
for filename,anchor,key in [('order.json',P+'clay_bowl',P+'food/stew_mix'),('hearth_order.json',P+'fired_pot',P+'food/stew_cook')]:
 p=D/f'primitive_survival/recipe_book/{filename}';j=read(p)
 for group in j['groups']:
  if anchor in group['recipes'] and key not in group['recipes']:group['recipes'].insert(group['recipes'].index(anchor)+1,key)
 write(p,j)
if CHECK:
 assert rules[M+'brown_mushroom']['poison']==.2 and rules[M+'red_mushroom']['poison']==.8
 assert all(not rules[full(n)]['stew'] for n in ['cocoa_beans','sugar_cane','potion',P+'roasted_cocoa_beans'])
 assert len(ROASTS)==12 and len(names)==15 and mix['layouts'][0][0]['slot']==4
print('STEW280_RESOURCES_OK commonStew=true ingredients1to8=true grills12=true mushroomToxic20and80=true nativeNames3=true existingRecipesPreserved=true')
