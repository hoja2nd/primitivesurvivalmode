"""Native-coordinate atlatl, fletched spear variants and the requested hearth fronts."""
from pixel_art.realistic_items import Pixel,WOOD,plain_wooden_spear,spear

KINDS=['wooden','fire_hardened','stone','obsidian','iron']
# New attached-head variants specify point materials only. Body, wrap, feathers and
# launcher are frozen in art/pixels/spear-body-contract.json; never add per-kind bodies.
ATTACHED_HEADS={'stone':('chert','stone'),'obsidian':('obsidian','obsidian'),'iron':('iron','iron')}

def lever(p,loaded=False):
    # Fill the existing curved spoon interior, preserving the approved exterior rim.
    if loaded:
        # At this size the approved spoon already has a solid wooden interior.
        p.line([(9,30),(23,16)],WOOD[0],2);p.line([(9,29),(22,16)],WOOD[4])
        p.line([(15,23),(19,19)],WOOD[5])
        p.line([(3,26),(2,28),(2,30),(4,31),(7,31),(10,29)],WOOD[0],2)
        p.line([(3,27),(3,29),(4,30),(7,30),(9,29)],WOOD[3])
        p.line([(3,26),(4,28),(6,29),(8,29)],WOOD[0],2)
        p.line([(3,26),(4,27),(5,28),(7,28)],WOOD[6])
    else:
        p.poly([(4,23),(5,25),(7,26),(10,25),(12,24),(9,28),(7,29),(4,29),(2,27),(3,24)],WOOD[1])
        p.poly([(3,25),(5,26),(8,27),(7,28),(4,28),(3,27)],WOOD[2])
        p.line([(4,26),(5,27),(7,27)],WOOD[3]);p.dot(5,26,WOOD[4])
        p.line([(10,25),(29,6)],WOOD[0],2);p.line([(10,24),(28,6)],WOOD[4])
        p.line([(18,16),(23,11)],WOOD[5])
        p.line([(4,22),(2,24),(1,27),(2,29),(4,30),(7,30),(10,28),(13,24)],WOOD[0],2)
        p.line([(3,24),(2,27),(3,29),(6,29),(9,27),(12,24)],WOOD[3])
        p.line([(4,22),(5,24),(7,25),(9,25),(10,23)],WOOD[0],2)
        p.line([(4,22),(5,23),(7,24),(9,24)],WOOD[6])

def dart(kind):
    if kind in ('wooden','fire_hardened'):p=plain_wooden_spear(kind=='fire_hardened')
    else:p=spear(ATTACHED_HEADS[kind][1])
    # The annotated dart ends at its fletching, above the separate spoon; no long butt
    # crosses the opening and joins the launcher into a single mass.
    for y in range(32):
        for x in range(32):
            if x-y<-19:p.dot(x,y,(0,0,0,0))
    # Follow the annotated iron example: small swept feathers on each side of a clear shaft.
    f=['#593a27','#ad713d','#dbc08b','#766c53']
    p.poly([(4,23),(4,21),(6,19),(10,18),(9,20),(7,21)],f[0])
    p.line([(5,22),(6,20),(9,19)],f[1],2);p.line([(5,21),(7,19),(9,19)],f[2])
    p.poly([(8,25),(9,22),(12,20),(13,20),(12,23),(10,25)],f[0])
    p.line([(9,24),(10,22),(12,21)],f[3]);p.line([(10,24),(11,22),(12,22)],f[2])
    # The spear is continuous between its feathers, distinct from the lever below.
    p.line([(6,25),(13,18)],WOOD[0],2);p.line([(6,24),(12,18)],WOOD[4])
    p.line([(7,23),(10,20)],WOOD[5])
    p.note=f'Annotated {kind} dart: small separated rear feather planes and a continuous thin shaft; one head wrap only.'
    return p

def item_designs():
    p=Pixel('Very slim atlatl with the approved curved outline, filled carved-wood spoon, dark recess and fine grain.');lever(p)
    items={'atlatl':p}
    for kind,(ordinary,_) in ATTACHED_HEADS.items():
        items[kind+'_spear']=spear(ordinary)
        items[kind+'_spear'].pixel_source='scripts/pixel_art/realistic_items.py'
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
