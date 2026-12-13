"""Direct integer32 cooking icons, using the accepted fired bowl and restrained palettes."""
from pixel_art.realistic_items import Pixel,FIRED,vessel,special
from stew_280_data import ROASTS
from pixel_art.native_cooked import RECIPES as NATIVE_COOKED,item as native_cooked
C=['#302018','#503024','#76472e','#9b623d','#bd8755','#d2ab78','#e5c99a']
def bowl(kind):
 p=vessel('fired_bowl');p.note='Unchanged fired-clay bowl outline and body; authored water or stew surface inside the original opening.'
 if kind=='sugar_cane_juice_bowl':
  p.note='Amber-green sugar cane juice inside the preserved fired-clay bowl opening.'
  p.poly([(6,12),(9,11),(23,11),(26,12),(23,14),(10,14)],'#605237')
  p.line([(8,12),(23,12)],'#958148');p.line([(10,13),(18,13)],'#bdab62')
  p.dot(14,12,'#ddcd88');p.dot(21,13,'#756441');return p
 if kind=='poison_bowl':
  p.note='Muted olive poison inside the preserved fired-clay bowl opening.'
  p.poly([(6,12),(9,11),(23,11),(26,12),(23,14),(10,14)],'#353c23')
  p.line([(8,12),(23,12)],'#67723d');p.line([(11,13),(19,13)],'#8e9b50')
  p.dot(12,12,'#aab166');p.dot(20,13,'#4d5b34');return p
 c=['#163c59','#276b98','#539eb7'] if kind=='water_clay_bowl' else ['#3c3324','#665537','#9a8755'] if kind=='uncooked_stew' else ['#512a19','#8e4b25','#bd7739']
 p.poly([(6,12),(9,11),(23,11),(26,12),(23,14),(10,14)],c[0]);p.line([(8,12),(23,12)],c[1]);p.line([(10,13),(18,13)],c[2])
 if kind!='water_clay_bowl':
  p.line([(11,12),(13,12)],'#ba8a59');p.dot(16,13,'#748151');p.line([(20,12),(21,12)],'#c4a571')
 return p
def roast(name):
 if name in NATIVE_COOKED:return native_cooked(name)
 p=Pixel('Cooked '+name+': original integer32 culinary silhouette, bounded warm-brown palette and small charred details.')
 if name=='roasted_sunflower_seeds':
  p=special('sunflower_seeds');mapping={'#171b1c':C[0],'#343a3b':C[2],'#c7c5b3':C[4],'#eeead7':C[6],'#989c93':C[3]};colors={tuple(bytes.fromhex(k[1:]+'ff')):tuple(bytes.fromhex(v[1:]+'ff')) for k,v in mapping.items()}
  for y in range(32):
   for x in range(32):
    color=p.im.getpixel((x,y))
    if color[3]:p.im.putpixel((x,y),colors[color])
 elif name=='roasted_emmer':
  positions=[(2,7),(12,3),(21,8),(6,18),(17,19)]
  for x,y in positions:
   w,h=(7,10);p.oval((x,y,x+w,y+h),C[0]);p.oval((x+1,y+1,x+w-1,y+h-1),C[3]);p.line([(x+2,y+3),(x+2,y+h-3)],C[5]);p.line([(x+w//2,y+2),(x+w//2+1,y+h-2)],C[1]);p.dot(x+w-2,y+4,C[4])
 elif name=='roasted_chili':
  p.poly([(4,8),(8,7),(12,10),(13,17),(18,21),(27,23),(29,25),(22,27),(14,25),(7,21),(4,15)],'#30231d');p.poly([(6,10),(9,10),(10,17),(16,23),(25,25),(18,25),(10,22),(6,16)],'#813c29');p.line([(6,11),(7,16),(11,21)],'#b0673e',2);p.line([(9,16),(12,20)],'#4d2c23');p.line([(6,8),(5,4),(9,2)],'#566039',2);p.dot(20,24,'#bc7c4c')
 else:raise ValueError(name)
 p.pixel_source='scripts/pixel_art/stew.py';return p
def item_designs():
 result={n:bowl(n) for n in ['water_clay_bowl','uncooked_stew','stew','poison_bowl','sugar_cane_juice_bowl']};result.update({name:roast(name) for name,*_ in ROASTS})
 for p in result.values():
  if not hasattr(p,'pixel_source'):p.pixel_source='scripts/pixel_art/stew.py'
 return result
