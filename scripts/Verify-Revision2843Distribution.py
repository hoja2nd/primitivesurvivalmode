"""Audit the top-front antler move and preserve every other release entry."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.42','0.28.43'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=ROOT/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
    for log in ['validation.log','release.log']:
        s=(ROOT/'reports'/log).read_text(encoding='utf8',errors='replace');assert 'All 629 required tests passed' in s and 'BUILD SUCCESSFUL' in s,log
    suites=[ET.parse(p).getroot() for p in (ROOT/'.local/revision2843-release-build/test-results/test').glob('TEST-*.xml')]
    assert sum(int(s.attrib['tests']) for s in suites)==94 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
    target=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    def classroot(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0]
    with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x==y,('No entries added or removed',x^y)
        changed={n for n in x if a.read(n)!=b.read(n)};classes={n for n in changed if n.endswith('.class')}
        assert {classroot(n) for n in classes}=={'client/HelmetHornModels'},classes
        assert changed-classes=={'fabric.mod.json'},changed-classes
        assert len([n for n in x if n.endswith('.png')])==514
        before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
        for n in y:
            if not n.endswith('.class') and n not in ['fabric.mod.json','META-INF/MANIFEST.MF','THIRD_PARTY.md'] and not n.startswith('third_party/'):assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes(),n
        production={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(production)==721 and not any('/test/' in n for n in production)
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2843-client-{mode}-proof.json').read_text());assert set(proof['classes'])==production
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
            log=(ROOT/f'reports/revision2843-{mode}.log').read_text(encoding='utf8',errors='replace');assert 'REVISION2843_HORNS_OK helmets=11 kinds=2 rootFaceChecks=368' in log and 'topFrontInset=true' in log and 'BUILD SUCCESSFUL' in log,mode
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
        docs={'README.md','CHANGELOG.md','BREWING.ko.md','RECIPES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','RECORDS_AND_PALE_TRIBES.ko.md'}
        for n in a.namelist():
            if n.endswith('/') or n=='modrinth.index.json' or n.startswith('overrides/mods/primitive-survival-') or n.removeprefix('overrides/') in docs:continue
            assert n in b.namelist() and a.read(n)==b.read(n),('Unrelated pack payload',n)
        for n in docs:assert b.read('overrides/'+n)==(ROOT/n).read_bytes(),n
        assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
    runtime=json.loads((ROOT/'reports/runtime2843-before.json').read_text());after={n:sha((ROOT/n).read_bytes()) for n in runtime};assert runtime==after,'Live execution files changed'
    (ROOT/'reports/runtime2843-after.json').write_text(json.dumps(after,indent=2)+'\n')
    p=json.loads((ROOT/'reports/revision2843-production.json').read_text());assert p['productionOnly'] and p['cleanSaveAndStop'] and p['jarSHA256']==sha(target.read_bytes()) and len(p['equipmentChecks'])==36
    result=dict(version=NEW,changed=sorted(changed),productionClasses=len(production),unchangedClasses=721-len(classes),unchangedPNG=514,deerTopFrontInsetModelUnits=.12,hornLinearScale=2.5,hornRootAreaScale=6.25,allHelmetsBothKindsFullRootFaceVerified=True,allOtherModelsRecipesPricesCombatAICollisionAudioAndTutorialExact=True,externalPackPayloadExact=True,renderedNativeAndIrisMatchFinalJar=True,productionJarOnlyChecks=36,originalRuntimeFilesExact=len(runtime),jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2843-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2843_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k!='changed'}))
if __name__=='__main__':main()
