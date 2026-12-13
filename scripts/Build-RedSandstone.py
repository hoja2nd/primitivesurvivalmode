"""User-requested color-only red variant of the preserved native16 mod sandstone pixels."""
from pathlib import Path
import hashlib,json,sys
from PIL import Image,ImageDraw
R=Path(__file__).resolve().parents[1];CHECK='--check' in sys.argv
SOURCE=R/'src/main/resources/assets/primitive_survival/textures/block/sandstone.png'
OUT=R/'src/main/resources/assets/minecraft/textures/block'
BASE=hashlib.sha256(SOURCE.read_bytes()).hexdigest()
frozen=json.loads((R/'art/pixels/restored-blocks.json').read_text(encoding='utf8'))['sandstone']
assert BASE.upper()==frozen['preserved_sha256'].upper(),'The approved original sandstone must be unchanged'
im=Image.open(SOURCE).convert('RGBA');assert im.size==(16,16)
palette=sorted({im.getpixel((x,y)) for x in range(16) for y in range(16)})
# Constant integer-channel translation is bijective for this preserved palette: no quantization.
mapping={c:(c[0],c[1]-56,c[2]-72,c[3]) for c in palette}
assert all(0<=v<=255 for c in mapping.values() for v in c) and len(set(mapping.values()))==len(palette)
red=Image.new('RGBA',(16,16))
for y in range(16):
 for x in range(16):red.putpixel((x,y),mapping[im.getpixel((x,y))])
outputs=['red_sandstone','red_sandstone_top','red_sandstone_bottom']
manifest=dict(source=SOURCE.relative_to(R).as_posix(),sourceSHA256=BASE,width=16,height=16,method='explicit integer palette substitution; preserve every pixel coordinate and alpha',userException='Color-only derivative inherits all246approved source colors without quantization; new unrelated art still follows the normal palette limit.',channelDelta=[0,-56,-72,0],palette={','.join(map(str,k)):list(v) for k,v in mapping.items()},rows=[[list(red.getpixel((x,y))) for x in range(16)] for y in range(16)],outputs=[f'assets/minecraft/textures/block/{n}.png' for n in outputs])
path=R/'art/pixels/red-sandstone-0.27.1.json'
if CHECK:assert json.loads(path.read_text(encoding='utf8'))==manifest
else:
 path.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf8');OUT.mkdir(parents=True,exist_ok=True)
for name in outputs:
 p=OUT/f'{name}.png'
 if not CHECK:red.save(p)
 actual=Image.open(p).convert('RGBA');assert actual.size==(16,16) and actual.tobytes()==red.tobytes(),p
 if not CHECK:
  source=R/f'art/block-source/{name}-0.27.1.png';red.save(source)
assert hashlib.sha256(SOURCE.read_bytes()).hexdigest()==BASE
if not CHECK:
 preview=Image.new('RGB',(16*16*4+32,16*16+40),(37,35,32));draw=ImageDraw.Draw(preview)
 for side,tile in enumerate([im,red,im,red]):
  for y in range(16):
   for x in range(16):
    px=8+side*256+x*16;py=32+y*16;draw.rectangle((px,py,px+15,py+15),fill=tile.getpixel((x,y))[:3])
 draw.text((8,8),'Approved sandstone | Red color-only variant | Repeat pair',fill='white')
 preview.save(R/'art/preview-red-sandstone-0.27.1.png')
print('RED_SANDSTONE271_OK 3 native16 overrides; all256positions/alpha and246color distinctions retained; original sandstone bytes preserved')
