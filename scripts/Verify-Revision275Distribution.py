"""Strict 0.27.4 -> 0.27.5 scope and immutable runtime assets audit."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.27.4';NEW='0.27.5'
FAMILIES={'crafting/HandCrafting','crafting/RecipeLayout','mounts/MountState','mounts/Mounts','mounts/MountImpacts','tribes/CampArchitecture','tribes/CampLedger','tribes/CampLife','tribes/CampLivestock','tribes/CampPens','tribes/CampPlan','tribes/CampProperty','tribes/PenNavigation','tribes/TribeNpc','tribes/CampGrounding','mixin/CampLivestockRideMixin','mixin/MountImpactMixin','mixin/MountedTargetMeleeMixin','mixin/LivestockPenCollisionMixin','mixin/MountedClearanceMixin','mixin/LivestockPenPathMixin'}
RECIPE='data/primitive_survival/hand_recipes/bola.json';MOUNTS='data/primitive_survival/mounts/default.json';MIXINS='primitive_survival.mixins.json'
def jar(version):
 for directory in ['mods','previous-mods']:
  p=R/f'dist/{directory}/primitive-survival-{version}.jar'
  if p.exists():return p
 raise FileNotFoundError(version)
def family(name):return name.startswith('dev/primitivesurvival/') and name.endswith('.class') and name.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(output) as b:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);added=new-old;removed=old-new;assert not removed,sorted(removed);assert all(family(n) for n in added),sorted(added)
  changed={n for n in old&new if a.read(n)!=b.read(n)};assert all(n in {'fabric.mod.json',RECIPE,MOUNTS,MIXINS} or family(n) for n in changed),sorted(changed)
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(json.loads(z.read(RECIPE)) for z in [a,b]);assert x['materials'][0]['count']==2 and y['materials'][0]['count']==1 and y['materials'][1]['count']==3 and y['shapeless'] is True
  expected={'primitive_survival:'+p+'_pebble' for p in ['stone','chert','shale','granite','quartzite','hornfels','basalt','limestone','sandstone','obsidian']};assert set(y['materials'][1]['items'])==expected;y['materials']=x['materials'];assert x==y
  x,y=(json.loads(z.read(MOUNTS)) for z in [a,b]);extra={'impact_speed':.35,'impact_scale':10,'impact_max_damage':8,'impact_cooldown_ticks':20};assert all(y.pop(k)==v for k,v in extra.items()) and x==y
  x,y=(json.loads(z.read(MIXINS)) for z in [a,b]);extra=['CampLivestockRideMixin','MountedTargetMeleeMixin','MountImpactMixin','LivestockPenCollisionMixin'];assert y['mixins']==x['mixins']+extra;y['mixins']=x['mixins'];assert x==y
  pngs=sum(n.endswith('.png') for n in old);assert all(a.read(n)==b.read(n) for n in old if n.endswith('.png'));assert a.read('META-INF/MANIFEST.MF')==b.read('META-INF/MANIFEST.MF');assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs};old=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert old==new and all(a.read(n)==b.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/{output.name}')==output.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedPNGs=pngs,unchangedOtherClasses=frozen,allOtherDataModelsPricesPanningWorldgenExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest());(R/'reports/revision275-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION275_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
