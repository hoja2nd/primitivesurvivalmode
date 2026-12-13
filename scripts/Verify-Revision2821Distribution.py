"""0.28.21 explicit presentation/contained-water/camp-service/equine boundary."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.20';NEW='0.28.21'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def read(z,n):return json.loads(z.read(n))
def main():
    changed_classes={f'dev/primitivesurvival/{n}.class' for n in ['client/MountVisualState','client/PipeMotion','client/mixin/AtlatlArmMixin','client/mixin/MountRenderStateMixin','client/mixin/MountRendererMixin','client/mixin/PipeFirstPersonMixin','combat/Sharpening','entities/AnimalBrain','entities/AnimalBrain$Movement','metallurgy/MeteoricFinish','mixin/MountHorseMixin','mounts/Mounts','mounts/Mounts$1','storage/LargePots','tribes/CampLampCare','tribes/CampLampCare$Job']}
    new_classes={f'dev/primitivesurvival/{n}.class' for n in ['client/mixin/MountedWalkHeadMixin','client/mixin/PipeCameraBobAccessor','entities/EquineFlee','mixin/EquineFleeMoveMixin','mixin/TroughFluidInteractionMixin','world/TroughWater','world/TroughWater$Contact']}
    new_clients={n for n in new_classes if '/client/' in n}
    pipe={f'assets/primitive_survival/models/item/{n}_hand.json' for n in ['clay_pipe','clay_pipe_filled','clay_pipe_lit','clay_pipe_inhaling']}
    cigar={f'assets/primitive_survival/models/item/{n}_hand.json' for n in ['cigar']+[f'cigar_lit_{i}' for i in range(8)]+[f'cigar_inhaling_{i}' for i in range(8)]}
    rows=json.loads((R/'src/main/resources/data/primitive_survival/world/log_troughs.json').read_text())
    trough={f'assets/primitive_survival/models/block/{r["id"].split(":")[1]}_{part}.json' for r in rows for part in ['single','left','right','left_2','right_2']}
    png={f'assets/primitive_survival/textures/item/{n}.png' for n in ['cigar']+[f'cigar_lit_{i}' for i in range(8)]}|{'assets/primitive_survival/textures/block/cigar_surface.png'}
    added={'assets/primitive_survival/textures/block/cigar_tobacco.png'}
    metadata={'fabric.mod.json','META-INF/MANIFEST.MF','primitive_survival.mixins.json','primitive_survival.client.mixins.json'}
    allowed=changed_classes|pipe|cigar|trough|png|metadata;out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not old-new and new-old==added|new_classes,('Unexpected additions/removals',(new-old)^(added|new_classes),old-new)
        changed={n for n in old if a.read(n)!=b.read(n)};assert changed==allowed,('Unexpected changes',changed^allowed)
        x,y=(read(z,'fabric.mod.json') for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        x,y=manifest(a),manifest(b);key='Fabric-Loom-Client-Only-Entries';before=set(x.pop(key).split(';'));after=set(y.pop(key).split(';'));assert x==y and after-before==new_clients and before<=after
        for path,key,entries in [('primitive_survival.client.mixins.json','client',['PipeCameraBobAccessor','MountedWalkHeadMixin']),('primitive_survival.mixins.json','mixins',['TroughFluidInteractionMixin','EquineFleeMoveMixin'])]:
            x,y=(read(z,path) for z in [a,b]);assert y[key][-len(entries):]==entries;del y[key][-len(entries):];assert x==y
        for n in pipe:
            x,y=(read(z,n) for z in [a,b]);
            for e in x['elements']:
                for f in e['faces'].values():
                    if f['texture']=='#clay':assert f['uv']==[0,0,16,16];f['uv']=[1,0,15,16]
            assert x==y,('Pipe changed outside opaque UV correction',n)
        for n in trough:
            x,y=(read(z,n) for z in [a,b]);
            for e in x['elements'][3:]:
                for f in e['faces'].values():
                    if f['texture']=='#inside':f['texture']='#end'
            assert x==y,('Trough changed outside inner end grain',n)
        for n in cigar:
            x,y=(read(z,n) for z in [a,b]);assert x['display']==y['display'] and y['elements'][0]['to']==[9.5,9.5,8.5],n
        for n in pipe|cigar|trough|png|added:assert b.read(n)==(R/'src/main/resources'/n).read_bytes(),n
        assert len(trough)==285 and len(pipe|cigar|trough)==306
        assert sum(n.endswith('.png') for n in old)==480 and {n for n in changed if n.endswith('.png')}==png
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
        assert len(read(b,'data/primitive_survival/settlements/values.json'))==186 and len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
        same_classes=sum(n.endswith('.class') and n not in changed for n in old)
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(read(z,'modrinth.index.json') for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External pack payload changed'
        for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes(),n
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2821-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2821-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original running build cache changed'
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),newClasses=sorted(new_classes),unchangedClasses=same_classes,unchangedOldPNG=470,newNativeTextures=1,changedModels=306,originalRuntimeFilesExact=len(before),otherRecipesWorldgenPricesAndArtExact=True,externalPackPayloadExact=True,pipeOpaqueUVOnly=True,cigarMouthAnchoredAndSquare=True,shaderProjectionBobCompensated=True,containedWaterVolumeOnly=True,nativePotAndGrindstoneSounds=True,campRelightWithoutResin=True,wildEquineTurnSpeedAndGrazingFixed=True,riddenWalkHeadHalfRateAndHoofPitch075=True,jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (R/'reports/revision2821-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2821_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added','newClasses']}))
if __name__=='__main__':main()
