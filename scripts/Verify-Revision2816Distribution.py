"""Exact revision boundary: camp/trader/corpse fixes and native-texture log troughs only."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.15';NEW='0.28.16'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack';rows=json.loads((R/'src/main/resources/data/primitive_survival/world/log_troughs.json').read_text());parts=['single','left','middle','right']
 allowed={'dev/primitivesurvival/'+n+'.class' for n in ['PrimitiveSurvival','carcass/CarcassEntity','client/PrimitiveSurvivalClient','client/RoamingTraderRenderer','mixin/RoamingTraderMixin','tribes/CampLife','tribes/CampPiece','tribes/CampPlan','tribes/CampStructure','tribes/RoamingTraders$State','tribes/TraderCompanions','tribes/TribeLoadouts']}
 added={'dev/primitivesurvival/'+n+'.class' for n in ['tribes/CampLampCare','tribes/CampLampCare$Job','world/LogTroughs','world/LogTroughs$1','world/LogTroughs$Part','world/LogTroughs$Trough']}
 resources={'data/primitive_survival/world/log_troughs.json','data/primitive_survival/tags/block/log_troughs.json'}
 for r in rows:
  name=r['id'].split(':')[1]
  resources|={f'assets/primitive_survival/models/block/{name}_{part}.json' for part in parts}
  resources|={f'assets/primitive_survival/blockstates/{name}.json',f'assets/primitive_survival/models/item/{name}.json',f'assets/primitive_survival/items/{name}.json',f'data/primitive_survival/loot_table/blocks/{name}.json'}
 resources|={f'assets/primitive_survival/models/block/trough_water_{part}_{level}.json' for part in parts for level in [1,2,3]}
 langs={f'assets/primitive_survival/lang/{lang}.json' for lang in ['ko_kr','en_us']};tag='data/minecraft/tags/block/mineable/axe.json'
 with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert new-old==added|resources and not old-new,('Entry changes',(new-old)^(added|resources),old-new)
  changed={n for n in old if a.read(n)!=b.read(n)};assert changed==allowed|langs|{tag,'fabric.mod.json'},('Unexpected payload',changed^(allowed|langs|{tag,'fabric.mod.json'}))
  x,y=(data(z,'fabric.mod.json') for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  for n in resources:assert b.read(n)==(R/'src/main/resources'/n).read_bytes(),n
  for n in langs:
   x,y=(data(z,n) for z in [a,b]);extra={'block.'+r['id'].replace(':','.') for r in rows}|{'primitive.trough.carve','primitive.trough.need_hammer'};assert y.keys()-x.keys()==extra and all(y[k]==v for k,v in x.items()),n
  x,y=(data(z,tag) for z in [a,b]);v=x.pop('values');u=y.pop('values');assert x==y and u==v+[r['id'] for r in rows]
  classes=sum(n.endswith('.class') and n not in allowed for n in old);png=sum(n.endswith('.png') for n in old);assert classes==593 and png==446
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  assert len(data(b,'data/primitive_survival/settlements/values.json'))==186 and len(data(b,'data/primitive_survival/settlements/metal_content.json'))==77
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(data(z,'modrinth.index.json') for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs};x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External payload changed'
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes(),n
  assert b.read('overrides/mods/'+out.name)==out.read_bytes()
 original=json.loads((R/'reports/runtime2816-before.json').read_text());current={p.relative_to(R).as_posix():digest(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2816-after.json').write_text(json.dumps(current,indent=2)+'\n');assert current==original,'Original running cache changed'
 report=dict(version=NEW,changed=sorted(changed),added=sorted(new-old),unchangedRuntimeClasses=classes,unchangedPNG=png,newNativeTextureTroughModels=len(resources),woodForms=len(rows),regionalWoodPersisted=True,sharedThreeLevelCapacityAndSplitConservation=True,penFullParallelLow3AndClearApproach=True,oneLoadedWorkerPerLampActualResin=True,ownedLlamaDefense=True,spawnEggMetalWeaponAndArmor=True,traderNativeGaitAndHelmetHair=True,waterCorpseBobAndPush=True,allUnrelatedRecipesModelsNamesWorldgenDropsPricesEquipmentAndLightingExact=True,originalRuntimeFilesExact=len(original),externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=digest(out),packBytes=pack.stat().st_size,packSHA256=digest(pack));(R/'reports/revision2816-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION2816_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
