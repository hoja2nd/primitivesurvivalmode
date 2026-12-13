"""Strict0.27.2 preservation audit for the user's cumulative0.27.3 changes."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.27.2';NEW='0.27.3'
FAMILIES={'CombatRules','ModItems','SandPanningItem','PanningRewards','mixin/SharpenedStackMixin','mounts/BolaEntity','mounts/MountState','mounts/MountRules','world/BlackSand','world/BlackSandPlan','world/PebbleBlock','world/YewBranchBlock','carcass/CarcassEntity','carcass/Carcasses','carcass/CarcassAppearance','mixin/CarcassDropsMixin','brewing/BrewingData','brewing/PotBrew','brewing/PotBrews','tribes/TribeNpc','client/CarcassRenderer','client/mixin/TurtleDeathPoseMixin'}
ART='assets/primitive_survival/textures/block/yew_log.png'
CHANGED={'fabric.mod.json','primitive_survival.client.mixins.json',ART,'assets/primitive_survival/models/block/yew_branches.json','data/primitive_survival/mounts/default.json','data/primitive_survival/equipment/metal_weapons.json'}
CHANGED.add('META-INF/MANIFEST.MF')
CHANGED|={'assets/primitive_survival/models/item/'+n+'.json' for n in ['game_meat','cooked_game_meat']}
CHANGED|={'assets/primitive_survival/lang/'+n+'.json' for n in ['en_us','ko_kr']}
CHANGED|={'data/primitive_survival/'+n for n in ['brewing/herbalism.json','creative/order.json','settlements/values.json']}
ADDED={'assets/primitive_survival/'+folder+'/'+n+ext for folder,ext in [('items','.json'),('models/item','.json'),('textures/item','.png')] for n in ['seafood_meat','cooked_seafood_meat']}
ADDED|={'data/primitive_survival/recipe/'+n+'.json' for n in ['campfire_game_meat','campfire_venison','campfire_seafood_meat','cook_seafood_meat']}
def jar(v):
 for folder in ['mods','previous-mods']:
  p=R/f'dist/{folder}/primitive-survival-{v}.jar'
  if p.exists():return p
 raise FileNotFoundError(v)
def family(n):return n.startswith('dev/primitivesurvival/') and n.endswith('.class') and n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0] in FAMILIES
def main():
 output=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(output) as b:
  old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);added=new-old;removed=old-new;changed={n for n in old&new if a.read(n)!=b.read(n)}
  assert all(n in ADDED or family(n) for n in added),sorted(added)
  assert removed=={'dev/primitivesurvival/world/BlackSandPlan$Patch.class'},sorted(removed)
  assert ADDED<=added
  assert all(n in CHANGED or family(n) for n in changed),sorted(n for n in changed if n not in CHANGED and not family(n))
  assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
  pngs=[n for n in old if n.endswith('.png')];assert {n for n in pngs if a.read(n)!=b.read(n)}=={ART};assert {n for n in added if n.endswith('.png')}=={n for n in ADDED if n.endswith('.png')}
  def manifest(z):
   result={};key=None
   for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').split('\n'):
    if not line:continue
    if line.startswith(' '):result[key]+=line[1:]
    else:key,value=line.split(': ',1);result[key]=value
   return result
  x,y=(manifest(z) for z in [a,b]);key='Fabric-Loom-Client-Only-Entries';before=set(x.pop(key).split(';'));after=set(y.pop(key).split(';'));assert after-before=={'dev/primitivesurvival/client/mixin/TurtleDeathPoseMixin.class'} and not before-after and x==y
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  path='primitive_survival.client.mixins.json';x,y=(json.loads(z.read(path)) for z in [a,b]);y['client'].remove('TurtleDeathPoseMixin');assert x==y
  path='data/primitive_survival/mounts/default.json';x,y=(json.loads(z.read(path)) for z in [a,b]);assert x['donkey_speed_multiplier']==.9 and y['donkey_speed_multiplier']==1.2;y['donkey_speed_multiplier']=.9;assert x==y
  path='data/primitive_survival/equipment/metal_weapons.json';x,y=(json.loads(z.read(path)) for z in [a,b]);assert x['materials']['iron']['damage']==5 and y['materials']['iron']['damage']==8;y['materials']['iron']['damage']=5;assert x==y
  path='data/primitive_survival/brewing/herbalism.json';x,y=(json.loads(z.read(path)) for z in [a,b]);assert y['pot_brewing']['vinegar_time_multiplier']==10;y['pot_brewing']['vinegar_time_multiplier']=2;assert x==y
  path='data/primitive_survival/creative/order.json';x,y=(json.loads(z.read(path)) for z in [a,b]);y['groups']['food'].remove('primitive_survival:seafood_meat');y['groups']['food'].remove('primitive_survival:cooked_seafood_meat');assert x==y
  path='data/primitive_survival/settlements/values.json';x,y=(json.loads(z.read(path)) for z in [a,b]);assert y.pop('primitive_survival:seafood_meat')==.2 and y.pop('primitive_survival:cooked_seafood_meat')==.25;assert x==y
  for locale in ['en_us','ko_kr']:
   path='assets/primitive_survival/lang/'+locale+'.json';x,y=(json.loads(z.read(path)) for z in [a,b]);assert y.pop('item.primitive_survival.seafood_meat') and y.pop('item.primitive_survival.cooked_seafood_meat');assert x==y
  for name in ['game_meat','cooked_game_meat']:
   path='assets/primitive_survival/models/item/'+name+'.json';x,y=(json.loads(z.read(path)) for z in [a,b]);held=y.pop('display');assert set(held)=={m+'_'+h for m in ['firstperson','thirdperson'] for h in ['righthand','lefthand']};assert x==y
  path='assets/primitive_survival/models/block/yew_branches.json';x,y=(json.loads(z.read(path)) for z in [a,b]);assert y['textures'].pop('end')=='primitive_survival:block/yew_log_top';assert y['textures']==x['textures'];assert len(x['elements'])==len(y['elements'])==1;assert x['elements'][0]['from']==y['elements'][0]['from'] and x['elements'][0]['to']==y['elements'][0]['to']
  frozen=sum(n.endswith('.class') and n not in changed for n in old)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','PANNING.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','ARCHERY.ko.md','METAL_WEAPONS.ko.md','BREWING.ko.md','ENTITIES.md','README.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs};old=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert old==new and all(a.read(n)==b.read(n) for n in old),[n for n in old&new if a.read(n)!=b.read(n)]
  for n in docs:
   if 'overrides/'+n in b.namelist():assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/{output.name}')==output.read_bytes()
 report=dict(version=NEW,added=sorted(added),changed=sorted(changed),removed=sorted(removed),unchangedPNGs=len(pngs)-1,changedPNGs=[ART],newFoodPNGs=2,unchangedOtherClasses=frozen,existingRecipesPanningTables179PricesAndWorldgenDataExact=True,newFoodRecipes=4,newFoodPrices=2,allOtherArtworkExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision273-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION273_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
