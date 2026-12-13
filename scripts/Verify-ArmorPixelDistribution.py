"""Strict armor-paint release audit: four worn atlases and the version, nothing else."""
from pathlib import Path
from zipfile import ZipFile
import base64, hashlib, json, os
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
VERSION='0.15.6';PREVIOUS='0.15.5'
METALS=['bronze','brass','iron','gold']
PREFIX='assets/primitive_survival/textures/entity/equipment/humanoid/'
allowed={PREFIX+m+'.png' for m in METALS}
jar=ROOT/f'dist/mods/primitive-survival-{VERSION}.jar'
pack=ROOT/f'dist/PrimitiveSurvival-{VERSION}.mrpack'
with ZipFile(ROOT/f'dist/previous-mods/primitive-survival-{PREVIOUS}.jar') as a,ZipFile(jar) as b:
    assert set(a.namelist())==set(b.namelist()), 'Unexpected added or removed runtime payload'
    changed={n for n in a.namelist() if a.read(n)!=b.read(n)}
    assert changed==allowed|{'fabric.mod.json'}, sorted(changed)
    x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'))
    assert x.pop('version')==PREVIOUS and y.pop('version')==VERSION and x==y
    for metal in METALS:
        assert a.read(PREFIX+metal+'.png')==(ROOT/f'art/archive/armor-{PREVIOUS}/humanoid/{metal}.png').read_bytes()
        assert b.read(PREFIX+metal+'.png')==(ROOT/'src/main/resources'/PREFIX/(metal+'.png')).read_bytes()
    frozen_classes=sum(n.endswith('.class') for n in a.namelist())
    frozen_pngs=sum(n.endswith('.png') and n not in allowed for n in a.namelist())
    assert not any(n.startswith('dev/primitivesurvival/test/') for n in b.namelist())
with ZipFile(ROOT/f'dist/PrimitiveSurvival-{PREVIOUS}.mrpack') as a,ZipFile(pack) as b:
    x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'))
    assert x['files']==y['files'] and x['dependencies']==y['dependencies']
    an=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{PREVIOUS}.jar'}
    bn=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{VERSION}.jar'}
    assert an==bn and all(a.read(n)==b.read(n) for n in an)
    assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
source=json.loads((ROOT/'art/blockbench/user-armor-0.15.6/iron_armor.bbmodel').read_text(encoding='utf-8'))
iron=(ROOT/'art/blockbench/user-armor-0.15.6/iron_armor.png').read_bytes()
assert base64.b64decode(source['textures'][0]['source'].split(',',1)[1])==iron
assert iron==(ROOT/'src/main/resources'/PREFIX/'iron.png').read_bytes()
for metal in METALS:
    model=json.loads((ROOT/f'art/blockbench/armor-{VERSION}/{metal}_armor.bbmodel').read_text(encoding='utf-8'))
    for key in ['elements','groups','outliner','resolution']:
        if key=='groups':
            # Material label is the only changed non-texture project field here.
            assert [{k:v for k,v in g.items() if k!='name'} for g in model[key]]==[{k:v for k,v in g.items() if k!='name'} for g in source[key]]
        else:assert model[key]==source[key],(metal,key)
    assert base64.b64decode(model['textures'][0]['source'].split(',',1)[1])==(ROOT/'src/main/resources'/PREFIX/(metal+'.png')).read_bytes()
    assert model['textures'][1]==source['textures'][1], 'Reference mannequin changed'
build=ROOT/os.environ.get('PRIMITIVE_BUILD_DIRECTORY','build')
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=VERSION,changedWornArmorPNGs=4,unchangedRuntimeClasses=frozen_classes,unchangedOtherPNGs=frozen_pngs,sourceIronPNGByteExact=True,allOtherJarPayloadsExact=True,allRecipesStatsWorldgenAndModelsExact=True,allExternalPackPayloadsExact=True,editableGeometryUVsVisibilityExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
(ROOT/f'reports/armor-pixel-distribution-{VERSION}.json').write_text(json.dumps(report,indent=2)+'\n')
print('ARMOR_PIXEL_DISTRIBUTION_OK',json.dumps(report))
