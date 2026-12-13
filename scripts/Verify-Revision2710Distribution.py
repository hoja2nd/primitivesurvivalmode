"""Scoped javelin/bridle/taming changes in0.27.10: exact preservation of all art, recipes, economy and unrelated classes."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.27.9';NEW='0.27.10';A='assets/primitive_survival/'
FAMILIES={'client/FirstPersonJavelinPose','client/RopeBridleLayer','mounts/MountState','mounts/MountRules'}
RULES='data/primitive_survival/mounts/default.json'
RESOURCE={'fabric.mod.json',RULES}

def jar(v):
 return next(R/f'dist/{folder}/primitive-survival-{v}.jar' for folder in ['mods','previous-mods'] if (R/f'dist/{folder}/primitive-survival-{v}.jar').exists())

def family(n):return n.startswith('dev/primitivesurvival/') and n.endswith('.class') and n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def data(z,n):return json.loads(z.read(n))

def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(output) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert old==new,sorted(old^new)
  changed={n for n in old if before.read(n)!=after.read(n)};assert all(n in RESOURCE or family(n) for n in changed),sorted(changed)
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(data(z,RULES) for z in [before,after]);assert x.pop('buck_speed')==1.7 and y.pop('buck_speed')==2.4 and x==y
  assert before.read('dev/primitivesurvival/carcass/CarcassEntity.class')==after.read('dev/primitivesurvival/carcass/CarcassEntity.class'),'The completed lava corpse behavior changed'
  pngs={n for n in old if n.endswith('.png')};assert len(pngs)==420 and all(before.read(n)==after.read(n) for n in pngs)
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new);frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(before.read(n)==after.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes()
  assert after.read('overrides/mods/'+output.name)==output.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),unchangedPNGs=len(pngs),unchangedOtherClasses=frozen,allOtherDataRecipesModels181PricesPanningWorldgenExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision2710-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION2710_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k!='changed'}))
if __name__=='__main__':main()
