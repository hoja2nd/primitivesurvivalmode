"""Strict 0.26.0 -> 0.26.1 audit: native pot colors, held transforms and the requested runtime fixes."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD='0.26.0';VERSION='0.26.1'
P='dev/primitivesurvival/';A='assets/primitive_survival/'
FAMILIES={P+n for n in ['ModComponents','tribes/CampMarket','tribes/RoamingTraders','tribes/TraderCompanions','mixin/RoamingTraderMixin','client/PrimitiveSurvivalClient','client/UnfiredLargePotRenderer']}
SWORDS={'bronze_longsword','iron_longsword','meteoric_iron_longsword','meteoric_iron_longsword_etched'}
MODELS={A+'models/item/'+n+'.json' for n in SWORDS}
JSON={'fabric.mod.json',A+'items/unfired_large_pot.json',A+'models/item/unfired_large_pot.json','data/primitive_survival/settlements/values.json'}|MODELS
NEW_PNG={A+'textures/entity/decorated_pot/unfired_large_pot_'+n+'.png' for n in ['base','side']}
def jar(version):
 for folder in ['mods','previous-mods']:
  p=ROOT/f'dist/{folder}/primitive-survival-{version}.jar'
  if p.exists():return p
 raise FileNotFoundError(version)
def family(n):return n[:-6].split('$')[0]
def manifest(z):
 rows=[]
 for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r','').splitlines():
  if line.startswith(' '):rows[-1]+=line[1:]
  elif line:rows.append(line)
 return dict(line.split(': ',1) for line in rows)
def main():
 output=jar(VERSION);pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
 with ZipFile(jar(OLD)) as a,ZipFile(output) as b:
  before,after=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b])
  changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
  assert not removed,sorted(removed)
  unexpected={n for n in changed if not (family(n) in FAMILIES if n.endswith('.class') else n in JSON|{'META-INF/MANIFEST.MF'})}
  assert not unexpected,sorted(unexpected)
  assert all(family(n) in FAMILIES if n.endswith('.class') else n in NEW_PNG for n in added),sorted(added)
  assert len([n for n in before if n.endswith('.png')])==399
  assert not any(n.endswith('.png') for n in changed)
  assert {n for n in added if n.endswith('.png')}==NEW_PNG
  for name in MODELS:
   x,y=(json.loads(z.read(name)) for z in [a,b]);old,new=x.pop('display'),y.pop('display');assert x==y
   assert old.keys()==new.keys()
   for context,v in old.items():
    n=new[context];assert n['scale']==v['scale']
    assert n['rotation'][:2]==v['rotation'][:2]
    assert n['rotation'][2]-v['rotation'][2]==(-180 if context.endswith('lefthand') else 180)
  x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
  x,y=(manifest(z) for z in [a,b]);oc=set(x.pop('Fabric-Loom-Client-Only-Entries').split(';'));nc=set(y.pop('Fabric-Loom-Client-Only-Entries').split(';'));assert x==y and not oc-nc and nc-oc=={n for n in added if n.startswith(P+'client/') and n.endswith('.class')}
  assert not any(n.startswith(P+'test/') for n in after)
  frozen=sum(n.endswith('.class') and n not in changed for n in before)
  for n in NEW_PNG:assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes()
  assert b.read('data/primitive_survival/settlements/values.json')==(ROOT/'src/main/resources/data/primitive_survival/settlements/values.json').read_bytes()
 with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
  x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x['files']==y['files'] and x['dependencies']==y['dependencies']
  docs={'BETA1.ko.md','ENTITIES.md','METAL_WEAPONS.ko.md','BREWING.ko.md','TRADE_VALUES.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
  old=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};new=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{VERSION}.jar'}
  assert old==new and all(a.read(n)==b.read(n) for n in old),'Unrelated pack payload changed'
  for d in docs:assert b.read('overrides/'+d)==(ROOT/d).read_bytes()
  assert b.read(f'overrides/mods/{output.name}')==output.read_bytes()
 import subprocess,sys
 subprocess.run([sys.executable,str(ROOT/'scripts/Build-UnfiredLargePotArt.py'),'--check'],check=True)
 subprocess.run([sys.executable,str(ROOT/'scripts/Build-TradeValues.py'),'--check'],check=True)
 report=dict(version=VERSION,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOriginalPNGs=399,newNativeColorOnlyPNGs=2,unchangedOtherClasses=frozen,swordArtSizeAndGameplayExact=True,requestedTradePricesAndGuideExact=True,otherRecipesAnimalsWorldgenDataExact=True,externalPackPayloadExact=True,jarBytes=output.stat().st_size,jarSHA256=hashlib.sha256(output.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
 (ROOT/f'reports/repair261-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8')
 print('REPAIR261_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added','removed']}))
if __name__=='__main__':main()
