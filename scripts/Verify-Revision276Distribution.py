"""Strict 0.27.5 -> 0.27.6 audit; preserve every existing PNG and unrelated runtime/data byte."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.27.5';NEW='0.27.6';A='assets/primitive_survival/'
FAMILIES=set('''ModItems carcass/CarcassEntity crafting/ToolFunctions entities/AnimalBrain fire/Campfires fire/Torches tribes/CampTerritories tribes/TribeNpc brewing/EdibleHerbs mixin/EdibleHerbsMixin
client/CarcassRenderer client/DynamicTorchLights client/HeldCandleFlame client/MountVisualState client/PrimitiveSurvivalClient client/map/WorldMapScreen client/map/WorldMaps client/mixin/CamelMountRendererMixin client/mixin/InventoryScreenMixin client/mixin/MountRenderStateMixin client/mixin/MountRendererMixin client/CamelRopeBridleLayer client/InventoryEffects client/RopeBridleLayer client/TorchFlame client/TorchRenderer client/map/MapMarkers client/mixin/CamelBridleMixin client/mixin/EquineBridleMixin'''.split())
PNG={A+'textures/entity/'+n+'.png' for n in ['horse_rope_bridle','camel_rope_bridle']}|{A+'textures/gui/map/'+n+'.png' for n in ['home','danger','treasure','mine','cave','camp','farm','water']}|{A+'textures/block/torch_ember.png'}
MODELS={A+'models/block/'+n+'_ember.json' for n in ['torch','wall_torch']}
RESOURCE={'META-INF/MANIFEST.MF','fabric.mod.json','primitive_survival.mixins.json','primitive_survival.client.mixins.json'}|{A+'lang/'+l+'.json' for l in ['ko_kr','en_us']}|{A+'blockstates/'+n+'.json' for n in ['torch','wall_torch']}|{A+'items/torch.json'}
def jar(version):
 for directory in ['mods','previous-mods']:
  path=R/f'dist/{directory}/primitive-survival-{version}.jar'
  if path.exists():return path
 raise FileNotFoundError(version)
def family(n):return n.startswith('dev/primitivesurvival/') and n.endswith('.class') and n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def data(z,n):return json.loads(z.read(n))
def manifest(z):
 lines=[]
 for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').split('\n'):
  if line.startswith(' '):lines[-1]+=line[1:]
  elif line:lines.append(line)
 return dict(line.split(': ',1) for line in lines)
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as before,ZipFile(output) as after:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after]);added=new-old;removed=old-new;assert not removed,sorted(removed)
  assert PNG|MODELS<=added and all(family(n) or n in PNG|MODELS for n in added),sorted(added)
  changed={n for n in old&new if before.read(n)!=after.read(n)};assert all(family(n) or n in RESOURCE for n in changed),sorted(changed)
  x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(manifest(z) for z in [before,after]);key='Fabric-Loom-Client-Only-Entries';x_entries,y_entries=(set(m.pop(key).split(';')) for m in [x,y]);assert x==y and x_entries<=y_entries and y_entries-x_entries=={n for n in added if n.startswith('dev/primitivesurvival/client/') and n.endswith('.class')}
  for name,key,extra in [('primitive_survival.mixins.json','mixins',{'EdibleHerbsMixin'}),('primitive_survival.client.mixins.json','client',{'EquineBridleMixin','CamelBridleMixin'})]:
   x,y=(data(z,name) for z in [before,after]);assert set(y[key])-set(x[key])==extra and [n for n in y[key] if n not in extra]==x[key];y[key]=x[key];assert x==y
  marker_keys={'primitive.map.marker.'+n for n in ['home','danger','treasure','mine','cave','camp','farm','water','select','remove','limit']}|{'primitive.map.markers_help'}
  for lang in ['ko_kr','en_us']:
   x,y=(data(z,A+'lang/'+lang+'.json') for z in [before,after]);assert set(y)-set(x)==marker_keys and all(y[k]==v for k,v in x.items())
  for name in ['torch','wall_torch']:
   x,y=(data(z,A+'blockstates/'+name+'.json')['variants'] for z in [before,after]);assert len(y)==12*len(x)
   for k,v in x.items():assert y['burn_stage=0'+(','+k if k else '')]==v
  x,y=(data(z,A+'items/torch.json')['model'] for z in [before,after]);old_fallback=x.pop('fallback');new_fallback=y.pop('fallback');assert new_fallback['fallback']==old_fallback and new_fallback['normalize'] is False and new_fallback['entries'][0]['threshold']==23999
  for case in y['cases']:assert case['model']['models'][1]['model']['type']=='primitive_survival:torch_flame';case['model']['models'][1]['model']['type']='primitive_survival:held_candle_flame'
  assert x==y
  pngs=sum(n.endswith('.png') for n in old);assert pngs==408 and all(before.read(n)==after.read(n) for n in old if n.endswith('.png'))
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
  x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','ENTITIES.md','TRADE_VALUES.ko.md','BREWING.ko.md','LIGHTING.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert old==new and all(before.read(n)==after.read(n) for n in old),'Unrelated pack payload changed'
  for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes()
  assert after.read(f'overrides/mods/{output.name}')==output.read_bytes()
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedPNGs=pngs,newPNGs=len(PNG),unchangedOtherClasses=frozen,allOtherDataRecipesModels181PricesPanningWorldgenExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision276-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION276_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added','removed']}))
if __name__=='__main__':main()
