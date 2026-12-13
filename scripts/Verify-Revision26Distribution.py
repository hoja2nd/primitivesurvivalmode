"""Strict0.25.0 preservation audit for the explicitly requested0.26.0 revision."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD='0.25.0';VERSION='0.26.0';P='dev/primitivesurvival/';A='assets/primitive_survival/';D='data/primitive_survival/'
FAMILIES={P+n for n in [
 'PrimitiveSurvival','crafting/RecipeCatalog','fire/Lanterns','fire/Torches','fire/Campfires','mounts/Mounts','mounts/BolaEntity','mounts/BolaBindings',
 'tribes/CampArchitecture','tribes/CampLife','tribes/CampMarket','tribes/CampPiece','tribes/CampPlan','tribes/CampProperty','tribes/CampStructure','tribes/TradeMenu','tribes/TribeNpc','tribes/TribeTrade','tribes/Tribes','tribes/EscapeCampfireGoal','tribes/RoamingTraderAccess','tribes/RoamingTraders','tribes/TradePartner',
 'world/Pines','world/ResinRules','world/VanillaReplacements','mixin/CampfireIgnitionMixin','mixin/RoamingTraderMixin',
 'client/HeldCandleFlame','client/PrimitiveSurvivalClient','client/BolaBindingVisual','client/BolaVisualState','client/RoamingTraderRenderer','client/StoneLampFlame','client/StoneLampHolding','client/StoneLampRenderer',
 'client/mixin/AtlatlAvatarMixin','client/mixin/ShieldFirstPersonMixin','client/mixin/BolaRendererMixin','client/mixin/BolaStateMixin','client/mixin/StoneLampFirstPersonMixin']}
SWORDS={'bronze_longsword','iron_longsword','meteoric_iron_longsword','meteoric_iron_longsword_etched'}
PNG={A+'textures/item/'+n+'.png' for n in SWORDS|{'horn_bow','horn_bow_pulling_0','horn_bow_pulling_1','horn_bow_pulling_2','small_branch','yew_branch'}}|{A+'textures/block/'+n+'.png' for n in ['yew_log','yew_log_top']}
JSON={'fabric.mod.json','primitive_survival.mixins.json','primitive_survival.client.mixins.json',D+'creative/order.json',D+'recipe_book/order.json',D+'settlements/values.json'}|{A+'lang/'+n+'.json' for n in ['ko_kr','en_us']}|{A+'models/item/'+n+'.json' for n in SWORDS}|{A+'blockstates/stone_lamp.json',A+'items/stone_lamp_lit.json',A+'items/unfired_large_pot.json',A+'models/block/stone_lamp.json',A+'models/block/stone_lamp_lit.json'}
NEW={D+'resources/resin.json',A+'items/campfire.json',A+'items/stone_lamp_filled.json',A+'models/block/stone_lamp_filled.json',A+'models/item/stone_lamp_flame.json',A+'models/item/unfired_large_pot.json',A+'textures/block/unfired_large_pot.png','data/minecraft/loot_table/blocks/campfire.json'}|{'data/minecraft/recipe/'+n+'.json' for n in ['campfire','hay_block','wheat']}|{D+'hand_recipes/'+n+'.json' for n in ['campfire','fiber_hay','hay_fiber','lead']}
def archive(version):
 for directory in ['mods','previous-mods']:
  p=ROOT/f'dist/{directory}/primitive-survival-{version}.jar'
  if p.exists():return p
 raise FileNotFoundError(version)
def family(n):return n[:-6].split('$')[0]
def manifest(z):
 lines=z.read('META-INF/MANIFEST.MF').decode().replace('\r','').splitlines();rows=[]
 for line in lines:
  if line.startswith(' '):rows[-1]+=line[1:]
  elif line:rows.append(line)
 return dict(line.split(': ',1) for line in rows)
def main():
 jar=archive(VERSION);pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
 with ZipFile(archive(OLD)) as a,ZipFile(jar) as b:
  before,after=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
  assert not removed,sorted(removed)
  assert all(family(n) in FAMILIES if n.endswith('.class') else n in JSON|PNG|{'META-INF/MANIFEST.MF'} for n in changed),sorted(changed-{n for n in changed if (family(n) in FAMILIES if n.endswith('.class') else n in JSON|PNG|{'META-INF/MANIFEST.MF'})})
  assert all(family(n) in FAMILIES if n.endswith('.class') else n in NEW for n in added),sorted(added)
  assert {n for n in before if n.endswith('.png')}.__len__()==398
  assert {n for n in changed if n.endswith('.png')}==PNG
  assert {n for n in added if n.endswith('.png')}=={A+'textures/block/unfired_large_pot.png'}
  with ZipFile(archive('0.23.0')) as previous:assert b.read(A+'textures/item/small_branch.png')==previous.read(A+'textures/item/small_branch.png'),'Previous small twig icon must be restored exactly'
  from PIL import Image
  import io
  raw,etched=(Image.open(io.BytesIO(b.read(A+'textures/item/'+n+'.png'))).convert('RGBA') for n in ['meteoric_iron_longsword','meteoric_iron_longsword_etched'])
  assert raw.getchannel('A').tobytes()==etched.getchannel('A').tobytes(),'Raw/etched katana shape differs'
  x,y=(manifest(z) for z in [a,b]);old_clients=set(x.pop('Fabric-Loom-Client-Only-Entries').split(';'));new_clients=set(y.pop('Fabric-Loom-Client-Only-Entries').split(';'));assert x==y and not old_clients-new_clients and new_clients-old_clients=={n for n in added if n.startswith(P+'client/') and n.endswith('.class')}
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
  for name,key,extra in [('primitive_survival.mixins.json','mixins',['RoamingTraderMixin','CampfireIgnitionMixin']),('primitive_survival.client.mixins.json','client',['BolaStateMixin','BolaRendererMixin','StoneLampFirstPersonMixin'])]:
   x,y=(json.loads(z.read(name)) for z in [a,b]);assert y.pop(key)==x.pop(key)+extra and x==y
  for lang in ['ko_kr','en_us']:
   x,y=(json.loads(z.read(A+'lang/'+lang+'.json')) for z in [a,b]);assert x.keys()==y.keys() and {k for k in x if x[k]!=y[k]}=={'primitive.trade.controls'}
  x,y=(json.loads(z.read(D+'settlements/values.json')) for z in [a,b]);assert all(y[k]==v for k,v in x.items()) and {k:y[k] for k in y.keys()-x.keys()}=={'primitive_survival:bronze_longsword':10,'primitive_survival:iron_longsword':16}
  x,y=(json.loads(z.read(D+'creative/order.json')) for z in [a,b]);y['groups']={k:[n for n in v if n!='primitive_survival:campfire'] for k,v in y['groups'].items()};assert x==y
  x,y=(json.loads(z.read(D+'recipe_book/order.json')) for z in [a,b]);assert len(y.pop('variants'))==2;y['groups']=[g for g in y['groups'] if g['name']!='additional_materials'];[g.update(recipes=[n for n in g['recipes'] if n!='primitive_survival:campfire']) for g in y['groups']];assert x==y
  assert not any(n.startswith(P+'test/') for n in after)
  frozen=sum(n.endswith('.class') and n not in changed for n in before)
 with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x['files']==y['files'] and x['dependencies']==y['dependencies']
  docs={'BETA1.ko.md','ARCHERY.ko.md','ENTITIES.md','RESOURCES.ko.md','LIGHTING.ko.md','METAL_WEAPONS.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  before=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};after=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{VERSION}.jar'};assert before==after and all(a.read(n)==b.read(n) for n in before)
  for d in docs:assert b.read('overrides/'+d)==(ROOT/d).read_bytes()
  assert b.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
 report=dict(version=VERSION,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOriginalPNGs=398-len(PNG),authorizedChangedPNGs=sorted(PNG),newPNGs=1,unchangedOtherClasses=frozen,smallTwigExactlyRestoredFrom='0.23.0',katanaRawEtchedAlphaIdentical=True,otherRecipesBalanceAnimalsWorldgenDataExact=True,externalPackPayloadExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (ROOT/f'reports/revision26-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('REVISION26_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added','removed','authorizedChangedPNGs']}))
if __name__=='__main__':main()
