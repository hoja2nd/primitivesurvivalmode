"""A direct sixteen-pixel green check with the same white outline as existing map icons."""
from pathlib import Path
from PIL import Image
import json,sys,hashlib
R=Path(__file__).resolve().parents[1];A=R/'art/pixels/map-check-0.27.7';OUT=R/'src/main/resources/assets/primitive_survival/textures/gui/map/check.png'
PALETTE={'.':(0,0,0,0),'d':(32,94,35,255),'g':(49,156,57,255),'G':(111,219,83,255),'W':(255,255,255,255)}
ROWS=['................','................','............dd..','...........dGd..','..........dGGd..','.........dGGd...','........dGGd....','..dd...dGGd.....','..dGd.dGGd......','..dGGdGGd.......','...dGGGd........','....dGd.........','.....d..........','................','................','................']
def main():
 im=Image.new('RGBA',(16,16));assert len(ROWS)==16 and all(len(row)==16 for row in ROWS)
 for y,row in enumerate(ROWS):
  for x,c in enumerate(row):im.putpixel((x,y),PALETTE[c])
 base=im.copy()
 for y in range(16):
  for x in range(16):
   if not base.getpixel((x,y))[3] and any(0<=x+dx<16 and 0<=y+dy<16 and base.getpixel((x+dx,y+dy))[3] for dx,dy in [(1,0),(-1,0),(0,1),(0,-1)]):im.putpixel((x,y),PALETTE['W'])
 symbols={value:key for key,value in PALETTE.items()};grid=[''.join(symbols[im.getpixel((x,y))] for x in range(16)) for y in range(16)]
 assert all(im.getpixel((x,y))[3] in (0,255) for y in range(16) for x in range(16))
 if '--check' in sys.argv:assert Image.open(OUT).convert('RGBA').tobytes()==im.tobytes()
 else:OUT.parent.mkdir(parents=True,exist_ok=True);im.save(OUT)
 text=json.dumps({'format':'Direct GUI16x16 integer pixels; binary alpha; one-pixel white outline','palette':PALETTE,'grid':grid,'sha256':hashlib.sha256(OUT.read_bytes()).hexdigest()},indent=2)+'\n'
 if '--check' in sys.argv:assert (A/'manifest.json').read_text()==text
 else:A.mkdir(parents=True,exist_ok=True);(A/'manifest.json').write_text(text);im.resize((192,192),Image.Resampling.NEAREST).save(A/'preview.png')
 print('MAP_CHECK277_PIXELS_OK')
if __name__=='__main__':main()
