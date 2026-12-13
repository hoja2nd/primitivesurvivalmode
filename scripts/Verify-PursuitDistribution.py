"""0.13.4 changes only animal pursuit/warning control, the returned bear PNG and version."""
from pathlib import Path
from zipfile import ZipFile
import hashlib,json,os,subprocess
ROOT=Path(__file__).resolve().parents[1]
version=next(s.split('=',1)[1] for s in (ROOT/'gradle.properties').read_text().splitlines() if s.startswith('version='))
old=next(p for p in [ROOT/'dist/previous-mods/primitive-survival-0.13.3.jar',ROOT/'dist/mods/primitive-survival-0.13.3.jar'] if p.exists())
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
with ZipFile(old) as a,ZipFile(jar) as b:
    before=set(a.namelist());after=set(b.namelist());assert before==after
    changed={n for n in before if a.read(n)!=b.read(n)}
    bear='assets/primitive_survival/textures/entity/bear.png'
    state='dev/primitivesurvival/entities/AnimalBrain$State.class'
    allowed={'dev/primitivesurvival/entities/AnimalBrain.class','dev/primitivesurvival/entities/AnimalBrain$1.class','dev/primitivesurvival/entities/AnimalBrain$Movement.class',state,'fabric.mod.json',bear}
    assert changed<=allowed and {bear,'dev/primitivesurvival/entities/AnimalBrain$1.class'}<=changed,changed
    if state in changed:
        # The added import shifts this unchanged enum's source line table by one.
        javap=Path(os.environ['JAVA_HOME'])/'bin'/('javap.exe' if os.name=='nt' else 'javap')
        disassemble=lambda path:subprocess.run([str(javap),'-classpath',str(path),'-c','-p','dev.primitivesurvival.entities.AnimalBrain$State'],capture_output=True,text=True,check=True).stdout
        assert disassemble(old)==disassemble(jar),'State enum declarations and actual bytecode must be unchanged'
    previous=json.loads(a.read('fabric.mod.json'));previous['version']=version;assert previous==json.loads(b.read('fabric.mod.json'))
    classes={n for n in before if n.startswith('dev/primitivesurvival/') and n.endswith('.class')};assert len(classes)==306
    pngs={n for n in before if n.endswith('.png')};assert len(pngs)==284
    assert all(a.read(n)==b.read(n) for n in pngs-{bear})
    bear_manifest=json.loads((ROOT/'art/pixels/bear-0.13.4/manifest.json').read_text())['bear']
    assert hashlib.sha256(b.read(bear)).hexdigest()==bear_manifest['sha256']
    assert not any(n.startswith(('dev/primitivesurvival/test/','fixtures/')) for n in after)
pack=ROOT/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(pack) as z,ZipFile(ROOT/'dist/PrimitiveSurvival-0.13.3.mrpack') as p:
    index=json.loads(z.read('modrinth.index.json'));prior=json.loads(p.read('modrinth.index.json'));assert index['files']==prior['files'] and index['dependencies']==prior['dependencies']
    assert z.read('overrides/mods/'+jar.name)==jar.read_bytes()
    for path in (ROOT/'graphics/defaults').rglob('*'):
        if path.is_file():name='overrides/'+path.relative_to(ROOT/'graphics/defaults').as_posix();assert z.read(name)==p.read(name)==path.read_bytes()
for row in json.loads((ROOT/'graphics/lock.json').read_text())['files']:
    raw=(ROOT/'.local/graphics/artifacts'/Path(row['path']).name).read_bytes();assert len(raw)==row['fileSize'] and hashlib.sha512(raw).hexdigest()==row['hashes']['sha512']
build=Path(os.environ.get('PRIMITIVE_BUILD_DIRECTORY',str(ROOT/'build')))
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,coreJarBytes=jar.stat().st_size,coreJarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),modrinthPackBytes=pack.stat().st_size,modrinthPackSHA256=hashlib.sha256(pack.read_bytes()).hexdigest().upper(),runtimeClasses=len(classes),unchangedRuntimeClasses=len(classes)-len(changed&classes),unchangedPNGs=len(pngs)-1,userBearPixels=bear_manifest['changedPixels'],allOtherModelsArtworkDamageStatsHitboxesDataRecipesTerrainGraphicsUnchanged=True,externalArtifactsVerified=6,defaultClientEntrypoints=10,changed=sorted(changed))
(ROOT/f'reports/pursuit-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('PURSUIT_DISTRIBUTION_OK 283 other PNGs and all code/data outside AnimalBrain preserved; user bear PNG exact')
