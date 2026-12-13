"""Exact user-authored iris coordinates only; existing wolf coat PNGs stay untouched."""
from pathlib import Path
import sys
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
base=ROOT/'src/main/resources/assets'
for baby in (False,True):
    source=base/('minecraft/textures/entity/wolf/wolf_angry_baby.png' if baby else 'minecraft/textures/entity/wolf/wolf_angry.png')
    with Image.open(source) as original:
        original=original.convert('RGBA');mask=Image.new('RGBA',original.size)
        for xy in ([(6,19),(9,19)] if baby else [(4,6),(9,6)]):
            assert original.getpixel(xy)==(227,221,26,255)
            mask.putpixel(xy,original.getpixel(xy))
    target=base/('primitive_survival/textures/entity/wolf_eyes'+('_baby' if baby else '')+'.png')
    if '--check' in sys.argv:
        with Image.open(target) as actual:assert actual.convert('RGBA').tobytes()==mask.tobytes()
    else:mask.save(target)
print('WOLF_EYES_OK two original iris texels per adult/baby; transparent elsewhere; all coats unchanged')
