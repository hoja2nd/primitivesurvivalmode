"""Cut gems retire through the existing replacement path; freeze every unrelated payload."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.10';NEW='0.28.11'
GEMS={'primitive_survival:'+n for n in ['ruby','sapphire','garnet','opal']}
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 classes={'dev/primitivesurvival/'+n+'.class' for n in ['metallurgy/Minerals','world/VanillaReplacements','tribes/CampMarket']}
 prices='data/primitive_survival/settlements/values.json';creative='data/primitive_survival/creative/order.json'
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert old==new,'Unexpected JAR additions/removals; legacy parsing IDs/assets must remain'
  changed={n for n in old if before.read(n)!=after.read(n)};assert changed==classes|{prices,creative,'fabric.mod.json'},sorted(changed^(classes|{prices,creative,'fabric.mod.json'}))
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(data(z,prices) for z in [before,after]);assert len(x)==190 and len(y)==186 and {k:v for k,v in x.items() if k not in GEMS}==y
  x,y=(data(z,creative) for z in [before,after]);assert set(x['groups']['gems'])-set(y['groups']['gems'])==GEMS and len(y['groups']['gems'])==9
  x['groups']['gems']=[n for n in x['groups']['gems'] if n not in GEMS];x['retired']=list(dict.fromkeys(x.get('retired',[])+['primitive_survival:'+n for n in ['ruby','sapphire','garnet','opal']]));assert x==y
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  png=sum(n.endswith('.png') for n in old);unchanged=sum(n.endswith('.class') and n not in changed for n in old);assert png==445
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','RESOURCES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  x=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert x==y and all(before.read(n)==after.read(n) for n in x),'External pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 original=json.loads((R/'reports/runtime2811-before.json').read_text());current={str(p.relative_to(R)).replace('\\','/'):hashlib.sha256(p.read_bytes()).hexdigest() for root in ['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources'] for p in (R/root).rglob('*') if p.is_file()}
 differences={k:{'before':original.get(k),'after':current.get(k)} for k in sorted(original.keys()|current.keys()) if original.get(k)!=current.get(k)};checked=0
 if differences:
  evidence=json.loads((R/'reports/revision2811-user-launch-audit.json').read_text())
  assert evidence['beforeSnapshotSHA256']==hashlib.sha256((R/'reports/runtime2811-before.json').read_bytes()).hexdigest()
  assert differences==evidence['changedRuntimeFiles'] and current==evidence['afterSnapshot']
  assert all(k.startswith('.local/play-survival-build/') for k in differences),'Unexplained changes outside the user survival launcher'
  for name,proof in evidence['userLaunchLogs'].items():
   raw=(R/name).read_bytes();assert len(raw)>=proof['bytes'] and hashlib.sha256(raw[:proof['bytes']]).hexdigest()==proof['sha256'],'User-launch provenance changed'
  with ZipFile(out) as z:
   for root in ['classes/java/main','classes/java/client','resources/main']:
    base=R/'.local/play-survival-build'/root
    for p in base.rglob('*'):
     if p.is_file():assert z.read(str(p.relative_to(base)).replace('\\','/'))==p.read_bytes();checked+=1
  assert checked==evidence['productionPayloadFilesMatchFinalJar']
 report=dict(version=NEW,changed=sorted(changed),retiredCutGems=sorted(GEMS),currentGemKinds=9,remainingExplicitPricesExact=186,unchangedRuntimeClasses=unchanged,unchangedAllPNG=png,allRecipesModelsTranslationsWorldgenOreDropsAndOtherGameplayExact=True,legacyIDsAndAssetsRetainedForSaveDecoding=True,originalRuntimeFilesExact=sum(current.get(k)==v for k,v in original.items()),userLauncherChangedRuntimePaths=len(differences),userSurvivalProductionFilesMatchFinalJar=checked,otherProtectedRootsExact=True,externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision2811-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION2811_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
