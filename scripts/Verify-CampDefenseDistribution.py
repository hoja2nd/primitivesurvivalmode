"""Strict 0.23.0 scope: local camp separation, all-member defence, pens and melee-only barbarians."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json
ROOT=Path(__file__).resolve().parents[1]
OLD,VERSION='0.22.0','0.23.0'
PREFIX='dev/primitivesurvival/'
FAMILIES={PREFIX+n for n in ['entities/AnimalBrain','mixin/NaturalSpawnMixin','mixin/TribeThreatTargetMixin',
    'tribes/CampLedger','tribes/CampLife','tribes/CampPlan','tribes/CampStructure','tribes/TribeNpc','tribes/CampPens','tribes/CampTerritories']}
RESOURCE={'fabric.mod.json','primitive_survival.mixins.json','assets/primitive_survival/models/item/torch_first_person.json','assets/primitive_survival/models/item/torch_flame.json'}
def allowed(n):return n in RESOURCE or n.endswith('.class') and n[:-6].split('$')[0] in FAMILIES
def main():
    old=ROOT/f'dist/previous-mods/primitive-survival-{OLD}.jar'
    if not old.exists():old=ROOT/f'dist/mods/primitive-survival-{OLD}.jar'
    jar=ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
    with ZipFile(old) as a,ZipFile(jar) as b:
        before,after=({n for n in z.namelist() if not n.endswith('/')} for z in (a,b));changed={n for n in before&after if a.read(n)!=b.read(n)};added=after-before;removed=before-after
        assert not removed,removed
        assert all(allowed(n) for n in changed|added),sorted(n for n in changed|added if not allowed(n))
        pngs={n for n in before if n.endswith('.png')};assert len(pngs)==379 and pngs=={n for n in after if n.endswith('.png')} and not pngs&changed
        assert not any(n.startswith('data/') for n in changed|added)
        x,y=(json.loads(z.read('fabric.mod.json')) for z in (a,b));assert x.pop('version')==OLD and y.pop('version')==VERSION and x==y
        for name in ['torch_first_person','torch_flame']:
            x,y=(json.loads(z.read(f'assets/primitive_survival/models/item/{name}.json')) for z in (a,b))
            for hand in ['firstperson_righthand','firstperson_lefthand']:
                assert x['display'][hand].pop('rotation')==[0,-90,45]
                assert y['display'][hand].pop('rotation')==[0,-90,60]
            assert x==y
        for path in ['assets/primitive_survival/items/torch.json','assets/primitive_survival/models/item/torch_held.json','META-INF/MANIFEST.MF']:
            assert a.read(path)==b.read(path)
        assert not any(n.startswith(PREFIX+'test/') for n in after)
        frozen=sum(n.endswith('.class') and n not in changed for n in before)
    pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
    with ZipFile(ROOT/f'dist/PrimitiveSurvival-{OLD}.mrpack') as a,ZipFile(pack) as b:
        x,y=(json.loads(z.read('modrinth.index.json')) for z in (a,b));assert x['files']==y['files'] and x['dependencies']==y['dependencies']
        docs={'BETA1.ko.md','ENTITIES.md'};skip={'modrinth.index.json'}|{'overrides/'+d for d in docs}
        before=set(a.namelist())-skip-{f'overrides/mods/primitive-survival-{OLD}.jar'};after=set(b.namelist())-skip-{f'overrides/mods/primitive-survival-{VERSION}.jar'}
        assert before==after and all(a.read(n)==b.read(n) for n in before)
        for d in docs:assert b.read('overrides/'+d)==(ROOT/d).read_bytes()
        assert b.read(f'overrides/mods/{jar.name}')==jar.read_bytes()
    report=dict(version=VERSION,changed=sorted(changed),added=sorted(added),removed=sorted(removed),unchangedOriginalPNGs=len(pngs),unchangedOtherClasses=frozen,thirdPersonTorchExact=True,allRecipesStatsBiomeSpawnWeightsAndGeologyDataExact=True,externalPackPayloadExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
    (ROOT/f'reports/camp-defense-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf8');print('CAMP_DEFENSE_DISTRIBUTION_OK',json.dumps(report))
if __name__=='__main__':main()
