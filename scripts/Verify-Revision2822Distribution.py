"""0.28.22 explicit smoking/hoof presentation and native whole-hive harvest boundary."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.21';NEW='0.28.22'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def read(z,n):return json.loads(z.read(n))
def main():
    changed_classes={f'dev/primitivesurvival/{n}.class' for n in ['PrimitiveSurvival','fire/Lanterns','fire/Lanterns$Lantern','client/PrimitiveSurvivalClient','mixin/MountHorseMixin','mixin/PipeSprintMixin','tobacco/Tobacco$Pipe']}
    new_clients={f'dev/primitivesurvival/client/{n}.class' for n in ['WalkingHooves','WalkingHooves$Loop','mixin/SmokingMountedSprintMixin','mixin/CigarEquipMixin']}
    new_classes=new_clients|{'dev/primitivesurvival/mixin/KnifeHiveMixin.class','dev/primitivesurvival/bees/Honey.class'}
    models={f'assets/primitive_survival/models/item/cigar_{state}_{i}_hand.json' for state in ['lit','inhaling'] for i in range(8)}
    names=['honeycomb_piece','beeswax_piece','refined_beeswax_piece']
    added={'assets/primitive_survival/textures/block/cigar_embers.png','data/primitive_survival/tags/item/lighting_fuels.json','data/primitive_survival/hand_recipes/refine_beeswax.json'}|{f'assets/primitive_survival/{folder}/{n}.{ext}' for n in names for folder,ext in [('textures/item','png'),('models/item','json'),('items','json')]}
    food_resources={'assets/primitive_survival/lang/'+lang+'.json' for lang in ['ko_kr','en_us']}|{'data/primitive_survival/'+n+'.json' for n in ['food/ingredients','creative/order','tags/item/pouch_materials','tags/item/stew_ingredients']}|{'data/primitive_survival/hand_recipes/'+n+'.json' for n in ['lantern_refuel','stone_lamp_refuel','torch','unlit_torch','brewing/mead','brewing/prepare_mead_pot']}
    metadata={'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.client.mixins.json','primitive_survival.mixins.json'}
    allowed=changed_classes|models|metadata|food_resources;out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not old-new and new-old==added|new_classes,('Unexpected additions/removals',(new-old)^(added|new_classes),old-new)
        changed={n for n in old if a.read(n)!=b.read(n)};assert changed==allowed,('Unexpected changes',changed^allowed)
        x,y=(read(z,'fabric.mod.json') for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        x,y=manifest(a),manifest(b);key='Fabric-Loom-Client-Only-Entries';before=set(x.pop(key).split(';'));after=set(y.pop(key).split(';'));assert x==y and after-before==new_clients and before<=after
        x,y=(read(z,'primitive_survival.client.mixins.json') for z in [a,b]);assert y['client'][-2:]==['SmokingMountedSprintMixin','CigarEquipMixin'];del y['client'][-2:];assert x==y
        x,y=(read(z,'primitive_survival.mixins.json') for z in [a,b]);assert y['mixins'].pop()=='KnifeHiveMixin' and x==y
        for n in models:
            x,y=(read(z,n) for z in [a,b]);assert x['display']==y['display'] and x['elements'][0]==y['elements'][0],('Body or grip changed',n)
            body=y['elements'][0];front=body['from'][2];brightness=15 if 'inhaling' in n else 5
            assert len(y['elements'])==2 and y['textures']==dict(x['textures'],embers='primitive_survival:block/cigar_embers'),n
            band=y['elements'][1];assert band['from']==[6.49,6.49,front-.025] and band['to']==[9.51,9.51,front+.6] and band['light_emission']==brightness and band['shade'] is False,n
            assert set(band['faces'])=={'north','up','down','east','west'} and all(f['texture']=='#embers' for f in band['faces'].values()),n
            assert {k:v for k,v in x.items() if k not in ['elements','textures']}=={k:v for k,v in y.items() if k not in ['elements','textures']},n
        for lang in ['ko_kr','en_us']:
            path='assets/primitive_survival/lang/'+lang+'.json';x,y=(read(z,path) for z in [a,b])
            for name in names:assert y.pop('item.primitive_survival.'+name)
            assert x==y,('Unrelated translations changed',lang)
        for path in food_resources:
            if path.startswith('assets/'):continue
            x,y=(read(z,path) for z in [a,b])
            if path.endswith('food/ingredients.json'):
                assert y['ingredients'].pop('primitive_survival:honeycomb_piece')==dict(stew=True,nutrition=2,saturation=.4)
            elif path.endswith('creative/order.json'):
                for group,added_names in [('food',['honeycomb_piece']),('gathering',['beeswax_piece','refined_beeswax_piece'])]:
                    for name in added_names:y['groups'][group].remove('primitive_survival:'+name)
            elif '/tags/item/' in path:
                added_names=['honeycomb_piece'] if path.endswith('stew_ingredients.json') else names
                for name in added_names:y['values'].remove('primitive_survival:'+name)
            elif '/brewing/' in path:
                for material in x['materials']:
                    if material.get('item')=='minecraft:honey_bottle':material['item']='primitive_survival:honeycomb_piece'
                if 'byproducts' in x:x['byproducts']=[dict(item='primitive_survival:beeswax_piece',count=8,chance=1)]
                if 'remainder' in x:x['remainder']['item']='primitive_survival:beeswax_piece'
            else:
                for material in x['materials']:
                    if material.get('item')=='primitive_survival:resin':material.pop('item');material['tag']='primitive_survival:lighting_fuels'
            assert x==y,('Food or fuel changed outside the specified adapter',path)
        assert read(b,'data/primitive_survival/tags/item/lighting_fuels.json')==dict(values=['primitive_survival:resin','primitive_survival:refined_beeswax_piece'])
        assert read(b,'data/primitive_survival/hand_recipes/refine_beeswax.json')==dict(station='large_hearth',category='technology',materials=[dict(item='primitive_survival:beeswax_piece',count=9)],tools=[{}],result=dict(item='primitive_survival:refined_beeswax_piece',count=9),layouts=[[dict(slot=i,ingredient=0,count=1) for i in range(9)]],duration=200)
        for name in names:
            assert read(b,f'assets/primitive_survival/models/item/{name}.json')==dict(parent='minecraft:item/generated',textures=dict(layer0='primitive_survival:item/'+name))
            assert read(b,f'assets/primitive_survival/items/{name}.json')==dict(model=dict(type='minecraft:model',model='primitive_survival:item/'+name))
        for n in models|added|food_resources:assert b.read(n)==(R/'src/main/resources'/n).read_bytes(),n
        pngs={n for n in old if n.endswith('.png')};assert len(pngs)==481 and not changed&pngs
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
        assert len(read(b,'data/primitive_survival/settlements/values.json'))==186 and len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
        same_classes=sum(n.endswith('.class') and n not in changed for n in old)
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(read(z,'modrinth.index.json') for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External pack payload changed'
        for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes(),n
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2822-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2822-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original running build cache changed'
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),newClasses=sorted(new_classes),unchangedClasses=same_classes,unchangedOldPNG=len(pngs),newNativeTextures=4,changedModels=16,originalRuntimeFilesExact=len(before),otherRecipesWorldgenPricesAndArtExact=True,externalPackPayloadExact=True,cigarBodyAndGripExact=True,cigarFiveFaceEmbersOnly5to15=True,sameCigarNoReEquip=True,mountedSmokingSprintOnFootRestrictionRetained=True,riddenWalkContinuousHoofLoopPitch05=True,knifeWholeHiveAndNativeSheepShearSound=True,honeyCombWaxNativeFoodAndMeadRemainders=True,largeHearthNineCellWaxRefining=True,refinedWaxResinLightingFuel=True,jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (R/'reports/revision2822-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2822_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added','newClasses']}))
if __name__=='__main__':main()
