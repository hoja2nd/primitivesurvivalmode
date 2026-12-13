"""Strict 0.17.0 -> 0.18.0 payload preservation audit for the requested weapons and sharpening."""
from pathlib import Path
from zipfile import ZipFile
import argparse,copy,hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD='0.17.0';VERSION='0.18.0';P='primitive_survival:'
def manifest(raw):
    rows=[]
    for row in raw.decode().splitlines():
        if row.startswith(' '):rows[-1]+=row[1:]
        elif row:rows.append(row)
    return dict(row.split(': ',1) for row in rows)
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--jar',type=Path);parser.add_argument('--jar-only',action='store_true');args=parser.parse_args()
    old=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not old.exists():old=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=args.jar or ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    classes={'dev/primitivesurvival/'+n+'.class' for n in ['ModComponents','PrimitiveSurvival','crafting/HandCrafting','crafting/RecipeCatalog','crafting/RecipeInputs','metallurgy/MeteoricFinish','mixin/ToolStackMixin']}
    metadata={'META-INF/MANIFEST.MF','fabric.mod.json','primitive_survival.mixins.json','primitive_survival.client.mixins.json','assets/primitive_survival/lang/en_us.json','assets/primitive_survival/lang/ko_kr.json','data/primitive_survival/creative/order.json','data/primitive_survival/recipe_book/order.json','data/primitive_survival/tags/item/tools/knife.json'}
    names=['bronze_knife','bronze_longsword','iron_longsword','meteoric_iron_longsword','meteoric_iron_longsword_etched'];longs=[P+m+'_longsword' for m in ['bronze','iron','meteoric_iron']]
    new_classes={'dev/primitivesurvival/'+n+'.class' for n in ['combat/MetalWeapons','combat/Sharpening','mixin/SharpenedStackMixin','client/mixin/SharpenedBarMixin']}
    with ZipFile(old) as a,ZipFile(jar) as b:
        before=set(a.namelist());after=set(b.namelist());assert not before-after
        changed={n for n in before if a.read(n)!=b.read(n)};added={n for n in after-before if not n.endswith('/')}
        assert changed<=classes|metadata,sorted(changed-classes-metadata)
        def pair(path):return json.loads(a.read(path)),json.loads(b.read(path))
        sharp=json.loads(b.read('data/primitive_survival/tags/item/sharpenable.json'))['values']
        assert sharp==[P+'bronze_knife',P+'iron_knife',P+'meteoric_iron_knife',*longs]+['minecraft:'+m+s for m in ['copper','iron','golden','diamond','netherite'] for s in ['_axe','_spear']]
        resources={'assets/primitive_survival/'+folder+name+ext for folder,ext in [('items/','.json'),('models/item/','.json'),('textures/item/','.png')] for name in names}
        resources|={'data/minecraft/tags/item/swords.json','data/primitive_survival/tags/item/sharpenable.json','data/primitive_survival/equipment/metal_weapons.json','data/primitive_survival/hand_recipes/meteoric_iron/etch_longsword.json'}
        resources|={'data/primitive_survival/hand_recipes/sharpening/'+item.replace(':','/')+'.json' for item in sharp}
        resources|={'data/primitive_survival/hand_recipes/weapons/'+name+'.json' for name in names if not name.endswith('_etched')}
        assert added==resources|new_classes,(sorted(added-resources-new_classes),sorted((resources|new_classes)-added))
        for path in resources:assert b.read(path)==(ROOT/'src/main/resources'/path).read_bytes(),path
        for locale in ['ko_kr','en_us']:
            x,y=pair(f'assets/primitive_survival/lang/{locale}.json')
            for key,value in x.items():
                expected=value
                if '_knife' in key or key.endswith('.knife'):expected=value.replace('칼','단검') if locale=='ko_kr' else value.replace('Knife','Dagger').replace('knife','dagger')
                assert y[key]==expected,key
            assert y.keys()-x.keys()=={'item.primitive_survival.'+n for n in names}|{'primitive.sharpened'}
        x,y=pair('data/primitive_survival/creative/order.json');expected=copy.deepcopy(x);expected['groups']['tools'].append(P+'bronze_knife');expected['groups']['weapons']+=longs[:2];expected['groups']['meteoric_iron'].insert(3,longs[2]);assert y==expected
        x,y=pair('data/primitive_survival/recipe_book/order.json');group=next(g for g in y['groups'] if g['name']=='metalworking_and_iron_equipment')['recipes'];old_group=next(g for g in x['groups'] if g['name']=='metalworking_and_iron_equipment')['recipes'];assert group[:len(old_group)]==old_group
        assert group[len(old_group):]==[P+'weapons/bronze_knife',*[P+'weapons/'+m+'_longsword' for m in ['bronze','iron','meteoric_iron']],P+'meteoric_iron/etch_longsword',*[P+'sharpening/'+i.replace(':','/') for i in sharp]];del group[len(old_group):];assert x==y
        x,y=pair('data/primitive_survival/tags/item/tools/knife.json');x['values'].append(P+'bronze_knife');assert x==y
        assert json.loads(b.read('data/minecraft/tags/item/swords.json'))==dict(replace=False,values=longs)
        x,y=pair('fabric.mod.json');assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        for path,field,name in [('primitive_survival.mixins.json','mixins','SharpenedStackMixin'),('primitive_survival.client.mixins.json','client','SharpenedBarMixin')]:
            x,y=pair(path);assert y[field].pop()==name and x==y
        x,y=manifest(a.read('META-INF/MANIFEST.MF')),manifest(b.read('META-INF/MANIFEST.MF'));key='Fabric-Loom-Client-Only-Entries';assert set(y[key].split(';'))-set(x[key].split(';'))=={'dev/primitivesurvival/client/mixin/SharpenedBarMixin.class'};assert set(x[key].split(';'))<=set(y[key].split(';'));x.pop(key);y.pop(key);assert x==y
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
        pngs=sum(n.endswith('.png') for n in before);frozen_classes=sum(n.endswith('.class') and n not in changed for n in before)
    report=dict(version=VERSION,unchangedPreviousPNGs=pngs,unchangedOtherClasses=frozen_classes,oldRecipesWorldgenAndUnrelatedResourcesExact=True,oldStatsAndAnimalAIExact=True,changed=sorted(changed),added=sorted(added),jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),jarBytes=jar.stat().st_size)
    if not args.jar_only:
        pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
        with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
            x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
            aa=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{OLD}.jar'};bb=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{VERSION}.jar'};assert aa==bb and all(a.read(n)==b.read(n) for n in aa);assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
        report.update(externalPackPayloadsExact=True,packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    out=ROOT/f'reports/metal-weapons-distribution-{VERSION}.json';out.write_text(json.dumps(report,indent=2)+'\n');print('METAL_WEAPONS_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
