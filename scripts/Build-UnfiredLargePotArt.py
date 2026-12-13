"""Explicit color-only mapping of the two preserved native decorated-pot UV sprites."""
from pathlib import Path
from PIL import Image
import argparse,hashlib,json
R=Path(__file__).resolve().parents[1]
# Native terracotta shade -> the established shared seven-tone unfired-clay palette.
COLORS={'452620':'302d29','563028':'49453e','693b31':'6b6358','754236':'6b6358','7d4639':'898071','83493b':'b0a48d','8b4e40':'c1b59a','8c4e40':'c1b59a','945344':'c1b59a','9f5949':'d2c5aa'}
def main():
 check='--check' in __import__('sys').argv;report={}
 for kind in ['base','side']:
  original=R/f'art/references/raw-large-pot-0.26.1/{kind}.png';im=Image.open(original).convert('RGBA');out=im.copy()
  for y in range(im.height):
   for x in range(im.width):
    pixel=im.getpixel((x,y))
    if pixel[3]:out.putpixel((x,y),tuple(bytes.fromhex(COLORS[''.join(f'{c:02x}' for c in pixel[:3])]))+(pixel[3],))
  assert im.getchannel('A').tobytes()==out.getchannel('A').tobytes()
  path=R/f'src/main/resources/assets/primitive_survival/textures/entity/decorated_pot/unfired_large_pot_{kind}.png';source=R/f'art/entity-source/decorated_pot/unfired_large_pot_{kind}.png'
  if check:assert Image.open(path).convert('RGBA').tobytes()==out.tobytes() and source.read_bytes()==path.read_bytes()
  else:
   path.parent.mkdir(parents=True,exist_ok=True);source.parent.mkdir(parents=True,exist_ok=True);out.save(path);source.write_bytes(path.read_bytes())
  report[kind]={'size':list(im.size),'nativeSHA256':hashlib.sha256(original.read_bytes()).hexdigest(),'sha256':hashlib.sha256(path.read_bytes()).hexdigest(),'mapping':COLORS,'alphaExact':True}
 p=R/'art/pixels/raw-large-pot-0.26.1.json'
 if check:assert json.loads(p.read_text())==report
 else:p.write_text(json.dumps(report,indent=2)+'\n')
 print('UNFIRED_NATIVE_POT_OK actual native UVs/alpha; explicit shared unfired colors only')
if __name__=='__main__':main()
