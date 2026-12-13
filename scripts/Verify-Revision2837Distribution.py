"""Resource-only shield facing correction; preserve all production code and gameplay."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json

ROOT=Path(__file__).resolve().parents[1];OLD,NEW='0.28.36','0.28.37'
RUNTIME=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
MODELS={'assets/primitive_survival/models/item/'+name+'.json' for name in ('primitive_shield_in_hand','primitive_shield_blocking_in_hand')}
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def digest(raw):return hashlib.sha256(raw).hexdigest()
def jar(version):return next(p for folder in ('mods','previous-mods') if (p:=ROOT/f'dist/{folder}/primitive-survival-{version}.jar').exists())
def obj(z,name):return json.loads(z.read(name))

def main():
    out=jar(NEW);pack=ROOT/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in (a,b));assert x==y,'JAR entries changed'
        changed={n for n in x if a.read(n)!=b.read(n)};assert changed==MODELS|{'fabric.mod.json'},changed
        old,new=obj(a,'fabric.mod.json'),obj(b,'fabric.mod.json');assert old.pop('version')==OLD and new.pop('version')==NEW and old==new
        for model in MODELS:
            old,new=obj(a,model),obj(b,model)
            for hand in ('righthand','lefthand'):
                prior=old['display']['firstperson_'+hand]['rotation'];now=new['display']['firstperson_'+hand]['rotation']
                assert now==[prior[0],prior[1]-180,prior[2]],(model,hand,prior,now)
                new['display']['firstperson_'+hand]['rotation']=prior
            assert old==new,'Position, tilt, scale, third person, grip geometry, or textures changed'
            assert b.read(model)==(ROOT/'src/main/resources'/model).read_bytes()
        production={n for n in x if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(production)==679 and not any('/test/' in n for n in production)
        png={n for n in x if n.endswith('.png')};assert len(png)==485
        for mode in ('native','iris'):
            proof=json.loads((ROOT/f'reports/revision2837-client-{mode}-proof.json').read_text());assert set(proof['classes'])==production
            for name,h in (proof['classes']|proof['resources']).items():assert digest(b.read(name))==h,(mode,name)
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        old,new=obj(a,'modrinth.index.json'),obj(b,'modrinth.index.json');assert old.pop('versionId')==OLD and new.pop('versionId')==NEW and old==new
        docs={'README.md','CHANGELOG.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'}
        skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'}
        y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert x==y and all(a.read(n)==b.read(n) for n in x),'External dependencies, settings, or gameplay docs changed'
        assert all(b.read('overrides/'+n)==(ROOT/n).read_bytes() for n in docs)
        for name in ('README.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'):assert a.read('overrides/'+name).replace(OLD.encode(),NEW.encode())==b.read('overrides/'+name)
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((ROOT/'reports/runtime2837-before.json').read_text())
    after={p.relative_to(ROOT).as_posix():sha(p) for folder in RUNTIME for p in (ROOT/folder).rglob('*') if p.is_file()};assert before==after,'Original runtime changed'
    (ROOT/'reports/runtime2837-after.json').write_text(json.dumps(after,indent=2)+'\n')
    result=dict(version=NEW,changed=sorted(changed),allProductionClassesExact=len(production),allPNGExact=len(png),onlyFirstPersonYawFlipped=True,allTranslationsTiltScaleThirdPersonGeometryTexturesExact=True,allCombatRecipesPricesWorldgenTutorialExact=True,externalPackPayloadExact=True,renderedNativeAndIrisClassesAndResourcesMatchFinalJar=True,originalRuntimeFilesExact=len(before),jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (ROOT/'reports/revision2837-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2837_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
