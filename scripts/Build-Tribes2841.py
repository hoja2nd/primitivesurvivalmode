"""Reproducible final64px entities and read-only pixel/palette validation."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,sys
from pixel_art.tribes_2841 import pale_atlas,neanderthal_atlas,detail_masks
ROOT=Path(__file__).resolve().parents[1];CHECK='--check' in sys.argv
assets=ROOT/'src/main/resources/assets/primitive_survival/textures/entity'
images={'pale_tribesman_green':pale_atlas(),'pale_tribesman_blue':pale_atlas(True),'neanderthal':neanderthal_atlas()}
images.update(detail_masks())
manifest={}
for name,im in images.items():
    p=(assets.parent/'appearance' if name.startswith('tribal_') else assets)/(name+'.png');colors=sorted(set(im.get_flattened_data()));assert im.size==(64,64) and len(colors)<=24 and {c[3] for c in colors}<={0,255}
    if CHECK:assert Image.open(p).convert('RGBA').tobytes()==im.tobytes(),p
    else:im.save(p)
    if name.startswith('pale_tribesman'):
        from pixel_art.tribes_2839 import LEATHER
        previous=Image.open(ROOT/'art/archive/tribes-0.28.40'/(name+'.png')).convert('RGBA')
        leather={tuple(bytes.fromhex(c[1:]+'ff')) for c in LEATHER}
        assert im.getchannel('A').tobytes()==previous.getchannel('A').tobytes()
        assert all(im.getpixel((x,y))==previous.getpixel((x,y)) for y in range(64) for x in range(64) if previous.getpixel((x,y)) not in leather),'Pale skin/face/eyes/hands must stay exact'
        assert im.getpixel((22,25))==im.getpixel((34,25))==(126,94,62,255),'Matching front/back leather ground'
    if name=='neanderthal':
        previous=Image.open(ROOT/'art/archive/tribes-0.28.40/neanderthal.png').convert('RGBA')
        assert {(x,y) for y in range(64) for x in range(64) if im.getpixel((x,y))!=previous.getpixel((x,y))}=={(14,12),(15,12)},'Only the inner pupil/outer white pair may change'
    manifest[name]={'size':[64,64],'palette':[list(c) for c in colors],'rows':[' '.join(''.join(f'{n:02x}' for n in im.getpixel((x,y))) for x in range(64)) for y in range(64)]}
p=ROOT/'art/pixels/tribes-0.28.41.json';raw=(json.dumps(manifest,indent=2)+'\n').encode()
if CHECK:assert p.read_bytes()==raw
else:
    p.write_bytes(raw);preview=Image.new('RGBA',(1280,290),'#3e3e3e');d=ImageDraw.Draw(preview)
    for i,(name,im) in enumerate(images.items()):preview.paste(im.resize((256,256),Image.Resampling.NEAREST),(i*256,22));d.text((i*256+5,5),name,fill='white')
    preview.save(ROOT/'art/previews/tribes-0.28.41.png')
print('TRIBES2841_ART_OK: three64px UV atlases and two native64px detail masks, exact pixels, binary alpha and <=24 colors each')
