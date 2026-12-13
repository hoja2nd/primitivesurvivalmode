"""Constrain the clay-pan recipe, hand grid returns and ingredient availability change."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os,subprocess,tempfile
R=Path(__file__).resolve().parents[1];OLD='0.28.5';NEW='0.28.6';A='assets/primitive_survival/'
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after])
  added={'dev/primitivesurvival/crafting/CraftingGridReturns.class','dev/primitivesurvival/mixin/CraftingGridReturnClickMixin.class'}
  assert new-old==added and not old-new,'Unexpected runtime additions/removals'
  changed={n for n in old if before.read(n)!=after.read(n)}
  classes={'dev/primitivesurvival/'+n+'.class' for n in ['crafting/HandCrafting','crafting/RecipeBookPresentation','mixin/InventoryMenuMixin','client/InventoryRecipeBook','client/InventoryRecipeBook$Ghost','client/InventoryRecipeBook$Bookmark','client/InventoryRecipeBook$RecipeButton']}
  recipe='data/primitive_survival/hand_recipes/sand_separator.json'
  resources={'fabric.mod.json','primitive_survival.mixins.json',recipe,A+'lang/ko_kr.json',A+'lang/en_us.json'}
  assert changed==classes|resources,sorted(changed^(classes|resources))
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(data(z,'primitive_survival.mixins.json') for z in [before,after]);x['mixins'].insert(x['mixins'].index('InventoryMenuMixin')+1,'CraftingGridReturnClickMixin');assert x==y
  for locale,value in [('ko_kr','기존 재료를 돌려놓을 공간이 없습니다.'),('en_us','No space to return the previous ingredients.')]:
   x,y=(data(z,A+'lang/'+locale+'.json') for z in [before,after]);assert y.pop('primitive.status.return_space')==value and x==y
  x,y=(data(z,recipe) for z in [before,after]);x['materials'][0]['count']=3;x['layouts']=[[dict(slot=i,count=1,ingredient=0) for i in [6,7,8]]];assert x==y
  jdk=Path(os.environ.get('JAVA_HOME',''))/'bin/javap.exe'
  if not jdk.is_file():jdk=next((Path(os.environ['LOCALAPPDATA'])/'Programs/Eclipse Adoptium').glob('jdk-25*'))/'bin/javap.exe'
  with tempfile.TemporaryDirectory(prefix='primitive286-') as folder:
   for name in ['Bookmark','RecipeButton']:
    outputs=[]
    for i,z in enumerate([before,after]):
     p=Path(folder)/str(i)/('InventoryRecipeBook$'+name+'.class');p.parent.mkdir(exist_ok=True);p.write_bytes(z.read('dev/primitivesurvival/client/'+p.name));outputs.append(subprocess.check_output([str(jdk),'-c','-p','-s',str(p)],text=True))
    assert outputs[0]==outputs[1],name+' instructions changed'
  unchanged_classes=sum(n.endswith('.class') and n not in changed for n in old);png=sum(n.endswith('.png') for n in old)
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new),'Tests in production JAR'
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  x=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert x==y and all(before.read(n)==after.read(n) for n in x),'External pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedRuntimeClasses=unchanged_classes,unchangedAllPNG=png,otherRecipesStatsPricesWorldgenPanningExact=True,allItemIDsModelsAndOldTranslationsExact=True,packetIDsAndCodecsAndPersistenceFormatExact=True,innerClassesWithIdenticalInstructionsAndDescriptors=['Bookmark','RecipeButton'],externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision286-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION286_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
