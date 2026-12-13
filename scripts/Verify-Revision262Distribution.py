"""Strict0.26.1 preservation audit for native offhand, finite belt lanterns, GUI flames and nails."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,subprocess,sys
R=Path(__file__).resolve().parents[1];OLD='0.26.1';NEW='0.26.2';P='dev/primitivesurvival/';A='assets/primitive_survival/';D='data/primitive_survival/'
FAMILIES={P+n for n in ['PrimitiveSurvival','crafting/HandCrafting','crafting/RecipeKnowledge','equipment/ArmShield','fire/Lanterns','fire/BeltLanterns','metallurgy/FacilityBlockEntity','metallurgy/FacilityCrafting','mixin/ArmShieldUseMixin','mixin/InventoryMenuMixin',
 'client/DynamicTorchLights','client/HeldCandleFlame','client/PrimitiveSurvivalClient','client/StoneLampRenderer','client/mixin/ShieldAvatarMixin','client/mixin/ShieldFirstPersonMixin','client/mixin/ShieldInputMixin','client/BeltLanternLayer','client/BeltLanternMotion','client/BeltLanternVisualState','client/BronzeLanternFlame','client/GuiFlameFrame','client/mixin/BeltLanternAvatarMixin','client/mixin/BeltLanternStateMixin','client/mixin/GuiEntityFlameMixin','client/mixin/GuiItemFlameMixin']}
MODELS={A+'models/block/'+n+'.json' for n in ['bronze_lantern_lit','bronze_lantern_hanging_lit']}
JSON={'fabric.mod.json','primitive_survival.mixins.json','primitive_survival.client.mixins.json',D+'hand_recipes/metal_nails.json',D+'settlements/values.json',A+'items/bronze_lantern_lit.json'}|MODELS
LICENSE='third_party/licenses/Beltborne-Lanterns-Apache-2.0.txt'
def jar(v):
 for folder in ['mods','previous-mods']:
  p=R/f'dist/{folder}/primitive-survival-{v}.jar'
  if p.exists():return p
 raise FileNotFoundError(v)
def family(n):return n[:-6].split('$')[0]
def manifest(z):
 rows=[]
 for s in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').splitlines():
  if s.startswith(' '):rows[-1]+=s[1:]
  elif s:rows.append(s)
 return dict(s.split(': ',1) for s in rows)
def main():
 current=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(current) as b:
  before,after=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
  assert removed=={P+'mixin/InventoryMenuMixin$2.class',P+'mixin/InventoryMenuMixin$3.class'},sorted(removed)
  unexpected={n for n in changed if not (family(n) in FAMILIES if n.endswith('.class') else n in JSON|{'META-INF/MANIFEST.MF','THIRD_PARTY.md'})};assert not unexpected,sorted(unexpected)
  assert all(family(n) in FAMILIES if n.endswith('.class') else n==LICENSE for n in added),sorted(added)
  assert sum(n.endswith('.png') for n in before)==401 and not any(n.endswith('.png') for n in changed|added|removed)
  assert not any(n.startswith(P+'test/') for n in after)
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
  x,y=(manifest(z) for z in [a,b]);oc=set(x.pop('Fabric-Loom-Client-Only-Entries').split(';'));nc=set(y.pop('Fabric-Loom-Client-Only-Entries').split(';'));assert x==y and not oc-nc and nc-oc=={n for n in added if n.startswith(P+'client/') and n.endswith('.class')}
  for name,key,retired,extra in [('primitive_survival.mixins.json','mixins',{'ArmShieldDamageMixin','ShieldPlacementMixin','ShieldSwapMixin'},[]),('primitive_survival.client.mixins.json','client',{'ShieldLocalUseMixin'},['GuiEntityFlameMixin','GuiItemFlameMixin','BeltLanternStateMixin','BeltLanternAvatarMixin'])]:
   x,y=(json.loads(z.read(name)) for z in [a,b]);old=x.pop(key);new=y.pop(key);assert new==[n for n in old if n not in retired]+extra and x==y
  x,y=(json.loads(z.read(D+'hand_recipes/metal_nails.json')) for z in [a,b]);assert x['materials']==[{'item':'minecraft:iron_ingot','count':1}] and x['result']['count']==8;x['materials']=[{'item':'primitive_survival:iron_piece','count':1}];x['result']['count']=4;assert x==y
  x,y=(json.loads(z.read(D+'settlements/values.json')) for z in [a,b]);assert y.keys()-x.keys()=={'primitive_survival:primitive_shield'} and not x.keys()-y.keys()
  products={n for n in y if n.startswith('minecraft:') and n.endswith('_door')};assert len(products)==10 and {n for n in x if x[n]!=y[n]}==products|{'primitive_survival:metal_nail'}
  assert all(y[n]==1/9 for n in products) and y['primitive_survival:metal_nail']==1/36 and y['primitive_survival:primitive_shield']==1/18
  for name in MODELS:
   x,y=(json.loads(z.read(name)) for z in [a,b]);old=len(x['elements']);x['elements']=[e for e in x['elements'] if not any(f.get('texture')=='#flame' for f in e['faces'].values())];assert old-len(x['elements'])==2 and x==y
  assert b.read(LICENSE)==(R/LICENSE).read_bytes() and b.read('THIRD_PARTY.md')==(R/'THIRD_PARTY.md').read_bytes()
  frozen=sum(n.endswith('.class') and n not in changed for n in before&after)
 with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
  docs={'BETA1.ko.md','LIGHTING.ko.md','TRADE_VALUES.ko.md','THIRD_PARTY.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  before=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};after=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
  assert before==after and all(a.read(n)==b.read(n) for n in before),'Unrelated pack payload changed'
  for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes()
  assert b.read(f'overrides/mods/{current.name}')==current.read_bytes()
 for script in ['Build-TradeValues.py','Build-BeltLanternResources.py']:subprocess.run([sys.executable,str(R/'scripts'/script),'--check'],check=True)
 report=dict(version=NEW,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOtherClasses=frozen,unchangedPNGs=401,otherRecipesStatsAnimalsWorldgenAndExternalPackExact=True,bronzeBodyUVsExactExceptTwoRemovedFirePlanes=True,nailValue=1/36,doorValue=1/9,shieldValue=1/18,beltborneCommit='2fc03138baba245fe241f6f3d6b8f1fde818185d',apacheLicenseBundled=True,jarBytes=current.stat().st_size,jarSHA256=hashlib.sha256(current.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (R/'reports/revision262-distribution.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('REVISION262_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added','removed']}))
if __name__=='__main__':main()
