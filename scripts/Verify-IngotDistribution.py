"""0.14.4: exact native ingot contours and new metal shading; other runtime payloads exact."""
from pathlib import Path
from zipfile import ZipFile
from PIL import Image
from io import BytesIO
import json, hashlib, os
root=Path(__file__).resolve().parents[1]
version='0.14.4';previous='0.14.3'
names='copper iron gold tin lead zinc bronze brass netherite'.split()
allowed={f'assets/primitive_survival/textures/item/{name}_ingot.png' for name in names}
jar=root/f'dist/mods/primitive-survival-{version}.jar'
# Compare the final32 alpha directly to the pinned native copper contour;
# this only audits the hand-authored assets and never generates image pixels.
native=next((root/'.gradle/loom-cache/minecraftMaven').glob('**/minecraft-clientOnly-2d8a273617-26.3.jar'))
with ZipFile(native) as z:ref=Image.open(BytesIO(z.read('assets/minecraft/textures/item/copper_ingot.png'))).convert('RGBA')
for name in names:
 im=Image.open(root/f'src/main/resources/assets/primitive_survival/textures/item/{name}_ingot.png').convert('RGBA')
 assert im.size==(32,32) and all(bool(im.getpixel((x,y))[3])==bool(ref.getpixel((x//2,y//2))[3]) for y in range(32) for x in range(32)),name
with ZipFile(root/f'dist/previous-mods/primitive-survival-{previous}.jar') as a,ZipFile(jar) as b:
 assert set(a.namelist())==set(b.namelist()),'No resource/class/registry entry added or removed'
 changed={n for n in a.namelist() if a.read(n)!=b.read(n)}
 assert changed==allowed|{'fabric.mod.json'},changed
 x,y=json.loads(a.read('fabric.mod.json')),json.loads(b.read('fabric.mod.json'))
 assert x.pop('version')==previous and y.pop('version')==version and x==y
 frozen_png=[n for n in a.namelist() if n.endswith('.png') and n not in allowed]
 frozen_classes=[n for n in a.namelist() if n.endswith('.class')]
 for name in names:
  archived=root/f'art/archive/ingot-{previous}/item/{name}_ingot.png'
  assert archived.read_bytes()==a.read(f'assets/primitive_survival/textures/item/{name}_ingot.png')
 assert not any(n.startswith('dev/primitivesurvival/test/') for n in b.namelist())
pack=root/f'dist/PrimitiveSurvival-{version}.mrpack'
with ZipFile(root/f'dist/PrimitiveSurvival-{previous}.mrpack') as a,ZipFile(pack) as b:
 x,y=json.loads(a.read('modrinth.index.json')),json.loads(b.read('modrinth.index.json'))
 assert x['files']==y['files'] and x['dependencies']==y['dependencies']
 an=set(a.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{previous}.jar'}
 bn=set(b.namelist())-{'modrinth.index.json',f'overrides/mods/primitive-survival-{version}.jar'}
 assert an==bn and all(a.read(n)==b.read(n) for n in an)
 assert b.read('overrides/mods/'+jar.name)==jar.read_bytes()
build=root/os.environ.get('PRIMITIVE_BUILD_DIRECTORY','build')
assert len(json.loads((build/'resources/gametest/fabric.mod.json').read_text())['entrypoints']['fabric-client-gametest'])==10
report=dict(version=version,changedIngotPNGs=9,nativeIngotContoursExact=True,nativeMarginsExact=True,metalShadingRedesigned=True,unchangedPNGs=len(frozen_png),unchangedRuntimeClasses=len(frozen_classes),allOtherJarEntriesExact=True,previousPNGsArchivedExactly=True,externalPackFilesExact=True,jarBytes=jar.stat().st_size,jarSHA256=hashlib.sha256(jar.read_bytes()).hexdigest(),packBytes=pack.stat().st_size,packSHA256=hashlib.sha256(pack.read_bytes()).hexdigest())
(root/f'reports/ingot-distribution-{version}.json').write_text(json.dumps(report,indent=2)+'\n')
print('INGOT_DISTRIBUTION_OK',json.dumps(report))
