"""Freeze all recipes/assets/gameplay outside the hand recipe-book navigation repair."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os,subprocess,tempfile
R=Path(__file__).resolve().parents[1];OLD='0.28.4';NEW='0.28.5'
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def unchanged_inner_instructions(before,after):
 jdk=Path(os.environ.get('JAVA_HOME',''))/'bin/javap.exe'
 if not jdk.is_file():jdk=next((Path(os.environ['LOCALAPPDATA'])/'Programs/Eclipse Adoptium').glob('jdk-25*'))/'bin/javap.exe'
 names=['Bookmark','Ghost','RecipeButton']
 with tempfile.TemporaryDirectory(prefix='primitive285-') as folder:
  for name in names:
   outputs=[]
   for i,z in enumerate([before,after]):
    p=Path(folder)/str(i)/('InventoryRecipeBook$'+name+'.class');p.parent.mkdir(exist_ok=True);p.write_bytes(z.read('dev/primitivesurvival/client/'+p.name))
    outputs.append(subprocess.check_output([str(jdk),'-c','-p','-s',str(p)],text=True))
   assert outputs[0]==outputs[1],name+' instructions changed'
 return names
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert old==new,'Added/deleted runtime resources'
  changed={n for n in old if before.read(n)!=after.read(n)}
  expected={'fabric.mod.json','dev/primitivesurvival/crafting/RecipeBookPresentation.class'}|{'dev/primitivesurvival/client/InventoryRecipeBook'+suffix+'.class' for suffix in ['', '$View', '$Ghost', '$Bookmark', '$RecipeButton']}
  assert changed==expected,sorted(changed^expected)
  debug_only=unchanged_inner_instructions(before,after)
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  classes=sum(n.endswith('.class') and n not in changed for n in old);png=sum(n.endswith('.png') for n in old)
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new),'Tests in production JAR'
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(before.read(n)==after.read(n) for n in old),'External pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),unchangedRuntimeClasses=classes,innerClassesWithIdenticalInstructionsAndDescriptors=debug_only,unchangedAllPNG=png,allRecipesStatsPricesWorldgenPanningExact=True,allItemIDsModelsTranslationsExact=True,serverCraftingNetworkingPersistenceExact=True,externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision285-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION285_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
