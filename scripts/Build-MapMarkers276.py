"""Direct integer GUI pixels; a one-pixel white outline surrounds each distinct silhouette."""
from pathlib import Path
import sys,json,hashlib
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'src/main/resources/assets/primitive_survival/textures/gui/map'
ART=ROOT/'art/pixels/map-markers-0.27.6'
PALETTE={'.':(0,0,0,0),'W':'#ffffff','d':'#352f36','r':'#b64836','R':'#e07847','b':'#8f633b','B':'#ce9c59','y':'#f1cf65','Y':'#fff2a2','g':'#477a3b','G':'#8ec85a','c':'#477c98','C':'#91d6e4','s':'#777b86','S':'#bdc2c8'}
def sprite(name):
 im=Image.new('RGBA',(16,16));p=ImageDraw.Draw(im)
 if name=='home':
  p.polygon([(3,7),(8,2),(12,6),(12,13),(4,13),(4,7)],fill='d');p.polygon([(3,7),(8,2),(13,7)],fill='r');p.line([(5,6),(8,3),(11,6)],fill='R');p.rectangle((5,8,11,12),fill='B');p.rectangle((7,9,8,13),fill='d');p.point((10,9),fill='C')
 elif name=='danger':
  p.polygon([(8,2),(14,13),(2,13)],fill='d');p.polygon([(8,4),(12,12),(4,12)],fill='r');p.rectangle((7,6,8,9),fill='Y');p.rectangle((7,11,8,11),fill='Y')
 elif name=='treasure':
  p.rectangle((3,5,12,12),fill='d');p.rectangle((4,6,11,11),fill='b');p.rectangle((4,4,11,7),fill='B');p.line((3,8,12,8),fill='d');p.line((5,5,5,11),fill='y');p.line((10,5,10,11),fill='y');p.rectangle((7,7,8,9),fill='Y');p.point((7,8),fill='d')
 elif name=='mine':
  p.line([(4,12),(10,4)],fill='d',width=3);p.line([(4,12),(10,4)],fill='b',width=1);p.line([(4,3),(8,2),(12,5),(13,8)],fill='d',width=3);p.line([(4,3),(8,3),(11,5),(12,7)],fill='S',width=2);p.line([(5,3),(8,3)],fill='C')
 elif name=='cave':
  p.polygon([(2,12),(3,6),(6,3),(10,3),(13,7),(14,12)],fill='s');p.polygon([(5,12),(5,8),(7,6),(9,6),(11,9),(11,12)],fill='d');p.line([(4,6),(6,4),(10,4)],fill='S');p.point((12,9),fill='S')
 elif name=='camp':
  p.polygon([(2,12),(7,3),(9,3),(14,12)],fill='d');p.polygon([(4,11),(8,4),(12,11)],fill='B');p.polygon([(6,11),(8,6),(10,11)],fill='d');p.line([(3,12),(13,12)],fill='b');p.line([(7,2),(8,3),(9,2)],fill='b')
 elif name=='farm':
  p.rectangle((3,12,12,13),fill='b');p.line([(7,11),(7,4)],fill='y');p.line([(8,11),(8,3)],fill='B');p.polygon([(4,5),(6,6),(6,8),(4,7)],fill='G');p.polygon([(4,8),(6,9),(6,11),(4,10)],fill='g');p.polygon([(9,6),(11,4),(11,6),(9,8)],fill='y');p.polygon([(9,9),(11,7),(11,9),(9,11)],fill='G');p.point((7,3),fill='Y')
 elif name=='water':
  p.polygon([(8,2),(12,8),(12,11),(10,13),(6,13),(4,11),(4,8)],fill='c');p.polygon([(8,4),(10,8),(10,11),(8,12),(6,11),(6,8)],fill='C');p.line([(6,8),(6,10)],fill='Y')
 # Draw methods use symbolic color names; resolve explicitly below instead of color interpolation.
 return im

# Pillow's draw wrapper accepts the declared palette symbols, never implicit named colors.
OriginalDraw=ImageDraw.Draw
class PixelDraw:
 def __init__(self,image):self.draw=OriginalDraw(image)
 def __getattr__(self,name):
  method=getattr(self.draw,name)
  def call(*args,**kwargs):
   if 'fill' in kwargs:kwargs['fill']=PALETTE[kwargs['fill']]
   return method(*args,**kwargs)
  return call
ImageDraw.Draw=PixelDraw
def main():
 OUT.mkdir(parents=True,exist_ok=True);ART.mkdir(parents=True,exist_ok=True);manifest={};preview=Image.new('RGBA',(8*96,96),(38,43,48,255))
 for i,name in enumerate(['home','danger','treasure','mine','cave','camp','farm','water']):
  im=sprite(name);base=im.copy()
  for y in range(16):
   for x in range(16):
    if not base.getpixel((x,y))[3] and any(0<=x+dx<16 and 0<=y+dy<16 and base.getpixel((x+dx,y+dy))[3] for dx,dy in [(1,0),(-1,0),(0,1),(0,-1)]):im.putpixel((x,y),(255,255,255,255))
  assert all(px[3] in (0,255) for px in im.getdata())
  target=OUT/(name+'.png')
  if '--check' in sys.argv:assert target.exists() and Image.open(target).convert('RGBA').tobytes()==im.tobytes(),name
  else:im.save(target)
  colors={tuple(Image.new('RGBA',(1,1),c).getpixel((0,0))):k for k,c in PALETTE.items()}
  manifest[name]={'sha256':hashlib.sha256(target.read_bytes()).hexdigest(),'grid':[''.join(colors[im.getpixel((x,y))] for x in range(16)) for y in range(16)]}
  preview.alpha_composite(im.resize((96,96),Image.Resampling.NEAREST),(i*96,0))
 manifest={'format':'Native GUI 16x16; direct integer coordinates; binary alpha; orthogonal one-pixel white outline','palette':PALETTE,'icons':manifest}
 text=json.dumps(manifest,ensure_ascii=False,indent=2)+'\n'
 if '--check' in sys.argv:assert (ART/'manifest.json').read_text(encoding='utf-8')==text
 else:(ART/'manifest.json').write_text(text,encoding='utf-8');preview.save(ART/'preview.png')
 print('MAP_MARKERS276_PIXELS_OK',len(manifest['icons']))
if __name__=='__main__':main()
