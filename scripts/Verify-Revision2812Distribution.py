"""Allow only bound molar reputation/UI and9 explicitly redesigned natural gem icons."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,io,os,subprocess,tempfile
from PIL import Image
R=Path(__file__).resolve().parents[1];OLD='0.28.11';NEW='0.28.12'
GEMS=['rough_ruby','rough_sapphire','rough_garnet','rough_opal','diamond','emerald','amethyst_shard','quartz','lapis_lazuli']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def data(z,n):return json.loads(z.read(n))
def manifest(z):
 lines=[]
 for line in z.read('META-INF/MANIFEST.MF').decode().splitlines():
  if not line:continue
  if line.startswith(' '):lines[-1]+=line[1:]
  else:lines.append(line)
 return dict(line.split(': ',1) for line in lines)
def main():
 out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack';base='dev/primitivesurvival/'
 added={base+n+'.class' for n in ['carcass/CorpseInventoryMenu$2','client/CorpseInventoryScreen$1','client/MolarDisplay','tribes/MolarReputation']}|{'assets/primitive_survival/textures/gui/barbarian_molar.png'}
 classes={base+n+'.class' for n in ['PrimitiveSurvival','carcass/CarcassEntity','carcass/CorpseInventoryMenu','carcass/CorpseInventoryMenu$1','client/CorpseInventoryScreen','client/mixin/InventoryScreenMixin','tribes/CampMarket','tribes/TradeMenu']}
 art={'assets/primitive_survival/textures/item/'+n+'.png' for n in GEMS};langs={'assets/primitive_survival/lang/'+n+'.json' for n in ['ko_kr','en_us']}
 with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);assert new-old==added and not old-new,('Unexpected production additions/removals',new-old,old-new)
  changed={n for n in old if before.read(n)!=after.read(n)};assert changed==classes|art|langs|{'fabric.mod.json','META-INF/MANIFEST.MF'},sorted(changed^(classes|art|langs|{'fabric.mod.json','META-INF/MANIFEST.MF'}))
  x,y=manifest(before),manifest(after);a,b=(set(v.pop('Fabric-Loom-Client-Only-Entries').split(';')) for v in [x,y]);assert b-a=={base+'client/CorpseInventoryScreen$1.class',base+'client/MolarDisplay.class'} and not a-b and x==y
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  keys={'primitive.molar.'+n for n in ['name','reputation','extract','need_hammer','limit']}
  for n in langs:
   x,y=data(before,n),data(after,n);assert set(y)-set(x)==keys and all(y[k]==v for k,v in x.items())
  for n in art|{'assets/primitive_survival/textures/gui/barbarian_molar.png'}:
   im=Image.open(io.BytesIO(after.read(n))).convert('RGBA');assert im.size==((16,16) if '/gui/' in n else (32,32));colors=set(im.get_flattened_data());assert len(colors)<=24 and all(c[3] in [0,255] for c in colors)
   assert after.read(n)==(R/'src/main/resources'/n).read_bytes()
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  png=sum(n.endswith('.png') and n not in art for n in old);unchanged=sum(n.endswith('.class') and n not in changed for n in old);assert png==436
  jdk=Path(os.environ.get('JAVA_HOME',''))/'bin/javap.exe'
  if not jdk.is_file():jdk=next((Path(os.environ['LOCALAPPDATA'])/'Programs/Eclipse Adoptium').glob('jdk-25*'))/'bin/javap.exe'
  with tempfile.TemporaryDirectory(prefix='primitive2812-') as folder:
   outputs=[]
   for i,z in enumerate([before,after]):
    name='CorpseInventoryMenu$'+str(i+1);p=Path(folder)/str(i)/(name+'.class');p.parent.mkdir();p.write_bytes(z.read(base+'carcass/'+name+'.class'));outputs.append(subprocess.check_output([str(jdk),'-c','-p','-s',str(p)],text=True).replace('CorpseInventoryMenu$'+str(i+1),'CorpseInventoryMenu$SLOT'))
   assert outputs[0]==outputs[1],'Existing native corpse loot-slot instructions changed'
  assert len(data(after,'data/primitive_survival/settlements/values.json'))==186
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  x=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert x==y and all(before.read(n)==after.read(n) for n in x),'External pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
  assert after.read('overrides/mods/'+out.name)==out.read_bytes()
 original=json.loads((R/'reports/runtime2812-before.json').read_text());current={str(p.relative_to(R)).replace('\\','/'):hashlib.sha256(p.read_bytes()).hexdigest() for root in ['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources'] for p in (R/root).rglob('*') if p.is_file()};assert current==original,'Original runtime changed'
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedRuntimeClasses=unchanged,unchangedOtherPNG=png,redesignedNaturalGemIcons=GEMS,newNative16pxMolarGUI=True,noMolarItemRegistryEntry=True,allRecipesModelsWorldgenOreDropsBasePricesEquipmentLightingAndCampLedgerExact=True,normalCorpseNativeLootSlotInstructionsExact=True,originalRuntimeFilesExact=len(original),externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=hashlib.sha256(out.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision2812-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION2812_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
