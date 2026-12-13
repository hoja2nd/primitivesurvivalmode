"""Check slender spears, the user-marked char range, dark board shading and approved art preservation."""
from pathlib import Path
from zipfile import ZipFile
import json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
OLD=ROOT/'art/archive/pixel-0.7.8/item'
NEW=ROOT/'src/main/resources/assets/primitive_survival/textures/item'
old={p.stem for p in OLD.glob('*.png')};new={p.stem for p in NEW.glob('*.png')}
assert old==new and len(new)==64
changed={name for name in old if (OLD/f'{name}.png').read_bytes()!=(NEW/f'{name}.png').read_bytes()}
assert changed=={'bow_drill','fire_hardened_spear','wooden_spear'},changed
previous=ROOT/'dist/previous-mods/primitive-survival-0.7.8.jar'
if not previous.exists():previous=ROOT/'dist/mods/primitive-survival-0.7.8.jar'
with ZipFile(previous) as jar:
    for name in old:assert (OLD/f'{name}.png').read_bytes()==jar.read(f'assets/primitive_survival/textures/item/{name}.png'),name

with Image.open(NEW/'wooden_spear.png') as plain,Image.open(NEW/'fire_hardened_spear.png') as charred:
    assert plain.getchannel('A').tobytes()==charred.getchannel('A').tobytes(),'Two spears must have identical silhouettes'
    tip=[]
    for y in range(32):
        for x in range(32):
            color=plain.getpixel((x,y))
            if color[3]:assert 30<=x+y<=34,'Shaft exceeds the restored narrow profile'
            if color!=charred.getpixel((x,y)):
                assert x-y>=12 and charred.getpixel((x,y))[3]==255,'Charring extends below the marked boundary'
                assert max(charred.getpixel((x,y))[:3])<=75,'Charred point must remain charcoal black'
                tip.append((x,y))
            if color[3] and x-y>=12:assert color!=charred.getpixel((x,y)),'Part of the marked point remains unburned'
    assert tip
    assert plain.getpixel((30,1))[3]==255,'Missing sharp terminal point'
    body=sum(plain.getpixel((x,y))[3]>0 for y in range(32) for x in range(32) if x-y<=8)
with Image.open(OLD/'wooden_spear.png') as previous_plain:
    previous_body=sum(previous_plain.getpixel((x,y))[3]>0 for y in range(32) for x in range(32) if x-y<=8)
assert body<previous_body,'Spear body was not made thinner'

with Image.open(OLD/'bow_drill.png') as before,Image.open(NEW/'bow_drill.png') as after:
    assert before.getchannel('A').tobytes()==after.getchannel('A').tobytes(),'Shading must not change bow-drill shape'
    bow_diff=[]
    for y in range(32):
        for x in range(32):
            if before.getpixel((x,y))!=after.getpixel((x,y)):
                assert 2<=x<=29 and 24<=y<=29,'Stone, bow, spindle or cord changed'
                assert all(a<=b for a,b in zip(after.getpixel((x,y))[:3],before.getpixel((x,y))[:3])),'Board gained a brighter highlight'
                bow_diff.append((x,y))
    assert bow_diff

assets=ROOT/'src/main/resources/assets'
for namespace,name in [('minecraft','wooden_spear'),('primitive_survival','fire_hardened_spear')]:
    model=json.loads((assets/namespace/f'items/{name}.json').read_text())['model']
    assert model['property']=='minecraft:display_context'
    assert model['cases'][0]['model']['model']==f'primitive_survival:item/{name}'
    assert model['fallback']['model']==f'primitive_survival:item/{name}_in_hand'
    held=json.loads((assets/'primitive_survival'/f'models/item/{name}_in_hand.json').read_text())
    assert held['parent']=='primitive_survival:item/spear_in_hand'

report=dict(version='0.7.9',changed=sorted(changed),unchangedApprovedItems=61,burnedPointPixels=len(tip),charBoundary='x-y>=12',sameSpearAlpha=True,previousBodyPixels=previous_body,bodyPixels=body,bowBoardDarkerPixels=len(bow_diff),bowAlphaUnchanged=True,upperStoneUnchanged=True,sharedHandTransforms=True)
(ROOT/'reports/spear-art-0.7.9.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print(f'SPEAR_ART_OK: 61 approved icons untouched; body {previous_body}->{body} pixels; {len(tip)} point pixels charred above the marked boundary; {len(bow_diff)} board pixels darkened, stone unchanged')
