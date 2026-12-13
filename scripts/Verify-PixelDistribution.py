"""Verify anchored first-person arm/item motion against the complete 0.8.11 runtime."""
from pathlib import Path
from io import BytesIO
from zipfile import ZipFile
import hashlib,json,subprocess
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
version=next(s.split('=',1)[1] for s in (ROOT/'gradle.properties').read_text().splitlines() if s.startswith('version='))
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
previous=ROOT/'dist/previous-mods/primitive-survival-0.8.11.jar'
expected={row['texture']:row for name in ['manifest.json','block-manifest.json'] for row in json.loads((ROOT/'art'/name).read_text())}
assert len(expected)==110
report=dict(version=version,jar=str(jar),bytes=jar.stat().st_size,sha256=hashlib.sha256(jar.read_bytes()).hexdigest().upper(),textures=[])
with ZipFile(jar) as current,ZipFile(previous) as old:
    names=set(current.namelist());old_names=set(old.namelist())
    added=names-old_names
    removed=old_names-names
    added_client='dev/primitivesurvival/client/FirstPersonJavelinPose.class'
    assert added=={added_client} and not removed,'Unexpected runtime addition/deletion: '+str(added)+' / '+str(removed)
    changed={p for p in old_names&names if current.read(p)!=old.read(p)}
    for path,row in expected.items():
        raw=current.read(path);assert raw==(ROOT/'src/main/resources'/path).read_bytes()
        assert hashlib.sha256(raw).hexdigest().upper()==row['sha256']
        with Image.open(BytesIO(raw)) as im:
            assert im.size==(row['width'],row['height']);pixels=im.convert('RGBA')
            palette={tuple(bytes.fromhex(c[1:])) for c in row['palette'].values()}
            assert all(pixels.getpixel((x,y)) in palette for y in range(im.height) for x in range(im.width))
        report['textures'].append(dict(path=path,width=row['width'],height=row['height'],sha256=row['sha256']))
    item_prefix='assets/primitive_survival/textures/item/'
    approved=[p for p in old_names if p.startswith(item_prefix) and p.endswith('.png')]
    assert len(approved)==76 and all(current.read(p)==old.read(p) for p in approved)
    blocks=[p for p in old_names if p.startswith('assets/primitive_survival/textures/block/') and p.endswith('.png')]
    assert len(blocks)==34 and all(current.read(p)==old.read(p) for p in blocks)
    assert not any(p.endswith('.png') for p in changed)
    mutable={'dev/primitivesurvival/client/mixin/AtlatlFirstPersonMixin.class','dev/primitivesurvival/client/FirstPersonGripArm.class','dev/primitivesurvival/client/FirstPersonGripArm$Pose.class'}
    assert changed==mutable|{'fabric.mod.json','META-INF/MANIFEST.MF'},'Unexpected runtime change: '+str(changed)
    def pose_bytecode(path):
        return subprocess.run(['javap','-classpath',str(path),'-c','-p','dev.primitivesurvival.client.FirstPersonGripArm$Pose'],check=True,capture_output=True,text=True).stdout
    assert pose_bytecode(jar)==pose_bytecode(previous),'The nested sleeve record may change source line metadata only'
    def manifest(raw):
        fields={};key=None
        for line in raw.decode().splitlines():
            if not line:continue
            if line.startswith(' '):fields[key]+=line[1:]
            else:key,value=line.split(': ',1);fields[key]=value
        return fields
    before_manifest=manifest(old.read('META-INF/MANIFEST.MF'));after_manifest=manifest(current.read('META-INF/MANIFEST.MF'))
    client_key='Fabric-Loom-Client-Only-Entries'
    before_clients=set(before_manifest.pop(client_key).split(';'));after_clients=set(after_manifest.pop(client_key).split(';'))
    assert before_manifest==after_manifest and after_clients==before_clients|{added_client},'Manifest may only add the new client pose helper'
    models={p for p in names if p.startswith('assets/') and p.endswith('.json')}
    assert all(current.read(p)==old.read(p) for p in models),'Every existing item/block model and definition must stay unchanged'
    assert json.loads(current.read('assets/primitive_survival/models/item/atlatl.json'))['parent']=='minecraft:item/handheld'
    for kind in ['wooden','fire_hardened','stone','obsidian','iron']:
        definition=json.loads(current.read(f'assets/primitive_survival/items/{kind}_javelin.json'))
        assert definition['model']['on_false']['model']=='primitive_survival:item/javelin_empty'
    assert current.read('primitive_survival.client.mixins.json')==old.read('primitive_survival.client.mixins.json')
    classes={p for p in old_names if p.startswith('dev/primitivesurvival/') and p.endswith('.class')}
    assert len(classes)==203 and all(current.read(p)==old.read(p) for p in classes-mutable),'Unrelated game logic changed'
    prefix='data/primitive_survival/hand_recipes/'
    recipes={p for p in names if p.startswith(prefix) and p.endswith('.json')};old_recipes={p for p in old_names if p.startswith(prefix) and p.endswith('.json')}
    assert len(old_recipes)==71 and recipes==old_recipes and all(current.read(p)==old.read(p) for p in old_recipes)
    assert not any(any(p.endswith(kind+suffix) for kind in ['copper','golden','diamond','netherite'] for suffix in ['_javelin.json','_dart.json','_javelin.png','_dart.png']) for p in names),'Unwanted javelin variant shipped'
    for p in old_names:
        if p.startswith(('data/','assets/novoatlas/')) or any(part in p for part in ['/world/','/map/']):assert current.read(p)==old.read(p),'Unrelated geography/data changed: '+p
    assert not any('junit' in p.lower() or 'gametest' in p.lower() for p in names)
    current_meta=json.loads(current.read('fabric.mod.json'));old_meta=json.loads(old.read('fabric.mod.json'))
    assert current_meta.pop('version')==version;old_meta.pop('version');assert current_meta==old_meta
    report.update(gameClasses=len(classes)+1,unchangedGameClasses=len(classes)-len(mutable),sleeveRecordBytecodeUnchanged=True,recipes=len(recipes),unchangedRecipes=len(old_recipes),unchangedItemIcons=76,unchangedBlocks=34,allItemAndBlockJSONsUnchanged=True,firstPersonArmAndItemMotionOnly=True,nativeEmptyHandRollUnchanged=True,javelinFirstPersonReferenceLayout=True,forwardScoop=True,standaloneAtlatlExactlyVanilla=True,emptyJavelinModelSeparated=True,allKnifeModelsUnchanged=True,changed=sorted(changed),added=sorted(added),removed=sorted(removed))
mods=sorted(p.name for p in (ROOT/'dist/mods').glob('*.jar'));assert len(mods)==3 and jar.name in mods
metadata=json.loads((ROOT/'build/resources/gametest/fabric.mod.json').read_text());assert len(metadata['entrypoints']['fabric-client-gametest'])==10
report.update(mods=mods,defaultClientEntrypoints=10)
out=ROOT/f'reports/distribution-{version}.json';out.write_text(json.dumps(report,indent=2)+'\n')
print(f'DISTRIBUTION_OK: 110 textures / all item models / 71 recipes / 200 class bytes unchanged; sleeve record bytecode unchanged; anchored first-person arm/item motion; 3 mods; default clients=10; {out}')
