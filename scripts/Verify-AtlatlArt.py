"""Check atlatl handle pivots and byte-identical approved artwork."""
from pathlib import Path
from zipfile import ZipFile
import json,math,subprocess
from io import BytesIO
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets'
report={}
baseline=next(p for p in [ROOT/'dist/mods/primitive-survival-0.8.11.jar',ROOT/'dist/previous-mods/primitive-survival-0.8.11.jar'] if p.exists())
with ZipFile(baseline) as jar:
    for path in jar.namelist():
        if path.startswith('assets/') and path.endswith('.json'):
            assert jar.read(path)==(ROOT/'src/main/resources'/path).read_bytes(),'Item/block presentation resources must stay unchanged: '+path
    old_grips={name:json.loads(jar.read(f'assets/primitive_survival/models/item/{name}.json'))['display'] for name in ['atlatl_grip_loaded','atlatl_grip_empty']}
    old_items={Path(p).stem:jar.read(p) for p in jar.namelist() if p.startswith('assets/primitive_survival/textures/item/') and p.endswith('.png')}
    old_blocks={Path(p).stem:jar.read(p) for p in jar.namelist() if p.startswith('assets/primitive_survival/textures/block/') and p.endswith('.png')}
items={p.stem:p for p in (A/'primitive_survival/textures/item').glob('*.png')}
assert len(old_items)==len(items)==76 and old_items.keys()==items.keys()
assert all(raw==items[name].read_bytes() for name,raw in old_items.items()),'An approved item PNG changed'
from pixel_art.spear_contract import verify_contract
checked_bodies=verify_contract(ROOT)
assert checked_bodies==9
for suffix in ['_spear','_dart','_javelin']:
    with Image.open(items['iron'+suffix]) as im:
        steel={(126,135,138,255),(203,208,199,255)}
        oxide={(20,25,28,255),(48,55,59,255)}
        assert all(im.getpixel(pt) in steel for pt in [(26,3),(25,4),(23,7),(28,4),(27,7),(25,9)]),'Both iron cutting edges must expose steel'
        assert all(im.getpixel(pt) in oxide for pt in [(26,5),(25,7)]),'The iron point center must retain black oxide'
blocks={p.stem:p for p in (A/'primitive_survival/textures/block').glob('*.png')}
assert old_blocks.keys()==blocks.keys() and len(blocks)==34
assert all(blocks[name].read_bytes()==old_blocks[name] for name in blocks),'Previously verified block artwork changed'
for name in ['large_hearth_front','large_hearth_front_on']:
    with Image.open(blocks[name]) as im:
        assert im.size==(16,16)
        assert len({im.getpixel((x,y)) for y in range(16) for x in range(16)})<=24
        mortar=(110,100,84,255)
        assert all(im.getpixel((0,y))==mortar for y in [4,9,14]),'Brick course height must be five pixels'
        assert im.getpixel((4,1))==im.getpixel((12,1))==mortar,'Staggered brick width must be eight pixels'
with ZipFile(Path.home()/'.gradle/caches/fabric-loom/26.3/minecraft-merged.jar') as jar:
    base=json.loads(jar.read('assets/minecraft/models/item/handheld.json'))['display']
    held=json.loads((A/'primitive_survival/models/item/handheld_edge_down.json').read_text())['display']
    assert set(held)=={k for k in base if k.startswith(('firstperson_','thirdperson_'))}
    for key,value in held.items():
        assert value['rotation'][:2]==base[key]['rotation'][:2] and value['rotation'][2]==(base[key]['rotation'][2]+180)%360
        expected=base[key]['translation'].copy()
        if key.startswith('firstperson_'):expected[1]+=8
        assert value['translation']==expected and value['scale']==base[key]['scale']
    native=[p for p in jar.namelist() if p.startswith('assets/minecraft/models/item/') and p.endswith(('_axe.json','_sword.json'))]
    for path in native:
        old=json.loads(jar.read(path));new=json.loads((ROOT/'src/main/resources'/path).read_text())
        assert new.pop('parent')==('primitive_survival:item/native_knife_grip' if path.endswith('_sword.json') else 'primitive_survival:item/handheld_edge_down');old.pop('parent');assert old==new
    native_knives=[p for p in native if p.endswith('_sword.json')];assert len(native_knives)==7
    for path in native_knives:
        with Image.open(BytesIO(jar.read(path.replace('/models/','/textures/').replace('.json','.png')))) as im:assert im.convert('RGBA').getpixel((3,12))[3]==255
for name in ['stone_axe','obsidian_axe','iron_axe','stone_knife','obsidian_knife','iron_knife']:
    assert json.loads((A/'primitive_survival/models/item'/f'{name}.json').read_text())['parent']==('primitive_survival:item/knife_grip' if name.endswith('_knife') else 'primitive_survival:item/handheld_edge_down')
# All custom hand transforms place a real opaque handle pixel at the arm origin.
# GUI/ground/fixed remain inherited from native handheld and never get a pivot override.
for name,(gx,gy,size,texture) in {'atlatl_grip_loaded':(20,19,32,'iron_javelin'),'atlatl_grip_empty':(23,12,32,'atlatl'),'knife_grip':(7,25,32,'iron_knife'),'native_knife_grip':(3,12,16,None)}.items():
    if texture:
        with Image.open(items[texture]) as im:assert im.getpixel((gx,gy))[3]==255
    parent=json.loads((A/'primitive_survival/models/item'/f'{name}.json').read_text())
    assert parent['parent']=='minecraft:item/handheld' and set(parent['display'])==set(held)
    for key,value in parent['display'].items():
        if 'knife' in name:
            if key.startswith('firstperson_'):
                expected=dict(base[key])
                if name=='knife_grip':expected['rotation']=[0,90,65] if key.endswith('righthand') else [0,-90,-65]
                assert value==expected,'Keep native placement/scale; roll only the single-edged knife face'
                continue
            assert value['rotation']==([0,90,35] if key.endswith('righthand') else [0,-90,-35])
        else:
            if key.startswith('firstperson_'):
                assert value['rotation']==([0,180,255] if key.endswith('righthand') else [0,0,105])
            else:assert value['rotation']==([0,90,225] if key.endswith('righthand') else [0,-90,135])
        expected_scale=[.85]*3 if name=='atlatl_grip_loaded' and key.startswith('firstperson_') else base[key]['scale']
        assert value['scale']==expected_scale
        x,y,z=(gx/size-.5)*value['scale'][0],(.5-gy/size)*value['scale'][1],0
        rx,ry,rz=value['rotation'];left=key.endswith('lefthand')
        if left:ry=-ry;rz=-rz
        a,b,c=map(math.radians,(rx,ry,rz))
        x,y=x*math.cos(c)-y*math.sin(c),x*math.sin(c)+y*math.cos(c)
        x,z=x*math.cos(b)+z*math.sin(b),-x*math.sin(b)+z*math.cos(b)
        y,z=y*math.cos(a)-z*math.sin(a),y*math.sin(a)+z*math.cos(a)
        tx,ty,tz=value['translation']
        if left:tx=-tx
        assert max(abs(x+tx/16),abs(y+ty/16),abs(z+tz/16))<1e-6,'Handle must sit at hand origin'
        if 'knife' in name:
            # Compare equal-longitudinal blade samples: bare bevel (24,12) vs dark spine (19,7).
            # Native third-person attachment is -90 X / 180 Y, and model Y increases downward.
            dx,dy=5/32,-5/32
            vx=dx*math.cos(c)-dy*math.sin(c);vz=-vx*math.sin(b)
            assert -vz>.15,'The cutting bevel must be below the spine, not merely the point below the handle'
with Image.open(items['iron_knife']) as im:
    assert im.getpixel((24,12)) in {(126,135,138,255),(164,173,174,255),(203,208,199,255),(226,227,214,255)}
    assert im.getpixel((19,7)) in {(20,25,28,255),(34,40,44,255),(48,55,59,255),(64,71,75,255),(82,89,92,255)}
# First-person native JSON equality did not establish the cutting side in the actual view.
# Prove a half turn around the long axis: preserve grip/point, reverse cross-section.
# Final orientation is also inspected in real left/right client screenshots.
def rotate(vector,rotation,left):
    x,y,z=vector;rx,ry,rz=rotation
    if left:ry=-ry;rz=-rz
    a,b,c=map(math.radians,(rx,ry,rz))
    x,y=x*math.cos(c)-y*math.sin(c),x*math.sin(c)+y*math.cos(c)
    x,z=x*math.cos(b)+z*math.sin(b),-x*math.sin(b)+z*math.cos(b)
    return x,y*math.cos(a)-z*math.sin(a),y*math.sin(a)+z*math.cos(a)
knife_display=json.loads((A/'primitive_survival/models/item/knife_grip.json').read_text())['display']
for key in ['firstperson_righthand','firstperson_lefthand']:
    left=key.endswith('lefthand')
    for vector in [(1,1,0),(5/32,-5/32,0),(0,0,1),(-9/32,-9/32,0)]:
        after=rotate(vector,knife_display[key]['rotation'],left)
        rolled=(vector[1],vector[0],-vector[2])
        expected=rotate(rolled,base[key]['rotation'],left)
        assert max(abs(a-b) for a,b in zip(after,expected))<1e-9,'First-person half turn must preserve the knife length axis'
    assert knife_display[key]['translation']==base[key]['translation'] and knife_display[key]['scale']==base[key]['scale']
for name in ['atlatl_grip_loaded','atlatl_grip_empty']:
    display=json.loads((A/'primitive_survival/models/item'/f'{name}.json').read_text())['display']
    for key in ['thirdperson_righthand','thirdperson_lefthand']:
        # Spoon is left/down in PNG coordinates, so its model-space vector is (-1,-1,0).
        # Follow the actual native item attachment (-90 X / 180 Y) and 90-degree elbow.
        x,y,z=rotate((-1,-1,0),display[key]['rotation'],key.endswith('lefthand'))
        x,z=-x,-z  # Native 180 Y.
        y,z=z,-y  # Native -90 X.
        y,z=z,-y  # Elbow -90 X; model Y increases downward.
        assert y<-1.4 and max(abs(x),abs(z))<1e-9,'The spoon must be upright above the handle in the reference idle pose'
        left=key.endswith('lefthand')
        for vector,sign in [((-1,-1,0),1),((-1,1,0),1)]:
            after=rotate(vector,display[key]['rotation'],left)
            before=rotate(vector,old_grips[name][key]['rotation'],left)
            assert max(abs(a-sign*b) for a,b in zip(after,before))<1e-9,'Preserve the approved complete javelin orientation'
        x,y,z=rotate((-4,5,0),display[key]['rotation'],left)  # Scoop lip vs inner bowl.
        x,z=-x,-z;y,z=z,-y;y,z=z,-y
        assert z<0,'The scoop lip must face the avatar front (-Z), not its back'
    for key in ['firstperson_righthand','firstperson_lefthand']:
        left=key.endswith('lefthand');side=-1 if left else 1
        gx,gy=(20,19) if name.endswith('loaded') else (23,12)
        sx,sy=(4,29) if name.endswith('loaded') else (5,27)
        dx,dy,_=rotate(((sx-gx)/32,(gy-sy)/32,0),display[key]['rotation'],left)
        assert side*dx>0 and dy>0,'First-person scoop is above/outside the wrist, mirrored for the other hand'
        if name.endswith('loaded'):
            px,py,_=rotate(((28-gx)/32,(gy-3)/32,0),display[key]['rotation'],left)
            assert side*px<0 and py<0,'First-person dart point must be below and inside the wrist'
assert json.loads((A/'primitive_survival/models/item/atlatl.json').read_text())['parent']=='minecraft:item/handheld'
empty_model=json.loads((A/'primitive_survival/models/item/javelin_empty.json').read_text())
assert empty_model=={'parent':'primitive_survival:item/atlatl_grip_empty','textures':{'layer0':'primitive_survival:item/atlatl'}}
mixins=json.loads((ROOT/'src/main/resources/primitive_survival.client.mixins.json').read_text())['client']
assert 'AtlatlFirstPersonMixin' in mixins,'Javelins use the illustrated first-person wrist and throw motion'
iron_model=json.loads((A/'minecraft/items/iron_spear.json').read_text())
assert iron_model['swap_animation_scale']==1.95
assert iron_model['model']['cases'][0]['model']['model']=='primitive_survival:item/iron_spear'
assert iron_model['model']['fallback']['model']=='primitive_survival:item/iron_spear_in_hand'
for name in ['stone','obsidian','iron']:
    assert json.loads((A/'primitive_survival/models/item'/f'{name}_spear_in_hand.json').read_text())['parent']=='primitive_survival:item/spear_in_hand'
recipes=ROOT/'src/main/resources/data/primitive_survival/hand_recipes'
atlatl=json.loads((recipes/'atlatl.json').read_text());assert atlatl['tools']==[{'knife':1}] and atlatl['materials']==[{'item':'primitive_survival:thick_branch','count':1}]
kinds=['wooden','fire_hardened','stone','obsidian','iron']
for kind in kinds:
    recipe=json.loads((recipes/f'{kind}_javelin.json').read_text());materials=recipe['materials']
    assert materials[:4]==[{'item':'primitive_survival:atlatl','count':1},{'item':'primitive_survival:rope','count':1},{'item':'primitive_survival:resin','count':1},{'item':'minecraft:feather','count':4}]
    assert materials[4]['item'].endswith(kind+'_spear') and materials[4]['count']==1
    model=json.loads((A/'primitive_survival/items'/f'{kind}_javelin.json').read_text())['model']
    assert model['property']=='minecraft:has_component' and model['component']=='minecraft:charged_projectiles'
    assert model['on_false']['model']=='primitive_survival:item/javelin_empty'
    held_model=json.loads((A/'primitive_survival/models/item'/f'{kind}_javelin.json').read_text())
    assert held_model['parent']=='primitive_survival:item/atlatl_grip_loaded','Loaded javelins share the same actual handle pivot'
    with Image.open(items[kind+'_javelin']) as im:
        assert all(im.getpixel((x,36-x))[3]==0 for x in [11,13,15]),'Rear feathers/spear and atlatl must have a visible gap'
for kind in ['copper','golden','diamond','netherite']:
    assert not (recipes/f'{kind}_javelin.json').exists()
    assert all(kind+suffix not in items for suffix in ['_dart','_javelin'])
    assert all(not (A/'primitive_survival'/folder/f'{kind}{suffix}.json').exists() for folder in ['items','models/item'] for suffix in ['_dart','_javelin'])
with Image.open(items['atlatl']) as im:
    assert sum(im.getpixel((x,y))[3]>0 for y in range(3,20) for x in range(32))<=48,'Lever must remain very slim outside the spoon'
    assert all(im.getpixel((x,y))[3]==255 for x,y in [(5,26),(6,27),(7,27)]),'Spoon interior must be filled with wood'
def prior_source(name):
    path='src/client/java/dev/primitivesurvival/client/mixin/'+name+'.java'
    return subprocess.run(['git','show','43f9cea:'+path],cwd=ROOT,check=True,capture_output=True,text=True,encoding='utf-8').stdout,(ROOT/path).read_text()
before,after=prior_source('AtlatlFirstPersonMixin')
marker='// Native equip caching'
assert ''.join(before.split(marker,1)[1].split())==''.join(after.split(marker,1)[1].split()),'Preserve extracted live-stack resolution and item submission'
arm_branch=after.split('if(!avatar.isInvisible){',1)[1].split(marker,1)[0]
assert all(token not in arm_branch for token in ['windup()', 'stroke()', 'motion.', 'rotateDegrees(']),'Arm cannot rotate independently of the item during animation'
assert after.count('FirstPersonJavelinPose.wrist(')==1 and after.index('FirstPersonJavelinPose.wrist(')<after.index('if(!avatar.isInvisible){'),'Arm and item must share the anchored wrist transform'
before,after=prior_source('AtlatlAvatarMixin')
assert before==after,'Native empty-hand roll and third-person state/arm behavior must stay unchanged'
report.update(unchangedPreviousItemPNGs=76,itemTextures=76,commonBodyGridsChecked=checked_bodies,bothIronEdgesExposed=True,ironCenterRetainsOxide=True,all34BlocksUnchangedSince='0.8.11',allItemAndBlockModelJSONsUnchanged=True,liveItemResolutionSourcePreserved=True,thirdPersonSourcePreserved=True,nativeEmptyHandRollPreserved=True,sharedFirstPersonArmAndItemMotion=True,independentArmWindupRemoved=True,nativeHeldModels=len(native),modHeldModels=6,handContexts=4,uprightForwardScoopJavelinModels=5,loadedAndEmptyHandGripPivots=8,javelinFirstPersonReferenceLayout=True,standaloneAtlatlExactlyVanilla=True,separateEmptyJavelinModel=True,knifeThirdPersonGripPivots=4,knifeNativeFirstPersonPlacementScale=True,firstPersonLongAxisRollDegrees=180,firstPersonGripAndPointAxisUnchanged=True,firstPersonBevelSideReversed=True,nativeSwordFirstPersonExactlyVanilla=True,thirdPersonBareBevelBelowSpine=True,modKnives=3,nativeKnives=len(native_knives),guiGroundFixedUnchanged=True,namedJavelinRecipes=5,removedVariants=['copper','golden','diamond','netherite'],transparentGapChecked=True,slimLeverChecked=True,filledSpoonPreserved=True)
(ROOT/'reports/atlatl-art-0.8.12.json').write_text(json.dumps(report,indent=2)+'\n')
print('ATLATL_ART_OK: 110 PNGs / all model JSONs unchanged; shared arm/item motion; native empty hand and third person unchanged')
