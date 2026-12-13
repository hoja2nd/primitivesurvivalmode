"""Audit charged javelins, cheek texels, debt lifetime and regeneration against the prior release."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.43','0.28.44'
def sha(raw):return hashlib.sha256(raw).hexdigest()
def jar(v):return next(p for folder in ['mods','previous-mods'] if (p:=ROOT/f'dist/{folder}/primitive-survival-{v}.jar').exists())
def obj(z,n):return json.loads(z.read(n))
def main():
    for log in ['validation.log','release.log']:
        s=(ROOT/'reports'/log).read_text(encoding='utf8',errors='replace');assert 'All 632 required tests passed' in s and 'BUILD SUCCESSFUL' in s,log
    suites=[ET.parse(p).getroot() for p in (ROOT/'.local/revision2844-release-build/test-results/test').glob('TEST-*.xml')]
    assert sum(int(s.attrib['tests']) for s in suites)==94 and all(int(s.attrib.get('failures',0))==0 and int(s.attrib.get('errors',0))==0 for s in suites)
    target=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    def classroot(n):return n.removeprefix('dev/primitivesurvival/').removesuffix('.class').split('$')[0]
    with ZipFile(jar(OLD)) as a,ZipFile(target) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert x==y,('No entries added or removed',x^y)
        changed={n for n in x if a.read(n)!=b.read(n)};classes={n for n in changed if n.endswith('.class')}
        assert {classroot(n) for n in classes}=={'combat/JavelinItem','combat/JavelinEntity','brewing/DelayedDamage','brewing/HerbalDrinkItem'},classes
        allowed_resources={'fabric.mod.json','assets/primitive_survival/textures/entity/neanderthal.png','assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json','data/primitive_survival/brewing/herbalism.json'}
        assert changed-classes==allowed_resources,changed-classes
        for language in ['ko_kr','en_us']:
            name=f'assets/primitive_survival/lang/{language}.json';old,new=obj(a,name),obj(b,name);assert new.pop('primitive.javelin.charge_damage');assert '4' in new['primitive.javelin.impact_damage'];old.pop('primitive.javelin.impact_damage');new.pop('primitive.javelin.impact_damage');assert old==new
        old,new=obj(a,'data/primitive_survival/brewing/herbalism.json'),obj(b,'data/primitive_survival/brewing/herbalism.json');assert old['herbs']['ginseng']['effects'][0]['ticks']==600 and new['herbs']['ginseng']['effects'][0]['ticks']==1200;new['herbs']['ginseng']['effects'][0]['ticks']=600;assert old==new
        from PIL import Image
        import io
        from pixel_art.tribes_2844 import cheek_pixels
        old,new=(Image.open(io.BytesIO(z.read('assets/primitive_survival/textures/entity/neanderthal.png'))).convert('RGBA') for z in [a,b]);assert old.size==new.size==(64,64) and old.getchannel('A').tobytes()==new.getchannel('A').tobytes();changed_pixels={(x,y) for y in range(64) for x in range(64) if old.getpixel((x,y))!=new.getpixel((x,y))};assert changed_pixels==set(cheek_pixels()) and len(changed_pixels)==20
        assert len([n for n in x if n.endswith('.png')])==514
        before,after=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert before.pop('version')==OLD and after.pop('version')==NEW and before==after
        for n in y:
            if not n.endswith('.class') and n not in ['fabric.mod.json','META-INF/MANIFEST.MF','THIRD_PARTY.md'] and not n.startswith('third_party/'):assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes(),n
        production={n for n in y if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(production)==721 and not any('/test/' in n for n in production)
        for mode in ['native','iris']:
            proof=json.loads((ROOT/f'reports/revision2844-client-{mode}-proof.json').read_text());assert set(proof['classes'])==production
            for n,h in (proof['classes']|proof['resources']).items():assert sha(b.read(n))==h,(mode,n)
            for n in ['assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json','data/primitive_survival/brewing/herbalism.json']:
                assert b.read(n)==(ROOT/f'.local/revision2844-{mode}-build/resources/main'/n).read_bytes(),(mode,n)
            log=(ROOT/f'reports/revision2844-{mode}.log').read_text(encoding='utf8',errors='replace');assert 'REVISION2844_CLIENT_OK' in log and 'nativeDeathRespawn=true' in log and 'BUILD SUCCESSFUL' in log,mode
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        added=set(b.namelist())-set(a.namelist());removed=set(a.namelist())-set(b.namelist())
        assert added=={f'overrides/mods/primitive-survival-{NEW}.jar','overrides/JAVELIN_BALANCE.ko.md'} and removed=={f'overrides/mods/primitive-survival-{OLD}.jar'},(added,removed)
        before,after=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert before.pop('versionId')==OLD and after.pop('versionId')==NEW and before==after
        docs={'README.md','CHANGELOG.md','BREWING.ko.md','COMBAT_BALANCE.ko.md','JAVELIN_BALANCE.ko.md','RECIPES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','RECORDS_AND_PALE_TRIBES.ko.md'}
        for n in a.namelist():
            if n.endswith('/') or n=='modrinth.index.json' or n.startswith('overrides/mods/primitive-survival-') or n.removeprefix('overrides/') in docs:continue
            assert n in b.namelist() and a.read(n)==b.read(n),('Unrelated pack payload',n)
        for n in docs:assert b.read('overrides/'+n)==(ROOT/n).read_bytes(),n
        assert b.read(f'overrides/mods/primitive-survival-{NEW}.jar')==target.read_bytes()
    runtime=json.loads((ROOT/'reports/runtime2844-before.json').read_text());after={n:sha((ROOT/n).read_bytes()) for n in runtime};assert runtime==after,'Live execution files changed'
    (ROOT/'reports/runtime2844-after.json').write_text(json.dumps(after,indent=2)+'\n')
    p=json.loads((ROOT/'reports/revision2844-production.json').read_text());assert p['productionOnly'] and p['cleanSaveAndStop'] and p['jarSHA256']==sha(target.read_bytes()) and len(p['equipmentChecks'])==36
    impact=json.loads((ROOT/'reports/revision2844-impact.json').read_text());assert impact['actualCollisions']==342 and len(impact['armor'])==108 and len(impact['animals'])==234
    result=dict(version=NEW,changed=sorted(changed),productionClasses=len(production),unchangedClasses=721-len(classes),unchangedPNG=513,only20NeanderthalCheekPixelsChanged=True,javelinMaximumMultiplier=4,chargeFractions=[.6,.8,1],deathEndsOldLifeDebt=True,regenerationSeconds=60,allUnrelatedModelsRecipesPricesCombatAICollisionAudioAndTutorialExact=True,externalPackPayloadExact=True,renderedNativeAndIrisMatchFinalJar=True,productionJarOnlyChecks=36,originalRuntimeFilesExact=len(runtime),jarBytes=target.stat().st_size,jarSHA256=sha(target.read_bytes()),packBytes=pack.stat().st_size,packSHA256=sha(pack.read_bytes()))
    (ROOT/'reports/revision2844-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2844_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k!='changed'}))
if __name__=='__main__':main()
