"""Explicit colour-only exception: retain every native amethyst texel and alpha coordinate."""
from pathlib import Path
from PIL import Image
from pixel_art.realistic_items import Pixel
ROOT=Path(__file__).resolve().parents[2]
NAMES={'amethyst_block':'quartz_geode_block','budding_amethyst':'budding_quartz','small_amethyst_bud':'small_quartz_bud','medium_amethyst_bud':'medium_quartz_bud','large_amethyst_bud':'large_quartz_bud','amethyst_cluster':'quartz_cluster'}
COLORS=dict(zip(['462b7d','593a96','5d3a9a','64479e','7a5bb5','8d6acc','a678f1','b38ef3','c890f0','cfa0f3','fecbe6','fffdd5'],['737d75','899489','919b90','a0a99c','b4bcad','c6ccba','d5d8c6','e1e1cc','e9e7d2','f1ecd7','fbf4df','fffbee']))
def block_designs():
    result={}
    for native,name in NAMES.items():
        ref=f'art/references/quartz-geode-0.28.55/native/{native}.png';source=Image.open(ROOT/ref).convert('RGBA');p=Pixel('Native amethyst geometry and pixel detail recoloured to milky warm quartz; every texel and alpha stays in place.',16,False)
        for y in range(16):
            for x in range(16):
                c=source.getpixel((x,y));key=bytes(c[:3]).hex();p.im.putpixel((x,y),tuple(bytes.fromhex(COLORS[key]))+(c[3],) if c[3] else c)
        p.pixel_source='scripts/pixel_art/quartz_geodes_2855.py';p.native_geode_recolor={'reference':ref,'colors':COLORS};result[name]=p
    return result
