"""Scope audit: preserve gameplay data/art/dependencies, verify the optional saved tutorial."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD='0.28.29';NEW='0.28.30'
RUNTIME=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def jar(version):return next(p for folder in ('mods','previous-mods') if (p:=ROOT/f'dist/{folder}/primitive-survival-{version}.jar').exists())
def obj(z,name):return json.loads(z.read(name))
def main():
    changed_classes={f'dev/primitivesurvival/{name}.class' for name in ('client/InventoryRecipeBook','client/TutorialWorldGuide','client/TutorialWorldGuide$1','client/TutorialWorldInstaller','crafting/HandCrafting','crafting/RecipeBookNavigation','crafting/RecipeKnowledge','crafting/RecipeKnowledge$Visibility','metallurgy/FacilityBlockEntity','mixin/MiningBlockStateMixin','tribes/CampMarket','tutorial/TutorialLessons','tutorial/TutorialRooms','tutorial/TutorialRooms$Progress','tutorial/TutorialRooms$Session','tutorial/TutorialWorldFiles')}
    additions={f'dev/primitivesurvival/{name}.class' for name in ('tutorial/TutorialNature','tutorial/TutorialNature$Resource','tutorial/TutorialFinale','mixin/TutorialHealthMixin')}|{'tutorial/primitive-tutorial-v3.zip'}
    removals={'tutorial/primitive-tutorial-v2.zip'}
    out=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in (a,b));assert x-y==removals and y-x==additions,(x-y,y-x)
        changed={n for n in x&y if a.read(n)!=b.read(n)}
        allowed=changed_classes|{'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.mixins.json'}
        assert changed<=allowed and changed_classes-changed<= {'dev/primitivesurvival/crafting/RecipeKnowledge$Visibility.class','dev/primitivesurvival/client/TutorialWorldGuide$1.class'},changed
        oldmix,newmix=obj(a,'primitive_survival.mixins.json'),obj(b,'primitive_survival.mixins.json');assert newmix['mixins'].pop(0)=='TutorialHealthMixin' and oldmix==newmix
        old,new=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert old.pop('version')==OLD and new.pop('version')==NEW and old==new
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        ma,mb=manifest(a),manifest(b);ca=set(ma.pop('Fabric-Loom-Client-Only-Entries').split(';'));cb=set(mb.pop('Fabric-Loom-Client-Only-Entries').split(';'))
        assert ma==mb and ca==cb
        assert obj(a,'data/primitive_survival/settlements/values.json')==obj(b,'data/primitive_survival/settlements/values.json')
        assert a.read('tutorial/primitive-tutorial-v2.zip')==(ROOT/'art/archive/tutorial-0.28.29/primitive-tutorial-v2.zip').read_bytes()
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in y)
        png=sum(n.endswith('.png') for n in y);assert png==485
        unchanged=sum(n.endswith('.class') and n not in changed_classes for n in x)
        assert b.read('tutorial/primitive-tutorial-v3.zip')==(ROOT/'src/main/resources/tutorial/primitive-tutorial-v3.zip').read_bytes()
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        old,new=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert old.pop('versionId')==OLD and new.pop('versionId')==NEW and old==new
        docs={'TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','README.md','CHANGELOG.md','TUTORIAL.ko.md'};newdocs=set()
        skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'}
        y=set(b.namelist())-skip-{'overrides/'+n for n in newdocs}-{f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert x==y and all(a.read(n)==b.read(n) for n in x),'Unexpected external pack changes'
        assert all(b.read('overrides/'+n)==(ROOT/n).read_bytes() for n in docs|newdocs)
        for name in ('TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'):
            assert a.read('overrides/'+name).replace(OLD.encode(),NEW.encode())==b.read('overrides/'+name)
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((ROOT/'reports/runtime2830-before.json').read_text())
    after={p.relative_to(ROOT).as_posix():sha(p) for root in RUNTIME for p in (ROOT/root).rglob('*') if p.is_file()}
    assert before==after,'Original user runtime was modified'
    (ROOT/'reports/runtime2830-after.json').write_text(json.dumps(after,indent=2)+'\n')
    result=dict(version=NEW,changed=sorted(changed),added=sorted(additions),removed=sorted(removals),unchangedClasses=unchanged,allPNGExact=png,allModelsRecipesPricesAndOtherDataExact=True,externalPackPayloadExact=True,originalRuntimeFilesExact=len(before),tutorialSHA256=sha(ROOT/'src/main/resources/tutorial/primitive-tutorial-v3.zip'),jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (ROOT/'reports/revision2830-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2830_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
