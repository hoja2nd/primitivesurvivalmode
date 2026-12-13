"""Strict 0.16.0 preservation audit for the cumulative, user-authorized 0.17.0 change."""
from pathlib import Path
from zipfile import ZipFile
import argparse,hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD='0.16.0';VERSION='0.17.0'
def family(path,base):return path==base+'.class' or path.startswith(base+'$') and path.endswith('.class')
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--jar',type=Path);parser.add_argument('--list-only',action='store_true');args=parser.parse_args()
    baseline=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not baseline.exists():baseline=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=args.jar or ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    with ZipFile(baseline) as a,ZipFile(jar) as b:
        before=set(a.namelist());after=set(b.namelist());assert not before-after
        changed={n for n in before if a.read(n)!=b.read(n)};added=after-before
        if args.list_only:
            print(json.dumps(dict(changed=sorted(changed),added=sorted(added)),indent=2));return
        bases=['PrimitiveSurvival','CreativeCatalog','ModComponents','entities/AnimalBrain','entities/AnimalAIConfig','mixin/AnimalBrainMixin','mixin/AnimalPlayerDamageMixin','equipment/GreekArmor','metallurgy/Minerals','metallurgy/FacilityBlockEntity','metallurgy/FacilityMenu','brewing/PotBrew','brewing/PotBrews','brewing/BrewingPotItem','brewing/BrewingBlockEntity','brewing/BrewingData','crafting/HandCrafting','crafting/RecipeCatalog','crafting/RecipeInputs','client/appearance/AppearanceTextures','client/FacilityScreen','client/InventoryRecipeBook','client/GreekUpperArmorModels']
        metadata={'fabric.mod.json','primitive_survival.mixins.json','META-INF/MANIFEST.MF','assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json','data/primitive_survival/appearance/presets.json','data/primitive_survival/animal_ai/default.json','data/primitive_survival/equipment/plate_materials.json','data/primitive_survival/brewing/herbalism.json','data/primitive_survival/creative/order.json','data/primitive_survival/recipe_book/order.json','data/primitive_survival/tags/item/tools/knife.json',*[f'data/minecraft/tags/item/{t}.json' for t in ['head_armor','chest_armor','trimmable_armor']]}
        eyes={f'assets/primitive_survival/textures/appearance/{n}.png' for n in ['eyes_square','eyes_soft','eyes_narrow','beard_full']}
        assert all(n in metadata|eyes or any(family(n,'dev/primitivesurvival/'+base) for base in bases) for n in changed),sorted(n for n in changed if n not in metadata|eyes and not any(family(n,'dev/primitivesurvival/'+base) for base in bases))
        new_bases=['metallurgy/MeteoricIron','metallurgy/MeteoricFinish','mixin/BatAnimalMixin','mixin/FoxBehaviorAccessor']
        def new_resource(n):
            asset='assets/primitive_survival/';data='data/primitive_survival/'
            return any(n.startswith(asset+part+'meteoric_iron') for part in ['blockstates/','models/block/','models/item/','items/','equipment/','textures/block/','textures/item/','textures/entity/equipment/humanoid/']) or n in {data+'equipment/meteoric_iron.json',data+'loot_table/blocks/meteoric_iron.json',data+'tags/block/meteoric_iron_ground.json',data+'tags/item/repairs_meteoric_iron_armor.json',data+'tags/worldgen/biome/has_meteoric_iron.json',data+'worldgen/feature/meteoric_iron.json',data+'worldgen/placed_feature/meteoric_iron.json'} or n.startswith(data+'hand_recipes/meteoric_iron/')
        assert all(n.endswith('/') or new_resource(n) or any(family(n,'dev/primitivesurvival/'+base) for base in new_bases) for n in added),sorted(n for n in added if not n.endswith('/') and not new_resource(n) and not any(family(n,'dev/primitivesurvival/'+base) for base in new_bases))
        def pair(name):return json.loads(a.read(name)),json.loads(b.read(name))
        for locale in ['ko_kr','en_us']:
            x,y=pair(f'assets/primitive_survival/lang/{locale}.json');assert all(y[k]==v for k,v in x.items());assert all(k.startswith(('primitive.appearance.option.skin.','primitive.pot.vinegar','block.primitive_survival.meteoric_iron','item.primitive_survival.meteoric_iron')) for k in y.keys()-x.keys())
        x,y=pair('data/primitive_survival/appearance/presets.json');assert len(y['skin'])==18 and y['skin'][:6]==x['skin'];y['skin']=y['skin'][:6];assert x==y
        x,y=pair('data/primitive_survival/brewing/herbalism.json');assert y['pot_brewing'].pop('vinegar_time_multiplier')==2 and x==y
        x,y=pair('data/primitive_survival/equipment/plate_materials.json');assert y.pop('native_upper_armor_defense')=={'iron':{'helmet':4,'chestplate':12},'gold':{'helmet':1,'chestplate':3}}
        for metal in ['bronze','brass']:
            assert y['armor'][metal]['helmet_defense']==3 and y['armor'][metal]['chest_defense']==7
            for key in ['helmet_defense','chest_defense']:y['armor'][metal][key]=x['armor'][metal][key]
        assert x==y
        x,y=pair('data/primitive_survival/animal_ai/default.json');assert len(y)==29 and x.keys()<=y.keys()
        for key,value in x.items():
            if key=='minecraft:rabbit':assert y[key]['flee_speed']==2.2;y[key]['flee_speed']=value['flee_speed']
            assert y[key]==value,('Older species changed',key)
        assert all(y['minecraft:'+key]['players']=='avoid' and set(y['minecraft:'+key]['roles'])=={'prey','predator'} for key in ['fox','ocelot','cat'])
        assert all(key not in y for key in ['minecraft:axolotl','minecraft:turtle','minecraft:frog','minecraft:cod','minecraft:dolphin','minecraft:squid'])
        x,y=pair('data/primitive_survival/creative/order.json');assert y['groups'].pop('meteoric_iron')==['primitive_survival:meteoric_iron'+suffix for suffix in ['', '_chunk','_knife','_helmet','_chestplate']] and x==y
        x,y=pair('data/primitive_survival/recipe_book/order.json');old=next(g for g in x['groups'] if g['name']=='metalworking_and_iron_equipment')['recipes'];new=next(g for g in y['groups'] if g['name']=='metalworking_and_iron_equipment')['recipes'];assert new[:len(old)]==old and len(new)==len(old)+7;del new[len(old):];assert x==y
        for path in ['data/primitive_survival/tags/item/tools/knife.json',*[f'data/minecraft/tags/item/{t}.json' for t in ['head_armor','chest_armor','trimmable_armor']]]:
            x,y=pair(path);extra=set(y['values'])-set(x['values']);assert extra and all(v.startswith('primitive_survival:meteoric_iron_') for v in extra);y['values']=[v for v in y['values'] if v not in extra];assert x==y
        x,y=pair('fabric.mod.json');assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        x,y=pair('primitive_survival.mixins.json');y['mixins'].remove('BatAnimalMixin');y['mixins'].remove('FoxBehaviorAccessor');assert x==y
        assert a.read('META-INF/MANIFEST.MF')==b.read('META-INF/MANIFEST.MF'),'No new runtime client classes should alter the manifest'
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
        frozen_pngs=sum(n.endswith('.png') and n not in eyes for n in before);frozen_classes=sum(n.endswith('.class') and n not in changed for n in before)
    pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
        names_a=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{OLD}.jar'};names_b=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{VERSION}.jar'}
        updated_docs={'overrides/BREWING.ko.md'}
        assert names_a==names_b
        assert {n for n in names_a if a.read(n)!=b.read(n)}==updated_docs
        for n in updated_docs:assert b.read(n)==(ROOT/Path(n).name).read_bytes()
        assert all(a.read(n)==b.read(n) for n in names_a-updated_docs)
        assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
    report=dict(version=VERSION,unchangedPreviousPNGs=frozen_pngs,unchangedOtherClasses=frozen_classes,oldRecipesWorldgenAndAllUnrelatedResourcesExact=True,oldSpeciesBalanceAndWorldsPreserved=True,externalPackPayloadsExact=True,updatedPackDocumentation=sorted(updated_docs),changed=sorted(changed),added=sorted(added),jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),jarBytes=jar.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest(),packBytes=pack.stat().st_size)
    (ROOT/f'reports/meteoric-expansion-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n');print('METEORIC_EXPANSION_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
