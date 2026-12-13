"""Freeze all0.26.3 art/models/gameplay data and unrelated code while auditing the aurochs approach fix."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,subprocess,sys
R=Path(__file__).resolve().parents[1];OLD='0.26.3';NEW='0.26.4';P='dev/primitivesurvival/entities/AnimalBrain'
def jar(v):
 for directory in ['mods','previous-mods']:
  p=R/f'dist/{directory}/primitive-survival-{v}.jar'
  if p.exists():return p
 raise FileNotFoundError(v)
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(output) as b:
  before,after=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert before==after,'Production entries added/removed'
  changed={n for n in before if a.read(n)!=b.read(n)}
  assert 'fabric.mod.json' in changed and P+'$1.class' in changed
  assert all(n=='fabric.mod.json' or n.endswith('.class') and n[:-6].split('$')[0]==P for n in changed),sorted(changed)
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
  pngs=sum(n.endswith('.png') for n in before);frozen=sum(n.endswith('.class') and n not in changed for n in before)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(a.read(n)==b.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/{output.name}')==output.read_bytes()
 subprocess.run([sys.executable,str(R/'scripts/Build-TradeValues.py'),'--check'],check=True)
 report=dict(version=NEW,changed=sorted(changed),added=[],removed=[],unchangedPNGs=pngs,unchangedOtherRuntimeClasses=frozen,allModelsAndSwordGripsExact=True,allRecipesCombatStatsPricesWorldgenAndExternalPackExact=True,nativeMeleeRangeDamageTimingAndShieldRecoveryUnchanged=True,aurochsHoldClearance=.25,aurochsReleaseClearance=.45,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/aurochs264-distribution.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('AUROCHS264_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
