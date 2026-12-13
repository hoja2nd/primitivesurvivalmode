from pathlib import Path
import json
from pixel_art.realistic_items import Pixel
def designs():
 out={'item':{},'block':{}}
 for path,row in json.loads((Path(__file__).resolve().parents[2]/'art/pixels/cigars-0.28.22.json').read_text()).items():
  category,name=path.split('/');p=Pixel(row['note'],len(row['rows']));pal={k:tuple(bytes.fromhex(v[1:])) for k,v in row['palette'].items()}
  for y,line in enumerate(row['rows']):
   for x,key in enumerate(line):p.im.putpixel((x,y),pal[key])
  p.pixel_source='scripts/Build-Cigars2820.py';out[category][Path(name).stem]=p
 return out
