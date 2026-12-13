"""Strict 0.15.4 -> 0.15.5 audit: three client classes, fitted mesh data and twelve armor PNGs only."""
from pathlib import Path
from zipfile import ZipFile
import json,hashlib,os

root=Path(__file__).resolve().parents[1];version='0.15.5';previous='0.15.4';A='assets/primitive_survival/'
jar=root/f'dist/mods/primitive-survival-{version}.jar';old=root/f'dist/previous-mods/primitive-survival-{previous}.jar'
newclasses={'dev/primitivesurvival/client/GreekUpperArmorModels.class','dev/primitivesurvival/client/mixin/GreekArmorLayerMixin.class','dev/primitivesurvival/client/mixin/GreekArmorAvatarMixin.class'}
added=newclasses|{A+'armor_models/greek_upper.json'}
pngs={A+'textures/entity/equipment/humanoid/'+m+'.png' for m in ['bronze','brass','iron','gold']}|{A+'textures/item/'+m+'_'+k+'.png' for m in ['bronze','brass','iron','gold'] for k in ['helmet','chestplate']}
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    assert not before-after and after-before==added,sorted((after-before)^added)
    changed={n for n in before if a.read(n)!=b.read(n)}
    assert changed==pngs|{'fabric.mod.json','primitive_survival.client.mixins.json','META-INF/MANIFEST.MF'},sorted(changed)
    assert all(a.read(n)==b.read(n) for n in before if n.startswith('data/') or n.endswith('.class'))
    x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'));assert x.pop('version')==previous and y.pop('version')==version and x==y
    x,y=json.loads(a.read('primitive_survival.client.mixins.json')),json.loads(b.read('primitive_survival.client.mixins.json'))
    for name in ['GreekArmorLayerMixin','GreekArmorAvatarMixin']:y['client'].remove(name)
    assert x==y
    def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
    x,y=manifest(a),manifest(b);key='Fabric-Loom-Client-Only-Entries'
    for name in newclasses:assert name+';' in y[key];y[key]=y[key].replace(name+';','')
    assert x==y
    assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
    fixed_classes=sum(n.endswith('.class') for n in before);fixed_pngs=sum(n.endswith('.png') and n not in changed for n in before)
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root/f'dist/PrimitiveSurvival-{previous}.mrpack') as a,ZipFile(pack) as b:
    x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
    an=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{previous}.jar'};bn=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{version}.jar'}
    assert an==bn and all(a.read(n)==b.read(n) for n in an);assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
build=root/os.environ.get('PRIMITIVE_BUILD_DIRECTORY','build');assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,newClientClasses=sorted(newclasses),unchangedAllPreviousClasses=fixed_classes,unchangedOtherPNGs=fixed_pngs,changedArmorPNGs=sorted(pngs),allDataRecipesStatsWorldgenExact=True,shieldRecoveryAndAllOtherFeaturesExact=True,allOtherJarPayloadsExact=True,allExternalPackFilesExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
(root/'reports/armor-redesign-distribution-0.15.5.json').write_text(json.dumps(report,indent=2)+'\n');print('ARMOR_REDESIGN_DISTRIBUTION_OK',json.dumps(report))
