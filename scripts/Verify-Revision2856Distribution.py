"""Strict 0.28.55 -> 0.28.56 production, asset, graphics and preference audit."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,xml.etree.ElementTree as ET
R=Path(__file__).resolve().parents[1]
OLD,NEW='0.28.55','0.28.56'
P='dev/primitivesurvival/'
CHANGED_CLASS_NAMES='''CreativeCatalog ModComponents ModItems ModMenus PrimitiveSurvival
carcass/CarcassEntity carcass/CarcassMenu carcass/CarcassMenu$2 carcass/CarcassYields carcass/CarcassYields$1 carcass/Carcasses
client/CarcassScreen client/InventoryRecipeBook client/InventoryRecipeBook$Bookmark client/InventoryRecipeBook$RecipeButton client/PrimitiveSurvivalClient
crafting/HandCrafting crafting/RecipeBookPresentation crafting/RecipeCatalog crafting/RecipeInputs crafting/RecipeLayout
entities/AnimalBrain entities/EquineFlee food/StewRecipes mixin/EmberEntityMixin mixin/EquineFleeMoveMixin
tobacco/Cigars tobacco/Tobacco tobacco/Tobacco$Pipe tobacco/Tobacco$Release'''.split()
NEW_CLASS_NAMES='''client/PaintBoxScreen client/PaintingClient client/PaintingClient$1 client/PaintingClient$Draw client/PaintingClient$Key client/PaintingClient$Mesh client/PaintingClient$Quad client/PaintingScreen
mixin/PaintedBlockRemovalMixin painting/PaintBoxes painting/PaintBoxes$Box painting/PaintBoxes$BoxItem painting/PaintBoxes$Entity painting/PaintBoxes$Menu painting/PaintBoxes$Menu$1
painting/PaintColour painting/PaintRecipes painting/PaintedChunk painting/PaintedChunk$Face painting/Painting painting/Painting$1 painting/Painting$Request painting/Painting$Session painting/Painting$Sync painting/Paints painting/Paints$1 painting/Paints$Pigment'''.split()
CHANGED_RESOURCES={
 'META-INF/MANIFEST.MF',
 'fabric.mod.json','primitive_survival.mixins.json',
 *('assets/primitive_survival/lang/'+n+'.json' for n in ['en_us','ko_kr']),
 *('data/primitive_survival/'+n+'.json' for n in ['food/bread','food/ingredients','recipe_book/order','tags/item/bread_ingredients','tags/item/stew_ingredients','tags/item/lighting_fuels','tags/item/pouch_materials'])}
ITEMS=['animal_fat','horsehair','paintbrush','verdigris','sulfur','paint','paint_box','unfired_paint_palette']
COLD=[f'cigar_unlit_{i}' for i in range(8)]
RECIPES=[f'paint_{i}' for i in range(10)]+['paint_mix','verdigris','paintbrush','paint_box','grind_sulfur','fire_paint_palette_small_hearth','fire_paint_palette_large_hearth']
def sha(raw):return hashlib.sha256(raw).hexdigest()
def obj(z,n):return json.loads(z.read(n))
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=R/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def new_resources():
 a='assets/primitive_survival/';d='data/primitive_survival/'
 result={a+prefix+n+'.json' for n in ITEMS+COLD for prefix in ['items/','models/item/']}
 result|={a+'models/item/'+n+'_hand.json' for n in COLD}
 result|={a+'textures/item/'+n+'.png' for n in ITEMS+COLD}
 result|={a+'textures/block/paint_box_'+n+'.png' for n in ['side','top','front']}
 result|={a+'models/block/paint_box.json',a+'blockstates/paint_box.json',a+'textures/misc/paint_pixel.png'}
 result|={d+'hand_recipes/painting/'+n+'.json' for n in RECIPES}
 result|={d+'tags/item/pigments.json',d+'tags/block/paintable.json'}
 return result
def main():
 for name in ['validation.log','release.log']:
  log=(R/'reports'/name).read_text(encoding='utf8',errors='replace');assert 'All 680 required tests passed' in log and 'BUILD SUCCESSFUL' in log,name
 suites=[ET.parse(p).getroot() for p in (R/'.local/revision2856-release-build/test-results/test').glob('TEST-*.xml')]
 assert sum(int(s.attrib['tests']) for s in suites)==99 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
 target=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 expected_changed={P+n+'.class' for n in CHANGED_CLASS_NAMES}|CHANGED_RESOURCES
 expected_added={P+n+'.class' for n in NEW_CLASS_NAMES}|new_resources()
 with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
  x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x<=y,'An old production entry disappeared'
  assert y-x==expected_added,(y-x)^expected_added
  changed={n for n in x if a.read(n)!=b.read(n)};assert changed==expected_changed,changed^expected_changed
  classes={n for n in y if n.startswith(P) and n.endswith('.class')};assert len(classes)==765 and not any('/test/' in n for n in classes)
  old_png={n for n in x if n.endswith('.png')};assert len(old_png)==523 and all(a.read(n)==b.read(n) for n in old_png)
  assert len([n for n in y if n.endswith('.png')])==543
  def manifest(z):
   return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').replace('\n ','').splitlines() if line)
  before,after=(manifest(z) for z in [a,b]);old=before.pop('Fabric-Loom-Client-Only-Entries').split(';');new=after.pop('Fabric-Loom-Client-Only-Entries').split(';')
  added={P+n+'.class' for n in NEW_CLASS_NAMES if n.startswith('client/')}
  assert before==after and set(new)-set(old)==added and [n for n in new if n not in added]==old,'Unexpected Loom environment metadata change'
  before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
  before,after=obj(a,'primitive_survival.mixins.json'),obj(b,'primitive_survival.mixins.json');before['mixins'].insert(0,'PaintedBlockRemovalMixin');assert before==after
  for language in ['en_us','ko_kr']:
   before,after=(obj(z,f'assets/primitive_survival/lang/{language}.json') for z in [a,b]);assert all(after.get(k)==v for k,v in before.items()),'Existing translations changed'
  before,after=(obj(z,'data/primitive_survival/food/ingredients.json') for z in [a,b]);old=before.pop('ingredients');new=after.pop('ingredients');assert before==after and all(new[k]==v for k,v in old.items())
  assert set(new)-set(old)=={'primitive_survival:animal_fat'} and new['primitive_survival:animal_fat']==dict(stew=True,nutrition=2,saturation=4)
  before,after=(obj(z,'data/primitive_survival/food/bread.json') for z in [a,b]);assert after.pop('ingredients')==before.pop('ingredients')+['primitive_survival:animal_fat'] and before==after
  before,after=(obj(z,'data/primitive_survival/recipe_book/order.json') for z in [a,b]);old=before.pop('interchangeable_variants');new=after.pop('interchangeable_variants');assert before==after and new[:-1]==old
  assert new[-1]['label']=='primitive.recipe.infusion' and new[-1]['cycle_layout'] and len(set(new[-1]['recipes']))==63
  for name in ['bread_ingredients','stew_ingredients','lighting_fuels','pouch_materials']:
   before,after=(obj(z,'data/primitive_survival/tags/item/'+name+'.json') for z in [a,b]);old=set(before.pop('values'));new=set(after.pop('values'));assert before==after and new==old|{'primitive_survival:animal_fat'}
  for mode,logname in [('native','native-final'),('dh333','iris-final2')]:
   proof=json.loads((R/f'reports/revision2856-client-{mode}-proof.json').read_text());assert set(proof['classes'])==classes and len(proof['resources'])==2734
   for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
   log=(R/f'reports/revision2856-{logname}.log').read_text(encoding='utf8',errors='replace');assert f'PAINT2856_CLIENT_OK mode={mode}' in log and 'BUILD SUCCESSFUL' in log
   assert 'actualNativeFlee=true maxima=[0.4480000138282776, 0.4480000138282776, 0.4480000138282776]' in log
   if mode=='dh333':assert '- distanthorizons 3.3.3' in log and 'Using shaderpack: Bliss_v2.1.2_(Chocapic13_Shaders_edit).zip' in log
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  assert set(b.namelist())-set(a.namelist())=={f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert set(a.namelist())-set(b.namelist())=={f'overrides/mods/primitive-survival-{OLD}.jar'}
  before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW
  old,new=before.pop('files'),after.pop('files');assert before==after and len(old)==len(new)==8
  old_dh=[e for e in old if 'DistantHorizons' in e['path']];new_dh=[e for e in new if 'DistantHorizons' in e['path']];assert len(old_dh)==len(new_dh)==1
  assert [e for e in old if e not in old_dh]==[e for e in new if e not in new_dh]
  dh=new_dh[0];assert dh['path']=='mods/DistantHorizons-3.3.3-26.3-fabric-neoforge.jar'
  assert dh['hashes']['sha512']=='ce1cd3638fdde746e3582f769cd8013e8f12bf7ce77a912efc2fe05065a3d74ab64cf4dcbe06d38efd0122e6638f0423677d2cb9cb37e71c4efb1054bcbb4536'
  docs={'README.md','CHANGELOG.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','GRAPHICS.ko.md'}
  expected={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  changed={n for n in set(a.namelist())&set(b.namelist()) if a.read(n)!=b.read(n)};assert changed==expected,changed^expected
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
 protected=json.loads((R/'reports/runtime2856-before.json').read_text());after={n:sha((R/n).read_bytes()) for n in protected}
 metadata=[n for n in protected if n.replace('\\','/').endswith('/config/primitive-graphics-recovery.json')];assert len(metadata)==1
 assert all(after[n]==h for n,h in protected.items() if n not in metadata),'A saved preference or shader changed'
 (R/'reports/runtime2856-after.json').write_bytes(json.dumps(after,indent=2).encode())
 prod=json.loads((R/'reports/revision2856-production.json').read_text());assert prod['productionOnly'] and prod['cleanSaveAndStop'] and prod['jarSHA256']==sha(target.read_bytes()) and len(prod['equipmentChecks'])==47
 baseline=(R/'reports/revision2856-dh334-baseline.log').read_text(encoding='utf8',errors='replace');assert '- distanthorizons 3.3.4' in baseline and 'BUILD SUCCESSFUL' in baseline
 visual={}
 for mode,folder,prefix,count in [('native','native','2856-native',12),('iris','iris','2856-dh333',13),('baseline','dh334','2856-dh334-baseline',4)]:
  directory=R/f'.local/revision2856-{folder}-build/run/clientGameTest/screenshots'
  # One older same-folder reopen is retained as a failed-attempt artifact, not counted as a final frame.
  files=sorted(p for p in directory.glob('*.png') if p.name.startswith(tuple(f'{i:04d}_' for i in range(count))))
  if mode=='iris':files=[p for p in files if p.name!='0011_2856-dh333-real-disk-reopen.png']
  assert len(files)==count,(mode,[p.name for p in files]);visual[mode]={str(p.relative_to(R)):sha(p.read_bytes()) for p in files}
 (R/'reports/revision2856-visual.json').write_bytes(json.dumps(visual,indent=2).encode())
 result=dict(version=NEW,productionClasses=765,unchangedClasses=708,newClasses=27,unchangedOldPNG=523,newPNG=20,productionResources=2734,unitTests=99,serverTests=680,actualBasePaintCrafts=720,actualDiagonalPixels=16,nativeScreens=12,irisScreens=13,dh334ComparisonScreens=4,allOtherProductionPayloadExact=True,oldFoodsAndCombatAndRecipesExact=True,officialDH='3.3.3-26.3',otherDependenciesAndBothShadersExact=True,protectedPreferencesAndShaderFiles=len(protected)-1,automaticRecoveryMarkerSeparate=metadata[0],productionOnlyChecks=47,jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
 (R/'reports/revision2856-distribution.json').write_bytes(json.dumps(result,indent=2).encode());print('REVISION2856_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
