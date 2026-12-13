"""Freeze everything outside tribal crowd release, helmet hair and requested meteoric balance."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os,subprocess,tempfile
R=Path(__file__).resolve().parents[1];OLD='0.28.6';NEW='0.28.7'
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);added={'dev/primitivesurvival/tribes/TribeCrowding.class'}
  assert new-old==added and not old-new,'Unexpected runtime additions/removals'
  changed={n for n in old if before.read(n)!=after.read(n)}
  classes={'dev/primitivesurvival/'+n+'.class' for n in ['CombatRules','tribes/TribeLoadouts','tribes/TribeNpc','tribes/TribeNpc$1','tribes/TribeNpc$2','tribes/TribeNpc$3','client/TribeRenderer']}
  meteor='data/primitive_survival/equipment/meteoric_iron.json';weapons='data/primitive_survival/equipment/metal_weapons.json'
  assert changed==classes|{'fabric.mod.json',meteor,weapons},sorted(changed^(classes|{'fabric.mod.json',meteor,weapons}))
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(data(z,meteor) for z in [before,after]);x['knife'].update(base_damage=3,durability=375);x['armor'].update(helmet_defense=5,chest_defense=13);assert x==y
  x,y=(data(z,weapons) for z in [before,after]);x['materials']['meteoric_iron'].update(damage=9,durability=375);assert x==y
  jdk=Path(os.environ.get('JAVA_HOME',''))/'bin/javap.exe'
  if not jdk.is_file():jdk=next((Path(os.environ['LOCALAPPDATA'])/'Programs/Eclipse Adoptium').glob('jdk-25*'))/'bin/javap.exe'
  with tempfile.TemporaryDirectory(prefix='primitive287-') as folder:
   for name in ['TribeNpc$1','TribeNpc$2','TribeNpc$3']:
    outputs=[]
    for i,z in enumerate([before,after]):
     p=Path(folder)/str(i)/(name+'.class');p.parent.mkdir(exist_ok=True);p.write_bytes(z.read('dev/primitivesurvival/tribes/'+p.name));outputs.append(subprocess.check_output([str(jdk),'-c','-p','-s',str(p)],text=True))
    assert outputs[0]==outputs[1],name+' native goal instructions changed'
  unchanged_classes=sum(n.endswith('.class') and n not in changed for n in old);png=sum(n.endswith('.png') for n in old)
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new),'Tests in production JAR'
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  x=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert x==y and all(before.read(n)==after.read(n) for n in x),'External pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedRuntimeClasses=unchanged_classes,unchangedAllPNG=png,allRecipesModelsTranslationsPricesWorldgenPanningExact=True,otherWeaponsAndArmorStatsExact=True,nativeGoalsIdenticalInstructionsAndDescriptors=True,externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision287-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION287_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
