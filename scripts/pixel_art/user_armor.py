"""Exact user-painted armor texels; only the metal palette changes between sets."""
from pathlib import Path
import base64, hashlib, json
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / 'art/blockbench/user-armor-0.15.6'

def apply_user_pixels(previous, metal, palettes):
    contract = json.loads((SOURCE / 'pixels.json').read_text(encoding='utf-8'))
    raw = (SOURCE / 'iron_armor.bbmodel').read_bytes()
    assert hashlib.sha256(raw).hexdigest() == contract['projectSHA256']
    model = json.loads(raw)
    baseline = json.loads((ROOT / 'art/blockbench/armor-0.15.5/iron_armor.bbmodel').read_text(encoding='utf-8'))
    for key in ('elements', 'groups', 'outliner', 'resolution'):
        assert model[key] == baseline[key], ('Unrequested armor geometry change', key)
    png = (SOURCE / 'iron_armor.png').read_bytes()
    assert base64.b64decode(model['textures'][0]['source'].split(',', 1)[1]) == png
    assert hashlib.sha256(png).hexdigest() == contract['textureSHA256']
    image = Image.open(SOURCE / 'iron_armor.png').convert('RGBA')
    assert image.size == previous.size == (64, 32)
    iron = [tuple(bytes.fromhex(c[1:] + 'ff')) for c in palettes['iron']]
    palette = [tuple(bytes.fromhex(c[1:] + 'ff')) for c in palettes[metal]]
    assert contract['ironPalette'] == palettes['iron']
    def color(tone, colors):
        return (0, 0, 0, 0) if tone == '.' else colors[int(tone)]
    for x, y, before, after in contract['edits']:
        assert previous.getpixel((x, y)) == color(before, palette), ('Armor baseline changed', metal, x, y)
        previous.putpixel((x, y), color(after, palette))
    # Compare every texel, not merely edited coordinates: no marks may be lost,
    # generated, shifted, smoothed or filled in when changing the metal color.
    for y, row in enumerate(contract['toneGrid']):
        assert len(row) == 64
        for x, tone in enumerate(row):
            assert image.getpixel((x, y)) == color(tone, iron)
            assert previous.getpixel((x, y)) == color(tone, palette)
    assert len(contract['toneGrid']) == 32
    return previous
