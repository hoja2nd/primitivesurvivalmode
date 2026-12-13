"""Strict0.27.3 ->0.27.4: meteorite longsword damage and bat bodies only."""
from pathlib import Path
from zipfile import ZipFile
import json,hashlib
R=Path(__file__).resolve().parents[1];OLD='0.27.3';NEW='0.27.4'
FAMILIES={'CombatRules','carcass/Carcasses','mixin/CarcassDropsMixin','client/CarcassRenderer'}
DATA='data/primitive_survival/equipment/metal_weapons.json'
def jar(v):
 for folder in ['mods','previous-mods']:
  p=R/f'dist/{folder}/primitive-survival-{v}.jar'
  if p.exists():return p
 raise FileNotFoundError(v)
def family(n):return n.startswith('dev/primitivesurvival/') and n.endswith('.class') and n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(output) as b:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert old==new,'No production entries may be added or removed'
  changed={n for n in old if a.read(n)!=b.read(n)};assert all(n in {'fabric.mod.json',DATA} or family(n) for n in changed),sorted(changed)
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(json.loads(z.read(DATA)) for z in [a,b]);assert x['materials']['meteoric_iron']['damage']==5 and y['materials']['meteoric_iron']['damage']==8;y['materials']['meteoric_iron']['damage']=5;assert x==y
  pngs=sum(n.endswith('.png') for n in old);assert all(a.read(n)==b.read(n) for n in old if n.endswith('.png'))
  assert a.read('META-INF/MANIFEST.MF')==b.read('META-INF/MANIFEST.MF');assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','METAL_WEAPONS.ko.md','ENTITIES.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs};old=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert old==new and all(a.read(n)==b.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/{output.name}')==output.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=[],removed=[],unchangedPNGs=pngs,unchangedOtherClasses=frozen,allModelsRecipes181PricesPanningAndWorldgenExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest());(R/'reports/revision274-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION274_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
