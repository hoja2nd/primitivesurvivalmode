"""Strict appearance/pen/carving boundary against released0.28.23; all art and prices stay exact."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.23';NEW='0.28.24'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def read(z,n):return json.loads(z.read(n))
def main():
    classes={f'dev/primitivesurvival/{n}.class' for n in ['appearance/AppearanceCatalog','appearance/AppearancePayloads','appearance/PlayerAppearance','client/appearance/AppearanceClient','client/appearance/AppearanceScreen','carcass/Carcasses','tribes/CampLife','tribes/PenNavigation','tribes/PenNavigation$2']}
    added={f'dev/primitivesurvival/{n}.class' for n in ['appearance/AppearancePayloads$Closed','tribes/PenExitQueue','tribes/PenExitQueue$Entry']}
    languages={f'assets/primitive_survival/lang/{lang}.json' for lang in ['ko_kr','en_us']};out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not x-y and y-x==added,('Unexpected entry changes',x-y,y-x)
        changed={n for n in x&y if a.read(n)!=b.read(n)};assert changed==classes|languages|{'fabric.mod.json'},('Unexpected changes',changed^(classes|languages|{'fabric.mod.json'}))
        old,new=(read(z,'fabric.mod.json') for z in [a,b]);assert old.pop('version')==OLD and new.pop('version')==NEW and old==new
        for n in languages:
            old,new=(read(z,n) for z in [a,b]);assert old.keys()==new.keys() and {k for k in old if old[k]!=new[k]}=={'primitive.carcass.need_knife','primitive.carcass.knife_ready'}
            assert b.read(n)==(R/'src/main/resources'/n).read_bytes()
        unchanged_classes=sum(n.endswith('.class') and n not in classes|added for n in y);png=sum(n.endswith('.png') for n in x);assert png==485 and not any(n.startswith('dev/primitivesurvival/test/') for n in y)
        assert len(read(b,'data/primitive_survival/settlements/values.json'))==186 and len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        old,new=(read(z,'modrinth.index.json') for z in [a,b]);assert old.pop('versionId')==OLD and new.pop('versionId')==NEW and old==new
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External pack payload changed'
        assert all(b.read('overrides/'+n)==(R/n).read_bytes() for n in docs) and b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2824-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2824-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original runtime cache changed'
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedClasses=unchanged_classes,allPNGExact=png,allAppearancePresetIDsPalettesExact=True,allOtherGameplayDataModelsAndPricesExact=True,externalPackPayloadExact=True,originalRuntimeFilesExact=len(before),jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (R/'reports/revision2824-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2824_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
