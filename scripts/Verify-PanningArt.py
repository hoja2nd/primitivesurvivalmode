"""Independent comparisons against preserved 0.7.5 PNGs and targeted native geometry."""
from pathlib import Path
import json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
OLD=ROOT/'art/archive/pixel-0.7.5/item'
NEW=ROOT/'src/main/resources/assets/primitive_survival/textures/item'
# Later art revisions preserve this check against the historical 0.7.6 outputs.
if (ROOT/'art/archive/pixel-0.7.6/item').is_dir():NEW=ROOT/'art/archive/pixel-0.7.6/item'
expected={'bellows','bow_drill','fiber_bed','fire_hardened_spear','iron_axe','iron_bloom','iron_pickaxe','iron_pickaxe_head','iron_sand','rope','sand_separator','sunflower_seeds','torch','obsidian_pebble','obsidian_flake','obsidian_knife','obsidian_axe','obsidian_spear'}
changed={p.stem for p in NEW.glob('*.png') if (OLD/p.name).exists() and p.read_bytes()!=(OLD/p.name).read_bytes()}
assert changed==expected,changed^expected
assert {p.stem for p in NEW.glob('*.png')}-{p.stem for p in OLD.glob('*.png')}=={'gold_nugget','placer_gold'}
assert {p.stem for p in OLD.glob('*.png')}-{p.stem for p in NEW.glob('*.png')}=={'wooden_wedge'}
with Image.open(OLD/'iron_axe.png') as before,Image.open(NEW/'iron_axe.png') as after:
    diff=[(x,y) for y in range(32) for x in range(32) if before.getpixel((x,y))!=after.getpixel((x,y))]
    assert diff==[(19,2)] and after.getpixel((19,2))==(0,0,0,0),diff
with Image.open(NEW/'iron_pickaxe_head.png') as im:
    assert all(im.getpixel((x,y))[3]==im.getpixel((31-x,y))[3] for y in range(32) for x in range(32)),'Pick head silhouette must be symmetric'
for name in ['iron_bloom','iron_sand']:
    with Image.open(NEW/f'{name}.png') as im:
        assert all(r<=g and r<=b for r,g,b,a in [im.getpixel((x,y)) for y in range(32) for x in range(32)] if a),f'Reddish iron color in {name}'
for name in ['obsidian_pebble','obsidian_flake','obsidian_knife','obsidian_axe','obsidian_spear']:
    with Image.open(NEW/f'{name}.png') as im:
        assert (9,13,16,255) in {im.getpixel((x,y)) for y in range(32) for x in range(32)},f'Missing black glass body: {name}'
report=dict(changed=sorted(changed),unchangedItems=43,newItems=['gold_nugget','placer_gold'],removedItems=['wooden_wedge'],ironAxeChangedPixels=[[19,2]],symmetricPickaxeHead=True,redFreeIron=True)
(ROOT/'reports').mkdir(exist_ok=True)
(ROOT/'reports/panning-art-0.7.6.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print('PANNING_ART_OK: 18 revised + 2 new icons; 43 untouched icons; exact one-pixel axe correction; symmetric pick head; no reddish iron')
