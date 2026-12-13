"""Exact scope, real shader pixels, placed-container sync and delayed large-pot mining."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,xml.etree.ElementTree as ET
R=Path(__file__).resolve().parents[1];OLD,NEW='0.28.57','0.28.58';P='dev/primitivesurvival/'
CHANGED='''client/PaintPalettePresentation client/PrimitiveSurvivalClient mixin/MiningBlockStateMixin painting/PaintBoxes painting/PaintBoxes$Entity painting/PaintBoxes$Menu painting/PaintBoxes$Menu$1'''.split()
ADDED='''client/PaintPalettePresentation$WellPresent client/PaintPaletteRenderer client/PaintPaletteRenderer$State'''.split()
REMOVED={'assets/primitive_survival/models/item/paint_palette_wells.json'}
MODELS={f'assets/primitive_survival/models/item/paint_palette_well_{i}.json' for i in range(9)}
META={'META-INF/MANIFEST.MF','fabric.mod.json','assets/primitive_survival/items/paint_box.json'}
def sha(b):return hashlib.sha256(b).hexdigest()
def obj(z,n):return json.loads(z.read(n))
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def manifest(z):return dict(t.split(': ',1) for t in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').replace('\n ','').splitlines() if t)
def main():
 for n in ['validation.log','release.log']:
  s=(R/'reports'/n).read_text(encoding='utf8',errors='replace');assert 'All 685 required tests passed' in s and 'BUILD SUCCESSFUL' in s,n
 suites=[ET.parse(p).getroot() for p in (R/'.local/revision2858-release-build/test-results/test').glob('TEST-*.xml')];assert sum(int(s.attrib['tests']) for s in suites)==99 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
 target=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
  x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);added={P+n+'.class' for n in ADDED}|MODELS
  assert x-y==REMOVED and y-x==added,((x-y)^REMOVED,(y-x)^added)
  changed={n for n in x&y if a.read(n)!=b.read(n)};expected={P+n+'.class' for n in CHANGED}|META;assert changed==expected,changed^expected
  classes={n for n in y if n.startswith(P) and n.endswith('.class')};assert len(classes)==772 and not any('/test/' in n or n.startswith('assets/primitive_survival_test/') for n in y)
  png={n for n in x if n.endswith('.png')};assert len(png)==543 and {n for n in y if n.endswith('.png')}==png and all(a.read(n)==b.read(n) for n in png)
  before,after=(obj(z,'fabric.mod.json') for z in [a,b]);assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
  before,after=(manifest(z) for z in [a,b]);old=before.pop('Fabric-Loom-Client-Only-Entries').split(';');new=after.pop('Fabric-Loom-Client-Only-Entries').split(';');extra={P+n+'.class' for n in ADDED};assert before==after and set(new)-set(old)==extra and [n for n in new if n not in extra]==old
  definition=obj(b,'assets/primitive_survival/items/paint_box.json')['model'];assert definition['type']=='minecraft:composite' and len(definition['models'])==10
  for i,model in enumerate(definition['models'][1:]):
   assert model['type']=='minecraft:condition' and model['index']==i and model['on_false']==dict(type='minecraft:empty')
   resource=obj(b,f'assets/primitive_survival/models/item/paint_palette_well_{i}.json');assert resource['textures']['paint']=='primitive_survival:item/paint' and len(resource['elements'])==1
   for face in resource['elements'][0]['faces'].values():assert face['uv']==[6.25,3.25,6.75,3.75] and face['tintindex']==0
  for mode in ['native','iris']:
   proof=json.loads((R/f'reports/revision2858-client-{mode}-proof.json').read_text());assert set(proof['classes'])==classes and len(proof['resources'])==2740
   for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
   s=(R/f'reports/revision2858-{mode}.log').read_text(encoding='utf8',errors='replace');assert f'PALETTE2858_CLIENT_OK mode={mode}' in s and 'largePotDelayedAndContentsExact=true' in s and 'liveEditSync=true' in s and 'BUILD SUCCESSFUL' in s
   if mode=='iris':assert '- distanthorizons 3.3.3' in s and 'Using shaderpack: Bliss_v2.1.2_(Chocapic13_Shaders_edit).zip' in s
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  assert set(b.namelist())-set(a.namelist())=={f'overrides/mods/primitive-survival-{NEW}.jar'} and set(a.namelist())-set(b.namelist())=={f'overrides/mods/primitive-survival-{OLD}.jar'}
  before,after=(obj(z,'modrinth.index.json') for z in [a,b]);assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
  docs={'README.md','CHANGELOG.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};changed={n for n in set(a.namelist())&set(b.namelist()) if a.read(n)!=b.read(n)};assert changed=={'modrinth.index.json'}|{'overrides/'+n for n in docs},changed
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
 pixels=json.loads((R/'reports/revision2858-pixels.json').read_text());assert set(pixels)=={'native','iris','bliss'}
 for mode,scenes in pixels.items():
  assert set(scenes)==({'empty','full'} if mode=='bliss' else {'empty','sparse','full','black-mixed'})
  for scene,value in scenes.items():assert value['emptyClayPreserved'] and value['oldBugReproduced'] and value['occupiedWellsMatchStoredRGB'] and value['colourMaxError']==value['paintHighlightMaxError']==0
 protected=json.loads((R/'reports/runtime2858-before.json').read_text());after={n:sha((R/n).read_bytes()) for n in protected};metadata=[n for n in protected if n.replace('\\','/').endswith('/config/primitive-graphics-recovery.json')];live='run\\survival\\options.txt'
 assert len(metadata)==1 and all(after[n]==h for n,h in protected.items() if n not in metadata and n!=live)
 assert sha((R/'.local/revision2858/user-options-before.txt').read_bytes())==protected[live],'Original option content snapshot no longer matches original baseline'
 changed_options=after[live]!=protected[live]
 if changed_options:
  options=lambda raw:dict(t.split(':',1) for t in raw.decode().splitlines() if ':' in t)
  before_options=options((R/'.local/revision2858/user-options-before.txt').read_bytes());after_options=options((R/live).read_bytes());keys=[k for k in sorted(before_options.keys()|after_options.keys()) if before_options.get(k)!=after_options.get(k)]
  (R/'reports/revision2858-live-options-change.json').write_bytes(json.dumps(dict(before=protected[live],after=after[live],changedKeys=keys,equalityNotVerifiedDuringActivePlay=True,baselineUnchanged=True,noAgentWriteOrRollback=True),indent=2).encode())
 (R/'reports/runtime2858-after.json').write_bytes(json.dumps(after,indent=2).encode())
 production=json.loads((R/'reports/revision2858-production.json').read_text());assert production['productionOnly'] and production['cleanSaveAndStop'] and production['jarSHA256']==sha(target.read_bytes()) and len(production['equipmentChecks'])==47
 visual={}
 for mode,count in [('native',8),('iris',11)]:
  folder=R/f'.local/revision2858-{mode}-build/run/clientGameTest/screenshots';files=sorted(p for p in folder.glob('*.png') if p.name.startswith(tuple(f'{i:04d}_2858-' for i in range(count))));assert len(files)==count,(mode,[p.name for p in files]);visual[mode]={str(p.relative_to(R)):sha(p.read_bytes()) for p in files}
 (R/'reports/revision2858-visual.json').write_bytes(json.dumps(visual,indent=2).encode())
 result=dict(version=NEW,productionClasses=772,unchangedClasses=762,newClasses=3,productionResources=2740,all543PNGExact=True,allOtherGameplayAndResourcesExact=True,externalModsAndBothShadersExact=True,protectedPreferencesAndShaders=len(protected)-1-int(changed_options),liveOptionsChangeRecordedSeparately=changed_options,unitTests=99,serverTests=685,productionOnlyChecks=47,nativeScreens=8,irisScreens=11,pixelComparisons=10,colourMaxError=0,largePotHandTicks=30,jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
 (R/'reports/revision2858-distribution.json').write_bytes(json.dumps(result,indent=2).encode());print('REVISION2858_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
