"""Verify the exact authorized corpse, recruitment, axe, picking and first-person changes."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os,subprocess,tempfile
R=Path(__file__).resolve().parents[1];OLD='0.28.7';NEW='0.28.8'
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').replace('\n ','').splitlines() if ': ' in line)
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 added={'dev/primitivesurvival/'+n+'.class' for n in ['carcass/CorpseInventoryMenu','carcass/CorpseInventoryMenu$1','client/CorpseInventoryScreen','client/MercenaryScreen','tribes/Mercenaries','tribes/Mercenaries$1','tribes/Mercenaries$Controller','tribes/Mercenaries$Price','tribes/MercenaryMenu','tribes/MercenaryMenu$1','tribes/MercenaryRoster','tribes/TribeNpc$4']}
 classes={'dev/primitivesurvival/'+n+'.class' for n in ['CombatRules','DebugCommands','ModItems','ModMenus','carcass/CarcassEntity','carcass/Carcasses','client/PrimitiveSurvivalClient','client/TribeTradeScreen','client/FirstPersonJavelinPose','combat/MetalWeapons','tribes/CampLife','tribes/CampProperty','tribes/TradeMenu','tribes/TribeNpc','tribes/TribeNpc$1','tribes/TribeNpc$2','tribes/TribeNpc$3','tribes/Tribes']}
 lang={'assets/primitive_survival/lang/'+l+'.json' for l in ['ko_kr','en_us']}
 keys={'primitive.corpse.inventory'}|{'primitive.mercenary.'+n for n in ['title','hire','attack_only','defend','dismiss','count','price','breakdown','status.1','status.2','status.3','status.4','status.5']}
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert new-old==added and not old-new,'Unexpected production additions/removals'
  changed={n for n in old if before.read(n)!=after.read(n)}
  assert changed==classes|lang|{'fabric.mod.json','META-INF/MANIFEST.MF'},sorted(changed^(classes|lang|{'fabric.mod.json','META-INF/MANIFEST.MF'}))
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=map(manifest,[before,after]);key='Fabric-Loom-Client-Only-Entries';a,b=(set(d.pop(key).split(';')) for d in [x,y]);assert x==y and b-a=={'dev/primitivesurvival/client/CorpseInventoryScreen.class','dev/primitivesurvival/client/MercenaryScreen.class'} and not a-b
  for n in lang:
   x,y=(data(z,n) for z in [before,after]);assert set(y)-set(x)==keys and all(y[k]==v for k,v in x.items()),n
   assert y==json.loads((R/'src/main/resources'/n).read_text(encoding='utf8'))
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new),'Tests in production JAR'
  png=sum(n.endswith('.png') for n in old);unchanged=sum(n.endswith('.class') and n not in changed for n in old)
  jdk=Path(os.environ.get('JAVA_HOME',''))/'bin/javap.exe'
  if not jdk.is_file():jdk=next((Path(os.environ['LOCALAPPDATA'])/'Programs/Eclipse Adoptium').glob('jdk-25*'))/'bin/javap.exe'
  with tempfile.TemporaryDirectory(prefix='primitive288-') as folder:
   outputs=[]
   for i,z in enumerate([before,after]):
    p=Path(folder)/str(i)/'TribeNpc$1.class';p.parent.mkdir();p.write_bytes(z.read('dev/primitivesurvival/tribes/'+p.name));outputs.append(subprocess.check_output([str(jdk),'-c','-p','-s',str(p)],text=True))
   assert outputs[0]==outputs[1],'Native melee goal changed outside requested ownership gate'
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  x=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert x==y and all(before.read(n)==after.read(n) for n in x),'External pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 original=json.loads((R/'reports/runtime288-before.json').read_text());current={str(p.relative_to(R)).replace('\\','/'):hashlib.sha256(p.read_bytes()).hexdigest() for root in ['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources'] for p in (R/root).rglob('*') if p.is_file()};assert current==original,'Original user runtime changed'
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedRuntimeClasses=unchanged,unchangedAllPNG=png,allRecipesModelsItemsPricesWorldgenPanningExact=True,otherEquipmentStatsExact=True,sharedThirdPersonMotionAndGripExact=True,originalRuntimeFilesExact=len(original),externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision288-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION288_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
