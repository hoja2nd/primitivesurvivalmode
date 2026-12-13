"""Strict0.28.38 preservation, final native/Iris class parity and production-only checks."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.38','0.28.39'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def jar(v):return next(p for f in ['mods','previous-mods'] if (p:=ROOT/f'dist/{f}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
    for log in ['validation.log','release.log']:
        text=(ROOT/'reports'/log).read_text(encoding='utf8',errors='replace');assert 'All 621 required tests passed' in text and 'BUILD SUCCESSFUL' in text,('A successful task alone does not prove the server tests ran',log)
    suites=[ET.parse(p).getroot() for p in (ROOT/'.local/revision2839-release-build/test-results/test').glob('TEST-*.xml')];assert sum(int(s.attrib['tests']) for s in suites)==94 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
    target=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    allowed=set('tribes/TribeNpc tribes/CampPlan tribes/CampStructure tribes/CampPiece tribes/CampArchitecture tribes/TribeLoadouts tribes/TribalMeleeGoal tribes/TribalBowGoal tribes/RoamingTraders records/ClayTablets records/PaleRecords mixin/ClayTabletEditMixin mixin/TribeThreatTargetMixin mixin/RoamingTraderMixin tutorial/TutorialHousing client/TribeRenderer client/TabletScreens client/mixin/TabletBookAccess'.split())
    newroots=set('tribes/MossyRockEscape tribes/PaleVoice tribes/NpcNightLight tribes/PaleCombatDrinking client/mixin/TabletPageLimitMixin'.split())
    art='assets/primitive_survival/';pictures={art+'textures/entity/'+n+'.png' for n in ['pale_tribesman_green','pale_tribesman_blue','neanderthal']}
    data={art+'models/block/research_table.json','data/primitive_survival/tribal_beta1/default.json','primitive_survival.client.mixins.json'}|pictures
    with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not x-y,('Removed runtime entries',x-y)
        changed={n for n in x&y if a.read(n)!=b.read(n)};added=y-x
        def root(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0]
        changedclasses={n for n in changed if n.endswith('.class')};newclasses={n for n in added if n.endswith('.class')}
        assert all(root(n) in allowed for n in changedclasses),changedclasses
        assert all(root(n) in newroots or root(n)=='tribes/TribeNpc' for n in newclasses),newclasses
        assert not added-newclasses,added-newclasses
        assert changed-changedclasses-{'fabric.mod.json','META-INF/MANIFEST.MF'}==data,changed-changedclasses
        png={n for n in x if n.endswith('.png')};assert len(png)==507 and {n for n in changed if n.endswith('.png')}==pictures
        for n in y:
            if not n.endswith('.class') and n not in ['fabric.mod.json','META-INF/MANIFEST.MF','THIRD_PARTY.md'] and not n.startswith('third_party/'):assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes(),n
        before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
        n='data/primitive_survival/tribal_beta1/default.json';before,after=obj(a,n),obj(b,n);assert after['cultures']['pale']['color']=='7e5e3e' and after['cultures']['pale']['accent']=='57412c';before['cultures']['pale']['color']='7e5e3e';before['cultures']['pale']['accent']='57412c';assert before==after
        n='primitive_survival.client.mixins.json';before,after=obj(a,n),obj(b,n);assert set(after['client'])-set(before['client'])=={'TabletPageLimitMixin'};after['client'].remove('TabletPageLimitMixin');assert before==after
        n=art+'models/block/research_table.json';before,after=obj(a,n),obj(b,n);assert set(after['textures'].values())=={'primitive_survival:block/obsidian'};before['textures']=after['textures'];assert before==after
        production={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert not any('/test/' in n for n in production)
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2839-client-{mode}-proof.json').read_text());assert set(proof['classes'])==production,(mode,len(proof['classes']),len(production))
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
        docs={'README.md','CHANGELOG.md','BREWING.ko.md','RECIPES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','RECORDS_AND_PALE_TRIBES.ko.md'}
        for n in a.namelist():
            if n.endswith('/') or n=='modrinth.index.json' or n.startswith('overrides/mods/primitive-survival-') or n.removeprefix('overrides/') in docs:continue
            assert n in b.namelist() and a.read(n)==b.read(n),('Unrelated pack payload',n)
        assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
    runtime=json.loads((ROOT/'reports/runtime2839-before.json').read_text());after={n:sha((ROOT/n).read_bytes()) for n in runtime};assert runtime==after,'Original live execution files changed'
    (ROOT/'reports/runtime2839-after.json').write_text(json.dumps(after,indent=2)+'\n')
    production_check=json.loads((ROOT/'reports/revision2839-production.json').read_text());assert production_check['productionOnly'] and production_check['cleanSaveAndStop'] and production_check['jarSHA256']==sha(target.read_bytes()) and len(production_check['equipmentChecks'])==36
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),productionClasses=len(production),unchangedClasses=707-len(changedclasses),unchangedPNG=504,changedPNG=3,allOtherDataModelsRecipesCombatShieldMiningOresPricesAndTutorialExact=True,externalPackPayloadExact=True,renderedNativeAndIrisMatchFinalJar=True,productionJarOnlyChecks=36,originalRuntimeFilesExact=len(runtime),jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2839-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2839_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
