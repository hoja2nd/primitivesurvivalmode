"""Strict palette presentation / crafting cleanup scope against the verified 0.28.56 release."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,datetime,xml.etree.ElementTree as ET
R=Path(__file__).resolve().parents[1]
OLD,NEW='0.28.56','0.28.57'
P='dev/primitivesurvival/'
CHANGED='''client/InventoryRecipeBook
client/PaintingScreen client/PrimitiveSurvivalClient client/map/WorldMapScreen crafting/RecipeBookPresentation
painting/Painting painting/Painting$1 painting/PaintBoxes painting/PaintBoxes$Box painting/PaintBoxes$BoxItem painting/PaintBoxes$Entity painting/PaintBoxes$Menu painting/PaintBoxes$Menu$1'''.split()
ADDED='''client/PaintPalettePresentation client/PaintPalettePresentation$WellTint client/PaintPalettePresentation$Tooltip painting/PaintBoxes$Preview'''.split()
REMOVED={'data/primitive_survival/hand_recipes/'+n+'.json' for n in ['fill_clay_pipe','light_clay_pipe_ember','light_clay_pipe_flame']}
MODEL='assets/primitive_survival/models/item/paint_palette_wells.json'
RESOURCES={'META-INF/MANIFEST.MF','fabric.mod.json','assets/primitive_survival/items/paint_box.json',*('assets/primitive_survival/lang/'+n+'.json' for n in ['en_us','ko_kr']),'data/primitive_survival/recipe_book/order.json','data/primitive_survival/hand_recipes/painting/paintbrush.json'}
def sha(b):return hashlib.sha256(b).hexdigest()
def obj(z,n):return json.loads(z.read(n))
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').replace('\n ','').splitlines() if line)
def main():
 for n in ['validation.log','release.log']:
  s=(R/'reports'/n).read_text(encoding='utf8',errors='replace');assert 'All 683 required tests passed' in s and 'BUILD SUCCESSFUL' in s,n
 suites=[ET.parse(p).getroot() for p in (R/'.local/revision2857-release-build/test-results/test').glob('TEST-*.xml')];assert sum(int(s.attrib['tests']) for s in suites)==99 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
 target=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
  x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x-y==REMOVED and y-x=={P+n+'.class' for n in ADDED}|{MODEL},((x-y)^REMOVED,(y-x)^({P+n+'.class' for n in ADDED}|{MODEL}))
  changed={n for n in x&y if a.read(n)!=b.read(n)};expected={P+n+'.class' for n in CHANGED}|RESOURCES;assert changed==expected,changed^expected
  classes={n for n in y if n.startswith(P) and n.endswith('.class')};assert len(classes)==769 and not any('/test/' in n for n in classes)
  png={n for n in x if n.endswith('.png')};assert len(png)==543 and {n for n in y if n.endswith('.png')}==png and all(a.read(n)==b.read(n) for n in png)
  before,after=(obj(z,'fabric.mod.json') for z in [a,b]);assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
  before,after=(manifest(z) for z in [a,b]);old=before.pop('Fabric-Loom-Client-Only-Entries').split(';');new=after.pop('Fabric-Loom-Client-Only-Entries').split(';');added={P+n+'.class' for n in ADDED if n.startswith('client/')};assert before==after and set(new)-set(old)==added and [n for n in new if n not in added]==old
  for language in ['en_us','ko_kr']:
   before,after=(obj(z,f'assets/primitive_survival/lang/{language}.json') for z in [a,b]);oldhelp=before.pop('primitive.paint.help');newhelp=after.pop('primitive.paint.help');assert 'ESC' in oldhelp and 'ESC' not in newhelp and all(after.get(k)==v for k,v in before.items()) and set(after)-set(before)=={'primitive.recipe.paint'}
  before,after=(obj(z,'data/primitive_survival/recipe_book/order.json') for z in [a,b]);old=before.pop('interchangeable_variants');new=after.pop('interchangeable_variants');assert before==after and new[:-1]==old and new[-1]==dict(label='primitive.recipe.paint',recipes=[f'primitive_survival:painting/paint_{i}' for i in range(10)]+['primitive_survival:painting/paint_mix'],cycle_layout=True)
  before,after=(obj(z,'data/primitive_survival/hand_recipes/painting/paintbrush.json') for z in [a,b]);before['materials'][0]['item'],before['materials'][2]['item']=before['materials'][2]['item'],before['materials'][0]['item'];assert before==after
  for mode,count in [('native',11),('iris',12)]:
   proof=json.loads((R/f'reports/revision2857-client-{mode}-proof.json').read_text());assert set(proof['classes'])==classes and len(proof['resources'])==2732
   for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
   log=(R/f'reports/revision2857-{mode}.log').read_text(encoding='utf8',errors='replace');assert f'PALETTE2857_CLIENT_OK mode={mode}' in log and 'inventoryKeyClosesPaintAndMap=true' in log and 'partialDrag3=true' in log and 'BUILD SUCCESSFUL' in log
   if mode=='iris':assert '- distanthorizons 3.3.3' in log and 'Using shaderpack: Bliss_v2.1.2_(Chocapic13_Shaders_edit).zip' in log
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  assert set(b.namelist())-set(a.namelist())=={f'overrides/mods/primitive-survival-{NEW}.jar'} and set(a.namelist())-set(b.namelist())=={f'overrides/mods/primitive-survival-{OLD}.jar'}
  before,after=(obj(z,'modrinth.index.json') for z in [a,b]);assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
  docs={'README.md','CHANGELOG.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};changed={n for n in set(a.namelist())&set(b.namelist()) if a.read(n)!=b.read(n)};assert changed=={'modrinth.index.json'}|{'overrides/'+n for n in docs},changed
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
 protected=json.loads((R/'reports/runtime2857-before.json').read_text());after={n:sha((R/n).read_bytes()) for n in protected};metadata=[n for n in protected if n.replace('\\','/').endswith('/config/primitive-graphics-recovery.json')]
 # The live user game repeatedly saves this one file after both isolated clients ended.
 # Its equality cannot be certified during active play; report that limit without rewriting the baseline.
 live='run\\survival\\options.txt';assert protected[live]=='dd600219b5a88fdb7193a3efa8be08354b12ab8a46ee691673055e9905049e6a'
 assert all((R/live).stat().st_mtime>(R/f'reports/revision2857-client-{mode}-proof.json').stat().st_mtime for mode in ['native','iris'])
 assert len(metadata)==1 and all(after[n]==h for n,h in protected.items() if n not in metadata and n!=live),'Unreviewed preference change'
 activity=dict(path=live,before=protected[live],after=after[live],modifiedLocal=datetime.datetime.fromtimestamp((R/live).stat().st_mtime).isoformat(),observedEarlierWrites=[dict(local='2026-11-22 14:36:58.866123',sha256='feac92e06fe73e31a64e1737c25328c79725dfd9c8640ac50036cb802a567a87'),dict(local='2026-11-22 14:40:27.011958',sha256='507f5f7ffb6ab4cf8e8deaae9223bc4434e8bc45b389935ab0022fb3a004e034')],isolatedClientsFinishedBeforeChange=True,observedUserClientPID=8208,userClientStartedLocal='2026-11-22 14:04:04',profile='run/survival',inference='The already-running user game is saving options after both isolated tests ended; no agent write or rollback of this file.',equalityNotVerifiedDuringActivePlay=True,baselineUnchanged=True)
 (R/'reports/revision2857-live-options-change.json').write_bytes(json.dumps(activity,indent=2).encode())
 (R/'reports/runtime2857-after.json').write_bytes(json.dumps(after,indent=2).encode())
 prod=json.loads((R/'reports/revision2857-production.json').read_text());assert prod['productionOnly'] and prod['cleanSaveAndStop'] and prod['jarSHA256']==sha(target.read_bytes()) and len(prod['equipmentChecks'])==47
 visual={}
 for mode,count in [('native',11),('iris',12)]:
  folder=R/f'.local/revision2857-{mode}-build/run/clientGameTest/screenshots';files=sorted(p for p in folder.glob('*.png') if p.name.startswith(tuple(f'{i:04d}_' for i in range(count))))
  # Select exact final-run names; retained diagnostic frames are not final evidence.
  names=['sparse-actual-container-tooltip-and-three-colour-wells','nine-colour-tooltip-and-filled-icon','empty-palette-original-clay-grid','insert-refreshes-tooltip-and-grid','remove-refreshes-tooltip-and-grid','exhausted-and-stale-supply-never-flash-rejected-pixels','three-uses-only-and-pixel-eraser-no-close-help','map-before-inventory-key-close','one-paint-recipe-cycles-pigment-materials','verdigris-ghost-vinegar-pot-name']
  expected={f'{i:04d}_2857-{mode}-{name}.png' for i,name in enumerate(names)};expected|={f'{count-1:04d}_2857-{mode}-real-reopen-keeps-preview-and-colours.png'}
  if mode=='iris':expected|={'0010_2857-bliss-filled-palette-tooltip-and-grid.png'}
  files=[p for p in files if p.name in expected];assert {p.name for p in files}==expected;visual[mode]={str(p.relative_to(R)):sha(p.read_bytes()) for p in files}
 (R/'reports/revision2857-visual.json').write_bytes(json.dumps(visual,indent=2).encode())
 result=dict(version=NEW,productionClasses=769,newClasses=4,unchangedClasses=752,productionResources=2732,all543PNGExact=True,otherGameplayAndArtExact=True,externalModsAndBothShadersExact=True,protectedPreferencesAndShaders=len(protected)-2,liveOptionsChangeRecordedSeparately=True,unitTests=99,serverTests=683,productionOnlyChecks=47,nativeScreens=11,irisScreens=12,jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
 (R/'reports/revision2857-distribution.json').write_bytes(json.dumps(result,indent=2).encode());print('REVISION2857_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
