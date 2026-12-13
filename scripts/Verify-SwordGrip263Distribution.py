"""Strict0.26.2 ->0.26.3: only the four requested held sword transforms and version may change."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,math,subprocess,sys
R=Path(__file__).resolve().parents[1];OLD='0.26.2';NEW='0.26.3';A='assets/primitive_survival/'
SWORDS={'bronze_longsword','iron_longsword','meteoric_iron_longsword','meteoric_iron_longsword_etched'}
MODELS={A+'models/item/'+n+'.json' for n in SWORDS}
def jar(version):
 for folder in ['mods','previous-mods']:
  p=R/f'dist/{folder}/primitive-survival-{version}.jar'
  if p.exists():return p
 raise FileNotFoundError(version)
def mm(a,b):return [[sum(a[i][k]*b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def transform(d,p,left):
 x,y,z=[math.radians(n) for n in d['rotation']]
 if left:y,z=-y,-z
 cx,sx,cy,sy,cz,sz=math.cos(x),math.sin(x),math.cos(y),math.sin(y),math.cos(z),math.sin(z)
 m=mm(mm([[1,0,0],[0,cx,-sx],[0,sx,cx]],[[cy,0,sy],[0,1,0],[-sy,0,cy]]),[[cz,-sz,0],[sz,cz,0],[0,0,1]])
 v=[(p[i]-.5)*d['scale'][i] for i in range(3)];t=d['translation'].copy()
 if left:t[0]=-t[0]
 return [t[i]/16+sum(m[i][j]*v[j] for j in range(3)) for i in range(3)]
def distance(a,b):return math.sqrt(sum((x-y)**2 for x,y in zip(a,b)))
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 baseline=json.loads((R/'src/gametest/resources/fixtures/sword-grip-0.26.0.json').read_text())
 with ZipFile(jar(OLD)) as a,ZipFile(output) as b:
  before,after=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b])
  changed={n for n in before&after if a.read(n)!=b.read(n)}
  assert before==after,'Production entries added or removed'
  assert changed==MODELS|{'fabric.mod.json'},sorted(changed)
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  contexts=0
  for name in SWORDS:
   path=A+'models/item/'+name+'.json';x,y=(json.loads(z.read(path)) for z in [a,b]);old,new=x.pop('display'),y.pop('display');assert x==y and old.keys()==new.keys()
   grip=[8.5/32,5.5/32,.5] if name.startswith('meteoric') else [6.5/32,6.5/32,.5]
   for context,d in new.items():
    accepted=baseline[name][context];left=context.endswith('lefthand');assert d['scale']==old[context]['scale']==accepted['scale']
    origin=transform(accepted,grip,left);assert distance(origin,transform(d,grip,left))<1e-6
    long_point=[grip[0]+.25,grip[1]+.25,.5];assert distance(transform(accepted,long_point,left),transform(d,long_point,left))<1e-6
    for point in [[grip[0],grip[1],.75],[grip[0]+.125,grip[1]-.125,.5]]:
     old_point,new_point=transform(accepted,point,left),transform(d,point,left)
     assert distance([2*origin[i]-old_point[i] for i in range(3)],new_point)<1e-6
    contexts+=1
   assert b.read(path)==(R/'src/main/resources'/path).read_bytes()
  assert not any(n.startswith('dev/primitivesurvival/test/') or n.startswith('fixtures/') for n in after)
  pngs=sum(n.endswith('.png') for n in before);classes=sum(n.endswith('.class') for n in before)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','METAL_WEAPONS.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(a.read(n)==b.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/{output.name}')==output.read_bytes()
 for script in ['Build-MetalWeaponsResources.py','Build-TradeValues.py']:subprocess.run([sys.executable,str(R/'scripts'/script),'--check'],check=True)
 report=dict(version=NEW,changed=sorted(changed),added=[],removed=[],unchangedPNGs=pngs,unchangedRuntimeClasses=classes,actualGripAxisAndHalfTurnContexts=contexts,originalGripAndAxisRestored=True,swordSizeAndAllIconsExact=True,allGameplayRecipesTradeValuesAndLightingExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/sword263-distribution.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8')
 print('SWORD263_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
