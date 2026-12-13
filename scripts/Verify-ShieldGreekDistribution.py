"""Audit only the user-requested shield, Greek upper armor, thin plates and scent sound changes."""
from pathlib import Path
from zipfile import ZipFile
import json,hashlib,os
root=Path(__file__).resolve().parents[1];version='0.15.3';previous='0.15.2';A='assets/primitive_survival/'
jar=root/f'dist/mods/primitive-survival-{version}.jar';old=root/f'dist/previous-mods/primitive-survival-{previous}.jar'
metals='copper bronze brass iron gold tin lead zinc netherite'.split();native=[m+'_'+k for m in ['iron','gold'] for k in ['helmet','chestplate']]
added={'dev/primitivesurvival/equipment/GreekArmor.class','dev/primitivesurvival/client/mixin/ShieldLocalUseMixin.class'}
added|={A+f'{folder}/{n}.json' for n in native for folder in ['items','models/item']}
added|={'assets/minecraft/items/'+n.replace('gold_','golden_')+'.json' for n in native}
added|={A+'textures/item/'+n+'.png' for n in native}
added|={A+'equipment/greek_'+m+'.json' for m in ['iron','gold']}
added|={A+'textures/entity/equipment/humanoid/'+m+'.png' for m in ['iron','gold']}
pngs={A+'textures/item/'+m+'_plate.png' for m in metals}|{A+'textures/item/'+m+'_'+k+'.png' for m in ['bronze','brass'] for k in ['helmet','chestplate']}|{A+'textures/entity/equipment/humanoid/'+m+'.png' for m in ['bronze','brass']}
allowed={'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.client.mixins.json',A+'models/item/primitive_shield_in_hand.json',A+'lang/ko_kr.json',A+'lang/en_us.json'}|pngs
families=['dev/primitivesurvival/'+n for n in ['PrimitiveSurvival','ScentMaskingItem','client/ArmShieldLayer','client/mixin/ShieldFirstPersonMixin','client/mixin/ShieldInputMixin','mixin/ShieldSwapMixin','fire/Lanterns']]
def family(n):return any(n==f+'.class' or n.startswith(f+'$') and n.endswith('.class') for f in families)
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')};assert not before-after
    assert after-before==added,{'unexpected':sorted(after-before-added),'missing':sorted(added-(after-before))}
    changed={n for n in before if a.read(n)!=b.read(n)};assert all(n in allowed or family(n) for n in changed),sorted(n for n in changed if n not in allowed and not family(n))
    assert {n for n in changed if n.endswith('.png')}==pngs
    x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'));assert x.pop('version')==previous and y.pop('version')==version and x==y
    def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
    x,y=manifest(a),manifest(b);key='Fabric-Loom-Client-Only-Entries';entry='dev/primitivesurvival/client/mixin/ShieldLocalUseMixin.class;';assert entry in y[key];y[key]=y[key].replace(entry,'');assert x==y,'Only the new client mixin may extend the Loom split-environment manifest'
    name='primitive_survival.client.mixins.json';x,y=json.loads(a.read(name)),json.loads(b.read(name));y['client'].remove('ShieldLocalUseMixin');assert x==y
    name=A+'models/item/primitive_shield_in_hand.json';x,y=json.loads(a.read(name)),json.loads(b.read(name))
    for hand in ['righthand','lefthand']:
        key='firstperson_'+hand;assert y['display'][key]['rotation']==[0,0,5] and y['display'][key]['scale']==[.78,.78,.78];y['display'][key]=x['display'][key]
    assert x==y,'Shield geometry, third person display or icon changed'
    for locale in ['ko_kr','en_us']:
        name=A+'lang/'+locale+'.json';x,y=json.loads(a.read(name)),json.loads(b.read(name));keys={'item.minecraft.'+m+'_chestplate' for m in ['iron','golden']};assert set(y)-set(x)==keys
        for n in keys:assert y[n].endswith('흉갑' if locale=='ko_kr' else 'Cuirass');y.pop(n)
        for m in ['bronze','brass']:
            n='item.primitive_survival.'+m+'_chestplate';assert y[n].endswith('흉갑' if locale=='ko_kr' else 'Cuirass');y[n]=x[n]
        assert x==y
    assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
    fixed_classes=sum(n.endswith('.class') and n not in changed for n in before);fixed_pngs=sum(n.endswith('.png') and n not in changed for n in before)
    assert all(a.read(n)==b.read(n) for n in before if n.startswith('data/')),'Recipes, balance or worldgen changed'
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root/f'dist/PrimitiveSurvival-{previous}.mrpack') as a,ZipFile(pack) as b:
    x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
    an=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{previous}.jar'};bn=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{version}.jar'};assert an==bn and all(a.read(n)==b.read(n) for n in an);assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
build=root/os.environ.get('PRIMITIVE_BUILD_DIRECTORY','build');assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,changedPreviousRuntimeClasses=sorted(n for n in changed if n.endswith('.class')),addedRuntimeClasses=sorted(n for n in added if n.endswith('.class')),newAssetFiles=sorted(n for n in added if not n.endswith('.class')),unchangedRuntimeClasses=fixed_classes,unchangedPreviousPNGs=fixed_pngs,changedPreviousPNGs=sorted(pngs),allDataRecipesBalanceWorldgenExact=True,allOtherJarPayloadsExact=True,externalPackFilesExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
(root/'reports/shield-greek-distribution-0.15.3.json').write_text(json.dumps(report,indent=2)+'\n');print('SHIELD_GREEK_DISTRIBUTION_OK',json.dumps(report))
