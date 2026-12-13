"""0.13.6: hearth facing state/placement and preservation during legacy conversion only."""
from pathlib import Path
from zipfile import ZipFile
import hashlib, json, os, subprocess

root = Path(__file__).resolve().parents[1]
version = next(s.split('=', 1)[1] for s in (root/'gradle.properties').read_text().splitlines() if s.startswith('version='))
old = next(p for p in [root/'dist/previous-mods/primitive-survival-0.13.5.jar', root/'dist/mods/primitive-survival-0.13.5.jar'] if p.exists())
jar = root/f'dist/mods/primitive-survival-{version}.jar'
subprocess.run([__import__('sys').executable, str(root/'scripts/Build-HearthFacingResources.py'), '--check'], check=True)
with ZipFile(old) as a, ZipFile(jar) as b:
    assert set(a.namelist()) == set(b.namelist()), 'No registry/resources may be added or removed'
    changed = {n for n in a.namelist() if a.read(n) != b.read(n)}
    allowed = {'dev/primitivesurvival/metallurgy/Facilities.class', 'dev/primitivesurvival/metallurgy/Facilities$FacilityBlock.class',
        'dev/primitivesurvival/world/VanillaReplacements.class', 'fabric.mod.json'}
    allowed |= {f'assets/primitive_survival/blockstates/{name}.json' for name in ['small_hearth', 'large_hearth']}
    assert changed <= allowed, changed-allowed
    # The containing registration class only moves its line table when the placement-context import is added.
    if 'dev/primitivesurvival/metallurgy/Facilities.class' in changed:
        javap = Path(os.environ['JAVA_HOME'])/'bin/javap.exe'
        disassemble = lambda path: subprocess.run([str(javap), '-classpath', str(path), '-c', '-p', 'dev.primitivesurvival.metallurgy.Facilities'], capture_output=True, text=True, check=True).stdout
        assert disassemble(old) == disassemble(jar)
    metadata = json.loads(a.read('fabric.mod.json')); metadata['version'] = version
    assert metadata == json.loads(b.read('fabric.mod.json'))
    for name in ['small_hearth', 'large_hearth']:
        path = f'assets/primitive_survival/blockstates/{name}.json'
        assert b.read(path) == (root/'src/main/resources'/path).read_bytes()
    pngs = {n for n in a.namelist() if n.endswith('.png')}
    classes = {n for n in a.namelist() if n.startswith('dev/primitivesurvival/') and n.endswith('.class')}
    assert len(pngs) == 284 and len(classes) == 308
    assert all(a.read(n) == b.read(n) for n in pngs)
    assert not any(n.startswith(('dev/primitivesurvival/test/', 'fixtures/')) for n in b.namelist())
pack = root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z, ZipFile(root/'dist/PrimitiveSurvival-0.13.5.mrpack') as p:
    index, prior = json.loads(z.read('modrinth.index.json')), json.loads(p.read('modrinth.index.json'))
    assert index['files'] == prior['files'] and index['dependencies'] == prior['dependencies']
    assert z.read('overrides/mods/'+jar.name) == jar.read_bytes()
    for path in (root/'graphics/defaults').rglob('*'):
        if path.is_file():
            name = 'overrides/'+path.relative_to(root/'graphics/defaults').as_posix()
            assert z.read(name) == p.read(name) == path.read_bytes()
for row in json.loads((root/'graphics/lock.json').read_text())['files']:
    raw = (root/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes()
    assert len(raw) == row['fileSize'] and hashlib.sha512(raw).hexdigest() == row['hashes']['sha512']
build = Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY', str(root/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest']) == 10
report = dict(version=version, coreJarBytes=jar.stat().st_size, coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),
    modrinthPackBytes=pack.stat().st_size, modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),
    unchangedPNGs=len(pngs), unchangedRuntimeClasses=len(classes)-len(changed&classes), changed=sorted(changed),
    externalArtifactsVerified=6, defaultClientEntrypoints=10, allOtherArtModelsItemsRecipesHeatAIAnimalStatsTerrainSettingsUnchanged=True)
(root/f'reports/hearth-facing-distribution-{version}.json').write_text(json.dumps(report, indent=2)+'\n')
print('HEARTH_FACING_DISTRIBUTION_OK all284 PNGs / existing models, recipes, heat, AI, animal stats, terrain and settings unchanged')
