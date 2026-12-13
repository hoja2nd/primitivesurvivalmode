"""Scoped preservation and final rendered-runtime parity for all approved0.28.38 features."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.37','0.28.38'
RUNTIME=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def sha(raw):return hashlib.sha256(raw).hexdigest()
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=ROOT/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
    out=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    roots=set('CreativeCatalog ModComponents PrimitiveSurvival brewing/BrewingItems brewing/HerbalDrinkItem carcass/Carcasses carcass/CarcassAppearance carcass/CarcassEntity crafting/HandCrafting crafting/RecipeCatalog crafting/RecipeInputs crafting/RecipeBookPresentation metallurgy/Minerals metallurgy/FacilityBlockEntity mixin/TribeThreatTargetMixin mixin/RoamingTraderMixin mixin/SharpenedStackMixin tribes/RoamingTraders tribes/CampMarket tribes/Tribes tribes/TribeNpc tribes/TribeData tribes/CampPlan tribes/CampPiece tribes/CampStructure tribes/CampStandard client/InventoryRecipeBook client/PrimitiveSurvivalClient client/TribeRenderer'.split())
    newroots=set('carcass/CarcassYields equipment/HelmetHorns world/SurvivalWoods client/HelmetHornModels client/RecordShelfRenderer client/TabletScreens client/mixin/HelmetHornLayerMixin client/mixin/TabletBookAccess client/mixin/TabletOpenMixin mixin/NoNetherPortalIgnitionMixin mixin/ClayTabletEditMixin mixin/RecordShelfBlockMixin mixin/RecordShelfEntityMixin'.split())
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not x-y,('Removed legacy IDs/resources',x-y)
        changed={n for n in x&y if a.read(n)!=b.read(n)};added=y-x
        def root(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0]
        changedclasses={n for n in changed if n.endswith('.class')};addedclasses={n for n in added if n.endswith('.class')}
        assert all(root(n) in roots for n in changedclasses),changedclasses
        assert all(root(n) in newroots or root(n).startswith('records/') for n in addedclasses),addedclasses
        allowed={'META-INF/MANIFEST.MF','fabric.mod.json','primitive_survival.mixins.json','primitive_survival.client.mixins.json','assets/primitive_survival/blockstates/camp_standard.json','assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json','data/primitive_survival/recipe_book/order.json','data/primitive_survival/tribal_beta1/default.json','data/primitive_survival/creative/order.json','data/primitive_survival/settlements/values.json','data/primitive_survival/settlements/metal_content.json','data/minecraft/tags/block/mineable/axe.json','data/minecraft/tags/block/mineable/pickaxe.json'}
        def infusion(n):return n.startswith('data/primitive_survival/hand_recipes/brewing/infuse_') or n=='data/primitive_survival/hand_recipes/brewing/ultimate.json'
        assert all(n in changedclasses or n in allowed or infusion(n) for n in changed),changed
        for n in added-addedclasses:
            assert not n.startswith('assets/') or any(key in n for key in ['record_shelf','clay_tablet','research_table','pale_tribesman','camp_standard_pale']),n
            assert n.startswith(('assets/primitive_survival/','data/primitive_survival/hand_recipes/records/','data/primitive_survival/hand_recipes/helmet_horns/','data/primitive_survival/loot_table/blocks/','data/primitive_survival/carcass_yields/','data/primitive_survival/tags/entity_type/carcass_')) or infusion(n),n
        oldpng={n for n in x if n.endswith('.png')};newpng={n for n in added if n.endswith('.png')};assert len(oldpng)==485 and len(newpng)==22
        assert all(a.read(n)==b.read(n) for n in oldpng),'An accepted old PNG changed'
        for n in changed|added:
            if not n.endswith('.class') and n not in ['fabric.mod.json','META-INF/MANIFEST.MF']:assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes(),n
        old,new=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert old.pop('version')==OLD and new.pop('version')==NEW and old==new
        for lang in ['ko_kr','en_us']:
            p=f'assets/primitive_survival/lang/{lang}.json';old,new=obj(a,p),obj(b,p)
            assert {k for k in old if old[k]!=new[k]}=={'item.primitive_survival.stimulant_liquor','item.primitive_survival.restorative_liquor'}
        for p in ['data/primitive_survival/settlements/values.json','data/primitive_survival/settlements/metal_content.json']:
            old,new=obj(a,p),obj(b,p);assert all(new[k]==v for k,v in old.items());assert len(new)-len(old)==16 and all(k.endswith('_record_shelf') for k in new.keys()-old.keys())
        p='data/primitive_survival/tribal_beta1/default.json';old,new=obj(a,p),obj(b,p);assert new['cultures'].pop('pale') and old==new
        p='assets/primitive_survival/blockstates/camp_standard.json';old,new=obj(a,p),obj(b,p);new['variants'].pop('culture=5');assert old==new
        for kind,newids in [('axe',['primitive_survival:'+w+'_record_shelf' for w in ['oak','spruce','birch','jungle','acacia','dark_oak','mangrove','cherry','pale_oak','poplar','bamboo','crimson','warped','pine','willow','yew']]),('pickaxe',['primitive_survival:research_table'])]:
            p=f'data/minecraft/tags/block/mineable/{kind}.json';old,new=obj(a,p),obj(b,p);assert new['values']==old['values']+newids
        production={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert not any('/test/' in n for n in production)
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2838-client-{mode}-proof.json').read_text());assert set(proof['classes'])==production,(mode,len(proof['classes']),len(production))
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        old,new=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert old.pop('versionId')==OLD and new.pop('versionId')==NEW and old==new
        docs={'README.md','CHANGELOG.md','BREWING.ko.md','RECIPES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};newdocs={'RECORDS_AND_PALE_TRIBES.ko.md'}
        omit={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-omit-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-omit-{'overrides/'+n for n in newdocs}-{f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert x==y and all(a.read(n)==b.read(n) for n in x),'External dependencies, graphics settings, tutorial or unrelated documents changed'
        assert all(b.read('overrides/'+n)==(ROOT/n).read_bytes() for n in docs|newdocs)
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((ROOT/'reports/runtime2838-before.json').read_text());after={p.relative_to(ROOT).as_posix():sha(p.read_bytes()) for folder in RUNTIME for p in (ROOT/folder).rglob('*') if p.is_file()};assert before==after,'Original user runtime changed'
    (ROOT/'reports/runtime2838-after.json').write_text(json.dumps(after,indent=2)+'\n')
    production_check=json.loads((ROOT/'reports/revision2838-production.json').read_text());assert production_check['productionOnly'] and production_check['cleanSaveAndStop'] and production_check['jarSHA256']==sha(out.read_bytes()) and len(production_check['equipmentChecks'])==30
    result=dict(productionJarOnlyChecks=30,version=NEW,changed=sorted(changed),added=sorted(added),unchangedClasses=679-len(changedclasses),productionClasses=len(production),allPreviousPNGExact=485,newPNG=22,allPreviousPricesAndMetalCostsExact=True,combatShieldMiningOresOtherModelsRecipesAndTutorialExact=True,externalPackPayloadExact=True,renderedNativeAndIrisMatchFinalJar=True,originalRuntimeFilesExact=len(before),jarBytes=out.stat().st_size,jarSHA256=sha(out.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2838-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2838_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
