"""Strict 0.28.2 -> 0.28.3 runtime/resource boundary for the current requests."""
from pathlib import Path
from zipfile import ZipFile
import json,hashlib
from weapon_283_data import patches,additions
R=Path(__file__).resolve().parents[1];OLD='0.28.2';NEW='0.28.3';A='assets/primitive_survival/';D='data/primitive_survival/'
FAMILIES={'ModItems','ModComponents','CombatRules','combat/MetalWeapons','combat/Javelins','metallurgy/MeteoricIron','metallurgy/FacilityBlockEntity','crafting/CraftingEngine','crafting/RecipeLayout','crafting/RecipeCatalog','crafting/RecipeBookNavigation','crafting/RecipeBookPresentation','crafting/HandCrafting','mixin/ToolStackMixin','client/InventoryRecipeBook'}
ITEMS=['meteoric_iron_knife_blade','meteoric_iron_longsword_blade','bronze_spear_head','bronze_axe_head','bronze_spear','bronze_axe','bronze_javelin','bronze_dart']
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def read(z,n):return json.loads(z.read(n))
def family(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] if n.startswith('dev/primitivesurvival/') and n.endswith('.class') else ''
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 source={str(p.relative_to(R/'src/main/resources/data/primitive_survival/hand_recipes')).replace('\\','/').removesuffix('.json'):json.loads(p.read_text(encoding='utf-8')) for p in (R/'src/main/resources/data/primitive_survival/hand_recipes').rglob('*.json')}
 newRecipes=additions(source)
 added={A+kind+'/'+n+'.json' for n in ITEMS for kind in ['items','models/item']}|{A+'textures/item/'+n+'.png' for n in ITEMS}|{A+'models/item/bronze_spear_in_hand.json','data/minecraft/tags/item/axes.json'}|{D+'hand_recipes/'+n+'.json' for n in newRecipes}
 removed={'dev/primitivesurvival/crafting/ResinCoating.class',D+'tags/item/resin_coatable.json'}
 resources={'fabric.mod.json',A+'lang/ko_kr.json',A+'lang/en_us.json',A+'textures/item/iron_spear_head.png',D+'creative/order.json',D+'recipe_book/order.json',D+'recipe_book/hearth_order.json',D+'settlements/values.json'}|{D+'tags/item/'+n+'.json' for n in ['tools/axe','wooden_tool_remains','sharpenable']}|{D+'hand_recipes/'+n+'.json' for n in ['bola',*patches()]}
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert new-old==added,sorted((new-old)^added);assert old-new==removed,sorted((old-new)^removed)
  changed={n for n in old&new if before.read(n)!=after.read(n)};assert all(n in resources or family(n) in FAMILIES for n in changed),sorted(n for n in changed if n not in resources and family(n) not in FAMILIES)
  for name,row in (patches()|newRecipes).items():assert read(after,D+'hand_recipes/'+name+'.json')==row,name
  for n in [n for n in old if n.endswith('.png') and n!=A+'textures/item/iron_spear_head.png']:assert before.read(n)==after.read(n),n
  for n in [n for n in old&new if n.startswith(D+'hand_recipes/') and n not in resources]:assert before.read(n)==after.read(n),n
  pricesBefore=read(before,D+'settlements/values.json');pricesAfter=read(after,D+'settlements/values.json');assert len(pricesBefore)==183 and len(pricesAfter)==190
  priceDiff={k:[pricesBefore[k],pricesAfter[k]] for k in pricesBefore.keys()&pricesAfter.keys() if pricesBefore[k]!=pricesAfter[k]};assert priceDiff=={'primitive_survival:bronze_knife':[4.0,8.0],'primitive_survival:meteoric_iron_knife':[200.0,100.0]}
  for lang in ['ko_kr','en_us']:
   x,y=(read(z,A+'lang/'+lang+'.json') for z in [before,after]);assert all(y[k]==v for k,v in x.items()),'Existing translations changed'
  for n in ['book_interchangeable','book_cooking']:assert n.encode() in after.read('dev/primitivesurvival/crafting/RecipeCatalog.class')
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  frozenClasses=sum(n.endswith('.class') and n not in changed and n in new for n in old);frozenPNG=sum(n.endswith('.png') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(read(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md','ARCHERY.ko.md','BREWING.ko.md','STEW.ko.md','SURVIVAL_INGREDIENTS.ko.md','RECIPES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert old==new and all(before.read(n)==after.read(n) for n in old),'External pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOtherClasses=frozenClasses,unchangedOldPNG=frozenPNG,unrelatedRecipesWorldgenPanningExact=True,archeryAndCarcassExact=True,existing181PricesExact=True,requestedPriceChanges=priceDiff,externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision283-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION283_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added','removed']}))
if __name__=='__main__':main()
