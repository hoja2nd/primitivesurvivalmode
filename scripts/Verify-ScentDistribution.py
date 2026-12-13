"""Audit scent masking against 0.14.4, explicitly preserving the concurrent approved ingot artwork."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os,re,subprocess

root=Path(__file__).resolve().parents[1]
version='0.15.0';previous='0.14.4'
jar=root/f'dist/mods/primitive-survival-{version}.jar'
old=root/f'dist/previous-mods/primitive-survival-{previous}.jar'
classes={'dev/primitivesurvival/ModItems.class','dev/primitivesurvival/PrimitiveSurvival.class','dev/primitivesurvival/entities/AnimalBrain.class'}
movement='dev/primitivesurvival/entities/AnimalBrain$Movement.class'
data={'fabric.mod.json','primitive_survival.mixins.json','assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json','data/primitive_survival/recipe_book/order.json'}
ingots={f'assets/primitive_survival/textures/item/{metal}_ingot.png' for metal in 'copper iron gold tin lead zinc bronze brass netherite'.split()}
newclasses={f'dev/primitivesurvival/{name}.class' for name in ['ScentMaskingItem','entities/ScentMasking','entities/ScentMasking$MaskingEffect','mixin/ScentAvoidGoalAccessor','mixin/ScentEffectClockMixin','mixin/ScentTargetingMixin']}
newresources={'assets/primitive_survival/items/scent_masking.json','assets/primitive_survival/models/item/scent_masking.json','assets/primitive_survival/textures/item/scent_masking.png','assets/primitive_survival/textures/mob_effect/scent_masking.png','data/primitive_survival/hand_recipes/scent_masking.json'}
with ZipFile(old) as a,ZipFile(jar) as b:
    before,after=set(a.namelist()),set(b.namelist())
    assert not before-after,'No old entry may be removed'
    added={n for n in after-before if not n.endswith('/')}
    assert added==newclasses|newresources,added
    changed={n for n in before if a.read(n)!=b.read(n)}
    assert changed<=classes|data|ingots|{movement},changed-(classes|data|ingots|{movement})
    assert classes|data<=changed,'All scent integration points must be packaged'
    for name in ingots:
        assert b.read(name)==(root/'src/main/resources'/name).read_bytes(),'Preserve the latest independently authored ingot'
    for name in newresources:
        assert b.read(name)==(root/'src/main/resources'/name).read_bytes(),name
    for lang in ['ko_kr','en_us']:
        name=f'assets/primitive_survival/lang/{lang}.json';x,y=json.loads(a.read(name)),json.loads(b.read(name))
        assert all(y[k]==v for k,v in x.items()),'No existing translation may change'
        assert set(y)-set(x)=={'item.primitive_survival.scent_masking','effect.primitive_survival.scent_masking','primitive.scent_masking.description','primitive.scent_masking.prey'}
    name='data/primitive_survival/recipe_book/order.json';x,y=json.loads(a.read(name)),json.loads(b.read(name))
    for group in y['groups']:group['recipes']=[r for r in group['recipes'] if r!='primitive_survival:scent_masking']
    assert x==y,'Preserve all previous recipe order'
    x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'))
    assert x.pop('version')==previous and y.pop('version')==version and x==y
    assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
    frozen_classes=sum(n.endswith('.class') and n not in changed for n in before)
    frozen_pngs=sum(n.endswith('.png') and n not in changed for n in before)
    # Adding methods above the inner source shifts its debug line numbers, not its behavior.
    javap=Path(os.environ['JAVA_HOME'])/'bin/javap.exe'
    def movement_code(path):
        output=subprocess.check_output([str(javap),'-classpath',str(path),'-c','-p','dev.primitivesurvival.entities.AnimalBrain$Movement'],text=True)
        return re.sub(r'#\d+','#',output)
    assert movement_code(old)==movement_code(jar),'Existing movement bytecode must remain unchanged'
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root/f'dist/PrimitiveSurvival-{previous}.mrpack') as a,ZipFile(pack) as b:
    x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'))
    assert x['files']==y['files'] and x['dependencies']==y['dependencies']
    before=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{previous}.jar'}
    after=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{version}.jar'}
    assert before==after and all(a.read(n)==b.read(n) for n in before),'External pack data must remain exact'
    assert b.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
result={'version':version,'changedPreviousRuntimeClasses':sorted(changed&classes),'movementDebugLinesChangedOnly':movement in changed,'movementBytecodeExact':True,'addedRuntimeClasses':len(newclasses),'unchangedRuntimeClasses':frozen_classes,'unchangedPreviousPNGs':frozen_pngs,'separatelyApprovedIngotPNGs':len(changed&ingots),'newItemAndStatusPNGs':2,'allOtherJarPayloadsExact':True,'allOldTranslationsAndRecipeOrderPreserved':True,'externalPackFilesExact':True,'jarBytes':jar.stat().st_size,'jarSHA256':hashlib.sha256(jar.read_bytes()).hexdigest(),'packBytes':pack.stat().st_size,'packSHA256':hashlib.sha256(pack.read_bytes()).hexdigest()}
(root/'reports/scent-distribution-0.15.0.json').write_text(json.dumps(result,indent=2)+'\n')
print('SCENT_DISTRIBUTION_OK',json.dumps(result))
