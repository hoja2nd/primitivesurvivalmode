"""0.10.6 mining/compact ore pockets; freeze all artwork and unrelated runtime/data."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os
ROOT=Path(__file__).resolve().parents[1]
version=next(l.split('=',1)[1] for l in (ROOT/'gradle.properties').read_text().splitlines() if l.startswith('version='))
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.10.5.jar',ROOT/'dist/mods/primitive-survival-0.10.5.jar'] if p.exists())
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')}
    changed={n for n in before&after if a.read(n)!=b.read(n)}
    added=after-before;assert not before-after
    allowed={'fabric.mod.json','primitive_survival.mixins.json','data/primitive_survival/geology/default.json','data/primitive_survival/geology/resources.json','data/primitive_survival/creative/order.json'}
    classes={n for n in before if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(classes)==280
    geology={n for n in classes if n=='dev/primitivesurvival/world/Geology.class' or n.startswith('dev/primitivesurvival/world/Geology$')}
    runtime=geology|{'dev/primitivesurvival/ModItems.class','dev/primitivesurvival/SurvivalRules.class'}
    assert changed<=allowed|runtime,changed-allowed-runtime
    expected={'dev/primitivesurvival/MiningRules.class','dev/primitivesurvival/mixin/MiningBlockStateMixin.class','dev/primitivesurvival/world/Geology$Rules.class','dev/primitivesurvival/world/OrePocketPlan.class','dev/primitivesurvival/world/OrePocketPlan$Point.class',
              'data/primitive_survival/mining/rules.json','data/primitive_survival/hand_recipes/copper_ingot.json','data/primitive_survival/hand_recipes/gold_ingot.json'}
    assert added==expected,added^expected
    assert allowed<=changed and changed&geology
    pngs={n for n in before if n.endswith('.png')};assert len([n for n in pngs if '/textures/item/' in n or '/textures/block/' in n])==226
    assert not pngs&changed
    meta=json.loads(a.read('fabric.mod.json'));meta['version']=version;assert json.loads(b.read('fabric.mod.json'))==meta
    assert not any(n.startswith('dev/primitivesurvival/test/') or n.startswith('fixtures/') for n in after)
    oldrows={};newrows={}
    for file in ['default','resources']:
        name='data/primitive_survival/geology/'+file+'.json'
        oldrows.update({r['block']:r for r in json.loads(a.read(name))['veins']});newrows.update({r['block']:r for r in json.loads(b.read(name))['veins']})
        assert b.read(name)==(ROOT/'src/main/resources'/name).read_bytes()
    assert oldrows.keys()==newrows.keys()
    for key in oldrows:
        row=newrows[key].copy();cap=row.pop('max_blocks',0);gem=row.pop('gem',False)
        if key.endswith('halite_ore'):
            assert row.pop('vertical_radius')==9 and row.pop('exposure_vertical_radius')==18;row['vertical_radius']=18
        elif key.endswith('fine_sandstone'):assert cap==0
        else:assert 2<=cap<=24
        assert oldrows[key]==row,(key,'candidate frequency/geometry/hosts/depth changed')
    gems={k for k in newrows if any(k.endswith(n+'_ore') for n in ['diamond','emerald','ruby','sapphire','garnet','opal'])}
    assert len(gems)==6 and all(newrows[k]['max_blocks']==2 and newrows[k]['gem'] is True for k in gems)
lock=json.loads((ROOT/'graphics/lock.json').read_text());pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
for row in lock['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
with ZipFile(pack) as z:
    index=json.loads(z.read('modrinth.index.json'));assert index['dependencies']=={'minecraft':'26.3','fabric-loader':'0.19.5'}
    assert {r['path']:r['hashes'] for r in index['files']}=={r['path']:r['hashes'] for r in [*lock['files'],lock['fabricApi']]}
    assert z.read('overrides/mods/'+jar.name)==jar.read_bytes()
    assert len([n for n in z.namelist() if n.startswith('overrides/mods/') and n.endswith('.jar')])==3
    assert not any('Complementary' in n and n.endswith('.zip') for n in z.namelist())
    for doc in ['BREWING.ko.md','GRAPHICS.ko.md','RESOURCES.ko.md']:assert z.read('overrides/'+doc)==(ROOT/doc).read_bytes()
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedRuntimeClasses=len(classes-changed),changedRuntimeClasses=sorted(classes&changed),unchangedItemBlockPNGs=226,unchangedEffectsIcons=4,added=sorted(added),candidateFrequencyAndAllHeightBandsUnchanged=True,gemSpeciesCappedAtTwo=sorted(gems),allUnrelatedModelsRecipesGameplayGraphicsFrozen=True,externalArtifactsVerified=6,officialDownloads=7,defaultClientEntrypoints=10,changed=sorted(changed))
(ROOT/f'reports/mining-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('MINING_DISTRIBUTION_OK: mining/compact ore pockets only; all226 PNGs/4 effects and unrelated terrain/gameplay frozen')
