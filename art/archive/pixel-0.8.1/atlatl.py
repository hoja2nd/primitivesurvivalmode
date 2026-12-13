"""Native-coordinate atlatl, fletched spear variants and the requested hearth fronts."""
from pixel_art.realistic_items import Pixel,WOOD,CORD,ROCK,plain_wooden_spear,spear

KINDS=['wooden','fire_hardened','stone','obsidian','iron']
METAL={
 'iron':['#14191c','#30373b','#7e878a','#cbd0c7']}

def lever(p,loaded=False):
    # The recessed spoon is the only broad part; the wooden lever stays two pixels wide.
    if loaded:
        p.line([(6,30),(22,14)],WOOD[0],2);p.line([(6,29),(21,14)],WOOD[4])
        p.line([(12,23),(17,18)],WOOD[5])
        p.poly([(3,27),(6,27),(8,29),(6,31),(3,31),(2,29)],WOOD[0])
        p.poly([(3,28),(5,27),(7,29),(5,30),(3,30)],WOOD[3])
        p.line([(3,28),(5,28),(6,29)],WOOD[6]);p.line([(3,29),(4,30),(5,29)],WOOD[1])
    else:
        p.line([(8,26),(29,5)],WOOD[0],2);p.line([(8,25),(28,5)],WOOD[4])
        p.line([(17,16),(23,10)],WOOD[5])
        p.poly([(3,23),(6,21),(9,22),(11,25),(9,29),(5,31),(2,29),(1,26)],WOOD[0])
        p.poly([(3,24),(6,22),(8,23),(9,25),(7,28),(4,29),(2,27)],WOOD[3])
        p.poly([(4,24),(6,23),(8,24),(7,26),(4,28),(3,27)],WOOD[1])
        p.line([(3,24),(6,22),(8,23),(9,25)],WOOD[6]);p.line([(3,29),(5,30),(8,28)],WOOD[2])

def dart(kind):
    if kind in ('wooden','fire_hardened'):p=plain_wooden_spear(kind=='fire_hardened')
    elif kind in ('stone','obsidian'):p=spear(kind)
    else:
        p=plain_wooden_spear();c=METAL[kind]
        p.poly([(21,10),(23,5),(30,1),(29,6),(25,11)],c[0])
        p.poly([(23,8),(25,5),(29,2),(27,7),(25,9)],c[1])
        p.line([(29,3),(27,7),(25,9)],c[2]);p.dot(28,4,c[3])
        p.line([(20,10),(23,12)],CORD[0],2);p.line([(20,10),(22,11)],CORD[3])
    # Long rear feather planes sit above the spear, away from the lever below it.
    f=['#593a27','#ad713d','#dbc08b','#766c53']
    p.poly([(2,21),(6,18),(12,16),(11,19),(7,23),(3,25)],f[0])
    p.poly([(3,21),(7,18),(11,17),(9,20),(5,23)],f[1]);p.line([(4,20),(8,18),(11,17)],f[2])
    p.line([(3,23),(8,19),(10,18)],f[2])
    for a,b in [((4,21),(5,20)),((6,20),(7,19)),((8,19),(9,18))]:p.line([a,b],f[0])
    p.poly([(6,23),(9,21),(11,20),(10,23),(7,25)],f[3]);p.line([(7,23),(10,21)],f[2])
    p.line([(6,25),(8,26)],CORD[0]);p.dot(6,25,CORD[3])
    p.note=f'Photo-referenced {kind} dart: long thin spear and swept rear ochre/cream feather planes, authored directly at 32x32.'
    return p

def item_designs():
    p=Pixel('Very slim wooden atlatl: two-pixel lever with an emphasized recessed spoon at the rear.');lever(p)
    items={'atlatl':p}
    for kind in KINDS:
        d=dart(kind);items[kind+'_dart']=d
        loaded=Pixel(f'Loaded atlatl and {kind} spear: swept rear feathers above, separate thin lever below with a visible transparent gap.');lever(loaded,True)
        # Native pixels from the coordinate-authored dart, never a resized source image.
        for y in range(32):
            for x in range(32):
                color=d.im.getpixel((x,y))
                if color[3]:loaded.dot(x,y,color)
        items[kind+'_javelin']=loaded
    return items

def block_designs():
    result={}
    brick=['#5c2d20','#843b23','#ad4b2b','#bd5632','#d47142','#e08a55','#6e6454']
    for lit in (False,True):
        p=Pixel('Large hearth front: 8px wide, 5px high staggered brick courses matching the side; recessed firing mouth.',size=16)
        p.rect((0,0,15,15),brick[6])
        for row,top in enumerate((0,5,10,15)):
            for left in range(-8 if row%2 else -4,16,8):
                if left+7<0:continue
                p.rect((max(0,left+1),top,min(15,left+7),min(15,top+3)),brick[2])
                p.line([(max(0,left+1),top),(min(15,left+7),top)],brick[4])
                if top<15:p.line([(max(0,left+1),top+3),(min(15,left+7),top+3)],brick[1])
                if left+3>=0 and left+5<16 and top+1<16:p.line([(left+3,top+1),(left+5,top+1)],brick[3])
                for a,b,col in [(1,2,3),(2,1,5),(5,2,1),(6,1,4)]:
                    if 0<=left+a<16 and top+b<16:p.dot(left+a,top+b,brick[col])
        p.poly([(4,8),(5,7),(10,7),(11,8),(11,12),(4,12)],'#35271e')
        p.rect((5,8,10,11),'#171718');p.line([(5,12),(10,12)],'#4d2b1e')
        if lit:
            p.poly([(5,11),(6,9),(7,11),(8,8),(9,10),(10,9),(10,12),(5,12)],'#b54317')
            p.poly([(6,12),(6,10),(7,11),(8,9),(9,11),(9,12)],'#ed8b23')
            p.line([(7,12),(8,10),(9,12)],'#ffe087')
        result['large_hearth_front'+('_on' if lit else '')]=p
    return result
