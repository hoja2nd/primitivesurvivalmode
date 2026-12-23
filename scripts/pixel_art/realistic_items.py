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
 'obsidian':['#090a0f','#101016','#1d1c24','#302e38','#514b5c','#8a8394','#d4cedc'],
 'quartzite':['#4d4643','#736b65','#9b9184','#b9afa0','#d6cbb8','#eadfc9','#f5ecd9'],
 'granite':['#3c3432','#5c514d','#82716a','#a18c7f','#b9a495','#d2c0aa','#e3d6bc','#43474a'],
 'basalt':['#202429','#353d43','#4b565d','#646e74','#818c8e','#a0a7a4','#b5b9ac'],
 'limestone':['#514b3c','#7e7561','#a69a80','#c4b89b','#dcd2b8','#eee5cf','#f8f0dc'],
 'sandstone':['#5a4530','#846649','#aa8860','#c4a67a','#dcc39a','#ebd6b2','#f4e4c7'],
}
# The reference's warm grey-brown flint is confined to the two raw chert items.
# Hafted tools and attached spear heads keep their approved independent palette.
CHERT_MATERIAL=['#302928','#443a37','#5b504b','#776b63','#94877a','#b2a392','#c5b8a4']
CLAY=['#38231e','#58362b','#794a37','#9a6349','#b77f5d','#cf9b75','#e0b898']
# Shared policy: every unfired clay article uses the original unfired panning-dish palette.
UNFIRED_CLAY=['#302d29','#49453e','#6b6358','#898071','#b0a48d','#c1b59a','#d2c5aa']
FIRED=['#321e19','#563025','#7b402c','#a25b3a','#bc7c50','#d09a6b','#e1bd8e']
FIRE=['#4d211b','#8b301b','#c54a1b','#e97922','#f4ae36','#f7d963','#fff0b0']
STONE_NOTES={
 'chert':'Fine grey flint, waxy planes and overlapping conchoidal scars.',
 'shale':'Thin dark slab, stepped bedding edges and parallel fracture ribbons.',
 'hornfels':'Dense charcoal-brown contact-metamorphic stone, small angular faces.',
 'obsidian':'Nearly black volcanic glass, subdued violet fracture planes and narrow glossy grey-violet reflections.',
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


def lash(p,x=18,y=13,wraps=3,tail=True):
    for dx,dy in [(1,-2),(-1,1),(-3,4)][:wraps]:
        p.line([(x+dx-2,y+dy-1),(x+dx+2,y+dy+2)],CORD[0],2)
        p.line([(x+dx-2,y+dy-1),(x+dx+1,y+dy+1)],CORD[3])
        p.dot(x+dx-1,y+dy-1,CORD[4])
    if tail:p.line([(x-1,y+1),(x-5,y+8)],CORD[1]);p.dot(x-5,y+9,CORD[3])


def cross_lash(p):
    # User-marked binding: a long upright wrap crossed by a shallow diagonal wrap.
    p.line([(15,2),(18,15)],CORD[0],3)
    p.line([(15,2),(18,15)],CORD[3])
    p.line([(15,2),(16,6)],CORD[4])
    p.line([(12,10),(23,4)],CORD[0],3)
    p.line([(12,10),(23,4)],CORD[3])
    p.line([(14,9),(18,7)],CORD[4]);p.dot(16,8,CORD[2])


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
            # A flush ferrule, ending inside the outline of the blade heel.
            p.poly([(11,18),(13,16),(17,18),(15,20),(13,20)],OXIDE[0])
            p.line([(12,17),(14,19)],OXIDE[3]);p.dot(15,19,OXIDE[2]);p.dot(6,26,OXIDE[4])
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
        if not part:
            if material=='obsidian':cross_lash(p)
            else:lash(p,18,10)
    if iron and not part:p.dot(19,2,(0,0,0,0))  # Remove only the stray brown pixel above the eye.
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
    p=Pixel('Carbon-steel pick: shallow symmetric arms perpendicular to the diagonal haft, black oxide body and gently sloping bare terminal tips.')
    if not part:haft(p,(4,28),(18,7),4)
    dy=4 if part else 0
    # Local head axis (3,2) is perpendicular to the haft axis (-2,3).
    # Map authored vector coordinates onto final integer pixels; no raster rotation.
    def coordinates(pts):return [(17+round((3*u-2*v)/3.6),8+dy+round((2*u+3*v)/3.6)) for u,v in pts]
    def poly(pts,col):p.poly(coordinates(pts),col)
    def line(pts,col,w=1):p.line(coordinates(pts),col,w)
    half=[(-15,0),(-13,-1),(-8,-2),(-2,-2),(-2,1),(-8,0),(-12,1)]
    for mirror in (False,True):
        def pts(path):return [(-u if mirror else u,v) for u,v in path]
        poly(pts(half),OXIDE[0])
        poly(pts([(-12,-1),(-8,-1),(-2,-1),(-2,0),(-8,0)]),OXIDE[2])
        line(pts([(-10,-1),(-7,-1),(-3,-1)]),OXIDE[4])
        poly(pts([(-15,0),(-13,-1),(-11,-1),(-13,0)]),STEEL[0])
        line(pts([(-14,0),(-12,-1)]),STEEL[2]);line(pts([(-15,0),(-14,0)]),STEEL[3])
    poly([(-3,-2),(3,-2),(3,4),(-3,4)],OXIDE[0])
    poly([(-2,-1),(2,-1),(2,3),(-2,3)],OXIDE[2]);line([(-2,-1),(2,-1)],OXIDE[4])
    line([(-1,0),(-1,2)],OXIDE[0]);line([(1,0),(1,2)],OXIDE[3])
    steel_policy(p,'pickaxe',[[2,0+dy,8,5+dy],[24,13+dy,30,21+dy]])
    return p


def chert_pebble():
    p=Pixel('Photo-referenced angular brown-grey chert chunk: broad waxy shell fracture, overlapping dark scars, thin weathered brown back and chipped edges. Authored directly at32x32; no chalky ring or random noise.')
    c=CHERT_MATERIAL;weather=['#514132','#75604a','#9c8464']
    # Protruding weathered back, then a thick irregular slab with a broad broken face.
    p.poly([(6,2),(11,5),(17,5),(23,7),(29,11),(30,16),(28,24),(23,28),(16,30),(7,28),(3,24),(2,13),(5,11)],c[0])
    p.poly([(6,3),(11,6),(17,6),(22,8),(28,11),(26,14),(18,11),(10,10),(5,12)],c[1])
    p.poly([(6,3),(10,6),(10,9),(6,11),(5,10)],weather[0])
    p.line([(7,4),(8,7),(7,9)],weather[1]);p.line([(9,6),(10,7)],weather[2])
    p.poly([(11,7),(18,7),(25,10),(28,13),(25,17),(20,13),(15,11),(9,12)],c[2])
    p.line([(12,8),(17,8),(21,10)],c[3]);p.line([(16,8),(18,9)],c[4])
    # The main conchoidal surface is a shallow rounded scoop, not a noisy pebble.
    p.poly([(3,13),(8,11),(14,11),(20,14),(23,18),(22,23),(18,27),(10,28),(5,25),(3,22)],c[2])
    p.poly([(4,14),(9,12),(14,12),(18,14),(20,18),(19,22),(15,25),(9,26),(5,23)],c[3])
    p.poly([(5,15),(9,13),(14,13),(17,15),(14,15),(10,14),(7,16),(5,20)],c[4])
    p.line([(4,16),(4,21),(6,24),(9,25)],c[4])
    p.line([(7,17),(9,15),(12,15)],c[3]);p.line([(9,23),(12,24),(16,23)],c[4])
    p.line([(11,24),(13,24)],c[5])
    # Overlapping darker fracture cups and short glints define the lower/right break.
    p.poly([(19,15),(24,14),(28,16),(28,20),(25,23),(22,22),(22,19)],c[1])
    p.poly([(23,16),(27,15),(28,18),(26,21),(24,20)],c[2])
    p.line([(28,16),(27,20),(26,21)],c[4]);p.dot(27,17,c[5])
    p.poly([(17,24),(20,21),(24,23),(26,25),(23,27),(20,26)],c[0])
    p.poly([(18,25),(20,23),(22,24),(21,26)],c[2])
    p.line([(20,23),(22,24)],c[4]);p.dot(20,24,c[6])
    p.poly([(24,26),(27,22),(28,23),(26,27),(22,29),(20,28)],c[2])
    p.line([(25,26),(27,24)],c[3])
    p.poly([(4,24),(7,24),(8,26),(12,27),(15,28),(11,29),(7,27)],c[1])
    p.line([(5,24),(7,25)],c[4]);p.dot(7,25,c[5])
    p.line([(8,28),(10,28)],weather[1]);p.line([(14,28),(17,29)],weather[0])
    p.dot(15,27,weather[2]);p.line([(24,11),(25,12)],weather[1])
    return p


def rock(name,flake=False):
    if name=='chert' and not flake:return chert_pebble()
    c=CHERT_MATERIAL if name=='chert' and flake else ROCK[name]
    note='Warm brown-grey chert matching the reference; existing flake silhouette and every fracture mark retained, palette only.' if name=='chert' and flake else STONE_NOTES[name]
    p=Pixel(note+(' Detached thin triangular flake.' if flake else ' Weathered irregular pebble.'))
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


def plain_wooden_spear(charred=False):
    p=Pixel('Extra-slender straight wooden spear with contrasting lit grain and dark underside, simple whittled point and no barbs; '+('the complete point above the user-marked boundary is near-black charcoal.' if charred else 'natural wood at the point.'))
    # One straight rod with a continuously narrowing point. No attached blade or side notches.
    p.poly([(2,29),(3,30),(23,10),(30,1),(22,9)],WOOD[0])
    p.line([(3,29),(22,10)],WOOD[2])
    p.line([(2,29),(22,9)],WOOD[4])
    p.line([(6,25),(10,21)],WOOD[5]);p.line([(12,21),(18,15)],WOOD[1])
    # Pale, long shaving planes end in a single point rather than a wide arrowhead.
    p.poly([(22,9),(25,6),(29,2),(26,7),(23,10)],WOOD[4])
    p.line([(23,9),(28,4)],WOOD[5]);p.line([(24,7),(28,3)],WOOD[6])
    # Fill only the two empty terminal cells marked in the user's reference.
    p.dot(29,3,WOOD[4]);p.dot(28,5,WOOD[4])
    if charred:
        charcoal={WOOD[0]:'#030405',WOOD[1]:'#050607',WOOD[2]:'#08090a',WOOD[3]:'#0b0c0e',WOOD[4]:'#0f1012',WOOD[5]:'#141518',WOOD[6]:'#191a1d'}
        # Recolor only existing terminal pixels, keeping the complete alpha silhouette identical.
        for y in range(32):
            for x in range(32):
                if x-y<12:continue
                color=p.im.getpixel((x,y))
                if color[3]:
                    source='#%02x%02x%02x'%color[:3]
                    p.dot(x,y,charcoal[source])
    else:
        p.dot(30,1,WOOD[4])  # The ordinary spear's terminal pixel must read as wood.
    return p


SPEAR_HEAD_BOUNDS=(20,0,31,12)


def spear_binding(p):
    # Locked shared joint: future material variants must not move or redraw this wrap.
    lash(p,20,11,wraps=1,tail=False)


def spear_head(material):
    p=Pixel('Material-specific spear point; all coordinates confined to the head region.')
    if material=='iron':
        c=['#14191c','#30373b','#7e878a','#cbd0c7']
        p.poly([(21,10),(23,5),(30,1),(29,6),(25,11)],c[0])
        p.poly([(23,8),(25,5),(29,2),(27,7),(25,9)],c[1])
        p.line([(29,3),(27,7),(25,9)],c[2]);p.dot(28,4,c[3])
        # Both cutting edges are ground to bare steel; the center retains black oxide.
        p.line([(28,2),(25,4),(23,7)],c[2]);p.dot(26,3,c[3])
    else:
        c=ROCK[material]
        p.poly([(20,8),(23,4),(30,1),(29,7),(26,11),(23,12)],c[0]);p.poly([(22,8),(25,5),(29,2),(27,7),(25,10)],c[2])
        p.line([(29,3),(27,7),(25,10)],c[4]);p.line([(23,7),(25,7),(26,4)],c[1]);p.dot(28,3,c[5])
    left,top,right,bottom=SPEAR_HEAD_BOUNDS
    assert all(left<=x<=right and top<=y<=bottom for y in range(32) for x in range(32) if p.im.getpixel((x,y))[3]),'A new spear point escaped its permitted region'
    return p


def spear(material):
    if material=='charred':return plain_wooden_spear(True)
    p=Pixel('Shared contrasting wooden spear shaft and one fixed upper wrap; only the '+material+' point varies.')
    haft(p,(2,29),(25,6),3)
    head=spear_head(material)
    for y in range(32):
        for x in range(32):
            color=head.im.getpixel((x,y))
            if color[3]:p.dot(x,y,color)
    spear_binding(p)
    return p


def vessel(kind):
    c=FIRED if kind in ('fired','fired_bowl') else UNFIRED_CLAY
    p=Pixel('Rounded '+kind+' earthenware: small elliptical opening, broad lit shoulder, shaded belly and worn lip.')
    if kind in ('bowl','fired_bowl'):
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
        # Restore the 0.7.5 haft/bundle above; lift only the flame to its top-right end.
        p.poly([(22,10),(20,7),(21,3),(23,0),(25,3),(28,1),(29,5),(28,9),(25,12),(23,12)],FIRE[1])
        p.poly([(23,10),(22,7),(23,3),(25,6),(27,3),(27,7),(25,10)],FIRE[3])
        p.poly([(23,8),(24,5),(25,8),(26,6),(26,9),(24,11)],FIRE[4])
        p.poly([(24,10),(23,8),(24,7),(25,9)],FIRE[5]);p.dot(24,9,FIRE[6])
    return p


def mineral_sand(p,c):
    """Authored low powder mound and contour-following grains, shared by iron sand and placer gold."""
    p.poly([(2,25),(5,22),(8,20),(10,16),(14,13),(18,12),(22,17),(25,19),(29,24),(28,27),(22,29),(9,29),(3,27)],c[0])
    p.poly([(5,24),(10,19),(14,15),(17,14),(21,18),(25,22),(27,25),(22,27),(11,27)],c[1])
    p.poly([(8,23),(12,18),(15,15),(17,15),(15,19),(12,23)],c[2])
    for x,y in [(12,17),(15,14),(18,16),(10,20),(14,20),(18,19),(21,20),(7,23),(11,24),(15,23),(19,23),(23,24),(26,25),(8,27),(16,27),(22,27),(3,29),(29,29)]:
        p.dot(x,y,c[3]);p.dot(x+1,y+1,c[2])
    for x,y in [(14,16),(11,21),(17,18),(20,22),(9,25),(24,25)]:p.dot(x,y,c[4])
    p.dot(15,16,c[5]);p.dot(18,22,c[5])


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
        p.note='Coiled hemp rope, separated turns, diagonal twisted fibers and a frayed free end.'
        paths=[[(25,20),(27,15),(26,9),(22,5),(16,3),(9,5),(5,9),(4,15),(6,21),(12,25),(19,25),(24,22)],
               [(23,19),(23,12),(20,9),(14,8),(10,11),(9,16),(12,20),(17,21),(20,18),(19,14),(16,12),(14,14)],
               [(23,22),(27,25),(27,28)]]
        for path in paths:
            p.line(path,CORD[0],5);p.line(path,CORD[2],3);p.line([(x-1,y-1) for x,y in path],CORD[3])
        for x,y,dx,dy in [(7,6,2,2),(12,3,1,3),(18,3,-1,3),(23,6,-2,2),(26,11,-3,1),(26,17,-3,-1),(21,23,-1,-3),(15,24,1,-3),(9,23,2,-2),(5,18,3,-1),(4,12,3,1),(12,9,2,2),(18,8,-1,3),(22,12,-3,1),(21,18,-2,-2),(16,20,1,-3),(10,15,3,1),(25,25,-2,2)]:
            p.line([(x,y),(x+dx,y+dy)],CORD[0]);p.line([(x,y-1),(x+dx,y+dy-1)],CORD[4])
        p.grain([[(25,28),(24,30)],[(27,28),(27,31)],[(28,27),(30,30)]],CORD[2]);p.dot(25,29,CORD[4])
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
    elif name=='iron_bloom':
        p.note='Cold bloom iron: irregular charcoal-grey metal, porous slag cavities and small silver fracture faces; no red heat or rust.'
        c=['#151b1f','#262e33','#3b454a','#566166','#7a8588','#a4adae','#ccd2d0']
        p.poly([(2,21),(4,13),(9,10),(11,5),(18,3),(24,7),(25,11),(29,15),(28,23),(23,27),(16,29),(9,27),(5,26)],c[0])
        p.poly([(4,20),(6,14),(11,12),(13,7),(18,5),(22,8),(23,13),(27,16),(25,22),(21,25),(15,27),(9,25)],c[2])
        p.poly([(7,14),(12,11),(14,7),(18,6),(20,8),(17,12),(13,15),(9,18)],c[3])
        p.poly([(16,17),(22,13),(26,16),(24,21),(19,24),(13,24),(12,21)],c[1])
        p.poly([(15,8),(18,6),(20,8),(18,10)],c[4]);p.line([(16,8),(18,7)],c[5])
        p.poly([(7,20),(11,18),(13,20),(10,23),(7,23)],c[3]);p.line([(8,20),(10,19)],c[4])
        p.poly([(21,17),(25,16),(24,20),(21,22)],c[3]);p.line([(22,17),(24,17)],c[5]);p.dot(23,17,c[6])
        for x,y in [(6,16),(12,9),(13,16),(18,14),(20,20),(15,25),(25,22),(9,24)]:
            p.line([(x,y),(x+1,y)],c[0]);p.dot(x+1,y+1,c[3])
    elif name=='iron_sand':
        p.note='Fine charcoal magnetite sand: a low powder mound with authored grains following its slopes; no red hematite base.'
        c=['#10171c','#202a30','#323f47','#4a5a64','#73828a','#9ba7ab']
        mineral_sand(p,c)
    elif name=='hematite':
        rust=['#271f1c','#472920','#713726','#984a31','#b96743','#cf8b60','#e0ac7c'];metal=OXIDE
        p.poly([(2,22),(5,13),(11,8),(15,3),(22,5),(28,13),(29,21),(24,26),(17,29),(8,27)],rust[0]);p.poly([(4,21),(7,14),(13,10),(16,5),(21,7),(25,14),(26,20),(22,24),(16,27),(9,25)],rust[2])
        p.poly([(6,19),(9,13),(14,11),(17,6),(20,8),(18,14),(12,18),(8,23)],rust[3]);p.grain([[(8,17),(10,14),(13,13)],[(14,10),(16,7)],[(18,23),(22,21)],[(9,24),(12,25)]],rust[4])
        p.poly([(19,10),(23,10),(26,15),(25,20),(22,22),(20,17)],metal[1]);p.poly([(20,11),(23,12),(24,15),(22,16)],metal[3]);p.line([(21,12),(22,13)],metal[4]);p.poly([(6,22),(9,20),(13,21),(14,24),(10,26),(7,25)],metal[1]);p.line([(8,22),(10,21),(12,22)],metal[3])
    elif name=='kindling':
        for pts in [[(3,24),(11,17),(24,5)],[(7,29),(16,22),(28,13)],[(3,14),(12,20),(23,27)]]:
            p.line(pts,WOOD[0],4);p.line([(x,y-1) for x,y in pts],WOOD[3],2);p.line(pts[:2],WOOD[4])
        p.poly([(9,14),(12,12),(22,20),(21,23)],WOOD[5]);p.line([(11,14),(19,20)],WOOD[2]);p.line([(17,21),(19,23)],WOOD[6])
    elif name=='sunflower_seeds':
        p.note='Three large pointed sunflower seeds with distinct pale longitudinal stripes on black hulls.'
        for x,y in [(3,2),(20,4),(11,17)]:
            p.poly([(x+3,y),(x+6,y+2),(x+7,y+6),(x+5,y+11),(x+3,y+13),(x+1,y+10),(x,y+5),(x+1,y+2)],'#171b1c')
            p.poly([(x+2,y+2),(x+4,y+1),(x+6,y+4),(x+5,y+9),(x+3,y+11),(x+1,y+7)],'#343a3b')
            p.line([(x+2,y+3),(x+2,y+7),(x+3,y+10)],'#c7c5b3')
            p.line([(x+4,y+2),(x+5,y+5),(x+4,y+9)],'#eeead7');p.dot(x+3,y+1,'#989c93')
    elif name in ('gold_nugget','placer_gold'):
        c=['#49331a','#7c511c','#aa7623','#cf9b32','#e9bc4f','#f7d879','#fff0b3']
        if name=='gold_nugget':
            p.note='Gold nugget: irregular heavy metallic lump with warm golden planes and sharp yellow highlights.'
            p.poly([(3,21),(5,13),(11,10),(13,5),(20,3),(25,8),(25,13),(29,17),(27,24),(21,28),(10,28),(5,25)],c[0])
            p.poly([(5,20),(7,14),(13,12),(15,7),(20,5),(23,9),(22,14),(27,18),(25,23),(20,26),(11,26),(7,24)],c[2])
            p.poly([(8,15),(14,11),(16,7),(20,6),(22,9),(18,13),(13,17),(8,20)],c[4])
            p.poly([(12,20),(18,15),(23,15),(26,19),(23,23),(18,25),(11,25)],c[3])
            p.poly([(19,19),(24,17),(25,20),(22,23),(18,24)],c[1])
            p.line([(15,9),(18,7),(20,7)],c[5]);p.dot(18,7,c[6]);p.line([(8,16),(11,14)],c[5]);p.line([(13,21),(16,18),(19,17)],c[4])
        else:
            p.note='Placer gold powder: the same low fine-grained mound as iron sand, warm yellow metallic grains and sharp glints.'
            mineral_sand(p,['#49331a','#8b611c','#b68724','#d8a534','#f2ce6a','#fff1b6'])
    elif name=='ember':
        p.poly([(3,23),(6,16),(12,12),(21,13),(27,19),(29,24),(24,28),(13,29),(6,27)],OXIDE[0]);p.poly([(5,23),(9,17),(14,15),(21,16),(26,21),(25,25),(18,27),(10,26)],OXIDE[2]);p.poly([(10,17),(15,14),(20,16),(17,20),(12,22),(8,21)],OXIDE[1]);p.line([(6,23),(12,21),(17,23),(23,20)],FIRE[2],2);p.line([(8,23),(12,22),(16,24)],FIRE[4]);p.line([(14,15),(16,19),(21,20),(25,24)],FIRE[3]);p.line([(16,19),(19,20)],FIRE[5]);p.grain([[(8,19),(10,18)],[(19,25),(22,24)]],OXIDE[4])
    elif name=='bellows':
        leather=['#2b201a','#4a3022','#69472e','#8a633d','#ac8552','#c8a477']
        p.note='Side-view hand bellows: accordion leather pleats between wooden boards, dark valleys and lit folded ridges.'
        p.poly([(3,14),(9,8),(19,9),(25,14),(24,22),(17,28),(7,27),(2,22)],leather[0])
        p.poly([(5,15),(10,10),(18,11),(23,15),(22,21),(16,26),(8,25),(4,21)],leather[2])
        for y in [13,17,21]:
            p.line([(4,y+3),(9,y+5),(16,y+4),(22,y)],leather[0],2)
            p.line([(4,y+1),(9,y+3),(16,y+2),(22,y-2)],leather[4])
            p.line([(6,y+2),(9,y+3),(13,y+2)],leather[5])
        p.poly([(3,13),(9,7),(18,8),(25,12),(23,15),(17,11),(10,10),(5,16)],WOOD[0]);p.line([(4,13),(10,8),(18,9),(23,12)],WOOD[4],2)
        p.poly([(2,23),(8,27),(17,27),(24,21),(24,24),(17,30),(7,30),(2,26)],WOOD[0]);p.line([(3,24),(8,28),(17,28),(23,23)],WOOD[4],2)
        p.poly([(22,12),(27,5),(29,3),(31,5),(28,10),(25,16)],OXIDE[0]);p.line([(24,12),(28,6),(29,5)],OXIDE[3],2);p.line([(28,7),(29,5)],STEEL[0])
        p.line([(9,8),(5,3)],WOOD[0],3);p.line([(8,7),(5,3)],WOOD[3]);p.line([(8,28),(5,31)],WOOD[0],3)
    elif name=='bow_drill':
        p.poly([(2,27),(5,24),(26,24),(29,27),(27,29),(4,29)],WOOD[0]);p.poly([(4,26),(7,25),(25,25),(27,27),(5,27)],WOOD[2]);p.grain([[(8,26),(12,26)],[(19,26),(23,26)]],WOOD[3])
        p.line([(5,28),(26,28)],WOOD[1]);p.line([(6,27),(13,27)],WOOD[2]);p.line([(8,25),(11,25)],WOOD[3]);p.line([(21,25),(24,25)],WOOD[2])
        p.note='Shallow bow behind the upright drill spindle; only the wrapped cord passes in front.'
        p.line([(3,21),(8,18),(14,17),(20,18),(27,21)],WOOD[0],3);p.line([(4,20),(8,18),(14,17),(20,18),(26,20)],WOOD[3]);p.line([(3,22),(15,21),(17,20),(27,22)],CORD[3])
        p.line([(16,7),(17,25)],WOOD[0],3);p.line([(15,8),(16,24)],WOOD[4])
        p.poly([(12,6),(13,3),(17,2),(20,4),(20,7),(17,9),(13,8)],ROCK['stone'][0]);p.poly([(14,4),(17,3),(19,5),(17,7),(14,7)],ROCK['stone'][3]);p.dot(15,4,ROCK['stone'][5])
        p.poly([(17,7),(19,5),(19,7),(17,8),(14,7)],ROCK['stone'][1]);p.poly([(14,4),(17,3),(18,4),(16,5)],ROCK['stone'][4]);p.line([(15,3),(16,3)],ROCK['stone'][5])
        p.line([(16,20),(17,21),(16,22)],CORD[1]);p.dot(17,21,CORD[3])
    elif name in ('sand_separator','unfired_sand_separator'):
        p.note='Concave shallow panning dish: shadowed rear inner wall, broad recessed floor and partial incised riffles on the far side.'
        c=CLAY if name=='sand_separator' else UNFIRED_CLAY
        p.oval((1,7,30,27),c[0]);p.oval((2,7,29,24),c[2]);p.oval((1,5,30,23),c[4]);p.oval((3,7,28,21),c[0]);p.oval((4,8,27,20),c[1])
        p.oval((5,11,26,21),c[2]);p.poly([(5,10),(10,8),(21,8),(26,11),(25,14),(19,12),(12,12),(7,15),(4,13)],c[0])
        p.poly([(9,15),(13,13),(20,14),(24,17),(21,20),(12,20),(7,17)],c[3])
        p.line([(7,17),(10,20),(20,20),(25,17)],c[4])
        for path in [[(19,9),(23,10),(26,12)],[(18,12),(22,13),(24,15)],[(18,15),(20,16),(21,17)]]:
            p.line(path,c[0]);p.line([(x,y+1) for x,y in path],c[2])
        p.line([(4,11),(6,8),(12,6),(21,6),(27,9)],c[6]);p.line([(4,19),(9,22),(22,22),(28,18)],c[3]);p.line([(6,24),(12,26),(22,25)],c[1])
    elif name=='primitive_shield':
        p.poly([(5,3),(25,3),(27,8),(26,20),(22,25),(16,30),(9,26),(4,20),(3,8)],WOOD[0]);p.poly([(6,5),(24,5),(25,9),(24,19),(21,23),(16,27),(10,23),(6,18),(5,9)],WOOD[2])
        for x in [9,14,20]:p.line([(x,5),(x,23 if x!=14 else 26)],WOOD[1]);p.line([(x+1,6),(x+1,20)],WOOD[3])
        p.grain([[(7,7),(7,14)],[(12,9),(12,17)],[(17,6),(17,13)],[(22,12),(22,18)],[(11,22),(12,24)]],WOOD[4]);p.line([(5,10),(25,10)],OXIDE[0],3);p.line([(6,9),(25,9)],OXIDE[3]);p.line([(8,21),(23,21)],OXIDE[0],2)
        for x,y in [(7,9),(23,9),(10,21),(21,21)]:p.dot(x,y,STEEL[0])
    elif name=='fiber_bed':
        p.note='Low two-block bed proportions: long straw mattress, bundled straw pillow, thin wooden rails and short legs.'
        p.poly([(1,12),(11,6),(30,16),(30,21),(20,27),(1,17)],WOOD[0])
        p.poly([(2,11),(11,5),(30,15),(20,21)],CORD[0]);p.poly([(3,11),(11,7),(28,15),(20,19)],CORD[3])
        p.poly([(2,13),(20,23),(20,25),(2,15)],CORD[1]);p.poly([(21,21),(29,16),(29,19),(21,24)],CORD[2])
        p.line([(3,16),(20,26),(29,21)],WOOD[3],2)
        for x,y in [(2,17),(19,26),(28,21)]:p.rect((x,y,x+2,y+3),WOOD[1]);p.dot(x,y,WOOD[4])
        for pts in [[(7,10),(22,18)],[(11,9),(26,16)],[(5,12),(19,19)],[(11,13),(13,11)],[(16,16),(18,14)],[(21,18),(23,16)],[(24,16),(26,15)]]:p.line(pts,CORD[4])
        p.grain([[(7,13),(9,12)],[(12,16),(14,14)],[(17,18),(19,17)],[(22,19),(24,18)]],CORD[1])
        p.poly([(3,10),(10,6),(15,9),(8,13)],CORD[2]);p.line([(4,10),(10,7),(13,9)],CORD[4]);p.line([(6,10),(10,8)],BONE[4])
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
    for name,kind in [('clay_bowl','bowl'),('fired_bowl','fired_bowl'),('clay_pot','clay'),('fired_pot','fired')]:items[name]=vessel(kind)
    items['torch']=torch(True);items['unlit_torch']=torch(False)
    items['wooden_spear']=plain_wooden_spear()
    for name,deer,cooked in [('game_meat',False,False),('venison',True,False),('cooked_game_meat',False,True),('cooked_venison',True,True)]:items[name]=meat(deer,cooked)
    for name in ['antler','plant_fiber','rope','resin','iron_piece','metal_nail','hematite','iron_bloom','iron_sand','kindling','sunflower_seeds','ember','bellows','bow_drill','sand_separator','unfired_sand_separator','primitive_shield','fiber_bed','small_hearth','large_hearth','gold_nugget','placer_gold']:items[name]=special(name)
    return items
