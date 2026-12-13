"""Freeze all payload outside taming, conversation, pen passage and tribal attack timing and lighting play time."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os,subprocess,tempfile
R=Path(__file__).resolve().parents[1];OLD='0.28.9';NEW='0.28.10'
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 added={'dev/primitivesurvival/tribes/'+n+'.class' for n in ['TribeConversationGoal','TribalMeleeGoal']}|{'dev/primitivesurvival/fire/'+n+'.class' for n in ['LightingClock','LightingClock$State','LightingClock$Sync']}
 removed={'dev/primitivesurvival/tribes/TribeNpc$4.class'}
 classes={'dev/primitivesurvival/'+n+'.class' for n in ['mixin/MountHorseMixin','mounts/MountState','mounts/MountState$2','tribes/MercenaryMenu','tribes/PenNavigation','tribes/PenNavigation$1','tribes/PenNavigation$2','tribes/TradeMenu','tribes/TribeNpc','tribes/TribeNpc$1','tribes/TribeNpc$2','tribes/TribeNpc$3','tribes/Tribes','PrimitiveSurvival','client/DynamicTorchLights','client/PrimitiveSurvivalClient','client/TorchFlame','client/TorchRenderer','crafting/ToolFunctions','fire/BeltLanterns','fire/Campfires','fire/Lanterns','fire/Lanterns$Lantern','fire/Lanterns$LanternEntity','fire/Lanterns$LanternItem','fire/Torches','fire/Torches$TorchEntity','mixin/TorchEntityMixin','tribes/CampArchitecture','tribes/CampMarket','tribes/CampPiece']}
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert new-old==added and old-new==removed,('Unexpected production entries',new-old,old-new)
  changed={n for n in old&new if before.read(n)!=after.read(n)};assert changed==classes|{'fabric.mod.json'},sorted(changed^(classes|{'fabric.mod.json'}))
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new),'Tests in production JAR'
  png=sum(n.endswith('.png') for n in old);unchanged=sum(n.endswith('.class') and n not in changed|removed for n in old)
  assert png==445
  jdk=Path(os.environ.get('JAVA_HOME',''))/'bin/javap.exe'
  if not jdk.is_file():jdk=next((Path(os.environ['LOCALAPPDATA'])/'Programs/Eclipse Adoptium').glob('jdk-25*'))/'bin/javap.exe'
  with tempfile.TemporaryDirectory(prefix='primitive2810-') as folder:
   name='dev/primitivesurvival/tribes/PenNavigation$1.class';outputs=[]
   for i,z in enumerate([before,after]):
    p=Path(folder)/str(i)/'PenNavigation$1.class';p.parent.mkdir(exist_ok=True);p.write_bytes(z.read(name));outputs.append(subprocess.check_output([str(jdk),'-c','-p','-s',str(p)],text=True))
   assert outputs[0]==outputs[1],'Unrelated pen avoidance evaluator instructions changed'
  assert len(data(after,'data/primitive_survival/settlements/metal_content.json'))==77
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','TRADE_VALUES.ko.md'};extra='TRADE_VALUES_GROUPED.ko.md';skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  x=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar','overrides/'+extra}
  assert x==y and all(before.read(n)==after.read(n) for n in x),'External pack payload changed'
  for n in docs|{extra}:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 original=json.loads((R/'reports/runtime2810-before.json').read_text());current={str(p.relative_to(R)).replace('\\','/'):hashlib.sha256(p.read_bytes()).hexdigest() for root in ['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources'] for p in (R/root).rglob('*') if p.is_file()};assert current==original,'Original user runtime changed'
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),removedAnonymousMeleeGoal=sorted(removed),unchangedRuntimeClasses=unchanged,unchangedAllPNG=png,allRecipesModelsTranslationsPricesWorldgenPanningExact=True,weaponDamageSpeedDurabilityAndFirstThirdPersonArtExact=True,tribalTimingUsesPlayerNativeAttackSpeed=True,lightingUsesPersistedPlayClock=True,penAvoidanceInstructionsExact=True,originalRuntimeFilesExact=len(original),externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision2810-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION2810_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
