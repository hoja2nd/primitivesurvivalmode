"""Audit the actual translucent mount-slot rope icon against0.28.48."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.48','0.28.49'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=ROOT/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
    for name in ['validation.log','release.log']:
        log=(ROOT/'reports'/name).read_text(encoding='utf8',errors='replace');assert 'All 649 required tests passed' in log and 'BUILD SUCCESSFUL' in log,name
    suites=[ET.parse(p).getroot() for p in (ROOT/'.local/revision2849-release-build/test-results/test').glob('TEST-*.xml')]
    assert sum(int(s.attrib['tests']) for s in suites)==94 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
    target=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    def classroot(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0]
    allowed={'mixin/MountMenuMixin','client/mixin/MountScreenMixin'}
    with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x==y
        added=y-x;assert all(n.endswith('.class') and classroot(n) in allowed for n in added),added
        changed={n for n in x if a.read(n)!=b.read(n)};classes={n for n in changed if n.endswith('.class')}
        assert {classroot(n) for n in classes|added}==allowed,sorted({classroot(n) for n in classes|added}^allowed)
        assert changed-classes=={'fabric.mod.json'},changed-classes
        png={n for n in x if n.endswith('.png')};assert len(png)==514 and all(a.read(n)==b.read(n) for n in png)
        before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
        for n in y:
            if not n.endswith('.class') and n not in ['fabric.mod.json','META-INF/MANIFEST.MF','THIRD_PARTY.md'] and not n.startswith('third_party/'):assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes(),n
        production={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(production)==729 and not any('/test/' in n for n in production)
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2849-client-{mode}-proof.json').read_text());assert set(proof['classes'])==production
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
            n='data/primitive_survival/worldgen/placed_feature/wild_tobacco.json';assert b.read(n)==(ROOT/f'.local/revision2849-{mode}-build/resources/main'/n).read_bytes(),mode
            log=(ROOT/f'reports/revision2849-{mode}.log').read_text(encoding='utf8',errors='replace');assert 'REINS2849_CLIENT_OK' in log and 'BUILD SUCCESSFUL' in log,mode
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        assert set(b.namelist())-set(a.namelist())=={f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert set(a.namelist())-set(b.namelist())=={f'overrides/mods/primitive-survival-{OLD}.jar'}
        before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
        docs={'README.md','CHANGELOG.md','BETA1.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'}
        for n in a.namelist():
            if n.endswith('/') or n=='modrinth.index.json' or n.startswith('overrides/mods/primitive-survival-') or n.removeprefix('overrides/') in docs:continue
            assert n in b.namelist() and a.read(n)==b.read(n),('Unrelated pack payload',n)
        for n in docs:assert b.read('overrides/'+n)==(ROOT/n).read_bytes(),n
        assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
    runtime=json.loads((ROOT/'reports/runtime2849-before.json').read_text());after={n:sha((ROOT/n).read_bytes()) for n in runtime};assert runtime==after,'Live execution files changed';(ROOT/'reports/runtime2849-after.json').write_text(json.dumps(after,indent=2)+'\n')
    production_check=json.loads((ROOT/'reports/revision2849-production.json').read_text());assert production_check['productionOnly'] and production_check['cleanSaveAndStop'] and production_check['jarSHA256']==sha(target.read_bytes()) and len(production_check['equipmentChecks'])==36
    pixels=json.loads((ROOT/'reports/revision2849-pixels.json').read_text());assert set(pixels)=={'native','iris'}
    for row in pixels.values():
        assert len(row['screenshots'])==9 and len(row['species'])==4
        for case in row['species'].values():assert case['sourceOpaquePixels']==586 and case['emptyBlendMaximumError']==0 and case['occupiedSourceMaximumError']==0 and case['transparentBackgroundPreserved']
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),productionClasses=len(production),unchangedClasses=729-len(classes),unchangedPNG=514,allUnrelatedRecipesPricesCombatDataModelsAudioAndTutorialExact=True,externalPackPayloadExact=True,renderedNativeAndIrisMatchFinalJar=True,productionJarOnlyChecks=36,exactPixelBlendCases=8,originalRuntimeFilesExact=len(runtime),jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2849-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2849_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
