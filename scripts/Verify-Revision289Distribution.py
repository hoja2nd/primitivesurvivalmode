"""Freeze all data/art outside weapon input, NPC projectile boxes, material costs and wild horses."""
from pathlib import Path
from zipfile import ZipFile
from fractions import Fraction
import hashlib,json,os,subprocess,tempfile
R=Path(__file__).resolve().parents[1];OLD='0.28.8';NEW='0.28.9'
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack';composition='data/primitive_survival/settlements/metal_content.json'
 added={composition}|{'dev/primitivesurvival/'+n+'.class' for n in ['combat/WeaponInteractions','mixin/NpcProjectileHitboxMixin','mixin/NpcWeaponInteractionMixin','tribes/MetalEquipmentValue']}
 classes={'dev/primitivesurvival/'+n+'.class' for n in ['mixin/CampLivestockRideMixin','mixin/MountHorseMixin','mounts/MountState','mounts/MountState$2','mounts/Mounts','tribes/Mercenaries','tribes/Mercenaries$1','tribes/Mercenaries$Controller','tribes/TribeLoadouts','tribes/TribeNpc']}
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert new-old==added and not old-new,'Unexpected production additions/removals'
  changed={n for n in old if before.read(n)!=after.read(n)};assert changed==classes|{'fabric.mod.json','primitive_survival.mixins.json'},sorted(changed^(classes|{'fabric.mod.json','primitive_survival.mixins.json'}))
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(data(z,'primitive_survival.mixins.json') for z in [before,after]);assert y['mixins'][:2]==['NpcWeaponInteractionMixin','NpcProjectileHitboxMixin'];y['mixins']=y['mixins'][2:];assert x==y
  content=data(after,composition);assert content==json.loads((R/'src/main/resources'/composition).read_text()) and len(content)==77
  for material in ['iron','bronze','brass','gold','meteoric_iron']:
   ns='minecraft:' if material in ['iron','gold'] else 'primitive_survival:';prefix='golden' if material=='gold' else material
   for suffix,count in [('helmet',Fraction(45,4)),('chestplate',Fraction(18))]:
    row=content[ns+prefix+'_'+suffix];fragment='minecraft:'+material+'_nugget' if material in ['iron','gold'] else 'primitive_survival:'+material+('_chunk' if material=='meteoric_iron' else '_nugget')
    if material=='meteoric_iron':count=Fraction(5 if suffix=='helmet' else 8)
    assert set(row)=={fragment} and Fraction(row[fragment]['numerator'],row[fragment]['denominator'])==count
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new),'Tests in production JAR'
  png=sum(n.endswith('.png') for n in old);unchanged=sum(n.endswith('.class') and n not in changed for n in old)
  jdk=Path(os.environ.get('JAVA_HOME',''))/'bin/javap.exe'
  if not jdk.is_file():jdk=next((Path(os.environ['LOCALAPPDATA'])/'Programs/Eclipse Adoptium').glob('jdk-25*'))/'bin/javap.exe'
  with tempfile.TemporaryDirectory(prefix='primitive289-') as folder:
   for name in ['mounts/MountState$2','tribes/Mercenaries$1','tribes/Mercenaries$Controller']:
    outputs=[]
    for i,z in enumerate([before,after]):
     p=Path(folder)/str(i)/(name.rsplit('/',1)[-1]+'.class');p.parent.mkdir(exist_ok=True);p.write_bytes(z.read('dev/primitivesurvival/'+name+'.class'));outputs.append(subprocess.check_output([str(jdk),'-c','-p','-s',str(p)],text=True))
    assert outputs[0]==outputs[1],name+' unrelated native goal/controller changed'
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  x=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert x==y and all(before.read(n)==after.read(n) for n in x),'External pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 original=json.loads((R/'reports/runtime289-before.json').read_text());current={str(p.relative_to(R)).replace('\\','/'):hashlib.sha256(p.read_bytes()).hexdigest() for root in ['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources'] for p in (R/root).rglob('*') if p.is_file()};assert current==original,'Original user runtime changed'
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedRuntimeClasses=unchanged,unchangedAllPNG=png,allExistingRecipesModelsTranslationsPricesWorldgenPanningExact=True,weaponStatsSpeedsFirstAndThirdPersonMotionExact=True,metalCompositionEntries=len(content),otherGoalsAndMercenaryControllerInstructionsExact=True,originalRuntimeFilesExact=len(original),externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision289-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION289_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
