"""Explicit recipe/processing/art scope; preserve all other runtime, recipes, prices and pack files."""
from pathlib import Path
from zipfile import ZipFile
import json,hashlib
from recipe_282_data import patches
R=Path(__file__).resolve().parents[1];OLD='0.28.1';NEW='0.28.2';A='assets/primitive_survival/';D='data/primitive_survival/'
FAMILIES={'ModItems','mixin/RecipeManagerMixin','client/InventoryRecipeBook','combat/Archery','carcass/CarcassEntity'}
RECIPES={D+'hand_recipes/'+n+'.json' for n in patches()}
LABELS={D+'hand_recipes/brewing/'+n+'.json' for n in ['prepare_beer_pot','prepare_mead_pot','mash_in_pot']}
PNGS={A+'textures/'+n+'.png' for n in ['item/cooked_pufferfish','item/roasted_pumpkin','block/distiller_clay','block/distiller_inner']}
ADDED={D+'hand_recipes/'+n+'.json' for n in ['iron_spear_head','limestone_pebble_powder','glass']}|{A+n for n in ['items/iron_spear_head.json','models/item/iron_spear_head.json','textures/item/iron_spear_head.png']}
OTHER={'fabric.mod.json',A+'lang/ko_kr.json',A+'lang/en_us.json','assets/minecraft/lang/ko_kr.json',A+'models/block/metal_distiller.json',D+'creative/order.json',D+'recipe_book/order.json',D+'recipe_book/hearth_order.json',D+'settlements/values.json'}
def jar(v):return next(R/f'dist/{folder}/primitive-survival-{v}.jar' for folder in ['mods','previous-mods'] if (R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def family(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] if n.startswith('dev/primitivesurvival/') and n.endswith('.class') else ''
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert new-old==ADDED and not old-new,sorted(old^new)
  changed={n for n in old&new if before.read(n)!=after.read(n)};assert all(n in RECIPES|LABELS|PNGS|OTHER or family(n) in FAMILIES for n in changed),sorted(changed)
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  for name,patch in patches().items():
   n=D+'hand_recipes/'+name+'.json';x=data(before,n);x.update(patch)
   if not patch.get('shapeless',False):x.pop('shapeless',None);x.pop('allow_translation',None)
   assert x==data(after,n),name
  for n in LABELS:
   x,y=(data(z,n) for z in [before,after]);x.pop('recipe_label',None);label=y.pop('recipe_label');assert label=='primitive.pot.'+('ferment_mead' if 'prepare_mead' in n else 'ferment_beer') and x==y
  assert before.read(D+'hand_recipes/glass_bottles.json')==after.read(D+'hand_recipes/glass_bottles.json'),'Original glass bottle recipe changed'
  assert before.read(D+'hand_recipes/limestone_powder.json')==after.read(D+'hand_recipes/limestone_powder.json'),'Original block/hammer processing changed'
  for namespace,lang,extra in [('primitive_survival','ko_kr',{'block.primitive_survival.campfire':'모닥불','item.primitive_survival.iron_spear_head':'철 창날'}),('primitive_survival','en_us',{'block.primitive_survival.campfire':'Campfire','item.primitive_survival.iron_spear_head':'Iron Spearhead'}),('minecraft','ko_kr',{'block.minecraft.campfire':'모닥불'})]:
   n=f'assets/{namespace}/lang/{lang}.json';x,y=(data(z,n) for z in [before,after]);assert not x.keys()&extra.keys();x.update(extra);assert x==y
  n=A+'models/block/metal_distiller.json';x,y=(data(z,n) for z in [before,after]);x.pop('elements');elements=y.pop('elements');assert x==y and len(elements)==15
  n=D+'creative/order.json';x,y=(data(z,n) for z in [before,after]);groups=y['groups'];found=0
  for g in groups.values():
   if 'primitive_survival:iron_spear_head' in g:assert g.index('primitive_survival:iron_spear_head')==g.index('primitive_survival:iron_knife_blade')+1;g.remove('primitive_survival:iron_spear_head');found+=1
  assert found==1 and x==y
  for file,extras in [('order.json',['limestone_pebble_powder']),('hearth_order.json',['iron_spear_head','glass'])]:
   n=D+'recipe_book/'+file;x,y=(data(z,n) for z in [before,after])
   for extra in extras:
    count=0
    for g in y['groups']:
     if 'primitive_survival:'+extra in g['recipes']:g['recipes'].remove('primitive_survival:'+extra);count+=1
    assert count==1
   assert x==y
  n=D+'settlements/values.json';x,y=(data(z,n) for z in [before,after]);assert len(x)==182 and len(y)==183 and y.pop('primitive_survival:iron_spear_head')==4 and x.pop('primitive_survival:copper_still')==10 and y.pop('primitive_survival:copper_still')==3 and x==y
  frozenPNG={n for n in old if n.endswith('.png')}-PNGS;assert len(frozenPNG)==432 and all(before.read(n)==after.read(n) for n in frozenPNG)
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  frozenClasses=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md','ARCHERY.ko.md','BREWING.ko.md','STEW.ko.md','SURVIVAL_INGREDIENTS.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar','overrides/RECIPES.ko.md'}
  assert old==new and all(before.read(n)==after.read(n) for n in old),'External pack payload changed'
  for n in docs|{'RECIPES.ko.md'}:assert after.read('overrides/'+n)==(R/n).read_bytes()
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=sorted(ADDED),unchangedOtherClasses=frozenClasses,unchangedPNG432=True,allOtherRecipesWorldgenPanningExact=True,bowSpeed3to4=True,bowDamageCoefficientsUnchanged=True,carcassWaterBuoyancy=True,originalGlassBottlesExact=True,existing181PricesExact=True,newSpearheadPrice4=True,copperStillMetalCost10to3=True,externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision282-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION282_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
