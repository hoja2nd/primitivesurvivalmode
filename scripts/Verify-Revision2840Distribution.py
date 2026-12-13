"""Strict release scope, rendered-class parity, production-only checks and live-runtime preservation."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.39','0.28.40'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=ROOT/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
    for log in ['validation.log','release.log']:
        s=(ROOT/'reports'/log).read_text(encoding='utf8',errors='replace');assert 'All 625 required tests passed' in s and 'BUILD SUCCESSFUL' in s,log
    suites=[ET.parse(p).getroot() for p in (ROOT/'.local/revision2840-release-build/test-results/test').glob('TEST-*.xml')]
    assert sum(int(s.attrib['tests']) for s in suites)==94 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
    target=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack';art='assets/primitive_survival/'
    allowed=set('tribes/TribeNpc tribes/CampPlan tribes/CampPiece tribes/CampMarket tribes/CampLife tribes/CampLampCare tribes/NpcNightLight client/TribeRenderer client/appearance/AppearanceTextures client/mixin/AtlatlArmMixin'.split())
    pictures={art+'textures/entity/'+n+'.png' for n in ['pale_tribesman_green','pale_tribesman_blue','neanderthal']}
    newpictures={art+'textures/block/trough_debarked_'+w+'_end.png' for w in ['pine','willow','coca','tea','yew']}|{art+'textures/appearance/tribal_'+kind+'_detail.png' for kind in ['skin','cloth']}
    def root(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0]
    with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not x-y,('Removed entries',x-y)
        changed={n for n in x&y if a.read(n)!=b.read(n)};added=y-x
        changedclasses={n for n in changed if n.endswith('.class')};newclasses={n for n in added if n.endswith('.class')}
        assert all(root(n) in allowed for n in changedclasses),changedclasses
        assert all(root(n) in {'tribes/NpcNightRest','tribes/TribeNpc'} for n in newclasses),newclasses
        assert added-newclasses==newpictures,added-newclasses
        png={n for n in x if n.endswith('.png')};assert len(png)==507 and {n for n in changed if n.endswith('.png')}==pictures
        modelchanges={n for n in changed if n.startswith(art+'models/')};assert len(modelchanges)==198,len(modelchanges)
        for n in modelchanges:
            assert '/block/' in n and '_trough_' in n,n
            before,after=obj(a,n),obj(b,n);assert before['textures']['end']!=after['textures']['end'];before['textures']['end']=after['textures']['end'];assert before==after,('Changed geometry or unrelated textures',n)
        n='data/primitive_survival/world/log_troughs.json';before,after=obj(a,n),obj(b,n);assert len(before)==len(after)==57
        for old,new in zip(before,after):
            assert old.keys()==new.keys();old['end']=new['end'];assert old==new
            assert 'stripped_' in new['end'] or 'trough_debarked_' in new['end'],new
        assert changed-changedclasses-{'fabric.mod.json','META-INF/MANIFEST.MF'}==pictures|modelchanges|{n},changed-changedclasses
        before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
        for n in y:
            if not n.endswith('.class') and n not in ['fabric.mod.json','META-INF/MANIFEST.MF','THIRD_PARTY.md'] and not n.startswith('third_party/'):assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes(),n
        production={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert not any('/test/' in n for n in production)
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2840-client-{mode}-proof.json').read_text());assert set(proof['classes'])==production,(mode,len(proof['classes']),len(production))
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
            log=(ROOT/f'reports/revision2840-{mode}.log').read_text(encoding='utf8',errors='replace');assert 'REVISION2840_CLIENT_OK' in log and 'BUILD SUCCESSFUL' in log
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
        docs={'README.md','CHANGELOG.md','BREWING.ko.md','RECIPES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','RECORDS_AND_PALE_TRIBES.ko.md'}
        for n in a.namelist():
            if n.endswith('/') or n=='modrinth.index.json' or n.startswith('overrides/mods/primitive-survival-') or n.removeprefix('overrides/') in docs:continue
            assert n in b.namelist() and a.read(n)==b.read(n),('Unrelated pack payload',n)
        for n in docs:assert b.read('overrides/'+n)==(ROOT/n).read_bytes(),('Stale packed guide',n)
        assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
    runtime=json.loads((ROOT/'reports/runtime2840-before.json').read_text());after={n:sha((ROOT/n).read_bytes()) for n in runtime};assert runtime==after,'Original live execution files changed'
    (ROOT/'reports/runtime2840-after.json').write_text(json.dumps(after,indent=2)+'\n')
    p=json.loads((ROOT/'reports/revision2840-production.json').read_text());assert p['productionOnly'] and p['cleanSaveAndStop'] and p['jarSHA256']==sha(target.read_bytes()) and len(p['equipmentChecks'])==36
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),productionClasses=len(production),unchangedClasses=713-len(changedclasses),unchangedPNG=504,changedPNG=3,newPNG=7,troughModelsOnlyEndTextureChanged=len(modelchanges),allOtherDataModelsRecipesCombatShieldMiningOresPricesAndTutorialExact=True,externalPackPayloadExact=True,renderedNativeAndIrisMatchFinalJar=True,productionJarOnlyChecks=36,originalRuntimeFilesExact=len(runtime),jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2840-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2840_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
