"""Only the new ember cap changes; the approved sixteen-pixel torch shaft is retained."""
from pathlib import Path
from PIL import Image
from pixel_art.realistic_items import Pixel
PALETTE={'d':(47,29,26,255),'r':(142,45,22,255),'R':(213,64,16,255),'a':(255,145,35,255)}
def block_designs():
 p=Pixel('Original torch shaft with a charred, orange glowing cap; no flame pixels.',16)
 p.im=Image.open(Path(__file__).resolve().parents[2]/'art/archive/pre-pixel-0.7.3/runtime-block/torch_block.png').convert('RGBA');p.pixel_source='scripts/pixel_art/torch_ember.py'
 for y in range(5):
  for x in range(16):p.im.putpixel((x,y),(0,0,0,0))
 for y,row in enumerate(['dRard','rRaRr','dRrRd','ddrdd'],5):
  for x,c in enumerate(row,6):p.im.putpixel((x,y),PALETTE[c])
 return {'torch_ember':p}
