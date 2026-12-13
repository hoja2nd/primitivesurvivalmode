"""Native32 honey comb and wax; wax inherits the existing common fragment coordinate shape."""
from pixel_art.realistic_items import Pixel
from pixel_art.distillation_revision import metal,PALETTES
from pathlib import Path
import hashlib
from PIL import Image
ROOT=Path(__file__).resolve().parents[2]
RAW=['#77704b','#93885b','#aaa071','#c2b687','#d0c596','#ddd2a6']
CLEAN=['#9b6e12','#ba881a','#d49e23','#e9b72d','#f3c743','#ffda62']
HONEY={'d56b2b':'b87b18','e57b24':'d9911d','ea8e16':'ecaa2c','fabf29':'f7cd64','fade29':'ffe69a'}
def honey_policy():
 path=ROOT/'art/references/honey-26.3/honeycomb.png'
 return dict(reference=path.relative_to(ROOT).as_posix(),nativeAsset='assets/minecraft/textures/item/honeycomb.png',nativeSHA256=hashlib.sha256(path.read_bytes()).hexdigest(),colors=HONEY)
def wax(refined):
 p=metal('copper',True);old=[tuple(bytes.fromhex(c[1:]))+(255,) for c in PALETTES['copper']];palette=CLEAN if refined else RAW;new=[tuple(bytes.fromhex(palette[i][1:]))+(255,) for i in [0,1,1,2,3,4,5,5]];lookup=dict(zip(old,new))
 for y in range(32):
  for x in range(32):
   color=p.im.getpixel((x,y))
   if color[3]:p.im.putpixel((x,y),lookup[color])
 if not refined:
  for x,y,c in [(17,12,'#c9aa80'),(18,12,'#c9aa80'),(19,13,'#ae8e65'),(12,17,'#c9aa80'),(12,18,'#ae8e65'),(13,18,'#8b734e'),(17,18,'#ae8e65'),(18,19,'#c9aa80'),(10,20,'#c9aa80'),(11,20,'#ae8e65'),(14,22,'#ae8e65'),(20,15,'#c9aa80'),(15,15,RAW[5]),(16,19,RAW[1]),(15,21,RAW[2])]:p.dot(x,y,c)
 p.note=('Refined wax retains the exact accepted six yellow colors, no impurities.' if refined else 'Matte pale-yellow wax, fixed light-brown impurity fragments with adjacent shadows and pale surface planes.')+' Exact current distillation_revision metal-fragment alpha and native32 coordinates.'
 return p
def comb():
 data=honey_policy();original=Image.open(ROOT/data['reference']).convert('RGBA');p=Pixel('Native26.3 honeycomb: exact16px silhouette, cell marks and alpha; amber honey-filled colors only.',16)
 mapping={tuple(bytes.fromhex(k)):tuple(bytes.fromhex(v)) for k,v in HONEY.items()}
 for y in range(16):
  for x in range(16):
   c=original.getpixel((x,y));p.im.putpixel((x,y),mapping[c[:3]]+(c[3],) if c[3] else c)
 p.native_recolor=data;return p
def item_designs():
 result={'honeycomb_piece':comb(),'beeswax_piece':wax(False),'refined_beeswax_piece':wax(True)}
 assert result['beeswax_piece'].im.getchannel('A').tobytes()==result['refined_beeswax_piece'].im.getchannel('A').tobytes()==metal('copper',True).im.getchannel('A').tobytes()
 for p in result.values():p.pixel_source='scripts/pixel_art/bees_2822.py'
 return result
