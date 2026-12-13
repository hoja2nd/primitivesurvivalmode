"""Verify the 0.7.7 art-only correction against preserved 0.7.6 and its pixel contracts."""
from pathlib import Path
from zipfile import ZipFile
import json
from PIL import Image
from pixel_art.realistic_items import plain_wooden_spear, special, torch, WOOD

ROOT=Path(__file__).resolve().parents[1]
OLD=ROOT/'art/archive/pixel-0.7.6/item'
NEW=ROOT/'src/main/resources/assets/primitive_survival/textures/item'
# Run this historical check with the preserved 0.7.7 designs once later art is added.
archive=ROOT/'art/archive/pixel-0.7.7'
if archive.is_dir():
    import importlib.util
    module_spec=importlib.util.spec_from_file_location('historical_items_077',archive/'realistic_items.py')
    historical=importlib.util.module_from_spec(module_spec);module_spec.loader.exec_module(historical)
    plain_wooden_spear,special,torch,WOOD=historical.plain_wooden_spear,historical.special,historical.torch,historical.WOOD
    NEW=archive/'item'
expected={'bow_drill','fire_hardened_spear','iron_pickaxe','iron_pickaxe_head','sand_separator','torch','placer_gold','obsidian_pebble','obsidian_flake','obsidian_knife','obsidian_axe','obsidian_spear'}
old={p.stem for p in OLD.glob('*.png')};new={p.stem for p in NEW.glob('*.png')}
assert old==new and len(new)==63
changed={name for name in new if (NEW/f'{name}.png').read_bytes()!=(OLD/f'{name}.png').read_bytes()}
assert changed==expected,changed^expected
with ZipFile(ROOT/'dist/previous-mods/primitive-survival-0.7.6.jar' if (ROOT/'dist/previous-mods/primitive-survival-0.7.6.jar').exists() else ROOT/'dist/mods/primitive-survival-0.7.6.jar') as jar:
    for name in old:
        assert (OLD/f'{name}.png').read_bytes()==jar.read(f'assets/primitive_survival/textures/item/{name}.png'),f'Archived baseline differs: {name}'

base=plain_wooden_spear().im;burned=plain_wooden_spear(True).im
diff=[]
for y in range(32):
    for x in range(32):
        assert base.getpixel((x,y))[3]==burned.getpixel((x,y))[3], 'Burning adds a protruding pixel'
        if base.getpixel((x,y))!=burned.getpixel((x,y)):
            assert x-y>=20,'Burning extends beyond the terminal point'
            diff.append((x,y))
assert len(diff)>=12
assert special('bow_drill').im.getpixel((16,18))==tuple(bytes.fromhex(WOOD[4][1:]))+(255,), 'Bow covers the foreground spindle'
with Image.open(NEW/'iron_sand.png') as iron,Image.open(NEW/'placer_gold.png') as gold:
    assert iron.getchannel('A').tobytes()==gold.getchannel('A').tobytes(),'Placer gold must share the powder mound silhouette'
with Image.open(NEW/'unlit_torch.png') as actual:
    assert actual.tobytes()==torch(False).im.tobytes(), 'Unlit torch changed'
with Image.open(NEW/'torch.png') as lit:
    # Below the upper flame, restore every pixel of the original wooden body/bundle.
    for y in range(13,32):
        for x in range(32):assert lit.getpixel((x,y))==torch(False).im.getpixel((x,y)), 'Flame/body protrudes below the intended top end'

report=dict(version='0.7.7',changed=sorted(changed),unchangedItems=51,burnedTipPixels=len(diff),burnedAlphaUnchanged=True,bowBehindSpindle=True,powderSilhouettesMatch=True,unlitTorchUnchanged=True,torchBodyRestoredBelowFlame=True)
(ROOT/'reports/art-corrections-0.7.7.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print(f'ART_CORRECTIONS_OK: 12 revised / 51 untouched item PNGs; {len(diff)} terminal spear pixels blackened without alpha changes; bow layering, powder shapes and torch body verified')
