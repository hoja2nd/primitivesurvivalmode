"""Strict 0.22.0 scope against the released 0.21.0 archives."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1]
OLD,VERSION='0.21.0','0.22.0'
PREFIX='dev/primitivesurvival/'
FAMILIES={PREFIX+n for n in ['ModItems','client/TribeRenderer','tribes/Tribes','tribes/CampPlan',
    'tribes/CampPiece','tribes/CampStructure','tribes/CampLife','storage/LargePots',
    'mixin/LargePotStorageMixin','mixin/LargePotUseMixin']}
RESOURCES={'fabric.mod.json','primitive_survival.mixins.json',
    'assets/primitive_survival/items/torch.json','assets/primitive_survival/models/item/torch_first_person.json',
    'assets/primitive_survival/models/item/torch_flame.json',
    'data/primitive_survival/creative/order.json','data/primitive_survival/recipe_book/order.json',
    'data/primitive_survival/recipe_book/hearth_order.json','data/primitive_survival/hand_recipes/unfired_large_pot.json',
    'data/primitive_survival/recipe/large_pot.json','data/primitive_survival/worldgen/structure_set/settlements.json'}
RESOURCES|={f'assets/primitive_survival/items/{n}.json' for n in ['unfired_large_pot','tribesman_spawn_egg','neanderthal_spawn_egg']}
RESOURCES|={f'assets/primitive_survival/lang/{lang}.json' for lang in ['en_us','ko_kr']}
def allowed(n):return n in RESOURCES or n.endswith('.class') and n[:-6].split('$')[0] in FAMILIES
def main():
    old=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not old.exists():old=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    with ZipFile(old) as a,ZipFile(jar) as b:
        before,after=({n for n in z.namelist() if not n.endswith('/')} for z in (a,b))
        changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
        assert not removed,removed
        assert all(allowed(n) for n in changed|added),sorted(n for n in changed|added if not allowed(n))
        pngs={n for n in before if n.endswith('.png')}
        assert len(pngs)==379 and pngs=={n for n in after if n.endswith('.png')} and not pngs&changed
        for lang in ['en_us','ko_kr']:
            x,y=(json.loads(z.read(f'assets/primitive_survival/lang/{lang}.json')) for z in (a,b))
            keys={'block.minecraft.decorated_pot','item.primitive_survival.unfired_large_pot','item.primitive_survival.tribesman_spawn_egg','item.primitive_survival.neanderthal_spawn_egg'}
            assert {k:v for k,v in x.items() if k not in keys}=={k:v for k,v in y.items() if k not in keys}
        x,y=(json.loads(z.read('fabric.mod.json')) for z in (a,b));assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        # Both old third-person torch cases and every flame field except first-person display are exact.
        x,y=(json.loads(z.read('assets/primitive_survival/items/torch.json')) for z in (a,b))
        for model in (x,y):
            for case in model['model']['cases']:
                if set(case['when'])=={'firstperson_lefthand','firstperson_righthand'}:case['model']['models'][0]['model']='FIRST_PERSON_BODY'
        assert x==y
        x,y=(json.loads(z.read('assets/primitive_survival/models/item/torch_flame.json')) for z in (a,b))
        for model in (x,y):
            for hand in ['firstperson_righthand','firstperson_lefthand']:model['display'].pop(hand)
        assert x==y
        assert not any(n.startswith(PREFIX+'test/') for n in after)
        frozen_classes=sum(n.endswith('.class') and n not in changed for n in before)
    pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(json.loads(z.read('modrinth.index.json')) for z in (a,b));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
        skip={'modrinth.index.json','overrides/BETA1.ko.md'}
        before=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};after=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{VERSION}.jar'}
        assert before==after and all(a.read(n)==b.read(n) for n in before)
        assert b.read('overrides/BETA1.ko.md')==(ROOT/'BETA1.ko.md').read_bytes()
        assert b.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
    report=dict(version=VERSION,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOriginalPNGs=len(pngs),unchangedOtherClasses=frozen_classes,thirdPersonTorchExact=True,externalPackPayloadExact=True,unrelatedRecipesStatsWorldgenExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT/f'reports/camp-refinement-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('CAMP_REFINEMENT_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
