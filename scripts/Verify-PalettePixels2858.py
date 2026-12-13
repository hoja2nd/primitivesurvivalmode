"""Actual rendered pixels versus a base-only control, stored RGB swatches and real paint highlights."""
from pathlib import Path
from PIL import Image,ImageChops
import argparse,json
R=Path(__file__).resolve().parents[1]
def main():
 p=argparse.ArgumentParser();p.add_argument('--modes',nargs='+',default=['native','iris','bliss']);args=p.parse_args();result={}
 for mode in args.modes:
  folder=R/f'.local/revision2858-{"iris" if mode=="bliss" else mode}-build/run/clientGameTest/screenshots';scenes=['empty','full'] if mode=='bliss' else ['empty','sparse','full','black-mixed'];data={}
  for scene in scenes:
   path=next(folder.glob(f'*2858-{mode}-probe-{scene}.png'));im=Image.open(path).convert('RGB');meta=json.loads((R/f'reports/revision2858-probe-{mode}-{scene}.json').read_text());scale=im.width/meta['width'];assert abs(scale-im.height/meta['height'])<.01
   def rect(x0,y0,x1,y1):return tuple(round(v*scale) for v in [x0,y0,x1,y1])
   def crop(x):return im.crop(rect(x,42,x+112,154))
   fixed,clay,old=[crop(x) for x in [12,152,292]];difference=ImageChops.difference(fixed,clay);old_difference=ImageChops.difference(old,clay);assert old_difference.getbbox() is not None,'Negative control must reproduce the previous missing-texture / alpha bug'
   mask=Image.new('1',fixed.size,0);max_rgb_error=0;max_paint_error=0
   for i,rgb in enumerate(meta['slots']):
    x,y=9+i%3*6,6+i//3*6
    bounds=rect(x/32*112,y/32*112,(x+4)/32*112,(y+4)/32*112)
    if rgb<0:assert ImageChops.difference(fixed.crop(bounds),clay.crop(bounds)).getbbox() is None,(mode,scene,i,'Empty well covers clay');continue
    mask.paste(1,bounds);expected=tuple(rgb>>k&255 for k in [16,8,0]);inner=rect((x+1)/32*112,(y+1)/32*112,(x+3)/32*112,(y+3)/32*112)
    for actual in fixed.crop(inner).get_flattened_data():max_rgb_error=max(max_rgb_error,max(abs(a-b) for a,b in zip(actual,expected)))
    swatch=im.getpixel((round((20+i*22)*scale),round(190*scale)));paint=im.getpixel((round((18.5+i*22)*scale),round(208.5*scale)))
    max_paint_error=max(max_paint_error,max(abs(a-b) for a,b in zip(paint,expected)));assert swatch==expected
   assert max_rgb_error==0 and max_paint_error==0,(mode,scene,max_rgb_error,max_paint_error)
   assert Image.composite(Image.new('RGB',fixed.size),difference,mask).getbbox() is None,(mode,scene,'Clay lattice changed outside occupied wells')
   if scene=='empty':assert difference.getbbox() is None,'Entire empty palette must exactly match the accepted base-only icon'
   data[scene]=dict(emptyClayPreserved=True,occupiedWellsMatchStoredRGB=True,paintHighlightMaxError=max_paint_error,colourMaxError=max_rgb_error,oldBugReproduced=True,screenshot=str(path.relative_to(R)))
  result[mode]=data
 (R/'reports/revision2858-pixels.json').write_bytes(json.dumps(result,indent=2).encode());print('PALETTE2858_PIXELS_OK',json.dumps(result))
if __name__=='__main__':main()
