"""Map-only 0.27.7: preserve every old PNG, data/recipe/model and unrelated runtime class."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.27.6';NEW='0.27.7';A='assets/primitive_survival/'
FAMILIES={'client/map/MapMarkers','client/map/WorldMaps','client/map/WorldMapScreen'}
PNG=A+'textures/gui/map/check.png'
def jar(v):
 return next(R/f'dist/{folder}/primitive-survival-{v}.jar' for folder in ['mods','previous-mods'] if (R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def family(n):return n.startswith('dev/primitivesurvival/') and n.endswith('.class') and n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def data(z,n):return json.loads(z.read(n))
def manifest(z):
 lines=[]
 for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').split('\n'):
  if line.startswith(' '):lines[-1]+=line[1:]
  elif line:lines.append(line)
 return dict(line.split(': ',1) for line in lines)
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack';allowed={'fabric.mod.json','META-INF/MANIFEST.MF',A+'lang/en_us.json',A+'lang/ko_kr.json'}
 with ZipFile(jar(OLD)) as before,ZipFile(output) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);added=new-old;removed=old-new;assert not removed,sorted(removed)
  assert added=={PNG,'dev/primitivesurvival/client/map/MapMarkers$Placement.class'},sorted(added)
  changed={n for n in old&new if before.read(n)!=after.read(n)};assert all(n in allowed or family(n) for n in changed),sorted(changed)
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(manifest(z) for z in [before,after]);key='Fabric-Loom-Client-Only-Entries';xx,yy=(set(m.pop(key).split(';')) for m in [x,y]);assert x==y and xx<=yy and yy-xx=={n for n in added if n.endswith('.class')}
  for lang,text in [('ko_kr','체크'),('en_us','Check')]:
   x,y=(data(z,A+'lang/'+lang+'.json') for z in [before,after]);assert y.pop('primitive.map.marker.check')==text and x==y
  pngs={n for n in old if n.endswith('.png')};assert len(pngs)==419 and all(before.read(n)==after.read(n) for n in pngs)
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new);frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(before.read(n)==after.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes()
  assert after.read('overrides/mods/'+output.name)==output.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedPNGs=len(pngs),unchangedOtherClasses=frozen,allDataRecipesModels181PricesPanningWorldgenExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision277-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION277_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
