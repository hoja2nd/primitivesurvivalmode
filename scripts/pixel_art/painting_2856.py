"""Direct final coordinates; fat inherits wax exactly and paint is a colour-only native dye."""
from pathlib import Path
import hashlib
from PIL import Image
from pixel_art.realistic_items import Pixel,WOOD
from pixel_art.bees_2822 import wax
from pixel_art.minerals import powder
ROOT=Path(__file__).resolve().parents[2]
DYE={'381e1b':'303030','572b23':'424242','6e4a3b':'606060','8a6e57':'888888','944102':'6b6b6b','99875d':'a2a2a2','b0a67b':'c9c9c9','b35500':'939393','d07514':'b8b8b8','f39b19':'dedede','fcc975':'ffffff'}
def paint_policy():
 p=ROOT/'art/references/paint-0.28.56/orange_dye.png'
 return dict(reference=p.relative_to(ROOT).as_posix(),nativeAsset='assets/minecraft/textures/item/orange_dye.png',nativeSHA256=hashlib.sha256(p.read_bytes()).hexdigest(),colors=DYE)
def paint():
 data=paint_policy();src=Image.open(ROOT/data['reference']).convert('RGBA');p=Pixel('Native orange dye, exact texel positions and alpha; neutral pigment value planes accept the saved paint tint.',16)
 for y in range(16):
  for x in range(16):
   c=src.getpixel((x,y));p.im.putpixel((x,y),tuple(bytes.fromhex(DYE[bytes(c[:3]).hex()]))+(c[3],) if c[3] else c)
 p.native_recolor=data;return p
def fat():
 p=wax(False)
 colours={'77704b':'827f6c','93885b':'a49f88','aaa071':'beb89d','c2b687':'d4cdb0','d0c596':'e2dabd','ddd2a6':'eee7cf','c9aa80':'e7ddbd','ae8e65':'cfc4a3','8b734e':'ada58b'}
 for y in range(32):
  for x in range(32):
   c=p.im.getpixel((x,y))
   if c[3]:p.im.putpixel((x,y),tuple(bytes.fromhex(colours[bytes(c[:3]).hex()]))+(255,))
 p.note='Wax-piece exact silhouette, surface marks and shade boundaries; explicit pale tallow-only colour replacement.';return p
def hair():
 p=Pixel('A small tied tail-hair bundle; individual tapered horsehair strands at final32 coordinates.')
 c=['#211b18','#342922','#4d3b2c','#6c5339','#8d7250','#b19a70']
 for a,b,k in [((12,5),(4,25),0),((14,5),(8,28),1),((16,6),(12,29),2),((17,6),(16,28),0),((18,7),(21,27),1),((19,7),(26,24),0),((13,7),(7,24),3),((16,8),(13,26),3),((18,8),(22,24),2)]:p.line([a,b],c[k])
 p.poly([(12,5),(18,5),(20,8),(12,9)],c[1]);p.line([(12,6),(18,7)],c[4]);p.line([(12,8),(19,9)],c[3]);p.dot(14,6,c[5]);return p
def brush():
 p=Pixel('Slender twig brush with a fuller tapered horsehair tuft, resin binding and narrow individual fibre highlights.')
 p.poly([(24,28),(26,27),(13,11),(10,13)],WOOD[1]);p.line([(12,13),(25,27)],WOOD[4]);p.line([(14,15),(24,27)],WOOD[5])
 p.poly([(8,7),(12,8),(16,13),(12,16),(8,11)],'#7b4c25');p.line([(10,9),(14,14)],'#c08b43');p.line([(9,11),(12,15)],'#d4ab62')
 p.poly([(2,2),(6,1),(10,3),(13,7),(12,10),(9,12),(5,10),(2,6)],'#30241e')
 p.poly([(3,3),(6,2),(10,4),(12,7),(10,10),(6,8)],'#554330')
 for points,col in [([(3,2),(7,6),(9,10)],'#7c6345'), ([(6,2),(9,5),(11,8)],'#a18a62'), ([(2,5),(5,8),(8,10)],'#7c6345'), ([(8,3),(11,6),(12,8)],'#7c6345')]:p.line(points,col)
 p.dot(3,7,'#30241e');p.dot(10,3,'#30241e');return p
def item_designs():
 out={'unfired_paint_palette':palette(False),'paint_box':palette(True),'paint':paint(),'animal_fat':fat(),'horsehair':hair(),'paintbrush':brush(),'verdigris':powder('verdigris',['#24564a','#397b67','#55a087','#82b5a0','#b0d2bc']),'sulfur':powder('sulfur',['#80702a','#a38d2c','#c6ad3c','#e3ca58','#f0df87'])}
 for p in out.values():p.pixel_source='scripts/pixel_art/painting_2856.py'
 return out
def palette(fired):
 from pixel_art.records_2838 import tablet
 from pixel_art.realistic_items import UNFIRED_CLAY,FIRED
 p=tablet(fired,False);c=FIRED if fired else UNFIRED_CLAY
 # Raised perimeter and two clay crossbars create nine shallow paint wells.
 p.rect((8,5,25,24),c[2]);p.line([(8,5),(25,5)],c[5]);p.line([(8,5),(8,24)],c[4]);p.line([(9,24),(25,24),(25,6)],c[1])
 for y in [6,12,18]:
  for x in [9,15,21]:
   p.rect((x,y,x+3,y+3),c[3]);p.line([(x,y+3),(x+3,y+3),(x+3,y)],c[2]);p.dot(x,y,c[4])
 for x in [13,19]:p.line([(x,6),(x,23)],c[5]);p.line([(x+1,6),(x+1,23)],c[2])
 for y in [10,16]:p.line([(9,y),(24,y)],c[5]);p.line([(9,y+1),(24,y+1)],c[2])
 p.note='Clay tablet exact outer silhouette and established wet/fired colours, with a raised clay lattice and nine shallow pigment wells.';p.pixel_source='scripts/pixel_art/painting_2856.py';return p

def block_designs():
 from pixel_art.realistic_items import FIRED as c
 out={}
 for name in ['paint_box_side','paint_box_top','paint_box_front']:
  p=Pixel('Fired clay paint palette, final16 pottery colours and continuous raised lattice.',16);p.rect((0,0,15,15),c[3]);p.line([(0,0),(15,0)],c[5]);p.line([(0,15),(15,15)],c[1]);p.line([(0,1),(15,1)],c[4])
  if name.endswith('top'):
   for y in [1,6,11]:
    for x in [1,6,11]:p.rect((x,y,x+3,y+3),c[2]);p.rect((x+1,y+1,x+3,y+3),c[3]);p.dot(x+1,y+1,c[4])
   for x in [5,10]:p.line([(x,0),(x,15)],c[5]);p.line([(x+1,0),(x+1,15)],c[2])
   for y in [5,10]:p.line([(0,y),(15,y)],c[5]);p.line([(0,y+1),(15,y+1)],c[2])
  p.pixel_source='scripts/pixel_art/painting_2856.py';out[name]=p
 return out
