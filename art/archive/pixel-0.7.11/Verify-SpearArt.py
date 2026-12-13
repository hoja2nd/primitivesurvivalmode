"""Check the user's annotated cord shape and five spear-pixel edits against release 0.7.10."""
from pathlib import Path
from zipfile import ZipFile
import json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
OLD=ROOT/'art/archive/pixel-0.7.10/item'
NEW=ROOT/'src/main/resources/assets/primitive_survival/textures/item'
old={p.stem for p in OLD.glob('*.png')};new={p.stem for p in NEW.glob('*.png')}
assert old==new and len(new)==64
changed={name for name in old if (OLD/f'{name}.png').read_bytes()!=(NEW/f'{name}.png').read_bytes()}
assert changed=={'obsidian_axe','fire_hardened_spear','wooden_spear'},changed
previous=ROOT/'dist/previous-mods/primitive-survival-0.7.10.jar'
if not previous.exists():previous=ROOT/'dist/mods/primitive-survival-0.7.10.jar'
with ZipFile(previous) as jar:
    for name in old:assert (OLD/f'{name}.png').read_bytes()==jar.read(f'assets/primitive_survival/textures/item/{name}.png'),name

with Image.open(NEW/'wooden_spear.png') as plain,Image.open(NEW/'fire_hardened_spear.png') as charred:
    assert plain.getchannel('A').tobytes()==charred.getchannel('A').tobytes(),'Two spears must have identical silhouettes'
    tip=[]
    for y in range(32):
        for x in range(32):
            color=plain.getpixel((x,y))
            if color[3]:assert 31<=x+y<=33,'Shaft exceeds the extra-slender profile'
            if color!=charred.getpixel((x,y)):
                assert x-y>=12 and charred.getpixel((x,y))[3]==255,'Charring extends below the marked boundary'
                assert max(charred.getpixel((x,y))[:3])<=29,'Charred point must be near black'
                tip.append((x,y))
            if color[3] and x-y>=12:assert color!=charred.getpixel((x,y)),'Part of the marked point remains unburned'
    assert tip
    assert plain.getpixel((30,1))==(149,111,72,255),'Ordinary spear tip must use the existing wood shade'
    body=sum(plain.getpixel((x,y))[3]>0 for y in range(32) for x in range(32) if x-y<=8)
    # Lit and shaded edges must coexist across the shaft, as on the obsidian haft.
    contrasts=[]
    for x,y in [(6,25),(8,23),(10,21),(14,17),(18,13)]:
        lit=plain.getpixel((x,y));shade=plain.getpixel((x+1,y+1))
        assert lit[3]==shade[3]==255 and min(a-b for a,b in zip(lit[:3],shade[:3]))>=40,'Weak shaft-edge contrast'
        contrasts.append(min(a-b for a,b in zip(lit[:3],shade[:3])))
with Image.open(OLD/'wooden_spear.png') as previous_plain:
    previous_body=sum(previous_plain.getpixel((x,y))[3]>0 for y in range(32) for x in range(32) if x-y<=8)
assert body==previous_body==54,'Approved shaft shape was changed'

filled={(29,3),(28,5)}
pixel_changes={}
for name in ['wooden_spear','fire_hardened_spear']:
    with Image.open(OLD/f'{name}.png') as before,Image.open(NEW/f'{name}.png') as after:
        edited={(x,y) for y in range(32) for x in range(32) if before.getpixel((x,y))!=after.getpixel((x,y))}
        assert edited==filled|({(30,1)} if name=='wooden_spear' else set()),f'{name}: unrequested pixel edits'
        for point in filled:
            assert before.getpixel(point)==(0,0,0,0),'Marked cell was not empty'
            assert after.getpixel(point)==((149,111,72,255) if name=='wooden_spear' else (15,16,18,255)),'Filled cell has the wrong material shade'
        pixel_changes[name]=len(edited)

cord={tuple(bytes.fromhex(c))+(255,) for c in ['392e22','665237','91794f','b9a071','d8c395']}
def rope_pixels(im):return {(x,y):im.getpixel((x,y)) for y in range(32) for x in range(32) if im.getpixel((x,y)) in cord}
for name in ['obsidian_axe']:
    before=Image.open(OLD/f'{name}.png').convert('RGBA');after=Image.open(NEW/f'{name}.png').convert('RGBA')
    old_rope=rope_pixels(before);new_rope=rope_pixels(after)
    assert all(11<=x<=24 and 2<=y<=15 for x,y in new_rope),'Axe binding leaves the marked footprint'
    for point in [(15,2),(18,15),(12,10),(23,4),(16,8)]:assert point in new_rope,'Missing upright/diagonal strand or crossing'
    for y in range(32):
        for x in range(32):
            if (x,y) not in old_rope and (x,y) not in new_rope:
                assert before.getpixel((x,y))==after.getpixel((x,y)),f'{name}: unrelated head/wood pixel changed'

assets=ROOT/'src/main/resources/assets'
for namespace,name in [('minecraft','wooden_spear'),('primitive_survival','fire_hardened_spear')]:
    model=json.loads((assets/namespace/f'items/{name}.json').read_text())['model']
    assert model['property']=='minecraft:display_context'
    assert model['cases'][0]['model']['model']==f'primitive_survival:item/{name}'
    assert model['fallback']['model']==f'primitive_survival:item/{name}_in_hand'
    held=json.loads((assets/'primitive_survival'/f'models/item/{name}_in_hand.json').read_text())
    assert held['parent']=='primitive_survival:item/spear_in_hand'

report=dict(version='0.7.11',changed=sorted(changed),unchangedApprovedItems=61,burnedPointPixels=len(tip),charBoundary='x-y>=12',maxCharChannel=29,sameSpearAlpha=True,bodyPixels=body,minWoodEdgeContrast=min(contrasts),filledCells=sorted(filled),changedSpearPixels=pixel_changes,woodenTip=[30,1],woodenTipColor='#956f48',obsidianSpearUnchanged=True,axeBinding='long upright crossed by shallow diagonal',unrelatedHeadAndHaftPixelsUnchanged=True,sharedHandTransforms=True)
(ROOT/'reports/spear-art-0.7.11.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print('SPEAR_ART_OK: 61 approved icons untouched; exactly 3 ordinary / 2 charred spear pixels edited; marked cells filled; wood-colored ordinary tip; reference-oriented axe binding; other head/haft pixels unchanged')
