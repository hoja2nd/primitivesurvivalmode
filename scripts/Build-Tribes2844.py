"""Reproduce the current 64px atlases and verify only authored cheek texels changed."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,sys
from pixel_art.tribes_2844 import neanderthal_atlas,pale_atlas,detail_masks,cheek_pixels
ROOT=Path(__file__).resolve().parents[1];CHECK='--check' in sys.argv
textures=ROOT/'src/main/resources/assets/primitive_survival/textures'
old=Image.open(ROOT/'art/archive/neanderthal-0.28.43/neanderthal.png').convert('RGBA');new=neanderthal_atlas()
allowed=set(cheek_pixels());changed={p for y in range(64) for x in range(64) if (p:=(x,y)) and old.getpixel(p)!=new.getpixel(p)}
assert changed<=allowed and new.getchannel('A').tobytes()==old.getchannel('A').tobytes()
assert new.size==(64,64) and len(set(new.get_flattened_data()))<=24 and {p[3] for p in new.get_flattened_data()}<={0,255}
assert all(old.getpixel(p)==new.getpixel(p) for p in [(10,12),(11,12),(14,12),(15,12)])
for blue in [False,True]:
    name='pale_tribesman_'+('blue' if blue else 'green');assert Image.open(textures/'entity'/(name+'.png')).convert('RGBA').tobytes()==pale_atlas(blue).tobytes()
for name,im in detail_masks().items():assert Image.open(textures/'appearance'/(name+'.png')).convert('RGBA').tobytes()==im.tobytes()
target=textures/'entity/neanderthal.png'
if CHECK:assert Image.open(target).convert('RGBA').tobytes()==new.tobytes()
else:
    new.save(target);preview=Image.new('RGBA',(768,286),'#3e3e3e');d=ImageDraw.Draw(preview)
    for i,(label,im) in enumerate([('0.28.43',old),('0.28.44',new),('pale reference',pale_atlas())]):
        preview.paste(im.resize((256,256),Image.Resampling.NEAREST),(i*256,26));d.text((i*256+5,7),label,fill='white')
    preview.save(ROOT/'art/previews/tribes-0.28.44.png')
manifest={'allowed':sorted(allowed),'changed':sorted(changed),'palette':[list(p) for p in sorted(set(new.get_flattened_data()))],'rows':[' '.join(bytes(new.getpixel((x,y))).hex() for x in range(64)) for y in range(64)]}
raw=(json.dumps(manifest,indent=2)+'\n').encode();path=ROOT/'art/pixels/tribes-0.28.44.json'
if CHECK:assert path.read_bytes()==raw
else:path.write_bytes(raw)
print('TRIBES2844_ART_OK changed='+str(len(changed))+' only cheeks; native64px; pale and inward eyes preserved')
