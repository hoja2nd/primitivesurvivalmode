"""Explicit user exception: change colors only on exact native sand/common powder pixels."""
from pathlib import Path
from PIL import Image
from pixel_art.realistic_items import Pixel
R=Path(__file__).resolve().parents[2]
SAND_COLORS=[(28,30,32,255),(36,39,42,255),(45,49,53,255),(55,59,63,255),(65,69,74,255),(77,81,86,255)]
POWDER_COLORS=[(64,27,24,255),(111,43,34,255),(151,62,43,255),(184,87,57,255),(210,115,78,255)]
def recolor(path,colors,note):
 im=Image.open(path).convert('RGBA');original=sorted(set(im.getdata())-{(0,0,0,0)});assert len(original)==len(colors)
 mapping=dict(zip(original,colors));mapping[(0,0,0,0)]=(0,0,0,0);p=Pixel(note,im.width);p.pixel_source='scripts/pixel_art/black_sand.py'
 for y in range(im.height):
  for x in range(im.width):p.im.putpixel((x,y),mapping[im.getpixel((x,y))])
 return p
def block_designs():return {'black_sand':recolor(R/'art/references/black-sand-0.27.2/native-sand-26.3.png',SAND_COLORS,'Exact native sand256pixel layout and alpha; only the six palette colors become dark mineral sand.')}
def item_designs():return {'hematite_powder':recolor(R/'src/main/resources/assets/primitive_survival/textures/item/limestone_powder.png',POWDER_COLORS,'Exact existing common powder banks, grains, ridges and alpha; only the five colors become red hematite.')}
