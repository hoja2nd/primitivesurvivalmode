"""0.19.0: audit the requested recipes, difficulty, appearance, armadillo and surface rotation scope."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json

ROOT=Path(__file__).resolve().parents[1]
OLD='0.18.1';VERSION='0.19.0'

def manifest(raw):
    rows=[]
    for line in raw.decode().splitlines():
        if line.startswith(' '):rows[-1]+=line[1:]
        elif line:rows.append(line)
    return dict(row.split(': ',1) for row in rows)

def main():
    old=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not old.exists():old=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    prefix='data/primitive_survival/'
    resources=['small_branches','medium_branches','large_branches']+[r+'_pebbles' for r in ['chert','granite','quartzite','stone','shale','hornfels','basalt','limestone','sandstone','obsidian']]
    changed_classes=['PrimitiveSurvival','appearance/AppearanceCatalog','appearance/AppearanceProfile','client/PrimitiveSurvivalClient','client/appearance/AppearanceScreen','crafting/RecipeCatalog','crafting/RecipeCatalog$1','entities/AnimalAIConfig','entities/AnimalBrain','entities/AnimalBrain$Movement','furnace/PrimitiveFurnaces','metallurgy/FacilityCrafting','mixin/NaturalSpawnMixin','world/HighlandObsidian','world/PebbleBlock','world/SurfaceResources','world/SurfaceResources$BranchFeature','world/SurfaceResources$DryPlantFeature','world/SurfaceResources$SurfaceFeature']
    new_classes=['difficulty/DifficultyPayloads','difficulty/DifficultyPayloads$Select','difficulty/DifficultyPayloads$State','difficulty/PrimitiveDifficulty','difficulty/PrimitiveDifficulty$1','difficulty/PrimitiveDifficulty$Choice','mixin/PrimitiveDifficultyCommandMixin','mixin/PrimitiveDifficultyMobMixin','mixin/PrimitiveDifficultyPropertiesMixin','mixin/PrimitiveDifficultyServerMixin','world/PebbleBlock$1','client/PrimitiveDifficultyClient','client/PrimitiveDifficultyClient$Binding','client/mixin/DifficultyOptionsAccess','client/mixin/PrimitiveDifficultyApplyMixin','client/mixin/PrimitiveDifficultyCreationMixin','client/mixin/PrimitiveDifficultyCycleMixin','client/mixin/PrimitiveDifficultyOptionsMixin']
    changed_expected={'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.mixins.json','primitive_survival.client.mixins.json',prefix+'recipe_book/order.json',prefix+'tags/item/sharpenable.json',prefix+'animal_ai/default.json'}|{
        'dev/primitivesurvival/'+name+'.class' for name in changed_classes}|{'assets/primitive_survival/lang/'+locale+'.json' for locale in ['ko_kr','en_us']}|{'assets/primitive_survival/blockstates/'+name+'.json' for name in resources}
    removed_expected={prefix+f'hand_recipes/sharpening/minecraft/{metal}_{kind}.json' for metal in ['copper','golden','diamond','netherite'] for kind in ['axe','spear']}
    added_expected={prefix+'recipe_book/hearth_order.json'}|{'dev/primitivesurvival/'+name+'.class' for name in new_classes}|{'assets/primitive_survival/models/block/'+name+'_diagonal.json' for name in resources}
    with ZipFile(old) as a,ZipFile(jar) as b:
        before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
        changed={n for n in before&after if a.read(n)!=b.read(n)}
        assert changed==changed_expected,sorted(changed^changed_expected)
        assert before-after==removed_expected,sorted((before-after)^removed_expected)
        assert after-before==added_expected,sorted((after-before)^added_expected)
        x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'))
        assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        for filename,key,extra in [('primitive_survival.mixins.json','mixins',['PrimitiveDifficultyServerMixin','PrimitiveDifficultyCommandMixin','PrimitiveDifficultyMobMixin','PrimitiveDifficultyPropertiesMixin']),('primitive_survival.client.mixins.json','client',['PrimitiveDifficultyCycleMixin','PrimitiveDifficultyCreationMixin','PrimitiveDifficultyOptionsMixin','DifficultyOptionsAccess','PrimitiveDifficultyApplyMixin'])]:
            x,y=json.loads(a.read(filename)),json.loads(b.read(filename));assert y[key][-len(extra):]==extra;del y[key][-len(extra):];assert x==y
        x,y=manifest(a.read('META-INF/MANIFEST.MF')),manifest(b.read('META-INF/MANIFEST.MF'));key='Fabric-Loom-Client-Only-Entries'
        extra={'dev/primitivesurvival/'+name+'.class' for name in new_classes if name.startswith('client/')}
        assert set(y[key].split(';'))-set(x[key].split(';'))==extra and set(x[key].split(';'))<=set(y[key].split(';'));x.pop(key);y.pop(key);assert x==y
        x,y=json.loads(a.read(prefix+'animal_ai/default.json')),json.loads(b.read(prefix+'animal_ai/default.json'));assert x.pop('minecraft:armadillo') and x==y and len(y)==28
        for locale in ['ko_kr','en_us']:
            filename='assets/primitive_survival/lang/'+locale+'.json';x,y=json.loads(a.read(filename)),json.loads(b.read(filename));assert all(y[k]==v for k,v in x.items());assert set(y)-set(x)=={'primitive.difficulty.name','primitive.difficulty.info','primitive.difficulty.locked','gamerule.primitive_survival.primitive_difficulty'}
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
        tag=json.loads(b.read(prefix+'tags/item/sharpenable.json'))['values'];assert len(tag)==8
        assert set(tag)=={'minecraft:iron_axe','minecraft:iron_spear'}|{'primitive_survival:'+m+'_'+kind for m in ['bronze','iron','meteoric_iron'] for kind in ['knife','longsword']}
        policy=json.loads(b.read(prefix+'recipe_book/hearth_order.json'))
        ordered=[key for group in policy['groups'] for key in group['recipes']]
        assert len(ordered)==len(set(ordered))==103 and len(policy['hidden'])==2
        pngs=sum(n.endswith('.png') for n in before);classes=sum(n.endswith('.class') and n not in changed for n in before)
    pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'))
        assert x['files']==y['files'] and x['dependencies']==y['dependencies']
        aa=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{OLD}.jar'}
        bb=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{VERSION}.jar'}
        assert aa==bb and all(a.read(n)==b.read(n) for n in aa)
        assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
    report=dict(version=VERSION,unchangedPreviousPNGs=pngs,unchangedOtherClasses=classes,unrelatedDataStatsTerrainAndPackExact=True,other28AnimalProfilesExact=True,all13BaseSurfaceMeshesAndEveryPNGExact=True,
        changed=sorted(changed),removed=sorted(removed_expected),added=sorted(added_expected),
        jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),
        packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT/f'reports/survival-polish-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
    print('SURVIVAL_POLISH_DISTRIBUTION_OK',json.dumps(report))

if __name__=='__main__':main()
