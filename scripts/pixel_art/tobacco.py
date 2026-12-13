"""Coordinate grids authored by Build-Tobacco.py, included in the shared pixel audit."""
from pathlib import Path
import json
from pixel_art.realistic_items import Pixel
def designs():
    groups={'item':{},'block':{}}
    for path,row in json.loads((Path(__file__).resolve().parents[2]/'art/pixels/tobacco-0.28.20.json').read_text(encoding='utf8')).items():
        category,filename=path.split('/')
        if category not in groups:continue
        p=Pixel(row['note'],len(row['rows']));palette={k:tuple(bytes.fromhex(v[1:])) for k,v in row['palette'].items()}
        for y,line in enumerate(row['rows']):
            for x,key in enumerate(line):p.im.putpixel((x,y),palette[key])
        p.pixel_source='scripts/Build-Tobacco.py';groups[category][Path(filename).stem]=p
    return groups
