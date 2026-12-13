"""Strict pottery-retort/native-drip delta; all other gameplay, art and live outputs stay exact."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,sys
from io import BytesIO
from PIL import Image
from equipment_visual_models import metal_retort
R=Path(__file__).resolve().parents[1];OLD='0.28.25';NEW='0.28.26';A='assets/primitive_survival/'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def read(z,n):return json.loads(z.read(n))
def main():
    out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack';model=A+'models/block/metal_distiller.json'
    changed_classes={'dev/primitivesurvival/'+n+'.class' for n in ['metallurgy/DistillationView','metallurgy/DistillationView$1','client/DistillationRenderer','client/PrimitiveSurvivalClient']}
    added={'dev/primitivesurvival/client/DistillationParticles'+n+'.class' for n in ['','$Drop']}
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        x,y=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not x-y and y-x==added,('Unexpected runtime entry delta',x-y,y-x)
        changed={n for n in x&y if a.read(n)!=b.read(n)};assert changed==changed_classes|{model,'fabric.mod.json','META-INF/MANIFEST.MF'},changed
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        ma,mb=manifest(a),manifest(b);ca=set(ma.pop('Fabric-Loom-Client-Only-Entries').split(';'));cb=set(mb.pop('Fabric-Loom-Client-Only-Entries').split(';'));assert ma==mb and not ca-cb and cb-ca==added,'Unrelated client-only metadata changed'
        old,new=(read(z,'fabric.mod.json') for z in [a,b]);assert old.pop('version')==OLD and new.pop('version')==NEW and old==new
        old,new=(read(z,model) for z in [a,b]);assert len(old['elements'])==15 and len(new['elements'])==13 and new['elements']==metal_retort()
        assert new['elements'][0]['from']==[1,0,2] and new['elements'][0]['to']==[10,8.5,14]
        for previous,current in zip(old['elements'][3:],new['elements'][1:]):
            assert previous['from']==current['from'] and previous['to']==current['to'],'Upper vessel or receiver alignment changed'
        assert new['textures']=={k:'primitive_survival:block/clay_pipe_surface' for k in ['particle','copper','dark']}
        assert Image.open(BytesIO(b.read(A+'textures/block/clay_pipe_surface.png'))).convert('RGBA').tobytes()==Image.open(R/'art/references/raw-large-pot-0.26.1/side.png').convert('RGBA').tobytes(),'Large-pot source pixels differ'
        assert b.read(model)==(R/'src/main/resources'/model).read_bytes()
        assert len(read(b,'data/primitive_survival/settlements/values.json'))==216 and len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
        png=sum(n.endswith('.png') for n in y);assert png==485 and not any(n.startswith('dev/primitivesurvival/test/') for n in y)
        unchanged_classes=sum(n.endswith('.class') and n not in changed_classes for n in x)
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        old,new=(read(z,'modrinth.index.json') for z in [a,b]);assert old.pop('versionId')==OLD and new.pop('versionId')==NEW and old==new
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert x==y and all(a.read(n)==b.read(n) for n in x),'External pack payload changed'
        assert all(b.read('overrides/'+n)==(R/n).read_bytes() for n in docs) and b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2826-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()}
    (R/'reports/runtime2826-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original runtime cache changed'
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedClasses=unchanged_classes,allPNGExact=png,allOtherRecipesDataModelsAndPricesExact=True,nativePotTextureExact=True,upperVesselAndNozzleGeometryExact=True,externalPackPayloadExact=True,originalRuntimeFilesExact=len(before),jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (R/'reports/revision2826-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2826_DISTRIBUTION_OK',json.dumps(result))
if __name__=='__main__':main()
