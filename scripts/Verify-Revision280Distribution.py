"""Stew addition: preserve all prior art, recipes, prices, terrain and unrelated bytecode."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
from stew_280_data import ROASTS
R=Path(__file__).resolve().parents[1];OLD='0.27.14';NEW='0.28.0';A='assets/primitive_survival/';D='data/primitive_survival/'
FAMILIES={'ModComponents','PrimitiveSurvival','brewing/EdibleHerbs','brewing/PotBrews','crafting/HandCrafting','crafting/RecipeCatalog','crafting/RecipeInputs','crafting/RecipeLayout','metallurgy/FacilityBlockEntity'}
NEW_FAMILIES={'food/'+n for n in ['FoodRules','StewContents','StewItem','Stews','StewRecipes']}|{'mixin/EdibleEggMixin'}
RESOURCE={'fabric.mod.json','primitive_survival.mixins.json',A+'lang/ko_kr.json',A+'lang/en_us.json',D+'creative/order.json',D+'recipe_book/order.json',D+'recipe_book/hearth_order.json'}
names=['water_clay_bowl','stew','uncooked_stew']+[row[0] for row in ROASTS]
ADDED={A+folder+'/'+n+ext for n in names for folder,ext in [('items','.json'),('models/item','.json'),('textures/item','.png')]}
ADDED|={D+'recipe/'+prefix+n+'.json' for n,*_ in ROASTS for prefix in ['campfire_','roast_']}
ADDED|={D+'hand_recipes/food/stew_mix.json',D+'hand_recipes/food/stew_cook.json',D+'food/ingredients.json',D+'tags/item/chicken_eggs.json',D+'tags/item/stew_ingredients.json','assets/minecraft/lang/ko_kr.json'}
def jar(v):return next(R/f'dist/{folder}/primitive-survival-{v}.jar' for folder in ['mods','previous-mods'] if (R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def family(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] if n.startswith('dev/primitivesurvival/') and n.endswith('.class') else ''
def data(z,n):return json.loads(z.read(n))
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(output) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert not old-new,sorted(old-new)
  added=new-old;assert added==ADDED|{n for n in added if family(n) in NEW_FAMILIES},sorted(added^ADDED)
  assert NEW_FAMILIES=={family(n) for n in added if family(n)},'Unexpected or missing new bytecode families'
  changed={n for n in old&new if before.read(n)!=after.read(n)};assert all(n in RESOURCE or family(n) in FAMILIES for n in changed),sorted(changed)
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(data(z,'primitive_survival.mixins.json') for z in [before,after]);assert y['mixins'].count('EdibleEggMixin')==1;y['mixins'].remove('EdibleEggMixin');assert x==y
  for locale in ['ko_kr','en_us']:
   n=A+'lang/'+locale+'.json';x,y=(data(z,n) for z in [before,after]);assert all(k in y and v==y[k] for k,v in x.items()),'Existing translations changed'
   assert all(k.startswith(('primitive.stew.','item.primitive_survival.')) for k in y.keys()-x.keys())
  assert data(after,'assets/minecraft/lang/ko_kr.json')=={'item.minecraft.sweet_berries':'달콤 베리','item.minecraft.glow_berries':'발광 베리','block.minecraft.sea_pickle':'해삼'}
  n=D+'creative/order.json';x,y=(data(z,n) for z in [before,after]);group=y['groups']['food'];extra=['primitive_survival:'+n for n in names if n!='uncooked_stew'];assert all(group.count(n)==1 for n in extra)
  for n in extra:group.remove(n)
  assert x==y
  for filename,key in [('order.json','stew_mix'),('hearth_order.json','stew_cook')]:
   n=D+'recipe_book/'+filename;x,y=(data(z,n) for z in [before,after]);rows=[g['recipes'] for g in y['groups']];item='primitive_survival:food/'+key;assert sum(g.count(item) for g in rows)==1
   for g in rows:
    if item in g:g.remove(item)
   assert x==y
  prices=data(after,D+'settlements/values.json');assert len(prices)==182 and before.read(D+'settlements/values.json')==after.read(D+'settlements/values.json')
  pngs={n for n in old if n.endswith('.png')};assert len(pngs)==421 and all(before.read(n)==after.read(n) for n in pngs)
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md'};newdocs={'STEW.ko.md','SURVIVAL_INGREDIENTS.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}-{'overrides/'+n for n in newdocs}
  assert old==new and all(before.read(n)==after.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs|newdocs:assert after.read('overrides/'+n)==(R/n).read_bytes()
  assert after.read('overrides/mods/'+output.name)==output.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedPNGs=len(pngs),unchangedOtherClasses=frozen,allOtherDataRecipesModels182PricesPanningWorldgenExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision280-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION280_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
