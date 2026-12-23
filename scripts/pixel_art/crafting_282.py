"""A mirrored knife cutting half, and deliberately earthen retort surfaces."""
from pixel_art.realistic_items import Pixel,FIRED,OXIDE,STEEL
def spear_head():
 p=Pixel('Larger iron spearhead directly authored at 32px: broad forged blade, both narrow exposed steel bevels, thick integral tang. Bilateral symmetry about x+y=34; no rescaling; original knife unchanged.')
 p.poly([(3,29),(5,31),(18,20),(15,17)],OXIDE[0]);p.line([(5,29),(16,18)],OXIDE[2],3)
 p.poly([(31,3),(31,7),(28,15),(23,21),(20,22),(17,19),(20,12),(26,5)],OXIDE[0])
 p.poly([(29,6),(28,11),(24,17),(20,20),(18,18),(22,11),(27,6)],OXIDE[2])
 p.poly([(27,8),(24,14),(21,18),(20,17),(23,11)],OXIDE[3])
 p.line([(30,6),(28,13),(22,21)],STEEL[0],2);p.line([(30,6),(28,12),(25,17),(22,20)],STEEL[2]);p.dot(31,3,STEEL[1])
 p.dot(17,17,OXIDE[2])  # close the socket on the center of the mirrored seam
 # The ground bevel continues through the terminal cap, rather than ending in dark oxide.
 for x,y in [(x,y) for y in range(3,6) for x in range(29,32)]:p.dot(x,y,STEEL[2])
 source=p.im.copy();p.im.paste((0,0,0,0),(0,0,32,32))
 for y in range(32):
  for x in range(32):
   color=source.getpixel((x,y))
   if color[3] and x+y>=34:
    p.dot(x,y,color);a,b=34-y,34-x
    if 0<=a<32 and 0<=b<32:p.dot(a,b,color)
 p.pixel_source='scripts/pixel_art/crafting_282.py';return p
def clay(dark=False):
 p=Pixel('Fired-clay ore retort: shared pottery browns, hand-worked horizontal wheel lines and subtle fixed firing marks; no metal sheets, rivets or patina.',16)
 c=FIRED;p.rect((0,0,15,15),c[1] if dark else c[3]);p.rect((1,1,14,13),c[2] if dark else c[4]);p.line([(0,0),(15,0)],c[0] if dark else c[2]);p.line([(1,1),(14,1)],c[2] if dark else c[5]);p.line([(0,14),(15,14)],c[0] if dark else c[2]);p.line([(0,15),(15,15)],c[0] if dark else c[1])
 for points,shade in [([(2,5),(8,5)],2),([(8,6),(13,6)],3),([(3,10),(11,10)],3),([(2,3),(3,3)],5),([(11,12),(13,12)],2)]:p.line(points,c[max(0,shade-2)] if dark else c[shade])
 p.pixel_source='scripts/pixel_art/crafting_282.py';return p
def item_designs():return {'iron_spear_head':spear_head()}
