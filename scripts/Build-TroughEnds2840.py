"""Five directly authored16px cut timbers, matching the existing stripped sides; no bark frame."""
from pathlib import Path
import json,sys
from PIL import Image,ImageDraw
from pixel_art.trough_ends_2840 import block_designs,PALETTES
ROOT=Path(__file__).resolve().parents[1];CHECK='--check' in sys.argv
manifest={};pictures=[]
for name,pixel in block_designs().items():
    wood=name.removeprefix('trough_debarked_').removesuffix('_end');c=PALETTES[wood];im=pixel.im
    assert im.size==(16,16) and len(set(im.get_flattened_data()))<=5 and all(v[3]==255 for v in im.get_flattened_data())
    p=ROOT/f'src/main/resources/assets/primitive_survival/textures/block/trough_debarked_{wood}_end.png'
    if CHECK:assert Image.open(p).convert('RGBA').tobytes()==im.tobytes(),p
    else:im.save(p)
    manifest[wood]={'palette':c,'rows':[[list(im.getpixel((x,y))) for x in range(16)] for y in range(16)]};pictures.append((wood,im))
p=ROOT/'art/pixels/trough-ends-0.28.40.json';raw=(json.dumps(manifest,indent=2)+'\n').encode()
if CHECK:assert p.read_bytes()==raw
else:
    p.write_bytes(raw);preview=Image.new('RGB',(640,156),'#333333');d=ImageDraw.Draw(preview)
    for i,(wood,im) in enumerate(pictures):preview.paste(im.resize((128,128),Image.Resampling.NEAREST),(i*128,20));d.text((i*128+4,3),wood,fill='white')
    preview.save(ROOT/'art/previews/trough-ends-0.28.40.png')
print('TROUGH_ENDS2840_OK: five native16px cut-grain tiles, matching stripped wood palettes; no bark frame')
