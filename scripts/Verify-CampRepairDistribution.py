"""Bound the 0.24.1 repair to pens, combat work, declared stats and held-item corrections."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json

ROOT=Path(__file__).resolve().parents[1]
OLD='0.24.0';VERSION='0.24.1';P='dev/primitivesurvival/tribes/'
FAMILIES={P+n for n in ['TribeNpc','Tribes','CampLife','CampLivestock','PenNavigation']}
A='assets/primitive_survival/';D='data/primitive_survival/'
PNGS={A+'textures/item/'+n+'.png' for n in ['horn_bow','stone_arrow']}
BOWS={A+'models/item/'+n+s+'.json' for n in ['longbow','horn_bow'] for s in ['', '_pulling_0','_pulling_1','_pulling_2']}
TORCH={A+'models/item/'+n+'.json' for n in ['torch_first_person','torch_flame']}
STATS=D+'tribal_beta1/default.json'

def allowed(n):
    if n.endswith('.class'):return n[:-6].split('$')[0] in FAMILIES
    return n in PNGS|BOWS|TORCH|{STATS,'fabric.mod.json'}

def main():
    old=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not old.exists():old=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    with ZipFile(old) as a,ZipFile(jar) as b:
        before,after=({n for n in z.namelist() if not n.endswith('/')} for z in [a,b])
        changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
        assert not removed,removed
        assert all(allowed(n) for n in changed|added),sorted(n for n in changed|added if not allowed(n))
        pngs={n for n in before if n.endswith('.png')}
        assert len(pngs)==396 and pngs&changed==PNGS and not any(n.endswith('.png') for n in added)
        for n in BOWS:
            x,y=(json.loads(z.read(n)) for z in [a,b]);y.pop('display');assert x==y,n
        for n in TORCH:
            x,y=(json.loads(z.read(n)) for z in [a,b])
            for hand in ['firstperson_righthand','firstperson_lefthand']:
                for key in ['translation','scale']:assert x['display'][hand][key]==y['display'][hand][key],n
                x['display'][hand]['rotation']=y['display'][hand]['rotation']
            assert x==y,n
        x,y=(json.loads(z.read(STATS)) for z in [a,b])
        assert y['neanderthal']['health']==30 and y['neanderthal']['damage']==3
        x['neanderthal']['health']=30;x['neanderthal']['damage']=3;assert x==y
        x,y=(json.loads(z.read('fabric.mod.json')) for z in [a,b]);assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
        frozen=sum(n.endswith('.class') and n not in changed for n in before)
    pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(json.loads(z.read('modrinth.index.json')) for z in [a,b]);assert x['files']==y['files'] and x['dependencies']==y['dependencies']
        docs={'ENTITIES.md','BETA1.ko.md','ARCHERY.ko.md'}
        skip={'modrinth.index.json'}|{'overrides/'+n for n in docs}
        before=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'}
        after=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{VERSION}.jar'}
        assert before==after and all(a.read(n)==b.read(n) for n in before)
        for d in docs:assert b.read('overrides/'+d)==(ROOT/d).read_bytes()
        assert b.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
    report=dict(version=VERSION,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOriginalPNGs=len(pngs)-2,newPNGs=0,authorizedPNGChanges=sorted(PNGS),unchangedOtherClasses=frozen,otherRecipesWorldgenAnimalDataExact=True,thirdPersonTorchAndIconExact=True,externalPackPayloadExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT/f'reports/camp-repair-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8')
    print('CAMP_REPAIR_DISTRIBUTION_OK',json.dumps({k:v for k,v in report.items() if k not in ['changed','added','removed']}))

if __name__=='__main__':main()
