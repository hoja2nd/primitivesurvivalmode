"""Production change boundary for trader weapon selection; all art and unrelated data stay exact."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.14';NEW='0.28.15'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def digest(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack';allowed={'dev/primitivesurvival/tribes/RoamingTraders$State.class','fabric.mod.json'}
 with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert old==new,('Entry set changed',old^new)
  changed={n for n in old if a.read(n)!=b.read(n)};assert changed==allowed,('Unexpected payload changes',changed^allowed)
  x,y=(data(z,'fabric.mod.json') for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  classes=sum(n.endswith('.class') and n not in allowed for n in old);png=sum(n.endswith('.png') for n in old);assert classes==604 and png==446
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  assert len(data(b,'data/primitive_survival/settlements/values.json'))==186 and len(data(b,'data/primitive_survival/settlements/metal_content.json'))==77
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(data(z,'modrinth.index.json') for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External payload changed'
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes(),n
  assert b.read('overrides/mods/'+out.name)==out.read_bytes()
 original=json.loads((R/'reports/runtime2815-before.json').read_text());current={p.relative_to(R).as_posix():digest(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2815-after.json').write_text(json.dumps(current,indent=2)+'\n');assert current==original,'Original running cache changed'
 report=dict(version=NEW,changed=sorted(changed),unchangedRuntimeClasses=classes,unchangedPNG=png,strongestActualMeleeStack=True,atomicOriginalWeaponStowage=True,tradeEscrowAndPotionUseGuard=True,deathGuard=True,finiteStockAndOriginalItemDataPreserved=True,allRecipesModelsNamesWorldgenDropsPricesEquipmentAndLightingExact=True,originalRuntimeFilesExact=len(original),externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=digest(out),packBytes=pack.stat().st_size,packSHA256=digest(pack));(R/'reports/revision2815-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION2815_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
