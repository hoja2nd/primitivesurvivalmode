"""Record native 26.3 inclusion pixels without scaling or recoloring them.

Only the existing stone/netherrack palette is background. Every other native
pixel, including the mineral's rim/shadow, stays at its original coordinate.
"""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import hashlib,json,os
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
jar=Path(os.environ['USERPROFILE'])/'.gradle/caches/fabric-loom/26.3/minecraft-client.jar'
records={}
with ZipFile(jar) as z:
    for name in ['coal_ore','copper_ore','gold_ore','lapis_ore','diamond_ore','emerald_ore','nether_quartz_ore','nether_gold_ore']:
        path=f'assets/minecraft/textures/block/{name}.png';raw=z.read(path)
        base='netherrack' if name.startswith('nether_') else 'stone'
        base_raw=z.read(f'assets/minecraft/textures/block/{base}.png')
        ore=Image.open(BytesIO(raw)).convert('RGBA');bg=Image.open(BytesIO(base_raw)).convert('RGBA')
        assert ore.size==bg.size==(16,16)
        background={bg.getpixel((x,y)) for y in range(16) for x in range(16)}
        pixels=[(x,y,'#'+bytes(ore.getpixel((x,y))).hex()) for y in range(16) for x in range(16) if ore.getpixel((x,y)) not in background]
        records[name]=dict(minecraft='26.3',source=path,sourceSHA256=hashlib.sha256(raw).hexdigest().upper(),background=base,
            backgroundSHA256=hashlib.sha256(base_raw).hexdigest().upper(),pixels=pixels)
path=ROOT/'art/pixels/vanilla-ore-inclusions-26.3.json'
path.write_text(json.dumps(records,indent=2)+'\n')
print('VANILLA_ORE_PIXELS_OK:',{k:len(v['pixels']) for k,v in records.items()})
