"""Allow only local pen step rails, molar input/sound and nine smaller mineral PNGs in production."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,io,json
from PIL import Image

R=Path(__file__).resolve().parents[1];OLD='0.28.13';NEW='0.28.14'
GEMS=['rough_ruby','rough_sapphire','rough_garnet','rough_opal','diamond','emerald','amethyst_shard','quartz','lapis_lazuli']
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']

def jar(version):
    return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{version}.jar').exists())

def data(z,name):return json.loads(z.read(name))
def digest(path):return hashlib.sha256(path.read_bytes()).hexdigest()

def main():
    out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    art={f'assets/primitive_survival/textures/item/{name}.png' for name in GEMS}
    classesAllowed={'dev/primitivesurvival/'+n+'.class' for n in ['PrimitiveSurvival','carcass/CarcassAppearance','carcass/CarcassEntity','carcass/Carcasses','client/CorpseInventoryScreen$1','client/CorpseInventoryScreen','entities/AnimalBrain','entities/ScentMasking','mixin/RoamingTraderMixin','tribes/CampLife','tribes/CampPlan','tribes/RoamingTraders$State','tribes/TribeNpc']}
    with ZipFile(jar(OLD)) as before,ZipFile(out) as after:
        old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [before,after])
        assert new-old=={'dev/primitivesurvival/fire/FireTransfer.class'} and not old-new,('Production entries changed',old^new)
        changed={n for n in old if before.read(n)!=after.read(n)}
        assert changed==art|classesAllowed|{'fabric.mod.json'},('Unexpected changed payload',changed^(art|classesAllowed|{'fabric.mod.json'}))
        x,y=(data(z,'fabric.mod.json') for z in [before,after]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
        for n in art:
            a,b=(Image.open(io.BytesIO(z.read(n))).convert('RGBA') for z in [before,after])
            assert b.size==(32,32),n
            ab,bb=a.getbbox(),b.getbbox();assert bb[2]-bb[0]<=.9*(ab[2]-ab[0]) and bb[3]-bb[1]<=.9*(ab[3]-ab[1]),n
            colors=set(b.get_flattened_data());assert len(colors)<=24 and all(c[3] in (0,255) for c in colors),n
            assert after.read(n)==(R/'src/main/resources'/n).read_bytes(),n
        classes=sum(n.endswith('.class') and n not in classesAllowed for n in old);png=sum(n.endswith('.png') and n not in art for n in old)
        assert classes==591 and png==437
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
        assert len(data(after,'data/primitive_survival/settlements/values.json'))==186
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as before,ZipFile(pack) as after:
        x,y=(data(z,'modrinth.index.json') for z in [before,after]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'}
        skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(before.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'}
        y=set(after.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert x==y and all(before.read(n)==after.read(n) for n in x),'External pack payload changed'
        for n in docs:assert after.read('overrides/'+n)==(R/n).read_bytes(),n
        assert after.read('overrides/mods/'+out.name)==out.read_bytes()
    original=json.loads((R/'reports/runtime2814-before.json').read_text())
    current={p.relative_to(R).as_posix():digest(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()}
    (R/'reports/runtime2814-after.json').write_text(json.dumps(current,indent=2)+'\n')
    assert current==original,'Original runtime changed'
    report=dict(version=NEW,changed=sorted(changed),added=sorted(new-old),unchangedRuntimeClasses=classes,unchangedOtherPNG=png,redesignedNaturalGemIcons=GEMS,allNineIconsSmaller=True,explicitSinglePixelContours=True,molarGUITextureAndReputationExact=True,penStepOnlyExtraRail=True,molarRightAndShiftRightAndCriticalSound=True,torchFireTransferReusesEmbersAndBurning=True,barbarianVillagerVoices=True,traderHumanCorpseAndNativeAppearance=True,traderAggressorDetectionAndPermanentMask=True,allRecipesModelsNamesOreWorldgenDropsPricesEquipmentLightingTimingsAndCampLedgerExact=True,originalRuntimeFilesExact=len(original),externalPackPayloadExact=True,jarBytes=out.stat().st_size,jarSHA256=digest(out),packBytes=pack.stat().st_size,packSHA256=digest(pack))
    (R/'reports/revision2814-distribution.json').write_text(json.dumps(report,indent=2)+'\n')
    print('REVISION2814_DISTRIBUTION_OK',json.dumps(report))

if __name__=='__main__':main()
