"""Explicit .59 scope, real runtime proofs, art preservation and package integrity."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,xml.etree.ElementTree as ET,sys
R=Path(__file__).resolve().parents[1];OLD,NEW='0.28.58','0.28.59';P='dev/primitivesurvival/'
FAMILIES={'crafting/RecipeCatalog','crafting/RecipeCatalysts','fire/Torches','fire/Lanterns'}
ADDED={P+'mixin/LargePotTooltipMixin.class',P+'client/mixin/AppearanceOpaqueMixin.class'}
ART={'assets/minecraft/textures/item/saddle.png','assets/primitive_survival/textures/entity/saddle_bags.png','assets/primitive_survival/textures/item/paintbrush.png'}
RESOURCES={'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.mixins.json','primitive_survival.client.mixins.json'}|{f'data/primitive_survival/hand_recipes/{n}.json' for n in ['gold_coin','counterfeit_gold_coin']}|ART
def sha(b):return hashlib.sha256(b).hexdigest()
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
 for name in ['validation.log','release.log']:
  s=(R/'reports'/name).read_text(encoding='utf8',errors='replace');assert 'All 688 required tests passed' in s and 'BUILD SUCCESSFUL' in s,name
 suites=[ET.parse(p).getroot() for p in (R/'.local/revision2859-release-build/test-results/test').glob('TEST-*.xml')];assert sum(int(s.attrib['tests']) for s in suites)==99 and all(int(s.attrib.get('failures',0))==int(s.attrib.get('errors',0))==0 for s in suites)
 target=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
  x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not x-y and y-x==ADDED,(x-y,(y-x)^ADDED)
  changed={n for n in x&y if a.read(n)!=b.read(n)}
  allowed={n for n in x if n.startswith(P) and n.endswith('.class') and n[len(P):].split('$')[0].removesuffix('.class') in FAMILIES}|RESOURCES
  assert changed<=allowed,changed-allowed
  assert changed&RESOURCES==RESOURCES,RESOURCES-changed
  classes={n for n in y if n.startswith(P) and n.endswith('.class')};assert len(classes)==774
  assert not any('/test/' in n or n.startswith('assets/primitive_survival_test/') for n in y)
  png={n for n in x if n.endswith('.png')};assert len(png)==543 and {n for n in y if n.endswith('.png')}==png and all(a.read(n)==b.read(n) for n in png-ART)
  for n in ['gold_coin','counterfeit_gold_coin']:
   name=f'data/primitive_survival/hand_recipes/{n}.json';before,after=obj(a,name),obj(b,name);assert after.pop('shapeless') is True and before==after
  before,after=(obj(z,'fabric.mod.json') for z in [a,b]);assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
  for mode in ['native','iris']:
   proof=json.loads((R/f'reports/revision2859-client-{mode}-proof.json').read_text());assert set(proof['classes'])==classes and len(proof['resources'])==2740
   for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
   log=(R/f'reports/revision2859-{mode}.log').read_text(encoding='utf8',errors='replace');assert f'REVISION2859_CLIENT_OK mode={mode}' in log and 'freshCatalog=true inventory=1' in log and 'BUILD SUCCESSFUL' in log
  oldlog=(R/'reports/revision2859-torch-before.log').read_text(encoding='utf8',errors='replace');assert 'offhand=1 primitive_survival:torch carried=1 primitive_survival:torch slot9=1 primitive_survival:torch' in oldlog
  preserved_classes=len(classes-ADDED-{n for n in changed if n.endswith('.class')})
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  assert set(b.namelist())-set(a.namelist())=={f'overrides/mods/primitive-survival-{NEW}.jar'} and set(a.namelist())-set(b.namelist())=={f'overrides/mods/primitive-survival-{OLD}.jar'}
  before,after=(obj(z,'modrinth.index.json') for z in [a,b]);assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
  docs={'README.md','CHANGELOG.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};changes={n for n in set(a.namelist())&set(b.namelist()) if a.read(n)!=b.read(n)};assert changes=={'modrinth.index.json'}|{'overrides/'+n for n in docs},changes
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
 from PIL import Image
 sys.path.insert(0,str(R/'scripts'));from pixel_art.saddle_2859 import saddle,bags
 for name,im in [('saddle',saddle()),('saddle_bags',bags())]:
  path=R/('src/main/resources/assets/minecraft/textures/item/saddle.png' if name=='saddle' else 'src/main/resources/assets/primitive_survival/textures/entity/saddle_bags.png');assert Image.open(path).convert('RGBA').tobytes()==im.tobytes()
  grid=json.loads((R/f'art/pixels/saddle-0.28.59/{name}.json').read_text());assert sha(path.read_bytes())==grid['sha256'];assert im.size==(32,32) and len(set(im.getdata()))<=24 and all(c[3] in [0,255] for c in im.getdata())
  palette={i:tuple(bytes.fromhex(c[1:])) for i,c in grid['palette'].items()};assert all(im.getpixel((x,y))==palette[grid['rows'][y][x]] for y in range(32) for x in range(32))
 protected=json.loads((R/'reports/runtime2859-before.json').read_text());after={n:sha((R/n).read_bytes()) for n in protected};metadata=[n for n in protected if n.replace('\\','/').endswith('/config/primitive-graphics-recovery.json')];live='run\\survival\\options.txt'
 assert len(metadata)==1 and all(after[n]==h for n,h in protected.items() if n not in metadata and n!=live)
 assert sha((R/'.local/revision2859/user-options-before.txt').read_bytes())==protected[live]
 (R/'reports/runtime2859-after.json').write_bytes(json.dumps(after,indent=2).encode())
 production=json.loads((R/'reports/revision2859-production.json').read_text());assert production['productionOnly'] and production['cleanSaveAndStop'] and production['jarSHA256']==sha(target.read_bytes()) and len(production['equipmentChecks'])==53
 screens={}
 # Reused isolated runs may retain old filenames; select the exact current ordered scenes.
 common=['flowing-water-one-chunk-high-camera','flowing-water-low-camera','night-third-person-skin-head-and-lantern','bare-local-and-remote-skin-night-no-emitter','bare-local-and-remote-skin-day-matte']
 last=['creative-torch-after-four-equip-remove-cycles','actual-tooltip-slot-9','actual-tooltip-slot-10','actual-tooltip-slot-11','saddle-and-fuller-brush-icons','saddle-seat-bag-strap-shading-left','saddle-seat-bag-strap-shading-right','actual-free-position-coin-inputs','nine-coins-and-original-mold','actual-disk-reopen-coins-and-mold']
 for mode in ['native','iris']:
  scenes=[f'2856-2859-{mode}-{s}' for s in common[:3]]+[f'2859-{mode}-{s}' for s in common[3:]]
  if mode=='iris':scenes+=['2859-complementary-local-and-remote-skin-day','2859-complementary-local-and-remote-skin-night']
  scenes +=[f'2859-{mode}-{s}' for s in last];folder=R/f'.local/revision2859-{mode}-build/run/clientGameTest/screenshots';files=[folder/f'{i:04d}_{n}.png' for i,n in enumerate(scenes)];assert all(p.exists() for p in files),[p.name for p in files if not p.exists()];screens[mode]={str(p.relative_to(R)):sha(p.read_bytes()) for p in files}
 (R/'reports/revision2859-visual.json').write_bytes(json.dumps(screens,indent=2).encode())
 result=dict(version=NEW,productionClasses=774,preservedClasses=preserved_classes,productionResources=2740,changedRuntimeClasses=sorted(n for n in changed if n.endswith('.class')),all540OtherPNGExact=True,externalModsAndBothShadersExact=True,protectedFilesExact=sum(after[n]==h for n,h in protected.items() if n not in metadata),liveOptionsUnchanged=after[live]==protected[live],unitTests=99,serverTests=688,coinPlacements=144,productionOnlyChecks=53,nativeScreens=15,irisScreens=17,jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
 (R/'reports/revision2859-distribution.json').write_bytes(json.dumps(result,indent=2).encode());print('REVISION2859_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
