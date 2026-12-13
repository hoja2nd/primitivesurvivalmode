"""32x32 native pixel items: natural proportions and restrained material planes.

Every mark below is an authored integer-coordinate mark, at final resolution.
No reference-image input, resampling, filters, automatic dithering or randomness.
"""
from PIL import Image, ImageDraw

WOOD=['#231b16','#3b2a1e','#59402b','#775438','#956f48','#b08b60','#c9a77a']
CORD=['#392e22','#665237','#91794f','#b9a071','#d8c395']
OXIDE=['#14191c','#22282c','#30373b','#40474b','#52595c']
STEEL=['#7e878a','#a4adae','#cbd0c7','#e2e3d6']
BONE=['#3e372a','#706249','#a18e69','#c7b28b','#e2d2ad','#f3e6c9']
ROCK={
 'stone':['#25272a','#41464c','#5d656d','#78828a','#9da5a7','#bdc1b9','#dddcd0'],
 'chert':['#25282b','#40464c','#5b646c','#7e878d','#a6adae','#c9cbc2','#e0dfd1'],
 'shale':['#25272b','#3a4149','#535f6a','#72818b','#96a0a6','#bac0bd','#d1d3c9'],
 'hornfels':['#272527','#423e40','#605b5b','#7e7876','#a1998c','#bfb3a0','#d9c9ad'],
 'obsidian':['#16141e','#262332','#373344','#4e485d','#696276','#898092','#b4a9b6'],
 'quartzite':['#4d4643','#736b65','#9b9184','#b9afa0','#d6cbb8','#eadfc9','#f5ecd9'],
 'granite':['#3c3432','#5c514d','#82716a','#a18c7f','#b9a495','#d2c0aa','#e3d6bc','#43474a'],
 'basalt':['#202429','#353d43','#4b565d','#646e74','#818c8e','#a0a7a4','#b5b9ac'],
 'limestone':['#514b3c','#7e7561','#a69a80','#c4b89b','#dcd2b8','#eee5cf','#f8f0dc'],
 'sandstone':['#5a4530','#846649','#aa8860','#c4a67a','#dcc39a','#ebd6b2','#f4e4c7'],
}
CLAY=['#38231e','#58362b','#794a37','#9a6349','#b77f5d','#cf9b75','#e0b898']
FIRED=['#321e19','#563025','#7b402c','#a25b3a','#bc7c50','#d09a6b','#e1bd8e']
FIRE=['#4d211b','#8b301b','#c54a1b','#e97922','#f4ae36','#f7d963','#fff0b0']
STONE_NOTES={
 'chert':'Fine grey flint, waxy planes and overlapping conchoidal scars.',
 'shale':'Thin dark slab, stepped bedding edges and parallel fracture ribbons.',
 'hornfels':'Dense charcoal-brown contact-metamorphic stone, small angular faces.',
 'obsidian':'Nearly black volcanic glass, restrained violet-grey reflection slivers.',
 'quartzite':'Pale interlocking quartz grains, coarse light mineral clusters.',
 'granite':'Grey-pink feldspar, warm pale quartz and compact dark mica inclusions.',
 'basalt':'Dark fine-grained volcanic pebble, short sparse vesicle depressions.',
 'limestone':'Warm pale carbonate, chalky broken faces and small fossil curves.',
 'sandstone':'Buff cemented sand, grouped grains and shallow cross-bed ribbons.',
 'stone':'Weathered grey stone with irregular intersecting broken planes.',
}


class Pixel:
    def __init__(self,note,size=32,tileable=False):
        self.im=Image.new('RGBA',(size,size));self.d=ImageDraw.Draw(self.im)
        self.note=note;self.tileable=tileable;self.metal_policy=None
    def poly(self,points,c):self.d.polygon(points,fill=c)
    def line(self,points,c,w=1):self.d.line(points,fill=c,width=w)
    def rect(self,box,c):self.d.rectangle(box,fill=c)
    def oval(self,box,c):self.d.ellipse(box,fill=c)
    def dot(self,x,y,c):self.d.point((x,y),fill=c)
    def grain(self,marks,c):
        for points in marks:self.line(points,c)


def haft(p,end=(4,28),top=(20,9),w=4):
    p.line([end,top],WOOD[0],w+1)
    p.line([(end[0],end[1]-1),(top[0],top[1]-1)],WOOD[2],w-1)
    p.line([(end[0]-1,end[1]-1),(top[0]-1,top[1]-1)],WOOD[4],1)
    p.grain([[(7,25),(9,22)],[(11,19),(13,17)],[(15,15),(17,12)]],WOOD[3])
    p.line([(5,27),(6,25)],WOOD[5]);p.dot(8,24,WOOD[1])


def lash(p,x=18,y=13):
    for dx,dy in [(1,-2),(-1,1),(-3,4)]:
        p.line([(x+dx-2,y+dy-1),(x+dx+2,y+dy+2)],CORD[0],2)
        p.line([(x+dx-2,y+dy-1),(x+dx+1,y+dy+1)],CORD[3])
        p.dot(x+dx-1,y+dy-1,CORD[4])
    p.line([(x-1,y+1),(x-5,y+8)],CORD[1]);p.dot(x-5,y+9,CORD[3])


def steel_policy(p,kind,regions=None):
    p.metal_policy=dict(material='black-oxide-carbon-steel',kind=kind,
        oxide=OXIDE,exposed=STEEL,max_exposed_fraction=.30,
        exposed_regions=regions or [])


def knife(material='iron',part=False):
    iron=material=='iron';c=OXIDE if iron else ROCK[material]
    p=Pixel(('Black oxide forged knife, only a narrow ground cutting bevel is bare steel.' if iron else STONE_NOTES[material]+' Hafted stone knife.')+' Natural slim blade and wooden grip.')
    if part:
        p.poly([(6,28),(7,24),(13,17),(16,18),(11,24),(9,28)],c[0])
        p.line([(8,26),(14,20)],c[2],2)
    else:haft(p,(4,28),(15,17),4)
    p.poly([(13,17),(15,10),(24,2),(28,1),(29,4),(25,12),(19,20)],c[0])
    p.poly([(15,16),(17,10),(24,4),(27,3),(25,8),(21,14),(18,17)],c[2])
    p.poly([(17,13),(20,8),(24,5),(25,5),(23,9),(20,13)],c[3])
    if iron:
        p.grain([[(18,12),(20,10)],[(22,7),(24,6)],[(16,16),(18,15)]],c[1])
        p.line([(28,3),(27,6),(24,12),(19,18)],STEEL[0],2)
        p.line([(28,4),(26,8),(23,13),(19,18)],STEEL[2])
        p.grain([[(26,8),(25,10)],[(21,16),(20,17)]],STEEL[3])
        if not part:
            p.line([(12,17),(16,21)],OXIDE[0],2);p.line([(13,17),(16,20)],OXIDE[3]);p.dot(6,26,OXIDE[4])
        steel_policy(p,'knife')
    else:
        p.poly([(25,4),(27,3),(27,6),(23,13),(19,18),(18,17),(22,12)],c[4])
        p.grain([[(17,12),(19,12),(22,8)],[(17,15),(20,14),(22,11)],[(20,16),(23,13)]],c[1])
        p.line([(23,12),(25,8)],c[5]);p.dot(26,5,c[6])
        if not part:lash(p,13,18)
    return p


def axe(material='iron',part=False):
    iron=material=='iron';c=OXIDE if iron else ROCK[material]
    p=Pixel(('Forged black oxide axe; thin bright ground edge, dark cheek and eye.' if iron else STONE_NOTES[material]+' Irregular wedge lashed across a natural haft.'))
    if not part:haft(p,(4,28),(20,4),4)
    # Detached head has its own 25px native design box; no raster is resized.
    def coordinates(pts):return [(3+(x-13)*3//2,3+(y-3)*3//2) if part else (x,y) for x,y in pts]
    def poly(pts,col):p.poly(coordinates(pts),col)
    def line(pts,col,w=1):p.line(coordinates(pts),col,w)
    poly([(13,6),(17,3),(21,3),(24,6),(29,9),(29,12),(26,19),(23,19),(18,14),(14,12)],c[0])
    poly([(15,6),(18,5),(21,5),(24,8),(27,10),(26,14),(24,17),(20,13),(17,10)],c[2])
    poly([(16,6),(19,4),(21,5),(23,7),(21,8),(18,7)],c[3])
    poly([(20,9),(24,10),(24,13),(22,14),(19,11)],c[1])
    if iron:
        poly([(27,9),(28,10),(28,12),(25,18),(24,17),(26,13)],STEEL[0])
        line([(28,11),(27,14),(25,18)],STEEL[2]);line([(27,14),(26,16)],STEEL[3])
        line([(18,7),(20,8),(21,10)],c[4]);line([(23,11),(24,12)],c[3])
        poly([(15,6),(17,5),(19,6),(18,9),(16,9)],c[0])
        line([(16,6),(17,6)],c[2]);steel_policy(p,'axe')
    else:
        poly([(25,8),(28,10),(27,13),(25,17),(23,17),(24,12)],c[4])
        line([(27,11),(25,15)],c[5]);line([(19,6),(21,8),(20,11)],c[1])
        line([(18,9),(21,12),(23,13)],c[3]);line([(22,7),(24,9)],c[4])
        if not part:lash(p,18,10)
    return p


def hammer(material='iron',part=False):
    iron=material=='iron';c=OXIDE if iron else ROCK['stone']
    p=Pixel('Dark forged hammer with compact planar striking faces and subtle forging marks.' if iron else 'Bound irregular grey stone maul; rough facets and warm mineral inclusions.')
    if not part:haft(p,(4,28),(21,11),4)
    dx=-3 if part else 0;dy=5 if part else 0
    def poly(pts,col):p.poly([(x+dx,y+dy) for x,y in pts],col)
    def line(pts,col,w=1):p.line([(x+dx,y+dy) for x,y in pts],col,w)
    poly([(11,6),(15,2),(19,2),(29,11),(30,14),(26,18),(22,18),(12,10)],c[0])
    poly([(13,6),(16,4),(19,4),(27,12),(25,15),(22,15),(14,9)],c[2])
    poly([(14,6),(17,3),(19,4),(26,10),(24,11),(20,8)],c[3])
    poly([(24,12),(27,11),(28,13),(26,16),(24,16)],c[3])
    line([(16,6),(19,7),(20,9)],c[1]);line([(21,10),(23,12)],c[4])
    if iron:
        line([(13,6),(15,4)],c[4]);line([(26,13),(27,12)],c[4]);steel_policy(p,'hammer')
    else:
        poly([(12,6),(15,3),(18,4),(16,7),(13,8)],c[4]);poly([(25,12),(28,13),(25,16),(23,14)],c[4])
        line([(15,5),(16,4)],c[6]);line([(19,8),(21,9)],c[3])
        line([(22,11),(24,12)],'#9a8974');line([(14,9),(16,10)],'#66544a')
        if not part:lash(p,19,12)
    return p


def pickaxe(part=False):
    p=Pixel('Black oxide carbon-steel pick: dark forged center and curved arms; bare steel only at the two terminal tips.')
    if not part:haft(p,(5,28),(18,9),4)
    dy=6 if part else 0
    def poly(pts,col):p.poly([(x,y+dy) for x,y in pts],col)
    def line(pts,col,w=1):p.line([(x,y+dy) for x,y in pts],col,w)
    poly([(2,13),(4,8),(9,4),(14,2),(20,3),(25,6),(29,12),(30,16),(28,18),(25,13),(22,10),(18,8),(13,7),(8,9),(4,14)],OXIDE[0])
    poly([(5,9),(9,6),(14,4),(19,5),(24,8),(27,12),(27,14),(23,10),(18,6),(13,6),(9,7)],OXIDE[2])
    line([(8,6),(13,3),(18,4),(22,6)],OXIDE[4]);line([(10,7),(14,5),(18,6)],OXIDE[3])
    poly([(14,6),(18,7),(20,10),(18,13),(14,10)],OXIDE[0]);poly([(15,7),(17,8),(18,10),(16,11)],OXIDE[2])
    poly([(2,13),(4,9),(6,8),(5,11),(3,14)],STEEL[0]);line([(3,12),(4,10)],STEEL[2]);line([(3,13),(4,12)],STEEL[3])
    poly([(27,12),(29,14),(30,16),(28,18),(27,16),(26,14)],STEEL[0]);line([(28,14),(29,16),(28,17)],STEEL[2]);line([(29,16),(28,17)],STEEL[3])
    steel_policy(p,'pickaxe',[[2,8+dy,6,14+dy],[26,12+dy,30,18+dy]])
    return p


def rock(name,flake=False):
    c=ROCK[name];p=Pixel(STONE_NOTES[name]+(' Detached thin triangular flake.' if flake else ' Weathered irregular pebble.'))
    if flake:
        p.poly([(3,25),(7,16),(13,11),(18,4),(26,2),(29,7),(26,16),(22,22),(12,28),(6,29)],c[0])
        p.poly([(5,24),(9,17),(15,13),(20,6),(25,4),(26,8),(23,17),(19,22),(11,26)],c[2])
        p.poly([(7,21),(10,15),(16,11),(20,6),(23,5),(21,11),(16,16),(10,20)],c[3])
        p.poly([(26,5),(28,7),(25,15),(21,21),(13,26),(7,27),(14,23),(22,17)],c[4])
        p.grain([[(8,23),(12,18),(17,16),(21,11)],[(12,22),(16,19),(20,18)],[(16,13),(19,10),(23,8)]],c[1])
        p.grain([[(8,20),(11,16),(15,14)],[(17,23),(21,20),(24,15)]],c[5])
        p.dot(24,7,c[6]);p.dot(20,20,c[6])
    else:
        shape=[(2,19),(5,12),(10,7),(16,3),(23,5),(28,10),(29,18),(25,24),(19,28),(10,28),(4,24)]
        if name=='shale':shape=[(2,23),(5,16),(13,10),(20,7),(27,10),(29,16),(25,21),(15,27),(5,28)]
        if name=='basalt':shape=[(3,20),(5,11),(12,5),(20,4),(26,8),(29,15),(26,23),(20,27),(11,28),(5,25)]
        p.poly(shape,c[0]);p.poly([(4,19),(7,12),(12,8),(17,5),(22,7),(26,11),(27,17),(23,22),(18,25),(10,25),(6,22)],c[2])
        p.poly([(6,16),(9,11),(15,7),(19,6),(24,9),(22,12),(17,11),(12,14),(9,19)],c[3])
        p.poly([(7,22),(12,24),(19,22),(25,17),(26,20),(21,25),(16,27),(9,26)],c[1])
        p.poly([(12,9),(16,6),(20,7),(21,9),(17,10),(14,12)],c[4])
        if name in ('stone','hornfels','chert','obsidian'):
            p.grain([[(7,19),(10,15),(15,13),(19,14)],[(12,23),(15,19),(20,17)],[(21,11),(24,13),(23,17)]],c[1])
            p.grain([[(10,13),(13,11),(17,11)],[(15,19),(18,17),(20,17)],[(6,20),(8,18)]],c[4])
            p.grain([[(13,7),(16,6)],[(22,12),(23,13)]],c[5])
        if name=='obsidian':
            p.poly([(7,16),(10,11),(14,9),(12,13),(9,17)],c[5]);p.line([(19,20),(23,17),(24,14)],c[4]);p.dot(11,12,c[6])
        if name in ('granite','quartzite'):
            for pts in [[(8,13),(11,10),(13,12),(12,15),(9,16)],[(15,9),(18,8),(20,10),(18,13),(15,12)],[(21,15),(24,14),(25,17),(23,20),(20,18)],[(11,20),(14,18),(16,20),(14,23),(11,23)]]:
                p.poly(pts,c[4]);p.line(pts[:2],c[5]);p.dot(pts[1][0],pts[1][1],c[6])
            if name=='granite':
                for x,y in [(14,13),(8,19),(19,17),(20,23),(23,11)]:p.line([(x,y),(x+1,y)],c[7])
                p.grain([[(11,9),(12,8)],[(17,21),(18,21)]],c[3])
            # Authored adjoining mineral grains, with lit rims and occluded seams.
            for pts in [[(18,15),(19,13),(21,13),(21,15)],[(7,17),(9,16),(10,18),(8,19)],[(16,23),(18,21),(20,22),(19,24)],[(11,7),(13,7),(13,9),(11,10)]]:
                p.poly(pts,c[3]);p.line(pts[:2],c[5])
            p.grain([[(15,15),(16,14)],[(23,21),(24,20)],[(10,24),(12,24)],[(21,9),(23,10)]],c[1])
        if name in ('shale','sandstone'):
            for pts in [[(5,22),(11,19),(19,14),(24,13)],[(8,25),(16,21),(24,17)],[(8,17),(13,14),(19,11)]]:
                p.line(pts,c[1]);p.line([(x,y-1) for x,y in pts],c[4])
            p.grain([[(12,20),(14,19)],[(19,19),(21,18)],[(10,24),(11,24)]],c[5])
        if name=='basalt':
            for x,y in [(8,17),(15,11),(21,15),(14,22),(23,20)]:
                p.line([(x,y),(x+1,y)],c[1]);p.dot(x,y+1,c[3])
            p.grain([[(10,9),(13,7)],[(19,8),(21,9)],[(7,20),(8,21)]],c[4])
        if name=='limestone':
            p.line([(8,20),(11,22),(15,20),(16,17),(13,15),(11,17),(13,19),(14,18)],c[4])
            p.grain([[(9,12),(12,10),(16,10)],[(18,15),(20,14),(22,15)],[(17,23),(20,21)]],c[5])
            p.line([(7,18),(9,15)],c[3])
    return p


def branch(kind):
    p=Pixel('Naturally bent '+kind+' branch: taper, subtle bark strips, knots and a visible cut end.')
    if kind=='small':
        pts=[(3,28),(10,22),(14,16),(20,12),(27,3)]
        p.line(pts,WOOD[0],3);p.line([(x,y-1) for x,y in pts],WOOD[3],2)
        p.grain([[(5,26),(8,23)],[(15,15),(18,13)],[(23,8),(25,5)]],WOOD[5])
        p.line([(14,16),(12,11),(13,7)],WOOD[0],2);p.line([(14,15),(13,11)],WOOD[4])
        p.line([(20,12),(25,13),(28,10)],WOOD[2],2);p.dot(27,3,WOOD[6])
    else:
        w=6 if kind=='thick' else 4
        pts=[(4,28),(9,25),(14,18),(18,12),(23,8),(27,3)]
        p.line(pts,WOOD[0],w);p.line([(x,y-1) for x,y in pts],WOOD[2],w-2)
        p.line([(4,27),(8,24),(13,18),(17,12),(22,7),(26,3)],WOOD[4],2)
        p.grain([[(7,26),(10,23)],[(11,22),(13,19)],[(17,14),(18,12)],[(22,8),(25,5)]],WOOD[5])
        p.grain([[(6,29),(9,26)],[(15,18),(17,16)],[(21,11),(22,9)]],WOOD[1])
        p.line([(18,12),(16,7),(18,4)],WOOD[1],3);p.line([(17,11),(17,7),(18,5)],WOOD[3])
        p.poly([(25,3),(27,1),(29,3),(27,6)],WOOD[1]);p.line([(26,2),(28,3)],WOOD[6])
        if kind=='thick':p.line([(8,24),(10,24),(10,26),(8,27),(7,26)],WOOD[1]);p.dot(8,25,WOOD[4])
    return p


def spear(material):
    p=Pixel('Slender natural wooden spear shaft; '+('fire-darkened hardened point.' if material=='charred' else STONE_NOTES[material]+' Bound pointed head.'))
    haft(p,(2,29),(25,6),3)
    if material=='charred':
        p.poly([(22,8),(25,4),(30,1),(28,7),(25,10)],WOOD[0]);p.line([(24,7),(28,3)],WOOD[2],2);p.dot(29,2,WOOD[4])
        p.line([(21,9),(23,7)],'#4b3428')
    else:
        c=ROCK[material]
        p.poly([(20,8),(23,4),(30,1),(29,7),(26,11),(23,12)],c[0]);p.poly([(22,8),(25,5),(29,2),(27,7),(25,10)],c[2])
        p.line([(29,3),(27,7),(25,10)],c[4]);p.line([(23,7),(25,7),(26,4)],c[1]);p.dot(28,3,c[5]);lash(p,22,11)
    return p


def vessel(kind):
    c=FIRED if kind=='fired' else CLAY
    p=Pixel('Rounded '+kind+' earthenware: small elliptical opening, broad lit shoulder, shaded belly and worn lip.')
    if kind=='bowl':
        p.poly([(2,12),(6,8),(24,8),(29,12),(28,19),(24,24),(17,27),(9,25),(4,21)],c[0])
        p.poly([(4,13),(27,13),(26,19),(23,23),(17,25),(10,23),(6,20)],c[2])
        p.poly([(5,14),(11,16),(14,23),(10,22),(7,19)],c[3]);p.poly([(6,15),(9,16),(10,19),(8,19)],c[4])
        p.poly([(19,17),(26,14),(25,20),(21,23),(17,24)],c[1])
        p.oval((3,9,28,17),c[3]);p.oval((5,10,26,15),c[0]);p.line([(7,14),(14,15),(23,14)],c[1])
        p.line([(5,11),(9,9),(18,9)],c[5]);p.line([(7,12),(10,10)],c[4]);p.dot(11,10,c[6])
    else:
        p.poly([(10,3),(20,3),(23,6),(22,11),(25,14),(28,19),(27,25),(22,29),(10,29),(5,26),(3,20),(6,14),(10,11),(8,7)],c[0])
        p.poly([(11,8),(20,8),(20,12),(24,15),(26,20),(24,25),(20,27),(11,27),(7,24),(5,20),(8,15),(12,12)],c[2])
        p.poly([(10,14),(14,12),(17,14),(15,18),(15,24),(11,25),(8,22),(7,19)],c[3])
        p.poly([(10,15),(12,14),(13,16),(11,20),(9,20)],c[4]);p.line([(10,16),(11,15)],c[5]);p.dot(10,17,c[6])
        p.poly([(23,16),(26,20),(25,24),(21,27),(16,28),(19,24),(21,21)],c[1])
        p.oval((8,3,22,10),c[3]);p.oval((10,4,20,7),c[0]);p.line([(10,4),(13,3),(19,3)],c[5]);p.line([(12,7),(18,7)],c[1])
        p.grain([[(7,21),(8,23)],[(18,25),(20,24)],[(18,14),(20,15)]],c[3])
        if kind=='fired':p.line([(10,8),(19,8)],c[4]);p.dot(21,6,c[6])
    return p


def meat(deer=False,cooked=False):
    c=['#2b1c18','#4c2c20','#72412b','#975c35','#b8804b','#d4a26d','#e3c297'] if cooked else ['#361820','#601f2b','#912b3b','#b4474d','#cf6e65','#dfa08b','#efd1ae']
    p=Pixel(('Roasted' if cooked else 'Raw')+(' venison strip' if deer else ' game haunch')+': natural muscle volume, fine fibers, fat and exposed bone.')
    if not deer:
        p.line([(22,11),(27,5)],BONE[0],4);p.line([(23,10),(27,5)],BONE[3],2);p.oval((25,2,29,6),BONE[0]);p.oval((26,2,29,5),BONE[4])
        p.poly([(3,22),(5,15),(10,10),(16,8),(22,11),(25,16),(23,23),(17,28),(9,29),(4,26)],c[0])
        p.poly([(5,22),(8,16),(12,12),(17,11),(21,14),(22,18),(20,23),(15,26),(9,27)],c[2])
        p.poly([(8,18),(12,13),(17,12),(19,14),(16,16),(13,20),(9,23),(6,22)],c[3])
        p.poly([(9,16),(12,13),(15,13),(13,16),(10,19)],c[4]);p.grain([[(11,14),(13,13)],[(8,20),(10,18)]],c[5])
        p.poly([(16,18),(21,15),(22,18),(19,24),(14,26),(13,24)],c[1])
        p.grain([[(8,23),(10,21),(13,20)],[(12,24),(15,22),(17,19)],[(17,14),(19,16)]],c[4])
        if not cooked:p.line([(18,12),(21,14),(22,17)],c[6])
    else:
        p.poly([(3,24),(5,17),(11,12),(19,5),(25,3),(28,7),(28,14),(23,20),(17,25),(10,29),(5,28)],c[0])
        p.poly([(5,24),(8,18),(13,14),(21,7),(25,6),(26,10),(24,15),(20,20),(14,25),(9,27)],c[2])
        p.poly([(7,22),(11,17),(15,14),(22,8),(24,8),(23,12),(17,17),(12,22),(8,25)],c[3])
        p.grain([[(8,22),(12,17),(17,14)],[(12,24),(17,20),(21,15)],[(16,13),(20,10),(23,9)]],c[4])
        p.line([(25,5),(27,8),(26,13),(22,18),(18,22),(11,27)],c[5]);p.line([(25,6),(26,9)],c[6])
        p.grain([[(7,24),(10,22)],[(18,18),(20,16)],[(20,10),(22,8)]],c[1])
    if cooked:p.grain([[(9,23),(11,21)],[(15,17),(17,15)],[(20,11),(21,12)]],c[0])
    return p


def torch(lit):
    p=Pixel('Thin natural wood torch with tightly bound pale fibers and dark resin cap; '+('compact hot flame.' if lit else 'unlit.'))
    haft(p,(5,28),(23,7),3)
    p.poly([(18,10),(20,5),(24,4),(27,7),(25,12),(22,15)],WOOD[0]);p.poly([(20,9),(22,6),(24,6),(25,8),(23,12)],CORD[2])
    p.line([(20,8),(24,11)],CORD[4]);p.line([(19,10),(23,13)],CORD[3]);p.dot(21,6,'#a56a23')
    if lit:
        p.poly([(20,10),(18,6),(21,2),(22,0),(24,4),(27,3),(28,7),(25,12),(22,13)],FIRE[0])
        p.poly([(21,9),(20,6),(22,2),(24,6),(26,4),(26,8),(24,11)],FIRE[3])
        p.poly([(22,9),(22,6),(23,4),(24,8),(25,7),(24,10)],FIRE[5]);p.line([(23,8),(23,10)],FIRE[6])
    return p


def special(name):
    p=Pixel(name.replace('_',' ')+': natural proportions, fine authored material planes and restrained highlights.')
    if name=='antler':
        paths=[([(6,29),(10,25),(14,20),(17,14),(23,8),(26,2)],4), ([(15,19),(12,15),(12,9),(14,5)],3), ([(21,10),(25,11),(29,8)],2), ([(10,25),(6,22),(4,18)],2)]
        for pts,w in paths:p.line(pts,BONE[0],w);p.line([(x-1,y) for x,y in pts],BONE[2],max(1,w-1));p.line([(x-1,y-1) for x,y in pts],BONE[4])
        p.grain([[(7,27),(9,25)],[(15,18),(16,16)],[(23,7),(24,5)]],BONE[5])
    elif name=='plant_fiber':
        for pts in [[(4,26),(10,20),(12,11),(11,4)],[(7,29),(13,21),(16,10),(17,2)],[(13,27),(16,21),(19,13),(24,5)],[(18,28),(18,22),(24,16),(28,12)],[(8,24),(7,16),(4,12)]]:
            p.line(pts,CORD[0],2);p.line([(x-1,y) for x,y in pts],CORD[2]);p.dot(pts[-1][0],pts[-1][1],CORD[4])
        p.grain([[(9,21),(12,19)],[(13,17),(15,12)],[(20,17),(23,13)],[(8,25),(10,24)]],CORD[4])
        p.line([(8,22),(19,24)],CORD[0],2);p.line([(9,21),(19,23)],CORD[3]);p.line([(17,22),(20,27)],CORD[1])
    elif name=='rope':
        p.oval((3,4,28,26),CORD[0]);p.oval((4,5,26,24),CORD[1]);p.oval((7,8,24,23),CORD[3]);p.oval((9,10,22,21),CORD[0]);p.oval((11,12,21,19),CORD[2]);p.oval((13,13,19,18),(0,0,0,0))
        p.line([(23,20),(27,24),(26,29),(22,28)],CORD[0],3);p.line([(23,20),(26,24),(25,28)],CORD[2],2)
        for x,y in [(6,8),(10,5),(15,5),(21,6),(24,9),(25,14),(22,19),(17,22),(12,22),(7,19),(5,14)]:
            p.line([(x,y),(x+1,y+2)],CORD[4]);p.line([(x+2,y),(x+2,y+2)],CORD[1])
        p.grain([[(10,9),(12,8)],[(15,9),(17,9)],[(9,15),(9,17)],[(17,19),(19,18)],[(25,25),(24,26)]],CORD[4]);p.dot(22,28,CORD[3])
    elif name=='resin':
        c=['#3d2415','#683a17','#96551b','#ba7c27','#d59d3a','#e9be60','#f7dda0']
        p.poly([(3,22),(6,14),(11,11),(14,4),(20,3),(24,9),(28,14),(29,22),(25,27),(17,29),(9,27)],c[0])
        p.poly([(5,21),(8,15),(13,13),(16,6),(20,5),(22,11),(26,16),(26,22),(22,26),(15,27),(9,25)],c[2])
        p.poly([(8,18),(13,14),(16,7),(19,6),(18,13),(14,18),(10,23),(7,22)],c[3]);p.poly([(19,14),(22,12),(25,16),(24,20),(20,23),(18,19)],c[1])
        p.grain([[(11,16),(14,13),(16,8)],[(20,8),(21,11)],[(25,19),(24,22),(22,24)]],c[5]);p.line([(13,14),(15,11)],c[6]);p.dot(9,21,c[4])
    elif name in ('metal_nail','iron_piece'):
        if name=='metal_nail':
            p.poly([(4,28),(6,23),(22,7),(19,5),(22,1),(29,7),(26,11),(23,9),(8,26)],OXIDE[0]);p.line([(6,25),(23,7)],OXIDE[3],2);p.line([(7,24),(22,8)],STEEL[0]);p.poly([(21,4),(23,3),(27,7),(25,9)],OXIDE[3]);p.line([(22,3),(25,5)],STEEL[0])
        else:
            c=ROCK['stone'];p.poly([(3,22),(6,15),(11,12),(12,7),(19,3),(25,8),(28,16),(24,23),(17,27),(8,28)],c[0]);p.poly([(5,21),(8,16),(14,14),(14,8),(19,6),(23,9),(25,16),(21,22),(15,24),(9,26)],c[2]);p.poly([(9,17),(15,13),(16,8),(19,6),(22,9),(19,13),(13,18)],c[4]);p.poly([(17,19),(24,15),(24,20),(20,23),(15,24)],c[1]);p.line([(16,9),(18,7),(20,8)],c[5]);p.grain([[(8,22),(10,20)],[(19,18),(21,17)]],c[3])
    elif name in ('hematite','iron_bloom','iron_sand'):
        rust=['#271f1c','#472920','#713726','#984a31','#b96743','#cf8b60','#e0ac7c'];metal=OXIDE
        p.poly([(2,22),(5,13),(11,8),(15,3),(22,5),(28,13),(29,21),(24,26),(17,29),(8,27)],rust[0]);p.poly([(4,21),(7,14),(13,10),(16,5),(21,7),(25,14),(26,20),(22,24),(16,27),(9,25)],rust[2])
        if name=='iron_sand':
            p.poly([(3,24),(9,17),(15,12),(19,11),(24,17),(29,23),(26,27),(13,29),(6,28)],metal[0]);p.poly([(6,24),(11,19),(17,14),(21,17),(26,23),(23,25),(14,27)],metal[1])
            for pts in [[(8,23),(10,22)],[(12,20),(14,20)],[(17,16),(18,17)],[(20,21),(21,21)],[(17,24),(18,24)],[(24,24),(25,23)],[(10,26),(11,26)]]:p.line(pts,metal[3]);p.dot(pts[0][0],pts[0][1]-1,metal[4])
        else:
            p.poly([(6,19),(9,13),(14,11),(17,6),(20,8),(18,14),(12,18),(8,23)],rust[3]);p.grain([[(8,17),(10,14),(13,13)],[(14,10),(16,7)],[(18,23),(22,21)],[(9,24),(12,25)]],rust[4])
            if name=='hematite':
                p.poly([(19,10),(23,10),(26,15),(25,20),(22,22),(20,17)],metal[1]);p.poly([(20,11),(23,12),(24,15),(22,16)],metal[3]);p.line([(21,12),(22,13)],metal[4]);p.poly([(6,22),(9,20),(13,21),(14,24),(10,26),(7,25)],metal[1]);p.line([(8,22),(10,21),(12,22)],metal[3])
            else:
                for pts in [[(8,15),(11,10),(15,12),(13,18),(9,19)],[(18,9),(21,8),(25,13),(23,18),(19,16)],[(14,22),(19,19),(23,21),(20,25),(15,26)]]:
                    p.poly(pts,metal[1]);p.line(pts[:2],metal[3]);p.dot(pts[1][0],pts[1][1],metal[4])
                p.line([(10,13),(12,12)],STEEL[0]);p.line([(19,22),(20,21)],STEEL[0])
    elif name=='kindling':
        for pts in [[(3,24),(11,17),(24,5)],[(7,29),(16,22),(28,13)],[(3,14),(12,20),(23,27)]]:
            p.line(pts,WOOD[0],4);p.line([(x,y-1) for x,y in pts],WOOD[3],2);p.line(pts[:2],WOOD[4])
        p.poly([(9,14),(12,12),(22,20),(21,23)],WOOD[5]);p.line([(11,14),(19,20)],WOOD[2]);p.line([(17,21),(19,23)],WOOD[6])
    elif name=='wooden_wedge':
        p.poly([(4,28),(7,17),(10,8),(19,2),(27,8),(25,13),(17,28)],WOOD[0]);p.poly([(6,26),(9,17),(12,9),(19,4),(24,8),(18,14),(15,26)],WOOD[3]);p.poly([(12,9),(19,4),(24,8),(18,13)],WOOD[5]);p.poly([(18,14),(25,10),(22,18),(17,26),(15,27)],WOOD[1]);p.grain([[(11,13),(9,19),(7,24)],[(14,14),(12,19),(11,24)],[(18,7),(21,8)]],WOOD[4]);p.line([(12,10),(15,7)],WOOD[6])
    elif name=='sunflower_seeds':
        for x,y in [(6,3),(17,3),(23,13),(11,15),(3,21),(17,23)]:
            p.poly([(x,y+2),(x+2,y),(x+5,y+2),(x+4,y+5),(x+1,y+7),(x,y+4)],'#292723');p.line([(x+1,y+2),(x+2,y+4),(x+1,y+5)],BONE[3]);p.line([(x+3,y+1),(x+4,y+3)],BONE[1]);p.dot(x+1,y+1,BONE[5])
    elif name=='ember':
        p.poly([(3,23),(6,16),(12,12),(21,13),(27,19),(29,24),(24,28),(13,29),(6,27)],OXIDE[0]);p.poly([(5,23),(9,17),(14,15),(21,16),(26,21),(25,25),(18,27),(10,26)],OXIDE[2]);p.poly([(10,17),(15,14),(20,16),(17,20),(12,22),(8,21)],OXIDE[1]);p.line([(6,23),(12,21),(17,23),(23,20)],FIRE[2],2);p.line([(8,23),(12,22),(16,24)],FIRE[4]);p.line([(14,15),(16,19),(21,20),(25,24)],FIRE[3]);p.line([(16,19),(19,20)],FIRE[5]);p.grain([[(8,19),(10,18)],[(19,25),(22,24)]],OXIDE[4])
    elif name=='bellows':
        leather=['#2b201a','#4a3022','#69472e','#8a633d','#ac8552','#c8a477']
        p.poly([(3,23),(5,15),(11,9),(17,8),(23,13),(24,19),(19,25),(13,29),(6,28)],leather[0]);p.poly([(5,22),(8,16),(12,12),(17,11),(21,14),(21,19),(16,24),(12,26),(7,25)],leather[2]);p.poly([(8,19),(12,14),(16,12),(19,14),(16,17),(13,21),(9,23)],leather[3]);p.line([(5,23),(10,27),(16,25),(22,19)],WOOD[4],2)
        p.grain([[(8,23),(10,24)],[(13,25),(15,24)],[(18,22),(19,20)],[(10,15),(12,13)]],leather[5]);p.line([(9,18),(12,16),(16,16)],leather[1])
        p.poly([(19,11),(24,5),(28,2),(30,4),(25,10),(23,14)],OXIDE[0]);p.line([(21,11),(26,5),(28,4)],OXIDE[3],2);p.line([(25,7),(28,4)],STEEL[0]);p.line([(11,10),(7,4),(9,2),(16,8)],WOOD[0],3);p.line([(11,9),(8,4),(9,3),(15,8)],WOOD[3])
    elif name=='bow_drill':
        p.poly([(2,27),(5,24),(26,24),(29,27),(27,29),(4,29)],WOOD[0]);p.poly([(4,26),(7,25),(25,25),(27,27),(5,27)],WOOD[3]);p.grain([[(8,26),(12,26)],[(19,26),(23,26)]],WOOD[5])
        p.line([(16,7),(17,25)],WOOD[0],3);p.line([(15,8),(16,24)],WOOD[4]);p.poly([(12,6),(13,3),(17,2),(20,4),(20,7),(17,9),(13,8)],ROCK['stone'][0]);p.poly([(14,4),(17,3),(19,5),(17,7),(14,7)],ROCK['stone'][3]);p.dot(15,4,ROCK['stone'][5])
        p.line([(3,22),(4,15),(8,11),(13,10),(20,14),(27,21)],WOOD[0],3);p.line([(4,21),(5,15),(8,12),(13,11),(20,15),(26,21)],WOOD[3]);p.line([(4,22),(16,17),(27,22)],CORD[3]);p.line([(15,16),(17,18),(16,20)],CORD[1])
    elif name=='sand_separator':
        p.poly([(2,13),(7,8),(20,3),(28,9),(30,17),(26,24),(13,29),(4,24)],WOOD[0]);p.poly([(4,13),(9,9),(20,5),(27,10),(26,17),(14,24),(6,21)],WOOD[2]);p.poly([(6,13),(19,7),(25,10),(23,15),(14,20),(7,18)],CORD[1]);p.line([(3,13),(6,10),(20,4),(28,10)],WOOD[4],2);p.line([(5,22),(13,26),(25,21),(28,15)],WOOD[3],2)
        for pts in [[(8,13),(16,17)],[(12,11),(20,15)],[(16,9),(23,13)],[(8,16),(18,10)],[(12,18),(23,12)]]:p.line(pts,CORD[3])
        p.grain([[(5,16),(6,20)],[(15,24),(21,21)],[(10,8),(15,6)]],WOOD[5])
    elif name=='primitive_shield':
        p.poly([(5,3),(25,3),(27,8),(26,20),(22,25),(16,30),(9,26),(4,20),(3,8)],WOOD[0]);p.poly([(6,5),(24,5),(25,9),(24,19),(21,23),(16,27),(10,23),(6,18),(5,9)],WOOD[2])
        for x in [9,14,20]:p.line([(x,5),(x,23 if x!=14 else 26)],WOOD[1]);p.line([(x+1,6),(x+1,20)],WOOD[3])
        p.grain([[(7,7),(7,14)],[(12,9),(12,17)],[(17,6),(17,13)],[(22,12),(22,18)],[(11,22),(12,24)]],WOOD[4]);p.line([(5,10),(25,10)],OXIDE[0],3);p.line([(6,9),(25,9)],OXIDE[3]);p.line([(8,21),(23,21)],OXIDE[0],2)
        for x,y in [(7,9),(23,9),(10,21),(21,21)]:p.dot(x,y,STEEL[0])
    elif name=='fiber_bed':
        p.poly([(1,15),(20,5),(30,11),(30,22),(11,29),(2,24)],WOOD[0]);p.poly([(3,15),(20,7),(28,11),(11,20)],CORD[3]);p.poly([(11,21),(28,13),(28,19),(11,26)],CORD[1]);p.poly([(3,17),(10,21),(10,26),(4,22)],CORD[0]);p.line([(4,15),(20,7),(26,10)],CORD[4]);p.line([(12,23),(27,16)],CORD[2]);p.rect((3,23,5,28),WOOD[2]);p.rect((26,20,28,24),WOOD[2])
        for pts in [[(6,15),(10,17)],[(10,13),(15,16)],[(14,11),(19,14)],[(18,9),(23,12)],[(8,15),(17,11)],[(12,17),(23,11)]]:p.line(pts,CORD[1])
        p.poly([(4,14),(9,11),(15,14),(10,17)],CORD[4]);p.line([(6,14),(9,12)],BONE[4])
    elif name in ('small_hearth','large_hearth'):
        c=CLAY if name=='small_hearth' else FIRED
        p.poly([(2,17),(5,9),(11,5),(21,4),(27,10),(30,22),(27,26),(20,29),(8,28),(2,24)],c[0]);p.poly([(4,17),(7,10),(12,7),(20,6),(25,11),(27,21),(25,25),(19,27),(9,26),(4,23)],c[2]);p.poly([(7,12),(12,7),(20,6),(24,10),(19,12),(12,11)],c[3]);p.line([(8,11),(12,8),(17,7)],c[4]);p.poly([(23,14),(27,21),(25,25),(20,27),(21,22)],c[1])
        if name=='large_hearth':
            for pts in [[(5,13),(12,15),(25,12)],[(4,19),(10,21),(27,18)],[(6,25),(17,27),(26,23)]]:p.line(pts,c[0])
            p.grain([[(8,14),(8,18)],[(17,13),(18,16)],[(24,20),(24,24)],[(13,23),(13,26)]],c[1])
            p.grain([[(6,14),(9,15)],[(20,17),(24,16)],[(8,25),(11,26)]],c[4])
        else:p.grain([[(6,16),(7,13)],[(9,25),(12,26)],[(20,11),(23,13)],[(25,20),(24,23)]],c[3])
        p.poly([(8,19),(10,15),(15,13),(20,16),(22,20),(21,25),(8,25)],c[0]);p.poly([(10,19),(12,16),(16,15),(19,18),(20,23),(10,23)],'#241b18');p.poly([(10,23),(11,19),(13,21),(15,17),(17,21),(19,19),(20,23)],FIRE[2]);p.line([(12,22),(13,20),(15,22),(16,19),(17,22)],FIRE[4]);p.dot(16,22,FIRE[6])
    else:raise ValueError(name)
    return p


def item_designs():
    items={name+'_pebble':rock(name) for name in ROCK}
    for name in ['chert','hornfels','obsidian','quartzite']:items[name+'_flake']=rock(name,True)
    for material,prefix in [('chert','stone'),('obsidian','obsidian'),('iron','iron')]:items[prefix+'_knife']=knife(material);items[prefix+'_axe']=axe(material)
    items.update(stone_hammer=hammer('stone'),iron_hammer=hammer(),iron_pickaxe=pickaxe(),iron_pickaxe_head=pickaxe(True),iron_axe_head=axe(part=True),iron_hammer_head=hammer(part=True),iron_knife_blade=knife(part=True))
    for name,material in [('stone_spear','chert'),('obsidian_spear','obsidian'),('fire_hardened_spear','charred')]:items[name]=spear(material)
    for name,kind in [('small_branch','small'),('branch','medium'),('thick_branch','thick')]:items[name]=branch(kind)
    for name,kind in [('clay_bowl','bowl'),('clay_pot','clay'),('fired_pot','fired')]:items[name]=vessel(kind)
    items['torch']=torch(True);items['unlit_torch']=torch(False)
    for name,deer,cooked in [('game_meat',False,False),('venison',True,False),('cooked_game_meat',False,True),('cooked_venison',True,True)]:items[name]=meat(deer,cooked)
    for name in ['antler','plant_fiber','rope','resin','iron_piece','metal_nail','hematite','iron_bloom','iron_sand','kindling','wooden_wedge','sunflower_seeds','ember','bellows','bow_drill','sand_separator','primitive_shield','fiber_bed','small_hearth','large_hearth']:items[name]=special(name)
    return items
