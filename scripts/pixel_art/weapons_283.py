"""Exact approved iron recolors and handle-only meteoric blade variants."""
from pathlib import Path
from PIL import Image,ImageDraw
from pixel_art.realistic_items import Pixel,OXIDE,STEEL,SPEAR_HEAD_BOUNDS
R=Path(__file__).resolve().parents[2]/'art/references/weapons-0.28.3'
BRONZE=['#302517','#5b4025','#856033','#af8643','#cfaa61','#ead08b','#fff0b5']
def rgba(c):return tuple(bytes.fromhex(c[1:]+'ff'))
def recolor(source,head_only=False):
 im=Image.open(R/(source+'.png')).convert('RGBA')
 if source=='iron_spear_head':
  from pixel_art.crafting_282 import spear_head
  im=spear_head().im
 p=Pixel('Approved iron geometry and binary alpha preserved exactly; only metal colors become the existing bronze palette.');p.im=im.copy()
 colors={rgba(c):rgba(BRONZE[min(i,6)]) for i,c in enumerate(OXIDE+STEEL)}
 for y in range(32):
  for x in range(32):
   if head_only and not(SPEAR_HEAD_BOUNDS[0]<=x<=SPEAR_HEAD_BOUNDS[2] and SPEAR_HEAD_BOUNDS[1]<=y<=SPEAR_HEAD_BOUNDS[3]):continue
   if im.getpixel((x,y)) in colors:p.im.putpixel((x,y),colors[im.getpixel((x,y))])
 p.pixel_source='scripts/pixel_art/weapons_283.py';return p
def blade(source,long=False):
 from pixel_art.meteor_palette import COLD
 original=Image.open(R/(source+'.png')).convert('RGBA');p=Pixel('Original meteoric blade shape with a cool unetched finish; only the wood grip and fittings become a simple forged tang at final integer coordinates.')
 # Forge a continuous shoulder beneath the preserved blade pixels, then overlay the tang.
 p.poly([(10,22),(13,25),(16,22),(13,20)] if long else [(12,20),(15,23),(18,20),(16,18)],'#17191a')
 p.line([(12,23),(14,21)] if long else [(14,21),(16,19)],'#343536',2)
 p.poly([(10,22),(13,25),(6,31),(4,29)] if long else [(12,20),(15,23),(8,30),(6,28)],'#17191a');p.line([(6,29),(11,24)] if long else [(8,28),(13,23)],'#343536',2)
 grip={rgba(c) for c in ['#302a23','#a99b78','#352a20','#846748','#b6a17a','#c6b58e']}
 for y in range(32):
  for x in range(32):
   c=original.getpixel((x,y))
   if c[3] and c not in grip:p.dot(x,y,COLD.get(c,c))
 p.pixel_source='scripts/pixel_art/weapons_283.py';return p
def item_designs():
 return {'bronze_axe':recolor('iron_axe'),'bronze_axe_head':recolor('iron_axe_head'),'bronze_spear_head':recolor('iron_spear_head'),**{n:recolor(n.replace('bronze','iron'),True) for n in ['bronze_spear','bronze_dart','bronze_javelin']},'meteoric_iron_knife_blade':blade('meteoric_iron_knife'),'meteoric_iron_longsword_blade':blade('meteoric_iron_longsword',True)}
