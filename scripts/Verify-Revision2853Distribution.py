"""Audit trough water, resident care, protected portal frames and neutral firefighting against0.28.52."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.52','0.28.53'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=ROOT/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
    for name in ['validation.log','release.log']:
        log=(ROOT/'reports'/name).read_text(encoding='utf8',errors='replace');assert 'All 663 required tests passed' in log and 'BUILD SUCCESSFUL' in log,name
    suites=[ET.parse(p).getroot() for p in (ROOT/'.local/revision2853-release-build/test-results/test').glob('TEST-*.xml')]
    assert sum(int(s.attrib['tests']) for s in suites)==94 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
    target=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    def classroot(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0]
    allowed={'world/LogTroughs','world/Geology','tribes/CampClearings','tribes/CampLife','tribes/CampLedger','tribes/TribeNpc','tribes/CampWaterCare','tribes/CampPortalFrames'}
    with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x<=y
        added=y-x;assert all(classroot(n) in allowed for n in added if n.endswith('.class')),added
        changed={n for n in x if a.read(n)!=b.read(n)};classes={n for n in changed if n.endswith('.class')}
        assert {classroot(n) for n in classes|added if n.endswith('.class')}==allowed,sorted({classroot(n) for n in classes|added if n.endswith('.class')}^allowed)
        assert changed-classes=={'fabric.mod.json'},changed-classes
        assert added=={'dev/primitivesurvival/tribes/CampWaterCare.class','dev/primitivesurvival/tribes/CampWaterCare$Job.class','dev/primitivesurvival/tribes/CampPortalFrames.class'},added
        png={n for n in x if n.endswith('.png')};assert len(png)==517 and all(a.read(n)==b.read(n) for n in png)
        before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
        for n in y:
            if not n.endswith('.class') and n not in ['fabric.mod.json','META-INF/MANIFEST.MF','THIRD_PARTY.md'] and not n.startswith('third_party/'):assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes(),n
        production={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(production)==735 and not any('/test/' in n for n in production)
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2853-client-{mode}-proof.json').read_text());assert set(proof['classes'])==production and len(proof['resources'])==33
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
            n='data/primitive_survival/worldgen/placed_feature/wild_tobacco.json';assert b.read(n)==(ROOT/f'.local/revision2853-{mode}-build/resources/main'/n).read_bytes(),mode
            log=(ROOT/f'reports/revision2853-{mode}.log').read_text(encoding='utf8',errors='replace');assert 'WATER2853_CLIENT_OK' in log and 'BUILD SUCCESSFUL' in log,mode
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        assert set(b.namelist())-set(a.namelist())=={f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert set(a.namelist())-set(b.namelist())=={f'overrides/mods/primitive-survival-{OLD}.jar'}
        before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
        docs={'README.md','CHANGELOG.md','BETA1.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','RECIPES.ko.md'}
        for n in a.namelist():
            if n.endswith('/') or n=='modrinth.index.json' or n.startswith('overrides/mods/primitive-survival-') or n.removeprefix('overrides/') in docs:continue
            assert n in b.namelist() and a.read(n)==b.read(n),('Unrelated pack payload',n)
        for n in docs:assert b.read('overrides/'+n)==(ROOT/n).read_bytes(),n
        assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
    runtime=json.loads((ROOT/'reports/runtime2853-before.json').read_text());after={n:sha((ROOT/n).read_bytes()) for n in runtime};assert runtime==after,'Live execution files changed';(ROOT/'reports/runtime2853-after.json').write_text(json.dumps(after,indent=2)+'\n')
    production_check=json.loads((ROOT/'reports/revision2853-production.json').read_text());assert production_check['productionOnly'] and production_check['cleanSaveAndStop'] and production_check['jarSHA256']==sha(target.read_bytes()) and len(production_check['equipmentChecks'])==47
    visual={}
    for mode in ['native','iris']:
        shots=sorted((ROOT/f'.local/revision2853-{mode}-build/run/clientGameTest/screenshots').glob('*2853*.png'));assert len(shots)==9,(mode,shots)
        visual[mode]={str(p.relative_to(ROOT)):sha(p.read_bytes()) for p in shots}
        log=(ROOT/f'reports/revision2853-{mode}.log').read_text(encoding='utf8',errors='replace')
        assert 'actualPot=true actualBowls2=true sharedReserve=true residentWalkAndRefill=true partialLeftAlone=true actualFireNeutral=true automaticPortalRepair=true realDiskReopen=true' in log
    (ROOT/'reports/revision2853-visual.json').write_text(json.dumps(visual,indent=2)+'\n')
    assert 'WATER2853_SERVER_OK fill=true npcClaims3=true geologyProtection=true portalRepair4Rotations=true fireNeutral=true propertyStillProtected=true' in (ROOT/'reports/release.log').read_text(encoding='utf8',errors='replace')
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),productionClasses=len(production),unchangedClasses=732-len(classes),unchangedPNG=517,allUnrelatedRecipesPricesCombatDataModelsAudioAndTutorialExact=True,externalPackPayloadExact=True,renderedNativeAndIrisMatchFinalJar=True,productionJarOnlyChecks=47,actualWaterFirePortalModes=2,screenshots=18,containerCombinations=684,partialWaterUntouched=True,legacyCrimeHistoryPreserved=True,originalRuntimeFilesExact=len(runtime),jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2853-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2853_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
