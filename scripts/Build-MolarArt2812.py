"""Verify16px bound-molar GUI art and export native-pixel previews of9 gem specimens."""
from pathlib import Path
import argparse,hashlib,json
from PIL import Image,ImageDraw
from pixel_art.gems_2812 import tooth,item_designs
R=Path(__file__).resolve().parents[1]
def zoom(source,scale):
 out=Image.new('RGBA',(source.width*scale,source.height*scale));draw=ImageDraw.Draw(out)
 for y in range(source.height):
  for x in range(source.width):
   color=source.getpixel((x,y));draw.rectangle((x*scale,y*scale,(x+1)*scale-1,(y+1)*scale-1),fill=color)
 return out
def main():
 check=argparse.ArgumentParser();check.add_argument('--check',action='store_true');args=check.parse_args();design=tooth();im=design.im
 colors=sorted(set(im.getpixel((x,y)) for y in range(16) for x in range(16)));assert im.size==(16,16) and len(colors)<=12 and all(c[3] in [0,255] for c in colors)
 symbols={c:'.0123456789ABC'[i] for i,c in enumerate(colors)}
 spec=dict(width=16,height=16,pixel_source='scripts/pixel_art/gems_2812.py#tooth',palette={symbols[c]:'#'+''.join(f'{v:02x}' for v in c) for c in colors},rows=[''.join(symbols[im.getpixel((x,y))] for x in range(16)) for y in range(16)])
 path=R/'src/main/resources/assets/primitive_survival/textures/gui/barbarian_molar.png';manifest=R/'art/pixels/molar-0.28.12.json'
 if args.check:
  assert path.is_file() and Image.open(path).convert('RGBA').tobytes()==im.tobytes();assert json.loads(manifest.read_text())==spec
 else:
  path.parent.mkdir(parents=True,exist_ok=True);im.save(path);manifest.write_text(json.dumps(spec,indent=2)+'\n')
  (R/'art/previews').mkdir(parents=True,exist_ok=True);designs=item_designs();sheet=Image.new('RGBA',(3*272,3*288),(35,36,39,255));draw=ImageDraw.Draw(sheet)
  for i,(name,p) in enumerate(designs.items()):
   x=i%3*272+8;y=i//3*288+8;sheet.alpha_composite(zoom(p.im,8),(x,y));draw.text((x,y+258),name,fill='#eeeeee')
  sheet.save(R/'art/previews/gems-0.28.12.png');zoom(im,12).save(R/'art/previews/molar-0.28.12.png')
 print('MOLAR2812_ART_OK native16px binaryAlpha=true explicitPalette=true; gems9 direct32px coordinate art')
if __name__=='__main__':main()
