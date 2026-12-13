"""Check straight wooden spears, terminal-only charring, subtle bow-drill changes and approved art preservation."""
from pathlib import Path
from zipfile import ZipFile
import json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
OLD=ROOT/'art/archive/pixel-0.7.7/item'
NEW=ROOT/'src/main/resources/assets/primitive_survival/textures/item'
old={p.stem for p in OLD.glob('*.png')};new={p.stem for p in NEW.glob('*.png')}
assert len(old)==63 and new-old=={'wooden_spear'} and not old-new
changed={name for name in old if (OLD/f'{name}.png').read_bytes()!=(NEW/f'{name}.png').read_bytes()}
assert changed=={'bow_drill','fire_hardened_spear'},changed
previous=ROOT/'dist/previous-mods/primitive-survival-0.7.7.jar'
if not previous.exists():previous=ROOT/'dist/mods/primitive-survival-0.7.7.jar'
with ZipFile(previous) as jar:
    for name in old:assert (OLD/f'{name}.png').read_bytes()==jar.read(f'assets/primitive_survival/textures/item/{name}.png'),name

with Image.open(NEW/'wooden_spear.png') as plain,Image.open(NEW/'fire_hardened_spear.png') as charred:
    assert plain.getchannel('A').tobytes()==charred.getchannel('A').tobytes(),'Two spears must have identical silhouettes'
    tip=[]
    for y in range(32):
        for x in range(32):
            color=plain.getpixel((x,y))
            if color[3]:assert 29<=x+y<=35,'Side barb or bulge beyond straight shaft'
            if color!=charred.getpixel((x,y)):
                assert x-y>=22 and charred.getpixel((x,y))[3]==255,'Only the existing terminal point may change'
                assert max(charred.getpixel((x,y))[:3])<=75,'Charred point must remain charcoal black'
                tip.append((x,y))
    occupied=sum(plain.getpixel((x,y))[3]>0 for y in range(32) for x in range(32))
    assert 0<len(tip)<occupied/4,'Only a small terminal area should be charred'
    assert plain.getpixel((30,1))[3]==255,'Missing sharp terminal point'

with Image.open(OLD/'bow_drill.png') as before,Image.open(NEW/'bow_drill.png') as after:
    assert before.getchannel('A').tobytes()==after.getchannel('A').tobytes(),'Shading must not change bow-drill shape'
    bow_diff=[]
    for y in range(32):
        for x in range(32):
            if before.getpixel((x,y))!=after.getpixel((x,y)):
                assert (2<=x<=29 and 24<=y<=29) or (12<=x<=20 and 2<=y<=9),'Bow, spindle or cord changed'
                bow_diff.append((x,y))
    assert 0<len(bow_diff)<=70,'Bow-drill change must remain a small shading adjustment'

assets=ROOT/'src/main/resources/assets'
for namespace,name in [('minecraft','wooden_spear'),('primitive_survival','fire_hardened_spear')]:
    model=json.loads((assets/namespace/f'items/{name}.json').read_text())['model']
    assert model['property']=='minecraft:display_context'
    assert model['cases'][0]['model']['model']==f'primitive_survival:item/{name}'
    assert model['fallback']['model']==f'primitive_survival:item/{name}_in_hand'
    held=json.loads((assets/'primitive_survival'/f'models/item/{name}_in_hand.json').read_text())
    assert held['parent']=='primitive_survival:item/spear_in_hand'

report=dict(version='0.7.8',changed=sorted(changed),newItems=['wooden_spear'],unchangedApprovedItems=61,burnedTipPixels=len(tip),sameSpearAlpha=True,straightShaft=True,bowShadingPixels=len(bow_diff),bowAlphaUnchanged=True,sharedHandTransforms=True)
(ROOT/'reports/spear-art-0.7.8.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print(f'SPEAR_ART_OK: 61 approved icons untouched; two matching straight spears; {len(tip)} terminal pixels charred; {len(bow_diff)} bow-drill shading pixels only')
