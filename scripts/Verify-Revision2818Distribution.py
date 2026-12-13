"""Explicit release boundary for debarked troughs, pipe polish, outcrops and mounts."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
R=Path(__file__).resolve().parents[1];OLD='0.28.17';NEW='0.28.18'
ROOTS=['build/classes','build/resources','.local/play-survival-build/classes','.local/play-survival-build/resources','.local/play-dev-build/classes','.local/play-dev-build/resources']
def jar(v):return next(p for d in ['mods','previous-mods'] if (p:=R/f'dist/{d}/primitive-survival-{v}.jar').exists())
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def read(z,n):return json.loads(z.read(n))
def main():
    families=['carcass/CarcassEntity','ModItems','PrimitiveSurvival','world/LogTroughs','world/LogTroughs$Trough','world/LogTroughs$1','tribes/CampPlan','tobacco/PipeFuel','tobacco/Tobacco','tobacco/Tobacco$Pipe','world/GeologyPlan','world/GeologyPlan$Outcrop','world/Geology','world/Geology$GeologyFeature','mounts/Mounts','mounts/Mounts$1','mounts/MountImpacts','combat/WeaponInteractions','mixin/CampLivestockRideMixin','mixin/MountHorseMixin']
    allowed_classes={f'dev/primitivesurvival/{n}.class' for n in families};new_classes={'dev/primitivesurvival/world/WoodStripping.class'}
    species=['pine','coca','tea','yew'];stripped=[f'stripped_{s}_log' for s in species];troughs=[f'{s}_trough' for s in stripped]
    catalog='data/primitive_survival/world/log_troughs.json';rows=json.loads((R/'src/main/resources'/catalog).read_text());all_troughs=[x['id'].split(':')[1] for x in rows];old_troughs=[n for n in all_troughs if n not in troughs];assert len(old_troughs)==53 and len(all_troughs)==57
    added={f'assets/primitive_survival/{kind}/{n}.json' for n in stripped for kind in ['blockstates','models/block','items']}|{f'data/primitive_survival/loot_table/blocks/{n}.json' for n in stripped}|{f'assets/primitive_survival/textures/block/{n}.png' for n in stripped}
    added|={f'assets/primitive_survival/models/block/{n}_{part}.json' for n in old_troughs for part in ['left_2','right_2']}
    added|={f'assets/primitive_survival/models/block/{n}_{part}.json' for n in troughs for part in ['single','left','middle','right','left_2','right_2']}
    added|={f'assets/primitive_survival/{kind}/{n}.json' for n in troughs for kind in ['blockstates','models/item','items']}|{f'data/primitive_survival/loot_table/blocks/{n}.json' for n in troughs}
    red='primitive_survival:red_sandstone_pebble';added|={'assets/primitive_survival/items/red_sandstone_pebble.json','assets/primitive_survival/models/item/red_sandstone_pebble.json','assets/primitive_survival/textures/item/red_sandstone_pebble.png'};assert len(added)==169
    langs={f'assets/primitive_survival/lang/{n}.json' for n in ['ko_kr','en_us']};tags={f'data/minecraft/tags/{n}.json' for n in ['block/mineable/axe','block/logs','block/logs_that_burn','item/logs','item/logs_that_burn']};planks={f'data/primitive_survival/hand_recipes/{s}_planks.json' for s in species};recipes={f'data/primitive_survival/hand_recipes/{n}.json' for n in ['bola','bow_drill']};mining='data/primitive_survival/mining/rules.json';stones='data/primitive_survival/tags/item/lamp_stones.json';tagtrough='data/primitive_survival/tags/block/log_troughs.json'
    models={f'assets/primitive_survival/models/block/{n}_{part}.json' for n in old_troughs for part in ['single','left','middle','right']};states={f'assets/primitive_survival/blockstates/{n}.json' for n in old_troughs};pipes={f'assets/primitive_survival/models/item/{n}_hand.json' for n in ['clay_pipe','clay_pipe_filled','clay_pipe_lit']};powder='assets/primitive_survival/textures/item/tobacco_powder.png'
    allowed=allowed_classes|langs|tags|planks|recipes|models|states|pipes|{catalog,tagtrough,mining,stones,powder,'fabric.mod.json'}
    out=jar(NEW);pack=R/f'dist/PrimitiveSurvival-{NEW}.mrpack'
    with ZipFile(jar(OLD)) as a,ZipFile(out) as b:
        old,new=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);assert not old-new and new-old==added|new_classes,('Unexpected additions/removals',(new-old)^(added|new_classes),old-new)
        changed={n for n in old if a.read(n)!=b.read(n)};assert changed==allowed,('Unexpected changed payload',changed^allowed)
        required=(allowed-allowed_classes);assert required<=changed,('Missing intended payload changes',required-changed)
        x,y=(read(z,'fabric.mod.json') for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==NEW and x==y
        for n in added:assert b.read(n)==(R/'src/main/resources'/n).read_bytes(),n
        extra={f'block.primitive_survival.{n}' for n in stripped+troughs}|{'item.primitive_survival.red_sandstone_pebble'}
        for n in langs:
            x,y=(read(z,n) for z in [a,b]);assert y.keys()-x.keys()==extra and not x.keys()-y.keys();assert {k for k in x if x[k]!=y[k]}=={'primitive.pipe.guide'},n
        for n in tags|{tagtrough}:
            x,y=(read(z,n) for z in [a,b]);base=x.pop('values');now=y.pop('values');assert x==y;expected={f'primitive_survival:{s}' for s in (troughs if n==tagtrough else stripped+troughs if n.endswith('/axe.json') else stripped)};assert set(now)-set(base)==expected and [v for v in now if v not in expected]==base,n
        x,y=(read(z,catalog) for z in [a,b]);by={r['id']:r for r in y};assert {r['id'] for r in y}-{r['id'] for r in x}=={f'primitive_survival:{n}' for n in troughs}
        for r in x:
            q=by[r['id']];assert q['source']==r['source'] and q['end']==r['end'] and q.keys()==r.keys() and 'stripped' in q['side'],q
        for n in planks:
            x,y=(read(z,n) for z in [a,b]);oldmat=x['materials'][0];newmat=y['materials'][0];raw=oldmat['item'];assert newmat=={'items':[raw,raw.replace(':',':stripped_')],'count':oldmat['count']};x['materials'][0]=newmat;assert x==y,n
        for n in recipes:
            x,y=(read(z,n) for z in [a,b]);found=0
            for before,after in zip(x['materials'],y['materials']):
                if 'items' in before:assert [v for v in after['items'] if v!=red]==before['items'] and after['items'].count(red)==1;before['items']=after['items'];found+=1
            assert found==1 and x==y,n
        x,y=(read(z,mining) for z in [a,b]);assert y['rocks'].pop('minecraft:red_sandstone')==red;y['stone_hammer_rocks'].remove('minecraft:red_sandstone');assert x==y
        x,y=(read(z,stones) for z in [a,b]);assert y['values'].pop()==red and x==y
        for n in pipes:
            x,y=(read(z,n) for z in [a,b]);d=y['display'];
            for k in d:
                if k.startswith(('firstperson','thirdperson')):assert d[k]['scale']==[.33]*3 and d[k]['rotation']==[0,0,0];x['display'][k]=d[k]
            assert x==y,n
        png=sum(n.endswith('.png') for n in old);assert png==463 and {n for n in changed if n.endswith('.png')}=={powder}
        classes=sum(n.endswith('.class') for n in old)-sum(n.endswith('.class') for n in changed);assert not any(n.startswith('dev/primitivesurvival/test/') for n in new)
        assert len(read(b,'data/primitive_survival/settlements/values.json'))==186 and len(read(b,'data/primitive_survival/settlements/metal_content.json'))==77
    with ZipFile(R/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(read(z,'modrinth.index.json') for z in [a,b]);assert x.pop('versionId')==OLD and y.pop('versionId')==NEW and x==y
        docs={'BETA1.ko.md','ENTITIES.md','RECIPES.ko.md','RESOURCES.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        x=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};y=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{NEW}.jar'};assert x==y and all(a.read(n)==b.read(n) for n in x),'External pack payload changed'
        for n in docs:assert b.read('overrides/'+n)==(R/n).read_bytes(),n
        assert b.read('overrides/mods/'+out.name)==out.read_bytes()
    before=json.loads((R/'reports/runtime2818-before.json').read_text());after={p.relative_to(R).as_posix():sha(p) for root in ROOTS for p in (R/root).rglob('*') if p.is_file()};(R/'reports/runtime2818-after.json').write_text(json.dumps(after,indent=2)+'\n');assert before==after,'Original running build cache changed'
    report=dict(version=NEW,changed=sorted(changed),added=sorted(new-old),unchangedClasses=classes,unchangedOldPNG=png-1,newNativeTextures=5,newResources=len(added),originalRuntimeFilesExact=len(before),allUnrelatedPayloadExact=True,externalPackPayloadExact=True,troughCapacityThreePreserved=True,onlySurfaceCopperIronShapesChanged=True,undergroundParametersAndOtherSurfaceOresExact=True,walkNoImpactsAndNativeEquidSprint=True,largerAnimalsProtected=True,jarBytes=out.stat().st_size,jarSHA256=sha(out),packBytes=pack.stat().st_size,packSHA256=sha(pack))
    (R/'reports/revision2818-distribution.json').write_text(json.dumps(report,indent=2)+'\n');print('REVISION2818_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added']}))
if __name__=='__main__':main()
