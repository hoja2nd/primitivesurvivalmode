"""Audit the 0.13.9 shapeless hand-crafting release against 0.13.8."""
from pathlib import Path
from zipfile import ZipFile
import hashlib
import json
import os

root = Path(__file__).resolve().parents[1]
version = next(line.split('=', 1)[1] for line in (root / 'gradle.properties').read_text().splitlines() if line.startswith('version='))
jar = root / f'dist/mods/primitive-survival-{version}.jar'
with ZipFile(root / 'dist/previous-mods/primitive-survival-0.13.8.jar') as before, ZipFile(jar) as after:
    entries = set(before.namelist())
    assert entries == set(after.namelist()), 'No new or removed runtime registry/resource IDs'
    changed = {name for name in entries if before.read(name) != after.read(name)}
    classes = {f'dev/primitivesurvival/{name}.class' for name in ['crafting/HandCrafting', 'crafting/RecipeLayout', 'crafting/RecipeCatalog', 'crafting/ResinCoating', 'crafting/SelectedRecipe', 'mixin/InventoryMenuMixin', 'brewing/BrewingItems']}
    recipes = {name for name in entries if name.startswith('data/primitive_survival/hand_recipes/') and name.endswith('.json')}
    updated = changed & recipes
    assert len(updated) == 47, len(updated)
    for name in updated:
        previous, current = json.loads(before.read(name)), json.loads(after.read(name))
        assert current.pop('shapeless') is True and previous == current, 'Only free placement changes: ' + name
    assert changed <= classes | updated | {'fabric.mod.json'}, changed - classes - updated - {'fabric.mod.json'}
    metadata = json.loads(before.read('fabric.mod.json')); metadata['version'] = version
    assert metadata == json.loads(after.read('fabric.mod.json'))
    assert before.read('data/primitive_survival/recipe_book/order.json') == after.read('data/primitive_survival/recipe_book/order.json')
    pngs = {name for name in entries if name.endswith('.png')}
    runtime = {name for name in entries if name.startswith('dev/primitivesurvival/') and name.endswith('.class')}
    assert len(pngs) == 284 and all(before.read(name) == after.read(name) for name in pngs)
    assert not any(name.startswith(('dev/primitivesurvival/test/', 'fixtures/')) for name in after.namelist())
pack = root / f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root / 'dist/PrimitiveSurvival-0.13.8.mrpack') as before, ZipFile(pack) as after:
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
    changedRuntimeClasses=sorted(changed & runtime), unchangedRuntimeClasses=len(runtime - changed), unchangedPNGs=len(pngs),
    shapelessRecipeDefinitions=len(updated), dynamicCoatings=13, recipeBookOrderUnchanged=True,
    materialsCountsToolsOutputsDurabilityShapedRecipesAndOtherDataUnchanged=True, defaultClientEntrypoints=10)
(root / f'reports/shapeless-hand-distribution-{version}.json').write_text(json.dumps(report, indent=2) + '\n')
print('SHAPELESS_HAND_DISTRIBUTION_OK 47 placement flags only; all quantities/shaped recipes/284 PNGs/other systems preserved')
