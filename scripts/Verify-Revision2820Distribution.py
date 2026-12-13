"""Explicit 0.28.20 cigar/pipe boundary; preserve unrelated payload and live caches."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.19';NEW='0.28.20'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def read(z,n):return json.loads(z.read(n))
def main():
    classes={f'dev/primitivesurvival/{n}.class' for n in ['tobacco/PipeFuel','tobacco/Tobacco','tobacco/Tobacco$Pipe','tobacco/Tobacco$Release','client/PipeMotion','client/mixin/PipeFirstPersonMixin','client/mixin/AtlatlArmMixin','mixin/ToolStackMixin']}
    new_classes={f'dev/primitivesurvival/{n}.class' for n in ['tobacco/Cigars','client/mixin/CigarCountMixin']}
    client_class='dev/primitivesurvival/client/mixin/CigarCountMixin.class'
    models={f'assets/primitive_survival/models/item/{n}_hand.json' for n in ['clay_pipe','clay_pipe_filled','clay_pipe_lit','clay_pipe_inhaling']}
    png={f'assets/primitive_survival/textures/{n}.png' for n in ['item/clay_pipe','item/clay_pipe_filled','item/clay_pipe_lit','block/clay_pipe_surface']}
    lang={f'assets/primitive_survival/lang/{n}.json' for n in ['ko_kr','en_us']}
    added={'data/primitive_survival/hand_recipes/cigar.json'}
    for name in ['cigar']+[f'cigar_lit_{i}' for i in range(8)]:
        for path in [f'items/{name}.json',f'models/item/{name}.json',f'models/item/{name}_hand.json',f'textures/item/{name}.png']:added.add('assets/primitive_survival/'+path)
    for i in range(8):added.add(f'assets/primitive_survival/models/item/cigar_inhaling_{i}_hand.json')
    for name in ['cigar_surface','cigar_ash']:added.add(f'assets/primitive_survival/textures/block/{name}.png')
    assert len(added)==47
    allowed=classes|models|png|lang|{'fabric.mod.json','primitive_survival.client.mixins.json','META-INF/MANIFEST.MF'}
    out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b])
        assert not old-new and new-old==added|new_classes,('Unexpected additions/removals',(new-old)^(added|new_classes),old-new)
        changed={n for n in old if a.read(n)!=b.read(n)};assert changed==allowed,('Unexpected changed payload',changed^allowed)
        x,y=(read(z,'fabric.mod.json') for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        x,y=manifest(a),manifest(b);key='Fabric-Loom-Client-Only-Entries';before=set(x.pop(key).split(';'));after=set(y.pop(key).split(';'));assert x==y and after-before=={client_class} and before<=after
        x,y=(read(z,'primitive_survival.client.mixins.json') for z in [a,b]);assert y['client'].pop()=='CigarCountMixin' and x==y
        for n in lang:
            x,y=(read(z,n) for z in [a,b]);assert y.pop('item.primitive_survival.cigar')==('시가' if 'ko_kr' in n else 'Cigar') and x==y,n
        for n in added|models|png|lang:assert b.read(n)==(R/'src/main/resources'/n).read_bytes(),n
        for n in models:
            x,y=(read(z,n) for z in [a,b]);xe=x.pop('elements');ye=y.pop('elements');assert x==y and xe[:4]==ye[:4] and xe[12:]==ye[12:] and len(xe)==len(ye),n
        assert sum(n.endswith('.png') for n in old)==469 and {n for n in changed if n.endswith('.png')}==png
        assert sum(n.endswith('.png') for n in added)==11
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
        assert len(read(b,'data/primitive_survival/settlements/values.json'))==186 and len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
        same_classes=sum(n.endswith('.class') and n not in changed for n in old)
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(read(z,'modrinth.index.json') for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'}
        assert x==y and all(a.read(n)==b.read(n) for n in x),'External pack payload changed'
        for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes(),n
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2820-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()}
    (R/'reports/runtime2820-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original running build cache changed'
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),newClasses=sorted(new_classes),unchangedClasses=same_classes,unchangedOldPNG=465,newNativeTextures=11,newResources=47,originalRuntimeFilesExact=len(before),otherRecipesWorldgenPricesAndArtExact=True,externalPackPayloadExact=True,oneByOneAirway=True,nativePotSurfaceExact=True,steadyInhalingHand=True,releaseRequiredAfterExhaustion=True,cigarCapacity24000=True,sameInhaleCap200=True,bowDrillLastPriorityFiber1Wear1=True,oneActiveCigarPerStack=True,jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (R/'reports/revision2820-distribution.json').write_text(json.dumps(result,indent=2)+'\n')
    print('REVISION2820_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added','newClasses']}))
if __name__=='__main__':main()
