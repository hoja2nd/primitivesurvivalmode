"""Only recovery and requested shield transforms may differ from the 0.15.3 release."""
from pathlib import Path
from zipfile import ZipFile
import json,hashlib,os

root=Path(__file__).resolve().parents[1];version='0.15.4';previous='0.15.3'
jar=root/f'dist/mods/primitive-survival-{version}.jar'
old=root/f'dist/previous-mods/primitive-survival-{previous}.jar'
model='assets/primitive_survival/models/item/primitive_shield_in_hand.json'
added={'dev/primitivesurvival/equipment/ShieldRecovery.class','dev/primitivesurvival/equipment/ShieldRecovery$1.class','data/primitive_survival/equipment/shield_recovery.json'}
classes={'dev/primitivesurvival/PrimitiveSurvival.class','dev/primitivesurvival/mixin/ArmShieldUseMixin.class','dev/primitivesurvival/client/mixin/ShieldFirstPersonMixin.class'}
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    assert not before-after and after-before==added,sorted((after-before)^added)
    changed={n for n in before if a.read(n)!=b.read(n)}
    assert changed==classes|{model,'fabric.mod.json'},sorted(changed)
    x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'));assert x.pop('version')==previous and y.pop('version')==version and x==y
    x,y=json.loads(a.read(model)),json.loads(b.read(model))
    for hand in ['righthand','lefthand']:
        k='thirdperson_'+hand;assert y['display'][k]==dict(rotation=[-90,-90,0],translation=[3.5,-2,4],scale=[1,1,1]);y['display'][k]=x['display'][k]
    k='firstperson_lefthand';assert y['display'][k]['rotation']==[0,0,-2] and y['display'][k]['translation']==[11.5,0,-10];y['display'][k]=x['display'][k]
    assert x==y,'Shield mesh, texture, icon or other display changed'
    assert json.loads(b.read('data/primitive_survival/equipment/shield_recovery.json'))=={'after_block_ticks':10}
    assert all(a.read(n)==b.read(n) for n in before if n.endswith('.png') or n.startswith('data/'))
    assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
    fixed_classes=sum(n.endswith('.class') and n not in changed for n in before)
    fixed_pngs=sum(n.endswith('.png') for n in before)
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root/f'dist/PrimitiveSurvival-{previous}.mrpack') as a,ZipFile(pack) as b:
    x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
    an=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{previous}.jar'}
    bn=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{version}.jar'}
    assert an==bn and all(a.read(n)==b.read(n) for n in an)
    assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
build=root/os.environ.get('PRIMITIVE_BUILD_DIRECTORY','build')
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,changedPreviousRuntimeClasses=sorted(classes),addedRuntimeClasses=sorted(n for n in added if n.endswith('.class')),
    unchangedRuntimeClasses=fixed_classes,unchangedAllPNGs=fixed_pngs,allPreviousDataRecipesBalanceWorldgenExact=True,
    armorRuntimeTexturesAndGeometryUnchanged=True,allOtherJarPayloadsExact=True,externalPackFilesExact=True,
    jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),
    packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
(root/'reports/shield-pose-distribution-0.15.4.json').write_text(json.dumps(report,indent=2)+'\n')
print('SHIELD_POSE_DISTRIBUTION_OK',json.dumps(report))
