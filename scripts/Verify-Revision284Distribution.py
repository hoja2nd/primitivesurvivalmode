"""Data-only weapon-part corrections: freeze every runtime class and unrelated resource."""
from pathlib import Path
from zipfile import ZipFile
from PIL import Image
from io import BytesIO
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.3';NEW='0.28.4';A='assets/primitive_survival/'
PARTS=['meteoric_iron_knife_blade','meteoric_iron_longsword_blade','iron_spear_head','bronze_spear_head']
NAMES={'item.primitive_survival.iron_spear_head':'철 창촉','item.primitive_survival.bronze_spear_head':'청동 창촉','item.primitive_survival.bronze_axe_head':'청동 도끼 머리'}
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert old==new,'Added/deleted runtime resources'
  changed={n for n in old if before.read(n)!=after.read(n)};expected={'fabric.mod.json',A+'lang/ko_kr.json'}|{A+'textures/item/'+n+'.png' for n in PARTS};assert changed==expected,sorted(changed^expected)
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(data(z,A+'lang/ko_kr.json') for z in [before,after]);x.update(NAMES);assert x==y
  delta={}
  for name in PARTS:
   path=A+'textures/item/'+name+'.png';x,y=(Image.open(BytesIO(z.read(path))).convert('RGBA') for z in [before,after]);assert x.size==y.size==(32,32)
   points=[(a,b) for b in range(32) for a in range(32) if x.getpixel((a,b))!=y.getpixel((a,b))];delta[name]=len(points)
   if name.endswith('_blade'):
    assert all(not x.getpixel(p)[3] and y.getpixel(p)[3]==255 for p in points),'Existing blade/tang pixels changed'
    opaque={(a,b) for b in range(32) for a in range(32) if y.getpixel((a,b))[3]};start=next(iter(opaque));seen={start};queue=[start]
    for a,b in queue:
     for p in [(a-1,b),(a+1,b),(a,b-1),(a,b+1)]:
      if p in opaque and p not in seen:seen.add(p);queue.append(p)
    assert seen==opaque,'Disconnected blade/tang'
   else:assert x.getchannel('A').tobytes()==y.getchannel('A').tobytes() and all(a>=29 and 3<=b<=5 for a,b in points),'Unexpected point changes'
  assert delta==dict(zip(PARTS,[13,12,9,8]))
  classes=sum(n.endswith('.class') for n in old);png=sum(n.endswith('.png') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert old==new and all(before.read(n)==after.read(n) for n in old),'External pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),changedPixels=delta,unchangedAllClasses=classes,unchangedPNG=png,allRecipesStatsPricesWorldgenPanningExact=True,idsAndModelsExact=True,englishExact=True,externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision284-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION284_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
