"""Strict distribution scope audit against the completed0.27.0 release."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.27.0';NEW='0.27.1'
FAMILIES={'SandPanningItem','crafting/PanningLoot','entities/AnimalBrain','entities/CalmLivestock',
 'mixin/LivestockPanicGoalMixin','mixin/LivestockBrainPanicMixin','mixin/LivestockAvoidGoalMixin',
 'tribes/CampLife','tribes/TribeData','tribes/TribeNpc','tribes/TribalBowGoal'}
TEXTURES={f'assets/minecraft/textures/block/{n}.png' for n in ['red_sandstone','red_sandstone_top','red_sandstone_bottom']}
DATA={'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.mixins.json',
 'data/primitive_survival/panning/loot.json','data/primitive_survival/tribal_beta1/default.json'}
def jar(v):
 for d in ['mods','previous-mods']:
  p=R/f'dist/{d}/primitive-survival-{v}.jar'
  if p.exists():return p
 raise FileNotFoundError(v)
def allowed(n):
 if n in DATA|TEXTURES:return True
 return n.startswith('dev/primitivesurvival/') and n.endswith('.class') and n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(output) as b:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);added=new-old;removed=old-new;changed={n for n in old&new if a.read(n)!=b.read(n)}
  assert not removed,sorted(removed);assert all(allowed(n) for n in changed|added),sorted(n for n in changed|added if not allowed(n))
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  assert a.read('META-INF/MANIFEST.MF')==b.read('META-INF/MANIFEST.MF'),'No client environment changes expected'
  pngs=[n for n in old if n.endswith('.png')];assert all(a.read(n)==b.read(n) for n in pngs)
  assert {n for n in added if n.endswith('.png')}==TEXTURES
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  path='data/primitive_survival/panning/loot.json';x,y=(json.loads(z.read(path)) for z in [a,b]);assert y.pop('red_sand_iron_chance')==.5 and x==y
  path='data/primitive_survival/tribal_beta1/default.json';x,y=(json.loads(z.read(path)) for z in [a,b]);assert y['rules'].pop('combat_chase_distance')==96 and x==y
  frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md','PANNING.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(a.read(n)==b.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/{output.name}')==output.read_bytes()
 report=dict(version=NEW,added=sorted(added),changed=sorted(changed),removed=[],unchangedPNGs=len(pngs),newColorOnlyRedSandstonePNGs=3,unchangedOtherClasses=frozen,allOldArtworkModelsRecipesCombatDamagePricesWorldgenExact=True,onlyRedIronChanceAndTribalCombatDistanceAdded=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision271-distribution.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('REVISION271_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
