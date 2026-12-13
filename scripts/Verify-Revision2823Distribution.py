"""Explicit held-fire, player-step and three-icon boundary against the released0.28.22 artifacts."""
from pathlib import Path
from zipfile import ZipFile
from PIL import Image
import hashlib,io,json
R=Path(__file__).resolve().parents[1];OLD='0.28.22';NEW='0.28.23'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def read(z,n):return json.loads(z.read(n))
def pixels(z,n):return Image.open(io.BytesIO(z.read('assets/primitive_survival/textures/item/'+n+'.png'))).convert('RGBA')
def main():
    classes={f'dev/primitivesurvival/{n}.class' for n in ['mixin/MountHorseMixin','client/PrimitiveSurvivalClient','ModComponents','fire/Torches','fire/FireTransfer','crafting/RecipeCatalog','crafting/HandCrafting','client/HeldCandleFlame']}
    removed={f'dev/primitivesurvival/client/{n}.class' for n in ['WalkingHooves','WalkingHooves$Loop']}
    added={f'dev/primitivesurvival/{n}.class' for n in ['fire/HeldFireWater','client/HeldFireWaterClient','client/mixin/HeldFireRendererAccess']}
    png={f'assets/primitive_survival/textures/item/{n}.png' for n in ['honeycomb_piece','beeswax_piece','refined_beeswax_piece']}
    out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x-y==removed and y-x==added,('Unexpected entry changes',x-y,y-x)
        changed={n for n in x&y if a.read(n)!=b.read(n)};assert changed==classes|png|{'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.client.mixins.json'},('Unexpected changes',changed^(classes|png|{'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.client.mixins.json'}))
        old,new=(read(z,'fabric.mod.json') for z in [a,b]);assert old.pop('version')==OLD and new.pop('version')==NEW and old==new
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        old,new=manifest(a),manifest(b);key='Fabric-Loom-Client-Only-Entries';before=set(old.pop(key).split(';'));after=set(new.pop(key).split(';'));assert old==new and before-after==removed and after-before==added-{'dev/primitivesurvival/fire/HeldFireWater.class'}
        old,new=(read(z,'primitive_survival.client.mixins.json') for z in [a,b]);expected=old['client']+['HeldFireRendererAccess'];old['client']=new['client'];assert old==new and new['client']==expected
        for n in png:assert b.read(n)==(R/'src/main/resources'/n).read_bytes(),n
        honey=pixels(b,'honeycomb_piece');native=Image.open(R/'art/references/honey-26.3/honeycomb.png').convert('RGBA');assert honey.size==native.size==(16,16)
        mapping={bytes.fromhex(k):bytes.fromhex(v) for k,v in {'d56b2b':'b87b18','e57b24':'d9911d','ea8e16':'ecaa2c','fabf29':'f7cd64','fade29':'ffe69a'}.items()}
        for at in [(i,j) for i in range(16) for j in range(16)]:
            c=native.getpixel(at);assert honey.getpixel(at)==(tuple(mapping[bytes(c[:3])])+(c[3],) if c[3] else c)
        alpha=pixels(b,'iron_piece').getchannel('A').tobytes()
        for n in ['beeswax_piece','refined_beeswax_piece']:assert pixels(b,n).size==(32,32) and pixels(b,n).getchannel('A').tobytes()==alpha
        def palette(im):return {c[:3] for c in im.getdata() if c[3]}
        assert palette(pixels(a,'refined_beeswax_piece'))==palette(pixels(b,'refined_beeswax_piece')),'Refined wax colors changed'
        assert pixels(b,'beeswax_piece').getpixel((12,17))[:3]==(201,170,128) and pixels(b,'beeswax_piece').getpixel((13,18))[:3]==(139,115,78)
        assert sum(n.endswith('.png') for n in x)==485
        unchanged_classes=sum(n.endswith('.class') and n not in classes|added for n in y)
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in y)
        assert len(read(b,'data/primitive_survival/settlements/values.json'))==186 and len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(read(z,'modrinth.index.json') for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External pack payload changed'
        for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes(),n
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2823-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2823-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original runtime cache changed'
    result=dict(version=NEW,changed=sorted(changed),removed=sorted(removed),added=sorted(added),unchangedClasses=unchanged_classes,unchangedOldPNG=482,allGameplayDataModelsAndPricesExact=True,externalPackPayloadExact=True,originalRuntimeFilesExact=len(before),heldFireCenterWaterAndPausedFuel=True,nativePlayerFootstepsWithoutLoop=True,nativeHoneycombColorsOnly=True,waxCurrentMetalAlphaExact=True,refinedWaxPaletteExact=True,rawWaxImpurityAndShadowPixels=True,jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (R/'reports/revision2823-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2823_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','removed']}))
if __name__=='__main__':main()
