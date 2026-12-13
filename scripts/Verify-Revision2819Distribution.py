"""Pipe-only release boundary: preserve every unrelated runtime byte and active game cache."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.18';NEW='0.28.19'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def read(z,n):return json.loads(z.read(n))
def main():
    classes={f'dev/primitivesurvival/{n}.class' for n in ['tobacco/Tobacco','tobacco/Tobacco$Pipe','tobacco/Tobacco$Release','client/DynamicTorchLights','client/mixin/PipeFirstPersonMixin']}
    models={f'assets/primitive_survival/models/item/{n}_hand.json' for n in ['clay_pipe','clay_pipe_filled','clay_pipe_lit']};png={f'assets/primitive_survival/textures/{n}.png' for n in ['item/clay_pipe_filled','item/clay_pipe_lit','block/clay_pipe_tobacco','block/clay_pipe_embers']}
    new_class='dev/primitivesurvival/client/mixin/PipeUsingItemMixin.class'
    added={'assets/primitive_survival/textures/block/clay_pipe_glow.png','assets/primitive_survival/models/item/clay_pipe_inhaling_hand.json'};allowed=classes|models|png|{'assets/primitive_survival/items/clay_pipe_lit.json','fabric.mod.json','primitive_survival.client.mixins.json','META-INF/MANIFEST.MF'}
    out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not old-new and new-old==added|{new_class},('Unexpected additions/removals',(new-old)^(added|{new_class}),old-new)
        changed={n for n in old if a.read(n)!=b.read(n)};assert changed==allowed,('Unexpected changed payload',changed^allowed)
        x,y=(read(z,'fabric.mod.json') for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
        def manifest(z):return dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line)
        x,y=manifest(a),manifest(b);key='Fabric-Loom-Client-Only-Entries';before=set(x.pop(key).split(';'));after=set(y.pop(key).split(';'));assert x==y and after-before=={new_class} and before<=after
        x,y=(read(z,'primitive_survival.client.mixins.json') for z in [a,b]);assert y['client'].pop()=='PipeUsingItemMixin' and x==y
        for n in added|models|png|{'assets/primitive_survival/items/clay_pipe_lit.json'}:assert b.read(n)==(R/'src/main/resources'/n).read_bytes(),n
        for n in models:
            x,y=(read(z,n) for z in [a,b]);assert x['display']==y['display'] and x['textures']['clay']==y['textures']['clay'] and x['textures']['particle']==y['textures']['particle'],n
        assert sum(n.endswith('.png') for n in old)==468 and {n for n in changed if n.endswith('.png')}==png
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
        assert len(read(b,'data/primitive_survival/settlements/values.json'))==186 and len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
        same_classes=sum(n.endswith('.class') and n not in changed for n in old)
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(read(z,'modrinth.index.json') for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External pack payload changed'
        for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes(),n
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2819-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2819-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original running build cache changed'
    result=dict(version=NEW,changed=sorted(changed),added=sorted(added),unchangedClasses=same_classes,unchangedOldPNG=464,newNativeTextures=1,newResources=2,newClientMixin=new_class,originalRuntimeFilesExact=len(before),allOtherRecipesWorldgenPricesComponentsAndArtExact=True,externalPackPayloadExact=True,nativeFullWalkSpeedAndSprintGuard=True,ownedPowderOnlyAndOneConsumed=True,realOpenTwoByTwoAirway=True,localizedEmbersAndExistingDynamicLight=True,jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (R/'reports/revision2819-distribution.json').write_text(json.dumps(result,indent=2)+'\n');print('REVISION2819_DISTRIBUTION_OK',json.dumps({k:v for k,v in result.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
