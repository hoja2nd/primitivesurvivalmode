"""Unfired/fired clay bowls in0.27.14: exact preservation of all art, recipes, economy and unrelated classes."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.27.13';NEW='0.27.14';A='assets/primitive_survival/'
FAMILIES={'ModItems'}
RESOURCE={'fabric.mod.json',A+'lang/ko_kr.json',A+'lang/en_us.json','data/primitive_survival/creative/order.json','data/primitive_survival/settlements/values.json'}
ADDED={A+'items/fired_bowl.json',A+'models/item/fired_bowl.json',A+'textures/item/fired_bowl.png','data/primitive_survival/recipe/clay_bowl_firing.json'}

def jar(v):
 return next(R/f'dist/{folder}/primitive-survival-{v}.jar' for folder in ['mods','previous-mods'] if (R/f'dist/{folder}/primitive-survival-{v}.jar').exists())

def family(n):return n.startswith('dev/primitivesurvival/') and n.endswith('.class') and n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def data(z,n):return json.loads(z.read(n))

def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(output) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert new-old==ADDED and not old-new,sorted(old^new)
  changed={n for n in old&new if before.read(n)!=after.read(n)};assert all(n in RESOURCE or family(n) for n in changed),sorted(changed)
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  for locale,raw,fired,previous in [('ko_kr','굽지 않은 점토그릇','점토그릇','점토 그릇'),('en_us','Unfired Clay Bowl','Clay Bowl','Clay Bowl')]:
   n=A+'lang/'+locale+'.json';x,y=(data(z,n) for z in [before,after]);assert x.pop('item.primitive_survival.clay_bowl')==previous;assert y.pop('item.primitive_survival.clay_bowl')==raw and y.pop('item.primitive_survival.fired_bowl')==fired and x==y
  n='data/primitive_survival/creative/order.json';x,y=(data(z,n) for z in [before,after]);g=y['groups']['fire_and_pottery'];assert g.count('primitive_survival:fired_bowl')==1 and g.index('primitive_survival:fired_bowl')==g.index('primitive_survival:clay_bowl')+1;g.remove('primitive_survival:fired_bowl');assert x==y
  n='data/primitive_survival/settlements/values.json';x,y=(data(z,n) for z in [before,after]);assert len(x)==181 and y.pop('primitive_survival:fired_bowl')==.2 and x==y
  pngs={n for n in old if n.endswith('.png')};assert len(pngs)==420 and all(before.read(n)==after.read(n) for n in pngs)
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new);frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(before.read(n)==after.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes()
  assert after.read('overrides/mods/'+output.name)==output.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=sorted(ADDED),unchangedPNGs=len(pngs),unchangedOtherClasses=frozen,allOtherDataRecipesModels181ExistingPricesPanningWorldgenExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision2714-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION2714_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k!='changed'}))
if __name__=='__main__':main()
