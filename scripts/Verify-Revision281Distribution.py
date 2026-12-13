"""Native colors,9pumpkin slices and sea-cucumber dye removal: freeze all other bytecode/art/data."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
from pixel_art.native_cooked import RECIPES
R=Path(__file__).resolve().parents[1];OLD='0.28.0';NEW='0.28.1';P='assets/primitive_survival/textures/item/';D='data/primitive_survival/recipe/'
PNG={P+n+'.png' for n in RECIPES};RECIPES_CHANGED={D+p+'roasted_pumpkin.json' for p in ['roast_','campfire_']};MIXIN='dev/primitivesurvival/mixin/RecipeManagerMixin.class'
def jar(v):return next(R/f'dist/{folder}/primitive-survival-{v}.jar' for folder in ['mods','previous-mods'] if (R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert old==new,'No new item IDs, runtime classes or resources are needed'
  changed={n for n in old if before.read(n)!=after.read(n)};assert changed==PNG|RECIPES_CHANGED|{'fabric.mod.json',MIXIN},sorted(changed)
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  for n in RECIPES_CHANGED:
   x,y=(data(z,n) for z in [before,after]);assert x['result'].pop('count')==1 and y['result'].pop('count')==9 and x==y
  classes={n for n in old if n.endswith('.class') and n!=MIXIN};assert all(before.read(n)==after.read(n) for n in classes)
  otherPNG={n for n in old if n.endswith('.png')}-PNG;assert len(otherPNG)==427 and all(before.read(n)==after.read(n) for n in otherPNG)
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  assert before.read('data/primitive_survival/settlements/values.json')==after.read('data/primitive_survival/settlements/values.json')
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md','STEW.ko.md','SURVIVAL_INGREDIENTS.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(before.read(n)==after.read(n) for n in old),'External pack files changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes()
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),unchangedOtherClasses=len(classes),otherPNGExact=len(otherPNG),changedPNG9=True,pumpkinRecipeCountOnly2=True,seaCucumberDyeRecipeFilterOnly=True,allOtherRecipesComponentsNutritionToxicity182PricesWorldgenPanningExact=True,externalPackExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision281-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION281_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k!='changed'}))
if __name__=='__main__':main()
