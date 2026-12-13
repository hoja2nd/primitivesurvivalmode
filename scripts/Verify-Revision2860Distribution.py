"""One requested texture changes; all runtime code and other assets remain exact."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,sys,xml.etree.ElementTree as ET
R=Path(__file__).resolve().parents[1];OLD,NEW='0.28.59','0.28.60';TEX='assets/primitive_survival/textures/entity/saddle_bags.png'
def sha(b):return hashlib.sha256(b).hexdigest()
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
 for n in ['validation.log','release.log']:
  s=(R/'reports'/n).read_text(encoding='utf8',errors='replace');assert 'All 688 required tests passed' in s and 'BUILD SUCCESSFUL' in s,n
 suites=[ET.parse(p).getroot() for p in (R/'.local/revision2860-release-build/test-results/test').glob('TEST-*.xml')];assert sum(int(s.attrib['tests']) for s in suites)==99 and all(int(s.attrib.get('failures',0))==int(s.attrib.get('errors',0))==0 for s in suites)
 target=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
  names=[{n for n in z.namelist() if not n.endswith('/')} for z in [a,b]];assert names[0]==names[1]
  changed={n for n in names[0] if a.read(n)!=b.read(n)};assert changed=={'fabric.mod.json',TEX},changed
  classes={n for n in names[1] if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(classes)==774
  png={n for n in names[1] if n.endswith('.png')};assert len(png)==543
  before,after=(obj(z,'fabric.mod.json') for z in [a,b]);assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
  assert not any('/test/' in n or n.startswith('assets/primitive_survival_test/') for n in names[1])
  for mode in ['native','iris']:
   proof=json.loads((R/f'reports/revision2860-client-{mode}-proof.json').read_text());assert set(proof['classes'])==classes and len(proof['resources'])==2740
   for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
   log=(R/f'reports/revision2860-{mode}.log').read_text(encoding='utf8',errors='replace');assert f'SADDLE2860_CLIENT_OK mode={mode} mounts=4 bothSides=true obliqueLids=true diskReopen=true' in log and 'BUILD SUCCESSFUL' in log
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  assert set(b.namelist())-set(a.namelist())=={f'overrides/mods/primitive-survival-{NEW}.jar'} and set(a.namelist())-set(b.namelist())=={f'overrides/mods/primitive-survival-{OLD}.jar'}
  before,after=(obj(z,'modrinth.index.json') for z in [a,b]);assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
  docs={'README.md','CHANGELOG.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};changes={n for n in set(a.namelist())&set(b.namelist()) if a.read(n)!=b.read(n)};assert changes=={'modrinth.index.json'}|{'overrides/'+n for n in docs},changes
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
 from PIL import Image
 sys.path.insert(0,str(R/'scripts'));from pixel_art.saddle_2859 import bags,LEATHER,IRON
 path=R/'src/main/resources'/TEX;im=Image.open(path).convert('RGBA');old=Image.open(R/'art/pixels/saddle-0.28.59/saddle_bags.png').convert('RGBA');grid=json.loads((R/'art/pixels/saddle-0.28.60/saddle_bags.json').read_text())
 assert im.size==(32,32) and im.tobytes()==bags().tobytes() and sha(path.read_bytes())==grid['sha256']
 palette={i:tuple(bytes.fromhex(c[1:])) for i,c in grid['palette'].items()};assert all(im.getpixel((x,y))==palette[grid['rows'][y][x]] for y in range(32) for x in range(32))
 allowed={tuple(bytes.fromhex(c[1:]))+(255,) for c in LEATHER+IRON};assert set(im.getdata())<=allowed and im.crop((28,0,32,8)).tobytes()==old.crop((28,0,32,8)).tobytes()
 # Every actual main-box/lid texel row now varies; these were long constant bands.
 for x,y,w,h in [(0,6,6,7),(6,6,4,7),(10,6,6,7),(16,6,4,7),(6,15,5,6)]:assert all(len({im.getpixel((x+dx,y+dy)) for dx in range(w)})>1 for dy in range(h))
 protected=json.loads((R/'reports/runtime2860-before.json').read_text());after={n:sha((R/n).read_bytes()) for n in protected};metadata=[n for n in protected if n.replace('\\','/').endswith('/config/primitive-graphics-recovery.json')];assert len(metadata)==1
 assert all(after[n]==h for n,h in protected.items() if n not in metadata)
 assert sha((R/'.local/revision2860/user-options-before.txt').read_bytes())==protected['run\\survival\\options.txt'];(R/'reports/runtime2860-after.json').write_bytes(json.dumps(after,indent=2).encode())
 production=json.loads((R/'reports/revision2860-production.json').read_text());assert production['productionOnly'] and production['cleanSaveAndStop'] and production['jarSHA256']==sha(target.read_bytes()) and len(production['equipmentChecks'])==53
 screens={}
 for mode in ['native','iris']:
  scenes=[f'2860-{mode}-{kind}-{side}' for kind in ['horse','donkey','mule','camel'] for side in ['left','right']]+[f'2860-{mode}-{kind}-lid-and-strap-oblique' for kind in ['horse','camel']]
  if mode=='iris':scenes +=[f'2860-bliss-{kind}-{side}' for kind in ['horse','camel'] for side in ['left','right']]
  scenes +=[f'2860-{mode}-saddles-after-disk-reopen'];folder=R/f'.local/revision2860-{mode}-build/run/clientGameTest/screenshots';files=[folder/f'{i:04d}_{n}.png' for i,n in enumerate(scenes)];assert all(p.exists() for p in files)
  screens[mode]={str(p.relative_to(R)):sha(p.read_bytes()) for p in files}
 (R/'reports/revision2860-visual.json').write_bytes(json.dumps(screens,indent=2).encode())
 assert (R/'art/preview-saddle-bags-game-0.28.60.png').read_bytes()==(R/'.local/revision2860-native-build/run/clientGameTest/screenshots/0008_2860-native-horse-lid-and-strap-oblique.png').read_bytes()
 result=dict(version=NEW,productionClasses=774,allRuntimeCodeExact=True,productionResources=2740,changedPNG=1,other542PNGExact=True,allOtherGameplayAndResourcesExact=True,externalModsAndBothShadersExact=True,protectedPreferencesAndShaders=17,unitTests=99,serverTests=688,productionOnlyChecks=53,nativeScreens=11,irisScreens=15,jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
 (R/'reports/revision2860-distribution.json').write_bytes(json.dumps(result,indent=2).encode());print('REVISION2860_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
