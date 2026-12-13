"""Final32 integer saddle icon and opaque leather bag UVs; native seat palette."""
from PIL import Image, ImageDraw
LEATHER=['#4e2c13','#593317','#613a1d','#6f421f','#764928','#8a552e']
IRON=['#515151','#636363','#717171']
def saddle():
 im=Image.new('RGBA',(32,32));p=ImageDraw.Draw(im);a,b,c,d,e,f=LEATHER
 # Recognisable native saddle: rolled pommel, curved seat and hanging stirrup.
 p.polygon([(2,12),(4,9),(7,8),(9,10),(17,10),(20,6),(22,7),(24,13),(22,17),(16,20),(8,18),(3,16)],fill=a)
 p.polygon([(4,11),(7,10),(9,12),(17,12),(20,8),(21,9),(22,13),(18,16),(9,16),(4,14)],fill=e)
 p.line([(5,11),(7,10),(10,13),(16,13),(20,10)],fill=f)
 p.polygon([(6,15),(10,17),(18,17),(15,19),(9,18)],fill=c)
 p.line([(7,18),(6,23),(10,25),(13,23),(13,19)],fill=b,width=2)
 p.line([(6,23),(7,26),(11,27),(13,24)],fill=IRON[0],width=2)
 p.line([(7,24),(8,26),(11,26)],fill=IRON[2])
 # One compact chest behind the seat, with lid seam, two straps and metal latch.
 p.polygon([(19,16),(24,14),(29,17),(29,25),(24,28),(18,24),(18,18)],fill=a)
 p.polygon([(19,19),(24,21),(24,26),(19,23)],fill=d)
 p.polygon([(25,21),(28,19),(28,24),(25,26)],fill=b)
 p.polygon([(19,17),(24,15),(28,17),(24,20)],fill=f)
 p.line([(19,18),(24,21),(29,18)],fill=a)
 p.line([(21,17),(26,19),(26,25)],fill=c)
 p.line([(19,21),(23,23)],fill=e)
 p.rectangle((23,20,24,23),fill=IRON[0]);p.line([(23,20),(23,22)],fill=IRON[2])
 return im

def bags():
 im=Image.new('RGBA',(32,32),LEATHER[3]);p=ImageDraw.Draw(im);a,b,c,d,e,f=LEATHER
 # 0.28.60: authored clusters per actual box UV face, like the native seat.
 # Each symbol is one final texel, not a repeating fill or random grain.
 def patch(x,y,rows):
  for dy,row in enumerate(rows):
   for dx,tone in enumerate(row.replace(' ','')):im.putpixel((x+dx,y+dy),tuple(bytes.fromhex(LEATHER[int(tone)][1:]))+(255,))
 # Bridge and narrow straps: irregular, close-valued folds instead of long bands.
 patch(0,0,[
  '3344 4334 3344 3433 3443 3344 3433',
  '3433 4434 3443 4334 4433 4344 3343',
  '2334 3343 3433 3443 4334 3433 4332',
  '3233 4433 3344 4333 3443 3343 3233',
  '3343 3434 4333 3443 3344 3433 3343',
  '2333 3343 3433 4334 3334 3343 2332'])
 # Main box top, underside, and four independently shaped leather side planes.
 patch(6,0,['2333','3443','3454','3443','3343','2232'])
 patch(10,0,['2232','2333','2343','2332','2232','1221'])
 patch(0,6,['233323','344433','345443','344543','334433','233232','122122'])
 patch(6,6,['2332','3443','3454','3443','2343','2332','1221'])
 patch(10,6,['232333','334443','344543','345443','334433','223232','122122'])
 patch(16,6,['2323','3343','3443','3453','3343','2332','1212'])
 # The lifted flap has small rounded highlight clusters and a broken folded edge.
 patch(6,15,['23332','34443','34543','34454','33443','23332'])
 patch(11,15,['2232','2333','2343','2332','2232','1221'])
 patch(0,21,[
  '2334 3323 3443 3234 4332 34',
  '3343 3432 4334 3343 2343 32',
  '1222 1221 2221 2122 2122 12'])
 # Native saddle buckles are iron-grey, not the old bright brass stitching.
 p.rectangle((28,0,31,7),fill=IRON[0]);p.rectangle((29,1,30,6),fill=IRON[2]);p.rectangle((29,2,30,5),fill=a)
 return im
