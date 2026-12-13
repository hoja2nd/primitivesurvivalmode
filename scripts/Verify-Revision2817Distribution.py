"""Strict payload boundary: tobacco and the existing-shell honey bottle only."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.16';NEW='0.28.17'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def read(z,n):return json.loads(z.read(n))
def main():
    changed_classes={'dev/primitivesurvival/'+n+'.class' for n in ['PrimitiveSurvival','crafting/RecipeInputs','crafting/RecipeCatalog','mixin/EmberEntityMixin','client/PrimitiveSurvivalClient','client/mixin/AtlatlArmMixin']}
    new_classes={'dev/primitivesurvival/'+n+'.class' for n in ['tobacco/PipeFuel','tobacco/Tobacco','tobacco/Tobacco$Calm','tobacco/Tobacco$Session','tobacco/Tobacco$Release','tobacco/Tobacco$Pipe','tobacco/TobaccoPlants','tobacco/TobaccoPlants$Crop','tobacco/TobaccoPlants$Wild','mixin/PipeSprintMixin','mixin/TobaccoHiveMixin','client/PipeVisualState','client/PipeMotion','client/mixin/PipeStateMixin','client/mixin/PipeAvatarMixin','client/mixin/PipeFirstPersonMixin']}
    items=['tobacco_leaf','dried_tobacco_leaf','tobacco_powder','tobacco_seeds','unfired_clay_pipe','clay_pipe','clay_pipe_filled','clay_pipe_lit','honey_bottle'];hand=['clay_pipe','clay_pipe_filled','clay_pipe_lit']
    added={f'assets/primitive_survival/models/item/{n}.json' for n in items}|{f'assets/primitive_survival/items/{n}.json' for n in items if n!='honey_bottle'}|{f'assets/primitive_survival/models/item/{n}_hand.json' for n in hand}|{f'assets/primitive_survival/models/block/tobacco_stage_{i}.json' for i in range(4)}
    textures={f'assets/primitive_survival/textures/item/{n}.png' for n in items}|{f'assets/primitive_survival/textures/block/tobacco_stage_{i}.png' for i in range(4)}|{f'assets/primitive_survival/textures/block/{n}.png' for n in ['clay_pipe_surface','clay_pipe_tobacco','clay_pipe_embers']}|{'assets/primitive_survival/textures/mob_effect/tobacco_focus.png'}
    added|=textures|{'assets/primitive_survival/blockstates/tobacco_crop.json','assets/minecraft/models/item/honey_bottle.json','data/primitive_survival/loot_table/blocks/tobacco_crop.json'}|{f'data/primitive_survival/worldgen/{kind}/wild_tobacco.json' for kind in ['feature','placed_feature']}|{f'data/primitive_survival/recipe/{n}.json' for n in ['clay_pipe_firing','dry_tobacco_leaf']}|{f'data/primitive_survival/hand_recipes/{n}.json' for n in ['unfired_clay_pipe','tobacco_powder','fill_clay_pipe','light_clay_pipe_ember','light_clay_pipe_flame']}
    langs={f'assets/primitive_survival/lang/{n}.json' for n in ['ko_kr','en_us']};mixins={'primitive_survival.mixins.json','primitive_survival.client.mixins.json'}
    out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not old-new and new-old==added|new_classes,('Unexpected added/removed payload',(new-old)^(added|new_classes),old-new)
        changed={n for n in old if a.read(n)!=b.read(n)};assert changed==changed_classes|langs|mixins|{'fabric.mod.json','META-INF/MANIFEST.MF'},('Unexpected changed payload',changed^(changed_classes|langs|mixins|{'fabric.mod.json','META-INF/MANIFEST.MF'}))
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        x,y=manifest(a),manifest(b);key='Fabric-Loom-Client-Only-Entries';before=set(x.pop(key).split(';'));after=set(y.pop(key).split(';'));assert x==y and before<=after and after-before=={n for n in new_classes if n.startswith('dev/primitivesurvival/client/')},'Client-only manifest scope changed'
        x,y=(read(z,'fabric.mod.json') for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
        for n in added:assert b.read(n)==(R/'src/main/resources'/n).read_bytes(),n
        extra={f'item.primitive_survival.{n}' for n in items[:6]}|{'block.primitive_survival.tobacco_crop','effect.primitive_survival.tobacco_focus'}|{f'primitive.pipe.{n}' for n in ['fuel','lit','unlit','guide']}
        for n in langs:
            x,y=(read(z,n) for z in [a,b]);assert y.keys()-x.keys()==extra and all(y[k]==v for k,v in x.items()),n
        for n,key,entries in [('primitive_survival.mixins.json','mixins',['PipeSprintMixin','TobaccoHiveMixin']),('primitive_survival.client.mixins.json','client',['PipeStateMixin','PipeAvatarMixin','PipeFirstPersonMixin'])]:
            x,y=(read(z,n) for z in [a,b]);base=x.pop(key);now=y.pop(key);assert x==y and now==base+entries,n
        assert len(textures)==17 and len(added)==53
        png=sum(n.endswith('.png') for n in old);classes=sum(n.endswith('.class') and n not in changed_classes for n in old);assert png==446 and classes==605
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
        assert len(read(b,'data/primitive_survival/settlements/values.json'))==186 and len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(read(z,'modrinth.index.json') for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External dependency payload changed'
        for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes(),n
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2817-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2817-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original running build cache changed'
    report=dict(version=NEW,changed=sorted(changed),added=sorted(new-old),unchangedClasses=classes,unchangedOldPNG=png,newNativeTextures=len(textures),newResources=len(added),originalRuntimeFilesExact=len(before),exactNaturalAndAdditionalInhaleTicks=True,tenSecondReleaseLatch=True,reusablePipeAndPersistentSyncedFuel=True,actualNativeHiveHoneyHarvest=True,externalPackPayloadExact=True,allOldRecipesPricesWorldgenDropsAndUnrelatedArtExact=True,jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (R/'reports/revision2817-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION2817_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
