"""Check authored atlatl resources, held-only reversal and preserved approved PNG bytes."""
from pathlib import Path
from zipfile import ZipFile
import json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets'
OLD=ROOT/'art/archive/pixel-0.7.11'
report={}
old_items={p.stem:p for p in (OLD/'item').glob('*.png')}
items={p.stem:p for p in (A/'primitive_survival/textures/item').glob('*.png')}
assert len(old_items)==64 and len(items)==75
wrap_edits={'stone_spear','obsidian_spear'}
assert all(p.read_bytes()==items[name].read_bytes() for name,p in old_items.items() if name not in wrap_edits),'An unrelated approved item PNG changed'
previous=ROOT/'art/archive/pixel-0.8.1'
changed={name for name in items if items[name].read_bytes()!=(previous/'item'/f'{name}.png').read_bytes()}
expected=wrap_edits|{'atlatl'}|{kind+suffix for kind in ['wooden','fire_hardened','stone','obsidian','iron'] for suffix in ['_javelin','_dart']}
assert changed==expected,('Unexpected item edits',changed^expected)
for name,x in [('stone_spear',22),('obsidian_spear',20)]:
    with Image.open(items[name]) as im,Image.open(previous/'item'/f'{name}.png') as old:
        from PIL import ImageDraw
        mask=Image.new('1',(32,32));draw=ImageDraw.Draw(mask)
        for dx,dy in [(-1,1),(-3,4)]:
            draw.line([(x+dx-2,11+dy-1),(x+dx+2,11+dy+2)],fill=1,width=2)
            draw.line([(x+dx-2,11+dy-1),(x+dx+1,11+dy+1)],fill=1)
            draw.point((x+dx-1,11+dy-1),fill=1)
        draw.line([(x-1,12),(x-5,19)],fill=1);draw.point((x-5,20),fill=1)
        assert all(mask.getpixel((a,b)) for b in range(32) for a in range(32) if im.getpixel((a,b))!=old.getpixel((a,b))),'Spear head/haft changed outside removed lower wraps'
        assert all(im.getpixel((a,b))==old.getpixel((a,b)) for a,b in [(x-1,8),(x,9),(x+1,10)]),'Upper wrap changed'
old_blocks={p.stem:p for p in (OLD/'block').glob('*.png')}
blocks={p.stem:p for p in (A/'primitive_survival/textures/block').glob('*.png')}
assert old_blocks.keys()==blocks.keys() and len(blocks)==34
assert {name for name in blocks if blocks[name].read_bytes()!=old_blocks[name].read_bytes()}=={'large_hearth_front','large_hearth_front_on'}
assert all(blocks[name].read_bytes()==(ROOT/'art/archive/pixel-0.8.0/block'/f'{name}.png').read_bytes() for name in blocks),'Previously verified block artwork changed during the atlatl redesign'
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
        assert new.pop('parent')=='primitive_survival:item/handheld_edge_down';old.pop('parent');assert old==new
for name in ['stone_axe','obsidian_axe','iron_axe','stone_knife','obsidian_knife','iron_knife']:
    assert json.loads((A/'primitive_survival/models/item'/f'{name}.json').read_text())['parent']=='primitive_survival:item/handheld_edge_down'
recipes=ROOT/'src/main/resources/data/primitive_survival/hand_recipes'
atlatl=json.loads((recipes/'atlatl.json').read_text());assert atlatl['tools']==[{'knife':1}] and atlatl['materials']==[{'item':'primitive_survival:thick_branch','count':1}]
kinds=['wooden','fire_hardened','stone','obsidian','iron']
for kind in kinds:
    recipe=json.loads((recipes/f'{kind}_javelin.json').read_text());materials=recipe['materials']
    assert materials[:4]==[{'item':'primitive_survival:atlatl','count':1},{'item':'primitive_survival:rope','count':1},{'item':'primitive_survival:resin','count':1},{'item':'minecraft:feather','count':4}]
    assert materials[4]['item'].endswith(kind+'_spear') and materials[4]['count']==1
    model=json.loads((A/'primitive_survival/items'/f'{kind}_javelin.json').read_text())['model']
    assert model['property']=='minecraft:has_component' and model['component']=='minecraft:charged_projectiles'
    assert model['on_false']['model']=='primitive_survival:item/atlatl'
    with Image.open(items[kind+'_javelin']) as im:
        assert all(im.getpixel((x,36-x))[3]==0 for x in [11,13,15]),'Rear feathers/spear and atlatl must have a visible gap'
for kind in ['copper','golden','diamond','netherite']:
    assert not (recipes/f'{kind}_javelin.json').exists()
    assert all(kind+suffix not in items for suffix in ['_dart','_javelin'])
    assert all(not (A/'primitive_survival'/folder/f'{kind}{suffix}.json').exists() for folder in ['items','models/item'] for suffix in ['_dart','_javelin'])
with Image.open(items['atlatl']) as im:
    assert sum(im.getpixel((x,y))[3]>0 for y in range(3,20) for x in range(32))<=48,'Lever must remain very slim outside the spoon'
    assert all(im.getpixel((x,y))[3]==0 for x,y in [(5,26),(6,27),(7,27)]),'Curved spoon must retain an open center'
report.update(approvedItemPNGsUnchanged=62,itemTextures=75,redesignedTextures=13,removedLowerWraps=2,all34BlocksUnchangedSince='0.8.1',nativeHeldModels=len(native),modHeldModels=6,handContexts=4,namedJavelinRecipes=5,removedVariants=['copper','golden','diamond','netherite'],transparentGapChecked=True,slimLeverChecked=True,openSpoonChecked=True)
(ROOT/'reports/atlatl-art-0.8.2.json').write_text(json.dumps(report,indent=2)+'\n')
print('ATLATL_ART_OK: 62 unrelated approved icons / all 34 blocks unchanged; 13 requested assets; lower wraps removed; five named recipes; slim curved lever and visible gap')
