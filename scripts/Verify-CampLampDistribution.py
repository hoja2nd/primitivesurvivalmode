"""0.25 scope: stone lamps, guarded property, camp entrances, horn curves, shield yaw and bolas."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1];OLD='0.24.1';VERSION='0.25.0';P='dev/primitivesurvival/';A='assets/primitive_survival/';D='data/primitive_survival/'
FAMILIES={P+n for n in ['PrimitiveSurvival','fire/Lanterns','fire/Torches','mounts/BolaEntity','tribes/TribeNpc','tribes/CampLife','tribes/CampLedger','tribes/CampPlan','tribes/CampPiece','tribes/CampDoors','tribes/CampProperty','tribes/CampArchitecture','mixin/CampStorageMenuMixin','mixin/CampStorageClickMixin','client/mixin/ShieldFirstPersonMixin']}
HORNS={A+'textures/item/horn_bow'+s+'.png' for s in ['', '_pulling_0','_pulling_1','_pulling_2']}
OLD_JSON={A+'items/horn_bow.json',A+'lang/en_us.json',A+'lang/ko_kr.json',D+'creative/order.json',D+'recipe_book/order.json',D+'tags/item/tools/ignition.json','fabric.mod.json','primitive_survival.mixins.json'}
NAMES={'stone_lamp','stone_lamp_lit','stone_lamp_refuel','light_stone_lamp_ember','light_stone_lamp_flame','stone_lamp_stone','stone_lamp_resin','lamp_stones'}
def allowed(n):
    if n.endswith('.class'):return n[:-6].split('$')[0] in FAMILIES
    return n in HORNS|OLD_JSON or n.startswith((A,D)) and Path(n).stem in NAMES
def main():
    old=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not old.exists():old=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    with ZipFile(old) as a,ZipFile(jar) as b:
        before,after=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b]);changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
        assert not removed,sorted(removed);assert all(allowed(n) for n in changed|added),sorted(n for n in changed|added if not allowed(n))
        pngs={n for n in before if n.endswith('.png')};newpngs={n for n in added if n.endswith('.png')}
        assert len(pngs)==396 and pngs&changed==HORNS and newpngs=={A+'textures/block/'+n+'.png' for n in ['stone_lamp_stone','stone_lamp_resin']}
        for lang in ['ko_kr','en_us']:
            x,y=(json.loads(z.read(A+'lang/'+lang+'.json')) for z in [a,b]);assert all(k in y and y[k]==v for k,v in x.items());assert set(y)-set(x)=={'block.primitive_survival.stone_lamp'}
        x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        x,y=(json.loads(z.read('primitive_survival.mixins.json')) for z in [a,b]);assert y.pop('mixins')==x.pop('mixins')+['CampStorageMenuMixin','CampStorageClickMixin'] and x==y
        for n in [D+'creative/order.json',D+'recipe_book/order.json',D+'tags/item/tools/ignition.json']:
            x,y=(json.loads(z.read(n)) for z in [a,b]);extra={'primitive_survival:'+v for v in NAMES}
            if 'values' in y:y['values']=[v for v in y['values'] if v not in extra]
            elif isinstance(y['groups'],dict):y['groups']={k:[v for v in values if v not in extra] for k,values in y['groups'].items()}
            else:
                for group in y['groups']:group['recipes']=[v for v in group['recipes'] if v not in extra]
            assert x==y,n
        x,y=(json.loads(z.read(A+'items/horn_bow.json')) for z in [a,b]);pull=y['model']['on_true'];assert pull['fallback']['model']=='primitive_survival:item/horn_bow';pull['fallback']=x['model']['on_true']['fallback'];entry=pull['entries'].pop(0);assert entry=={'threshold':.1,'model':{'type':'minecraft:model','model':'primitive_survival:item/horn_bow_pulling_0'}} and x==y
        frozen=sum(n.endswith('.class') and n not in changed for n in before);assert not any(n.startswith(P+'test/') for n in after)
    pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x['files']==y['files'] and x['dependencies']==y['dependencies']
        docs={'BETA1.ko.md','ARCHERY.ko.md','ENTITIES.md'};skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        before=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};after=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{VERSION}.jar'};assert before==after and all(a.read(n)==b.read(n) for n in before)
        for d in docs:assert b.read('overrides/'+d)==(ROOT/d).read_bytes()
        assert b.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
    report=dict(version=VERSION,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOriginalPNGs=len(pngs)-4,newPNGs=len(newpngs),authorizedHornChanges=sorted(HORNS),unchangedOtherClasses=frozen,oldRecipesBalanceAnimalsWorldgenDataExact=True,otherHeldPosesAndArtExact=True,externalPackPayloadExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT/f'reports/camp-lamp-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('CAMP_LAMP_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added','removed']}))
if __name__=='__main__':main()
