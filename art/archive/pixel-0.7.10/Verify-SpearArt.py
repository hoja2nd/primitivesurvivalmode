"""Check four revised sprites against the released 0.7.9 PNGs and keep all other art frozen."""
from pathlib import Path
from zipfile import ZipFile
import json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
OLD=ROOT/'art/archive/pixel-0.7.9/item'
NEW=ROOT/'src/main/resources/assets/primitive_survival/textures/item'
old={p.stem for p in OLD.glob('*.png')};new={p.stem for p in NEW.glob('*.png')}
assert old==new and len(new)==64
changed={name for name in old if (OLD/f'{name}.png').read_bytes()!=(NEW/f'{name}.png').read_bytes()}
assert changed=={'obsidian_axe','obsidian_spear','fire_hardened_spear','wooden_spear'},changed
previous=ROOT/'dist/previous-mods/primitive-survival-0.7.9.jar'
if not previous.exists():previous=ROOT/'dist/mods/primitive-survival-0.7.9.jar'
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
    assert plain.getpixel((30,1))[3]==255,'Missing sharp terminal point'
    body=sum(plain.getpixel((x,y))[3]>0 for y in range(32) for x in range(32) if x-y<=8)
    # Lit and shaded edges must coexist across the shaft, as on the obsidian haft.
    contrasts=[]
    for x,y in [(6,25),(8,23),(10,21),(14,17),(18,13)]:
        lit=plain.getpixel((x,y));shade=plain.getpixel((x+1,y+1))
        assert lit[3]==shade[3]==255 and min(a-b for a,b in zip(lit[:3],shade[:3]))>=40,'Weak shaft-edge contrast'
        contrasts.append(min(a-b for a,b in zip(lit[:3],shade[:3])))
with Image.open(OLD/'wooden_spear.png') as previous_plain:
    previous_body=sum(previous_plain.getpixel((x,y))[3]>0 for y in range(32) for x in range(32) if x-y<=8)
assert body<previous_body,'Spear body was not made thinner'

with Image.open(OLD/'fire_hardened_spear.png') as before,Image.open(NEW/'fire_hardened_spear.png') as after:
    for x,y in tip:
        assert before.getpixel((x,y))[3]==255
        assert all(a<b for a,b in zip(after.getpixel((x,y))[:3],before.getpixel((x,y))[:3])),'Charred tip did not become darker'

cord={tuple(bytes.fromhex(c))+(255,) for c in ['392e22','665237','91794f','b9a071','d8c395']}
def rope_pixels(im):return {(x,y):im.getpixel((x,y)) for y in range(32) for x in range(32) if im.getpixel((x,y)) in cord}
for name in ['obsidian_spear','obsidian_axe']:
    before=Image.open(OLD/f'{name}.png').convert('RGBA');after=Image.open(NEW/f'{name}.png').convert('RGBA')
    old_rope=rope_pixels(before);new_rope=rope_pixels(after)
    if name=='obsidian_spear':
        assert new_rope=={(x-2,y):color for (x,y),color in old_rope.items()},'Spear knot must be translated only, with its pattern and palette unchanged'
    else:
        assert all(13<=x<=21 and 5<=y<=14 for x,y in new_rope),'Axe binding leaves the head/haft joint'
        for point in [(14,7),(20,13),(19,6),(14,13),(17,10)]:assert point in new_rope,'Missing X strand or crossing'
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

report=dict(version='0.7.10',changed=sorted(changed),unchangedApprovedItems=60,burnedPointPixels=len(tip),charBoundary='x-y>=12',maxCharChannel=29,sameSpearAlpha=True,previousBodyPixels=previous_body,bodyPixels=body,minWoodEdgeContrast=min(contrasts),obsidianSpearKnotTranslation=[-2,0],sameSpearKnotPattern=True,axeCrossLashing=True,unrelatedHeadAndHaftPixelsUnchanged=True,sharedHandTransforms=True)
(ROOT/'reports/spear-art-0.7.10.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print(f'SPEAR_ART_OK: 60 approved icons untouched; body {previous_body}->{body} pixels; {len(tip)} near-black tip pixels; spear knot translated only; axe X binding; other head/haft pixels unchanged')
