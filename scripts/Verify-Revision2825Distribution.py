"""Strict pricing-only delta from0.28.24; preserve all previous prices, art, recipes and live outputs."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,math
R=Path(__file__).resolve().parents[1];OLD='0.28.24';NEW='0.28.25';P='primitive_survival:'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def read(z,n):return json.loads(z.read(n))
def main():
    out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack';prices='data/primitive_survival/settlements/values.json'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x==y,'Runtime entries changed'
        changed={n for n in x if a.read(n)!=b.read(n)};assert changed=={'dev/primitivesurvival/tribes/CampMarket.class',prices,'fabric.mod.json'},changed
        old,new=(read(z,'fabric.mod.json') for z in [a,b]);assert old.pop('version')==OLD and new.pop('version')==NEW and old==new
        old,new=(read(z,prices) for z in [a,b]);assert old.keys()<=new.keys() and all(new[k]==v for k,v in old.items()),'Previous explicit prices changed'
        expected={P+n+'_pebble':.005 for n in ['chert','shale','granite','quartzite','stone','basalt','hornfels','limestone','sandstone','red_sandstone','obsidian']};expected.update({P+n:.005 for n in ['small_branch','branch','thick_branch']});expected.update({'minecraft:leaf_litter':.005,P+'mead':2,P+'emmer_beer':2,P+'neutral_spirit':3,P+'mercury_bottle':2,P+'whetstone':1,P+'stimulant_liquor':3,P+'restorative_liquor':3,P+'ultimate_potion':3,P+'placer_gold':new['minecraft:gold_nugget'],P+'iron_sand':new['minecraft:iron_nugget']});expected.update({P+'obsidian_'+n:.3 for n in ['knife','axe','spear','javelin']});expected[P+'obsidian_flake']=.075
        assert new.keys()-old.keys()==expected.keys() and all(math.isclose(new[k],v,abs_tol=1e-12) for k,v in expected.items()) and len(new)==216
        assert b.read(prices)==(R/'src/main/resources'/prices).read_bytes();assert len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
        unchanged_classes=sum(n.endswith('.class') and n!='dev/primitivesurvival/tribes/CampMarket.class' for n in y);png=sum(n.endswith('.png') for n in y);assert png==485 and not any(n.startswith('dev/primitivesurvival/test/') for n in y)
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        old,new=(read(z,'modrinth.index.json') for z in [a,b]);assert old.pop('versionId')==OLD and new.pop('versionId')==NEW and old==new
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs};x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External pack payload changed';assert all(b.read('overrides/'+n)==(R/n).read_bytes() for n in docs) and b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2825-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2825-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original runtime cache changed'
    result=dict(version=NEW,changed=sorted(changed),unchangedClasses=unchanged_classes,allPNGExact=png,oldExplicitPricesExact=186,newExplicitPrices=216,onlyRequestedPriceAdditions=30,allOtherRecipesDataModelsAndMetalContentExact=True,externalPackPayloadExact=True,originalRuntimeFilesExact=len(before),jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack));(R/'reports/revision2825-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2825_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k!='changed'}))
if __name__=='__main__':main()
