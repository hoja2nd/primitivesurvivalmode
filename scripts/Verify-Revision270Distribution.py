"""Audit the requested recipe UI, sandstone, camel, pen and roaming trader revision against 0.26.4."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.26.4';NEW='0.27.0'
FAMILIES={
 'client/InventoryRecipeBook','client/PrimitiveSurvivalClient','client/mixin/InventoryInputMixin',
 'crafting/HandCrafting','crafting/RecipeBookNavigation','crafting/RecipeBookPresentation','metallurgy/FacilityCrafting',
 'mounts/Mounts','mounts/MountState','mixin/CamelReinsMixin','mixin/LivestockPenPathMixin',
 'client/CamelSaddleBagLayer','client/mixin/CamelMountRendererMixin','client/mixin/MountRenderStateMixin',
 'tribes/CampLife','tribes/PenNavigation','tribes/RoamingTraders','tribes/TraderCompanions','client/RoamingTraderRenderer'}
DATA={'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.mixins.json','primitive_survival.client.mixins.json',
 'assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json',
 'data/primitive_survival/geology/resources.json','data/primitive_survival/hand_recipes/archery/stone_arrow.json'}
def jar(v):
 for directory in ['mods','previous-mods']:
  p=R/f'dist/{directory}/primitive-survival-{v}.jar'
  if p.exists():return p
 raise FileNotFoundError(v)
def allowed(n):
 if n in DATA:return True
 if not n.endswith('.class') or not n.startswith('dev/primitivesurvival/'):return False
 return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(output) as b:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);added=new-old;removed=old-new;changed={n for n in old&new if a.read(n)!=b.read(n)}
  assert not removed,sorted(removed);assert all(allowed(n) for n in changed|added),sorted(n for n in changed|added if not allowed(n))
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  manifests=[]
  for z in [a,b]:
   lines=[]
   for line in z.read('META-INF/MANIFEST.MF').decode().splitlines():
    if not line:continue
    if line.startswith(' '):lines[-1]+=line[1:]
    else:lines.append(line)
   manifests.append(dict(line.split(': ',1) for line in lines))
  x,y=manifests;xc=set(x.pop('Fabric-Loom-Client-Only-Entries').split(';'));yc=set(y.pop('Fabric-Loom-Client-Only-Entries').split(';'))
  assert x==y and xc<=yc and yc-xc=={n for n in added if n.startswith('dev/primitivesurvival/client/')},'Only actual new client classes may extend the generated environment manifest'
  pngs=[n for n in old if n.endswith('.png')];assert all(a.read(n)==b.read(n) for n in pngs)
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  path='data/primitive_survival/geology/resources.json';x,y=(json.loads(z.read(path)) for z in [a,b]);fine=next(r for r in y['veins'] if r['block'].endswith('fine_sandstone'))
  assert (fine.pop('surface_rarity'),fine.pop('surface_radius'),fine.pop('surface_depth'))==(1,3,3) and x==y,'Other deposit parameters changed'
  path='data/primitive_survival/hand_recipes/archery/stone_arrow.json';x,y=(json.loads(z.read(path)) for z in [a,b]);assert x['materials']==y['materials'] and x['result']==y['result'] and x['tools']==y['tools']
  assert not y.get('shapeless',False) and {c['slot'] for c in y['layouts'][0]}=={1,4,6,7,8}
  frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md','RESOURCES.ko.md','ARCHERY.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(a.read(n)==b.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/{output.name}')==output.read_bytes()
 report=dict(version=NEW,added=sorted(added),changed=sorted(changed),removed=[],unchangedPNGs=len(pngs),unchangedOtherClasses=frozen,allArtworkModelsStatsPricesAndOtherRecipesExact=True,onlyFineSandstoneSurfaceExposureChanged=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision270-distribution.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('REVISION270_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
