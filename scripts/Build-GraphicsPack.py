"""Build a Modrinth pack using upstream downloads, never re-uploading shader binaries."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import hashlib, json

ROOT = Path(__file__).resolve().parents[1]
version = next(line.split('=', 1)[1] for line in (ROOT/'gradle.properties').read_text().splitlines() if line.startswith('version='))
lock = json.loads((ROOT/'graphics/lock.json').read_text())
files = [{key: row[key] for key in ('path','hashes','downloads','fileSize','env')} for row in [*lock['files'], lock['fabricApi']]]
index = dict(formatVersion=1, game='minecraft', versionId=version, name='Primitive Survival',
    summary='Primitive survival with Iris, Complementary Reimagined by EminGT / Complementary Development, Bliss by X0nk, Distant Horizons, Lithium and FerriteCore. Integration support is the pack author\'s responsibility.',
    dependencies={'minecraft':lock['minecraft'],'fabric-loader':lock['fabricLoader']}, files=files)
output = ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(output, 'w', ZIP_DEFLATED) as pack:
    pack.writestr('modrinth.index.json', json.dumps(index, indent=2)+'\n')
    for path in (ROOT/'graphics/defaults').rglob('*'):
        if path.is_file(): pack.write(path, 'overrides/'+path.relative_to(ROOT/'graphics/defaults').as_posix())
    for path in sorted((ROOT/'dist/mods').glob('*.jar')):
        assert path.name.startswith(('primitive-survival-', 'novoatlas-', 'exotic_worlds-')), 'External graphics binaries must be download references'
        pack.write(path, 'overrides/mods/'+path.name)
    for name in ('README.md','CHANGELOG.md','DIMENSIONS.ko.md','GEOLOGY.md','TUTORIAL.ko.md','DIFFICULTY.ko.md','METAL_ARMOR.ko.md','COMBAT_BALANCE.ko.md','JAVELIN_BALANCE.ko.md','LICENSE','THIRD_PARTY.md','GRAPHICS.ko.md','NORMAL_WORLD.ko.md','PANNING.ko.md','RESOURCES.ko.md','BREWING.ko.md','ENTITIES.md','BETA1.ko.md','ARCHERY.ko.md','LIGHTING.ko.md','METAL_WEAPONS.ko.md','TRADE_VALUES.ko.md','TRADE_VALUES_GROUPED.ko.md','STEW.ko.md','SURVIVAL_INGREDIENTS.ko.md','RECIPES.ko.md','RECORDS_AND_PALE_TRIBES.ko.md'):
        pack.write(ROOT/name, 'overrides/'+name)
    for folder in ('notices','sources'):
        for path in (ROOT/'dist'/folder).rglob('*'):
            if path.is_file(): pack.write(path, 'overrides/third-party-'+folder+'/'+path.relative_to(ROOT/'dist'/folder).as_posix())
    # Upstream shader ZIPs are hash-locked downloads, never embedded/re-uploaded binaries.
    assert not any(n.startswith('overrides/shaderpacks/') and n.endswith('.zip') for n in pack.namelist())
    assert len(files)==len(lock['files'])+1 and any(row['path']=='shaderpacks/'+lock['shaderPack'] for row in files)
manifest_path=ROOT/'dist/SHA256.json'
manifest=json.loads(manifest_path.read_text(encoding='utf-8-sig')) if manifest_path.exists() else []
manifest=[row for row in manifest if not row['path'].endswith('.mrpack')]
manifest.append(dict(path=output.name,bytes=output.stat().st_size,sha256=hashlib.sha256(output.read_bytes()).hexdigest().upper()))
manifest_path.write_text(json.dumps(manifest,indent=2)+'\n')
print(f'GRAPHICS_PACK_OK: {output}; {len(files)} locked official downloads; unmodified shader supplied by Modrinth; existing three core mods included')
