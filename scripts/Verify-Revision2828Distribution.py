"""Scope audit: preserve gameplay data/art/dependencies, verify the optional saved tutorial."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD='0.28.27';NEW='0.28.28'
RUNTIME=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def jar(version):return next(p for folder in ('mods','previous-mods') if (p:=ROOT/f'dist/{folder}/primitive-survival-{version}.jar').exists())
def obj(z,name):return json.loads(z.read(name))
def main():
    changed_classes={f'dev/primitivesurvival/{name}.class' for name in ('client/PrimitiveSurvivalClient','client/TribeTradeScreen','tribes/CampMarket','crafting/RecipeKnowledge','crafting/RecipeKnowledge$Seen','crafting/RecipeKnowledge$Visibility')}
    additions={'dev/primitivesurvival/client/TutorialWorldInstaller.class','dev/primitivesurvival/client/TutorialWorldGuide.class','dev/primitivesurvival/client/TutorialWorldGuide$1.class','dev/primitivesurvival/tutorial/TutorialWorldFiles.class','tutorial/primitive-tutorial-v1.zip'}
    out=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in (a,b));assert not x-y and y-x==additions,(x-y,y-x)
        changed={n for n in x&y if a.read(n)!=b.read(n)}
        allowed=changed_classes|{'fabric.mod.json','META-INF/MANIFEST.MF','assets/primitive_survival/lang/ko_kr.json','assets/primitive_survival/lang/en_us.json'}
        assert changed<=allowed and changed_classes-changed<= {'dev/primitivesurvival/crafting/RecipeKnowledge$Visibility.class'},changed
        for lang in ('ko_kr','en_us'):
            name=f'assets/primitive_survival/lang/{lang}.json';old,new=obj(a,name),obj(b,name)
            assert new.pop('primitive.trade.judgement.8')
            assert old.pop('primitive.trade.judgement.2')!=new.pop('primitive.trade.judgement.2') and old==new
        old,new=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert old.pop('version')==OLD and new.pop('version')==NEW and old==new
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        ma,mb=manifest(a),manifest(b);ca=set(ma.pop('Fabric-Loom-Client-Only-Entries').split(';'));cb=set(mb.pop('Fabric-Loom-Client-Only-Entries').split(';'))
        assert ma==mb and not ca-cb and cb-ca=={n for n in additions if n.startswith('dev/primitivesurvival/client/')}
        assert obj(a,'data/primitive_survival/settlements/values.json')==obj(b,'data/primitive_survival/settlements/values.json')
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in y)
        png=sum(n.endswith('.png') for n in y);assert png==485
        unchanged=sum(n.endswith('.class') and n not in changed_classes for n in x)
        assert b.read('tutorial/primitive-tutorial-v1.zip')==(ROOT/'src/main/resources/tutorial/primitive-tutorial-v1.zip').read_bytes()
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        old,new=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert old.pop('versionId')==OLD and new.pop('versionId')==NEW and old==new
        docs={'TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};newdocs={'README.md','CHANGELOG.md','TUTORIAL.ko.md','DIFFICULTY.ko.md','METAL_ARMOR.ko.md'}
        skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'}
        y=set(b.namelist())-skip-{'overrides/'+n for n in newdocs}-{f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert x==y and all(a.read(n)==b.read(n) for n in x),'Unexpected external pack changes'
        assert all(b.read('overrides/'+n)==(ROOT/n).read_bytes() for n in docs|newdocs)
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((ROOT/'reports/runtime2828-before.json').read_text())
    after={p.relative_to(ROOT).as_posix():sha(p) for root in RUNTIME for p in (ROOT/root).rglob('*') if p.is_file()}
    assert before==after,'Original user runtime was modified'
    (ROOT/'reports/runtime2828-after.json').write_text(json.dumps(after,indent=2)+'\n')
    result=dict(version=NEW,changed=sorted(changed),added=sorted(additions),unchangedClasses=unchanged,allPNGExact=png,allModelsRecipesPricesAndOtherDataExact=True,externalPackPayloadExact=True,originalRuntimeFilesExact=len(before),tutorialSHA256=sha(ROOT/'src/main/resources/tutorial/primitive-tutorial-v1.zip'),jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (ROOT/'reports/revision2828-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2828_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
