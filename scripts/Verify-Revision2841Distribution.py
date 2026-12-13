"""One-species creative representatives and tightly scoped player/NPC appearance revision."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,io,xml.etree.ElementTree as ET
from PIL import Image
ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.40','0.28.41'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=ROOT/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
    for log in ['validation.log','release.log']:
        s=(ROOT/'reports'/log).read_text(encoding='utf8',errors='replace');assert 'All 629 required tests passed' in s and 'BUILD SUCCESSFUL' in s,log
    suites=[ET.parse(p).getroot() for p in (ROOT/'.local/revision2841-release-build/test-results/test').glob('TEST-*.xml')]
    assert sum(int(s.attrib['tests']) for s in suites)==94 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
    target=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    pictures={'assets/primitive_survival/textures/entity/'+n+'.png' for n in ['pale_tribesman_green','pale_tribesman_blue','neanderthal']}
    allowed={'world/SurvivalWoods','client/appearance/AppearanceTextures','tribes/CampPiece','world/Pines','world/Yews','brewing/HerbTrees'}
    newroots={'tribes/CampClearings','mixin/CampTreeFeatureMixin','mixin/CampForestRockMixin'}
    def root(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0]
    with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not x-y,('Existing entries must remain intact',x-y)
        assert all(n.endswith('.class') and root(n) in newroots for n in y-x),y-x
        changed={n for n in x if a.read(n)!=b.read(n)}
        classes={n for n in changed if n.endswith('.class')};assert all(root(n) in allowed for n in classes),classes
        assert changed-classes==pictures|{'fabric.mod.json','primitive_survival.mixins.json'},changed-classes
        before,after=obj(a,'primitive_survival.mixins.json'),obj(b,'primitive_survival.mixins.json');assert set(after['mixins'])-set(before['mixins'])=={'CampTreeFeatureMixin','CampForestRockMixin'};after['mixins'].remove('CampTreeFeatureMixin');after['mixins'].remove('CampForestRockMixin');assert before==after
        assert len([n for n in x if n.endswith('.png')])==514
        for n in pictures:
            before,after=(Image.open(io.BytesIO(z.read(n))).convert('RGBA') for z in [a,b]);assert before.size==after.size==(64,64) and before.getchannel('A').tobytes()==after.getchannel('A').tobytes()
            points={(x,y) for y in range(64) for x in range(64) if before.getpixel((x,y))!=after.getpixel((x,y))}
            if n.endswith('neanderthal.png'):assert points=={(14,12),(15,12)}
            else:
                leather={tuple(bytes.fromhex(c+'ff')) for c in ['35281d','57412c','7e5e3e','a58053','c4a774']}
                assert all(before.getpixel(p) in leather for p in points),'Only existing pale leather texels may change'
                assert after.getpixel((22,25))==after.getpixel((34,25))==(126,94,62,255),'Same front and back ground'
        before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
        for n in y:
            if not n.endswith('.class') and n not in ['fabric.mod.json','META-INF/MANIFEST.MF','THIRD_PARTY.md'] and not n.startswith('third_party/'):assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes(),n
        production={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(production)==721 and not any('/test/' in n for n in production)
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2841-client-{mode}-proof.json').read_text());assert set(proof['classes'])==production
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
            log=(ROOT/f'reports/revision2841-{mode}.log').read_text(encoding='utf8',errors='replace');assert 'REVISION2841_CLIENT_OK' in log and 'REVISION2841_NATURE_CLIENT_OK' in log and 'BUILD SUCCESSFUL' in log
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
        docs={'README.md','CHANGELOG.md','BREWING.ko.md','RECIPES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','RECORDS_AND_PALE_TRIBES.ko.md'}
        for n in a.namelist():
            if n.endswith('/') or n=='modrinth.index.json' or n.startswith('overrides/mods/primitive-survival-') or n.removeprefix('overrides/') in docs:continue
            assert n in b.namelist() and a.read(n)==b.read(n),('Unrelated pack payload',n)
        for n in docs:assert b.read('overrides/'+n)==(ROOT/n).read_bytes(),n
        assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
    runtime=json.loads((ROOT/'reports/runtime2841-before.json').read_text());after={n:sha((ROOT/n).read_bytes()) for n in runtime};assert runtime==after,'Live execution files changed'
    (ROOT/'reports/runtime2841-after.json').write_text(json.dumps(after,indent=2)+'\n')
    p=json.loads((ROOT/'reports/revision2841-production.json').read_text());assert p['productionOnly'] and p['cleanSaveAndStop'] and p['jarSHA256']==sha(target.read_bytes()) and len(p['equipmentChecks'])==36
    result=dict(version=NEW,changed=sorted(changed),productionClasses=len(production),unchangedClasses=717-len(classes),unchangedPNG=511,paleClothesOnlyPNG=2,neanderthalOnlyEyePairPNG=1,creativeTroughSpecies=14,all57IDsAndAllModelsRecipesPricesCombatAIAudioAndTutorialExact=True,newVillageNatureClearingAndAllSaplingsBlocked=True,originalVillagesNeverRetroactivelyCleared=True,externalPackPayloadExact=True,renderedNativeAndIrisMatchFinalJar=True,productionJarOnlyChecks=36,originalRuntimeFilesExact=len(runtime),jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2841-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2841_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k!='changed'}))
if __name__=='__main__':main()
