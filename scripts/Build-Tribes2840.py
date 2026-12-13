"""Reproducible final64px entities and read-only pixel/palette validation."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,sys
from pixel_art.tribes_2840 import pale_atlas,neanderthal_atlas,detail_masks
ROOT=Path(__file__).resolve().parents[1];CHECK='--check' in sys.argv
assets=ROOT/'src/main/resources/assets/primitive_survival/textures/entity'
images={'pale_tribesman_green':pale_atlas(),'pale_tribesman_blue':pale_atlas(True),'neanderthal':neanderthal_atlas()}
images.update(detail_masks())
manifest={}
for name,im in images.items():
    p=(assets.parent/'appearance' if name.startswith('tribal_') else assets)/(name+'.png');colors=sorted(set(im.get_flattened_data()));assert im.size==(64,64) and len(colors)<=24 and {c[3] for c in colors}<={0,255}
    if CHECK:assert Image.open(p).convert('RGBA').tobytes()==im.tobytes(),p
    else:im.save(p)
    manifest[name]={'size':[64,64],'palette':[list(c) for c in colors],'rows':[' '.join(''.join(f'{n:02x}' for n in im.getpixel((x,y))) for x in range(64)) for y in range(64)]}
p=ROOT/'art/pixels/tribes-0.28.40.json';raw=(json.dumps(manifest,indent=2)+'\n').encode()
if CHECK:assert p.read_bytes()==raw
else:
    p.write_bytes(raw);preview=Image.new('RGBA',(1280,290),'#3e3e3e');d=ImageDraw.Draw(preview)
    for i,(name,im) in enumerate(images.items()):preview.paste(im.resize((256,256),Image.Resampling.NEAREST),(i*256,22));d.text((i*256+5,5),name,fill='white')
    preview.save(ROOT/'art/previews/tribes-0.28.40.png')
print('TRIBES2840_ART_OK: three64px UV atlases and two native64px detail masks, exact pixels, binary alpha and <=24 colors each')
