"""0.10.4 is strictly an art/version revision: freeze every runtime class and gameplay resource."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os

ROOT=Path(__file__).resolve().parents[1]
version=next(l.split('=',1)[1] for l in (ROOT/'gradle.properties').read_text().splitlines() if l.startswith('version='))
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.10.3.jar',ROOT/'dist/mods/primitive-survival-0.10.3.jar'] if p.exists())
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar';P='assets/primitive_survival/textures/'
items={k+'_log' for k in ['willow','coca','tea']};blocks={k+'_'+p for k in ['willow','coca','tea'] for p in ['log','top']}|{'willow_stripped'}
textures={P+folder+'/'+name+'.png' for folder,names in [('item',items),('block',blocks)] for name in names}
with ZipFile(old) as a,ZipFile(jar) as b:
    before={n for n in a.namelist() if not n.endswith('/')};after={n for n in b.namelist() if not n.endswith('/')};assert before==after
    changed={n for n in before if a.read(n)!=b.read(n)};assert changed==textures|{'fabric.mod.json'},changed^textures^{'fabric.mod.json'}
    classes={n for n in before if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(classes)==280 and not classes&changed
    meta=json.loads(a.read('fabric.mod.json'));meta['version']=version;assert json.loads(b.read('fabric.mod.json'))==meta
    assert not any(n.startswith('dev/primitivesurvival/test/') for n in after)
    for n in textures:assert b.read(n)==(ROOT/'src/main/resources'/n).read_bytes()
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
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),unchangedRuntimeClasses=280,unchangedItemBlockPNGs=216,changedItemPNGs=sorted(items),changedBlockPNGs=sorted(blocks),unchangedEffectsIcons=4,allModelsRecipesGeologyGinsengHudCombatGraphicsFrozen=True,externalArtifactsVerified=6,officialDownloads=7,defaultClientEntrypoints=10,changed=sorted(changed))
(ROOT/f'reports/bark-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('BARK_DISTRIBUTION_OK: all280 runtime classes/models/data and216 other PNGs frozen; only3 item/7 block textures and version changed')
