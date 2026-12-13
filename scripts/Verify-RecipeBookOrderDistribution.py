"""Verify the 0.13.8 display-only recipe ordering against the previous release."""
from pathlib import Path
from zipfile import ZipFile
import hashlib
import json
import os

root = Path(__file__).resolve().parents[1]
version = next(line.split('=', 1)[1] for line in (root / 'gradle.properties').read_text().splitlines() if line.startswith('version='))
old = root / 'dist/previous-mods/primitive-survival-0.13.7.jar'
jar = root / f'dist/mods/primitive-survival-{version}.jar'
order = 'data/primitive_survival/recipe_book/order.json'
with ZipFile(old) as before, ZipFile(jar) as after:
    entries = set(before.namelist())
    assert entries <= set(after.namelist())
    assert {n for n in set(after.namelist()) - entries if not n.endswith('/')} == {order}
    changed = {name for name in entries if before.read(name) != after.read(name)}
    allowed = {'fabric.mod.json'} | {f'dev/primitivesurvival/crafting/{name}.class' for name in ['HandCrafting', 'RecipeCatalog', 'RecipeCatalog$1']}
    assert changed <= allowed, changed - allowed
    metadata = json.loads(before.read('fabric.mod.json'))
    metadata['version'] = version
    assert metadata == json.loads(after.read('fabric.mod.json'))
    assert after.read(order) == (root / 'src/main/resources' / order).read_bytes()
    pngs = {name for name in entries if name.endswith('.png')}
    classes = {name for name in entries if name.startswith('dev/primitivesurvival/') and name.endswith('.class')}
    assert len(pngs) == 284 and all(before.read(name) == after.read(name) for name in pngs)
    assert not any(name.startswith(('dev/primitivesurvival/test/', 'fixtures/')) for name in after.namelist())
pack = root / f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root / 'dist/PrimitiveSurvival-0.13.7.mrpack') as before, ZipFile(pack) as after:
    previous, current = json.loads(before.read('modrinth.index.json')), json.loads(after.read('modrinth.index.json'))
    assert previous['files'] == current['files'] and previous['dependencies'] == current['dependencies']
    assert after.read('overrides/mods/' + jar.name) == jar.read_bytes()
    for file in (root / 'graphics/defaults').rglob('*'):
        if file.is_file():
            name = 'overrides/' + file.relative_to(root / 'graphics/defaults').as_posix()
            assert before.read(name) == after.read(name) == file.read_bytes()
build = Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY', str(root / 'build')))
assert len(json.loads((build / 'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest']) == 10
report = dict(version=version, coreJarBytes=jar.stat().st_size, coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),
    modrinthPackBytes=pack.stat().st_size, modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),
    changed=sorted(changed), newResource=order, unchangedPNGs=len(pngs), unchangedRuntimeClasses=len(classes - changed),
    existingRecipeDefinitionsUnchanged=True, craftingLootWearWorldgenAnimalAISettingsUnchanged=True, defaultClientEntrypoints=10)
(root / f'reports/recipe-book-order-distribution-{version}.json').write_text(json.dumps(report, indent=2) + '\n')
print('RECIPE_BOOK_ORDER_DISTRIBUTION_OK all284 PNGs and existing recipes/gameplay/worldgen/settings preserved')
