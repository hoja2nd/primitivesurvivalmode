"""0.15.2 approved roaming, facility/shield visuals and metal armor scope audit against0.15.1."""
from pathlib import Path
from zipfile import ZipFile
import json,hashlib,os
root=Path(__file__).resolve().parents[1];version='0.15.2';previous='0.15.1'
jar=root/f'dist/mods/primitive-survival-{version}.jar';old=root/f'dist/previous-mods/primitive-survival-{previous}.jar'
metals='copper bronze brass iron gold tin lead zinc netherite'.split()
items=[m+'_plate' for m in metals]+['brass_nugget','netherite_nugget']+[m+'_'+k for m in ['bronze','brass'] for k in ['helmet','chestplate']]
families=['dev/primitivesurvival/'+n for n in ['PrimitiveSurvival','entities/AnimalBrain','metallurgy/FacilityBlockEntity','client/ArmShieldLayer','client/ShieldVisualState','client/SlotHints','client/mixin/ShieldAvatarMixin','client/mixin/ShieldFirstPersonMixin','client/mixin/ShieldStateMixin']]
assets='assets/primitive_survival/';data='data/primitive_survival/'
added={'dev/primitivesurvival/equipment/PlateArmor.class',data+'equipment/plate_materials.json'}
added|={data+'hand_recipes/'+m+'_nuggets.json' for m in metals if m!='bronze'}
added|={data+'hand_recipes/'+m+'_plates.json' for m in metals}
added|={data+'hand_recipes/'+m+'_'+k+'.json' for m in ['bronze','brass','iron','gold'] for k in ['helmet','chestplate']}
added|={data+'tags/item/tools/'+role+'.json' for role in ['iron_axe','iron_hammer']}
added|={data+'tags/item/repairs_'+m+'_armor.json' for m in ['bronze','brass']}
added|={'data/minecraft/tags/item/'+tag+'.json' for tag in ['head_armor','chest_armor','trimmable_armor']}
added|={assets+f'{folder}/{n}.json' for n in items for folder in ['items','models/item']}
added|={assets+'textures/item/'+n+'.png' for n in items}
added|={assets+'equipment/'+m+'.json' for m in ['bronze','brass']}
added|={assets+'textures/entity/equipment/humanoid/'+m+'.png' for m in ['bronze','brass']}
added|={assets+'textures/block/'+n+'.png' for n in ['shield_planks','shield_back']}
added|={assets+'textures/gui/sprites/slot_hints/'+n+'.png' for n in ['bottle','pot','bellows']}
changed_png={assets+'textures/'+n+'.png' for n in ['item/primitive_shield','block/distiller_clay','block/distiller_inner']}
allowed={'fabric.mod.json',assets+'lang/ko_kr.json',assets+'lang/en_us.json',assets+'models/block/metal_distiller.json',assets+'models/item/primitive_shield_in_hand.json',data+'creative/order.json',data+'recipe_book/order.json',data+'hand_recipes/bronze_nuggets.json'}|changed_png
def family(n):return any(n==f+'.class' or n.startswith(f+'$') and n.endswith('.class') for f in families)
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')};assert not before-after,before-after
    assert after-before==added,{'unexpected':sorted(after-before-added),'missing':sorted(added-(after-before))}
    changed={n for n in before if a.read(n)!=b.read(n)};assert all(n in allowed or family(n) for n in changed),sorted(changed-allowed-{n for n in changed if family(n)})
    assert {n for n in changed if n.endswith('.png')}==changed_png
    x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'));assert x.pop('version')==previous and y.pop('version')==version and x==y
    name=data+'hand_recipes/bronze_nuggets.json';x,y=json.loads(a.read(name)),json.loads(b.read(name));assert y['tools']==[{'iron_axe':1,'hammer':1}];y['tools']=x['tools'];assert x==y
    name=data+'recipe_book/order.json';x,y=json.loads(a.read(name)),json.loads(b.read(name));oldids={r for g in x['groups'] for r in g['recipes']}
    for g in y['groups']:g['recipes']=[r for r in g['recipes'] if r in oldids]
    assert x==y,'Old recipe book order changed'
    name=data+'creative/order.json';x,y=json.loads(a.read(name)),json.loads(b.read(name));assert len(y['groups'].pop('metal_plates_and_armor'))==19 and x==y
    for locale,title in [('ko_kr','술 증류기'),('en_us','Liquor Still')]:
        name=assets+'lang/'+locale+'.json';x,y=json.loads(a.read(name)),json.loads(b.read(name))
        for prefix in ['block','item']:
            key=prefix+'.primitive_survival.copper_still';assert y[key]==title;y[key]=x[key]
        newkeys={'item.primitive_survival.'+n for n in items}|{'item.minecraft.quartz','primitive.function.iron_axe','primitive.function.iron_hammer'}
        assert set(y)-set(x)==newkeys
        for n in newkeys:y.pop(n)
        assert x==y,'Unrelated translations changed'
    assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
    frozen_classes=sum(n.endswith('.class') and n not in changed for n in before);frozen_pngs=sum(n.endswith('.png') and n not in changed for n in before)
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root/f'dist/PrimitiveSurvival-{previous}.mrpack') as a,ZipFile(pack) as b:
    x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
    an=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{previous}.jar'};bn=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{version}.jar'}
    assert an==bn and all(a.read(n)==b.read(n) for n in an);assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
build=root/os.environ.get('PRIMITIVE_BUILD_DIRECTORY','build');assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,changedPreviousRuntimeClasses=sorted(n for n in changed if n.endswith('.class')),addedRuntimeClasses=sorted(n for n in added if n.endswith('.class')),addedAssetsAndData=sorted(n for n in added if not n.endswith('.class')),unchangedRuntimeClasses=frozen_classes,unchangedPreviousPNGs=frozen_pngs,changedPreviousPNGs=sorted(changed_png),allOtherRecipesWorldgenEffectsAndJarPayloadsExact=True,externalPackFilesExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
(root/'reports/equipment-distribution-0.15.2.json').write_text(json.dumps(report,indent=2)+'\n');print('ROAMING_EQUIPMENT_DISTRIBUTION_OK',json.dumps(report))
