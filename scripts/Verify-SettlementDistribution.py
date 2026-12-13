"""Explicit 0.21.0 scope: settlements/negotiation and requested held-item/mount/wolf fixes."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1]
OLD,VERSION='0.20.2','0.21.0'
PREFIX='dev/primitivesurvival/'
FAMILIES={PREFIX+n for n in ['carcass/CarcassEntity','carcass/Carcasses','entities/AnimalBrain',
    'mixin/MountHorseMixin','mixin/MountedAttackMixin','client/HeldCandleFlame',
    'client/MountVisualState','client/TribeTradeScreen','client/SaddleBagLayer','client/WolfEyesLayer',
    'client/mixin/MountRenderStateMixin','client/mixin/MountRendererMixin','client/mixin/NativeWolfPoseMixin',
    'client/mixin/SaddleBagsModelMixin','client/mixin/MountedPickMixin']}
RESOURCE={'META-INF/MANIFEST.MF','fabric.mod.json','primitive_survival.mixins.json','primitive_survival.client.mixins.json',
    'assets/primitive_survival/items/torch.json','assets/primitive_survival/models/item/torch_held.json',
    'assets/primitive_survival/models/item/torch_burnt.json','data/primitive_survival/tribal_beta1/default.json'}
NEW_PNG={f'assets/primitive_survival/textures/{n}.png' for n in ['entity/saddle_bags','item/torch_held_burnt','entity/wolf_eyes','entity/wolf_eyes_baby']}
def allowed(n):
    return n in RESOURCE|NEW_PNG or n.startswith('dev/primitivesurvival/tribes/') and n.endswith('.class') or n.endswith('.class') and n[:-6].split('$')[0] in FAMILIES or n.startswith(('data/primitive_survival/settlements/','data/primitive_survival/worldgen/structure/','data/primitive_survival/worldgen/structure_set/')) or n in {'assets/primitive_survival/lang/en_us.json','assets/primitive_survival/lang/ko_kr.json'}
def main():
    old=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not old.exists():old=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    with ZipFile(old) as a,ZipFile(jar) as b:
        before,after=({n for n in z.namelist() if not n.endswith('/')} for z in (a,b));changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
        assert all(allowed(n) for n in changed|added|removed),sorted(n for n in changed|added|removed if not allowed(n))
        pngs={n for n in before if n.endswith('.png')};assert len(pngs)==375 and pngs<=after and not pngs&changed
        assert {n for n in added if n.endswith('.png')}==NEW_PNG
        manifests=[dict(line.split(': ',1) for line in z.read('META-INF/MANIFEST.MF').decode().replace('\r\n ','').splitlines() if ': ' in line) for z in (a,b)]
        k='Fabric-Loom-Client-Only-Entries';x,y=(set(m.pop(k).split(';')) for m in manifests)
        assert y-x=={PREFIX+'client/SaddleBagLayer.class',PREFIX+'client/WolfEyesLayer.class',PREFIX+'client/mixin/MountedPickMixin.class'} and x-y=={PREFIX+'client/mixin/SaddleBagsModelMixin.class'} and manifests[0]==manifests[1]
        assert removed=={'dev/primitivesurvival/client/mixin/SaddleBagsModelMixin.class'}
        for lang in ['en_us','ko_kr']:
            x,y=(json.loads(z.read(f'assets/primitive_survival/lang/{lang}.json')) for z in (a,b));assert {k:v for k,v in x.items() if not k.startswith(('primitive.trade.','primitive.culture.'))}=={k:v for k,v in y.items() if not k.startswith(('primitive.trade.','primitive.culture.'))}
        x,y=(json.loads(z.read('fabric.mod.json')) for z in (a,b));assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        for path in ['assets/primitive_survival/models/item/unlit_torch.json','assets/primitive_survival/models/item/torch_flame.json']:
            assert a.read(path)==b.read(path)
        assert not any(n.startswith(PREFIX+'test/') for n in after)
        frozen_classes=sum(n.endswith('.class') and n not in changed|removed for n in before)
    pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(json.loads(z.read('modrinth.index.json')) for z in (a,b));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
        skip={'modrinth.index.json','overrides/BETA1.ko.md'};before=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};after=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{VERSION}.jar'}
        assert before==after and all(a.read(n)==b.read(n) for n in before)
        assert b.read('overrides/BETA1.ko.md')==(ROOT/'BETA1.ko.md').read_bytes()
        assert b.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
    report=dict(version=VERSION,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOriginalPNGs=len(pngs),unchangedOtherClasses=frozen_classes,externalPackPayloadExact=True,unrelatedRecipesStatsWorldgenExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT/f'reports/settlement-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('SETTLEMENT_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
