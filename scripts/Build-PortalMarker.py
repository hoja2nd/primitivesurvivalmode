"""Direct fixed Nether portal map pin. One texel per GUI pixel."""
from pathlib import Path
import sys
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'src/main/resources/assets/primitive_survival/textures/gui/map/nether_portal.png'
ART = ROOT / 'art/pixels/portal-0.30.4'
COLORS = dict(k='#0d0717', d='#1c102e', h='#37204c', v='#511282',
              p='#8223c9', m='#ad40ef', l='#dc83ff', w='#fac7ff')
# Four texels per block, one block of obsidian around a 2 x 3 opening.
ROWS = [
    'kkkkkkkkkkkkkkkk',
    'khhdkdhhkhddkdhk',
    'khddkdddkdddkhdk',
    'kddkkkkkkkkkkddk',
    'kkkkvpmvvpmpkkkk',
    'khdkpmlllmpvkhdk',
    'kddkmlppplmpkddk',
    'kddklpvvvplpkkdk',
    'kkkklpvmlpmvkkkk',
    'kdhkmpmlwlpvkhdk',
    'khdkmpmpvppmkddk',
    'kddkpmvmmmlpkddk',
    'kkkkplpvvvmpkkkk',
    'khdkvmlpplmpkdhk',
    'kddkvpmllmpvkhdk',
    'kddkmpvvvpmpkddk',
    'kkkkkkkkkkkkkkkk',
    'kdhdkhddkdhdkhdk',
    'kdddkddkkdddkddk',
    'kkkkkkkkkkkkkkkk',
]

if __name__ == '__main__':
    assert len(ROWS) == 20 and all(len(row) == 16 for row in ROWS)
    for y,row in enumerate(ROWS):
        for x,c in enumerate(row):
            assert (c in 'kdh') == (x < 4 or x >= 12 or y < 4 or y >= 16)
    pin = Image.new('RGBA', (16,20))
    for y,row in enumerate(ROWS):
        for x,c in enumerate(row):
            pin.putpixel((x,y), (*bytes.fromhex(COLORS[c][1:]),255))
    if '--check' in sys.argv:
        assert Image.open(OUT).convert('RGBA').tobytes() == pin.tobytes()
    else:
        pin.save(OUT)
        ART.mkdir(parents=True,exist_ok=True)
        pin.resize((192,240),Image.Resampling.NEAREST).save(ART/'preview.png')
