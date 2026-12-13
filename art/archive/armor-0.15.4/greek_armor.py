"""User references: uncrested Corinthian cheek/nasal helmet and cast muscle cuirass.
Every item mark is an integer on the final32px grid; worn atlas uses native64x32 UV texels.
"""
from PIL import Image,ImageDraw
from pixel_art.realistic_items import Pixel
from pixel_art.distillation_revision import PALETTES

def armor(kind,chest=False):
    c=PALETTES[kind];p=Pixel(kind+' '+('Greek cast muscle cuirass, open shoulder straps and armholes, pectoral/abdominal relief, rolled rounded waist and side ties.' if chest else 'Uncrested Corinthian helmet, curved dome, two angular eye openings, central nasal, long cheek guards and flared neck.')+' Direct final32 pixel art from user-supplied silhouette references.')
    if chest:
        p.poly([(7,3),(11,3),(12,6),(19,6),(20,3),(24,3),(25,7),(23,11),(24,17),(26,25),(24,28),(20,30),(11,30),(7,28),(5,25),(7,17),(8,11),(6,7)],c[0])
        p.poly([(8,4),(10,4),(11,8),(20,8),(21,4),(23,4),(23,8),(21,11),(22,17),(24,25),(22,27),(19,28),(12,28),(9,26),(7,25),(9,17),(10,11),(8,8)],c[4])
        p.line([(8,4),(10,5),(11,8),(20,8),(21,5),(23,4)],c[6]);p.line([(10,10),(8,15),(8,19)],c[6]);p.line([(21,10),(23,15),(23,20)],c[2])
        for points,shade in [([(10,10),(14,10),(15,12),(14,15),(10,16),(9,14)],5),([(17,10),(20,10),(22,13),(21,15),(17,15),(16,13)],3)]:p.poly(points,c[shade])
        p.line([(10,16),(13,17),(15,16)],c[1]);p.line([(17,16),(20,17),(22,16)],c[1]);p.line([(11,11),(13,11)],c[6]);p.line([(18,11),(20,12)],c[5]);p.line([(15,10),(15,14)],c[3])
        p.poly([(11,19),(14,18),(15,20),(14,22),(11,22)],c[5]);p.poly([(17,18),(20,19),(20,22),(17,21)],c[3]);p.line([(12,23),(14,24),(16,23),(19,24)],c[3]);p.dot(16,25,c[1]);p.dot(16,24,c[5])
        p.line([(8,25),(10,27),(13,29),(19,29),(23,27),(25,25)],c[6]);p.line([(11,28),(14,29),(18,29),(22,27)],c[5])
        for x,y in [(8,6),(22,6),(7,20),(6,24),(23,20),(24,24)]:p.dot(x,y,c[7]);p.dot(x,y+1,c[2])
        p.line([(6,19),(5,21),(6,22)],'#49382b');p.line([(24,19),(26,21),(25,23)],'#49382b')
    else:
        p.poly([(11,2),(20,2),(25,5),(28,10),(28,17),(27,21),(29,25),(24,28),(20,29),(18,25),(18,18),(14,18),(13,26),(8,30),(3,27),(5,22),(5,15),(4,11),(6,6)],c[0])
        p.poly([(11,3),(20,3),(24,6),(26,10),(26,16),(24,20),(27,25),(22,27),(20,26),(20,17),(18,13),(12,13),(12,23),(8,28),(5,26),(7,21),(7,14),(6,10),(8,6)],c[4])
        p.poly([(10,5),(15,4),(19,4),(23,6),(24,10),(18,9),(12,10),(8,11),(8,8)],c[5]);p.line([(9,6),(12,4),(19,4)],c[6]);p.line([(23,8),(25,11),(25,15)],c[3])
        # Actual openings and continuous nasal/cheek metal, no crest or fantasy spikes.
        p.poly([(7,13),(12,14),(14,16),(11,18),(8,17)],'#251f1a');p.poly([(18,13),(24,12),(23,16),(19,18),(17,16)],'#251f1a')
        p.line([(7,12),(11,13),(14,15)],c[6]);p.line([(18,12),(23,11)],c[6]);p.poly([(14,12),(17,12),(17,22),(15,24),(14,22)],c[3]);p.line([(14,13),(14,22),(15,23)],c[6]);p.line([(16,14),(16,21)],c[4])
        p.poly([(8,19),(12,18),(11,25),(8,28),(6,26)],c[5]);p.line([(7,20),(6,25),(8,27)],c[6]);p.poly([(20,19),(23,18),(23,23),(26,25),(21,27)],c[3]);p.line([(21,19),(21,25)],c[5]);p.line([(23,27),(27,25)],c[5])
        for x,y in [(7,11),(25,17),(9,26)]:p.dot(x,y,c[7])
    p.pixel_source='scripts/pixel_art/greek_armor.py';return p

def atlas(kind):
    c=PALETTES[kind];im=Image.new('RGBA',(64,32));d=ImageDraw.Draw(im)
    # Helmet dome and sides; transparent front openings show the player's own eyes.
    d.rectangle((0,8,31,15),fill=c[3]);d.rectangle((8,0,23,7),fill=c[4]);d.line([(9,1),(14,1)],fill=c[6]);d.line([(8,0),(8,6)],fill=c[5]);d.line([(16,0),(16,7)],fill=c[2])
    d.rectangle((8,8,15,15),fill=c[4]);d.line([(9,8),(14,8)],fill=c[6]);d.line([(8,9),(10,10)],fill=c[5]);d.line([(13,10),(15,9)],fill=c[5])
    d.rectangle((9,11,10,12),fill=(0,0,0,0));d.rectangle((13,11,14,12),fill=(0,0,0,0));d.rectangle((11,10,12,14),fill=c[3]);d.line([(11,10),(11,14)],fill=c[6])
    d.line([(8,13),(8,15)],fill=c[6]);d.line([(15,13),(15,15)],fill=c[2]);d.rectangle((11,15,12,15),fill=(0,0,0,0))
    for a,b in [(0,7),(16,23),(24,31)]:d.line([(a,8),(b,8)],fill=c[5]);d.line([(a,15),(b,15)],fill=c[1]);d.line([(a+2,10),(a+2,13)],fill=c[4])
    # Sleeveless cast torso. Arms stay transparent; no medieval shoulder/sleeve armor.
    d.rectangle((16,20,39,31),fill=c[3]);d.rectangle((20,16,35,19),fill=c[4]);d.rectangle((23,16,24,19),fill=(0,0,0,0));d.line([(20,16),(22,16)],fill=c[6]);d.line([(25,16),(27,16)],fill=c[6])
    for front in [20,32]:
        d.rectangle((front,20,front+7,30),fill=c[4]);d.rectangle((front+3,20,front+4,20),fill=(0,0,0,0));d.line([(front,20),(front+2,21),(front+4,21),(front+7,20)],fill=c[6])
        d.rectangle((front+1,22,front+2,24),fill=c[5]);d.rectangle((front+5,22,front+6,24),fill=c[3]);d.line([(front,25),(front+2,26),(front+3,25)],fill=c[1]);d.line([(front+4,25),(front+5,26),(front+7,25)],fill=c[2])
        d.point((front+3,23),fill=c[3]);d.line([(front+2,27),(front+2,28)],fill=c[5]);d.line([(front+5,27),(front+5,28)],fill=c[3]);d.point((front+4,29),fill=c[1])
        d.line([(front,30),(front+2,31),(front+5,31),(front+7,30)],fill=c[6]);d.point((front,31),fill=(0,0,0,0));d.point((front+7,31),fill=(0,0,0,0))
    for x in [16,28]:d.line([(x,20),(x,30)],fill=c[2]);d.point((x+2,23),fill=c[6]);d.point((x+2,27),fill=c[6])
    return im
