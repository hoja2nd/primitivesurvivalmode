"""Two new32px flour/dough designs authored at integer cells."""
from PIL import Image,ImageDraw
from pixel_art.realistic_items import Pixel
# Warm whole-grain flour and an unbaked folded lump. Every mark uses final integer cells.
palette=['#00000000','#665342','#89735a','#aa9474','#c3af8a','#d7c59f','#e6d7b7','#f2e8cc','#fcf4dd']
def canvas():
    im=Image.new('RGBA',(32,32));return im,ImageDraw.Draw(im)
flour,d=canvas()
d.polygon([(3,24),(5,21),(8,20),(10,17),(13,15),(16,11),(19,10),(22,13),(23,17),(26,19),(27,22),(30,24),(29,27),(23,29),(11,29),(5,27)],fill=palette[1])
d.polygon([(5,24),(8,21),(12,20),(14,16),(18,12),(20,12),(22,17),(25,20),(26,24),(28,25),(22,27),(12,27),(7,26)],fill=palette[4])
d.polygon([(8,23),(13,19),(16,15),(19,12),(21,16),(20,18),(24,22),(20,24),(13,25)],fill=palette[6])
d.line([(5,25),(11,27),(21,27),(27,25)],fill=palette[3])
for x,y,c in [(7,24,5),(10,22,7),(12,24,5),(14,20,7),(16,17,8),(18,14,7),(20,15,5),(22,20,7),(24,23,5),(19,23,8),(16,24,7),(13,26,3),(8,26,3),(25,26,3),(3,28,3),(1,26,4),(29,29,4),(27,30,3),(9,30,5),(22,30,4),(17,28,5)]:d.point((x,y),fill=palette[c])
dough,d=canvas()
d.polygon([(3,19),(5,13),(10,9),(18,6),(24,7),(28,12),(29,19),(27,24),(21,28),(12,28),(6,25),(3,22)],fill=palette[1])
d.polygon([(5,18),(7,13),(12,10),(19,8),(24,9),(27,13),(27,20),(24,24),(19,26),(11,26),(6,23)],fill=palette[4])
d.polygon([(6,17),(9,12),(15,10),(21,9),(25,11),(26,16),(23,20),(18,22),(11,22),(7,20)],fill=palette[6])
d.polygon([(9,15),(13,11),(20,10),(23,11),(22,14),(18,16),(13,18),(8,18)],fill=palette[7])
d.line([(8,21),(13,22),(19,20),(23,17)],fill=palette[3],width=1)
d.line([(9,20),(14,21),(20,18),(23,15)],fill=palette[5],width=1)
d.line([(11,25),(17,25),(23,22)],fill=palette[3])
for x,y,c in [(8,15,8),(13,12,8),(18,11,8),(24,14,7),(6,20,5),(12,23,5),(20,23,5),(25,20,5),(10,17,6),(16,15,6)]:d.point((x,y),fill=palette[c])

def item_designs():
    result={}
    for name,im,note in [("emmer_flour",flour,"Whole-grain emmer flour with pale ivory planes and authored loose grains."),("bread_dough",dough,"Unbaked pale dough lump with a shallow folded seam and soft material planes.")]:
        p=Pixel(note);p.im=im.copy();p.pixel_source="scripts/pixel_art/bread.py";result[name]=p
    return result
