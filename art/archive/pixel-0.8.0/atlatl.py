"""Native-coordinate atlatl, fletched spear variants and the requested hearth fronts."""
from pixel_art.realistic_items import Pixel,WOOD,CORD,ROCK,plain_wooden_spear,spear

KINDS=['wooden','fire_hardened','stone','obsidian','copper','iron','golden','diamond','netherite']
METAL={
 'copper':['#49271d','#81432b','#bc7447','#e7aa70'],
 'iron':['#14191c','#30373b','#7e878a','#cbd0c7'],
 'golden':['#5c3b14','#a57723','#dbb653','#f4dfa0'],
 'diamond':['#123c40','#216b70','#5db8b1','#b9e9d7'],
 'netherite':['#211d20','#41383b','#6b5c5b','#a4998e']}

def lever(p,loaded=False):
    top=(17,13) if loaded else (23,7)
    p.line([(3,27),top],WOOD[0],5);p.line([(3,26),(top[0],top[1]-1)],WOOD[2],3)
    p.line([(2,26),(top[0]-1,top[1]-1)],WOOD[4]);p.line([(5,25),(10,20)],WOOD[5])
    x,y=top;p.line([(x,y),(x+3,y+1),(x+4,y-3)],WOOD[0],3)
    p.line([(x,y-1),(x+3,y),(x+3,y-2)],WOOD[4])
    for x,y in [(4,26),(6,24)]:p.line([(x-2,y-1),(x+2,y+1)],CORD[0],2);p.line([(x-2,y-1),(x+1,y)],CORD[3])

def dart(kind):
    if kind in ('wooden','fire_hardened'):p=plain_wooden_spear(kind=='fire_hardened')
    elif kind in ('stone','obsidian'):p=spear(kind)
    else:
        p=plain_wooden_spear();c=METAL[kind]
        p.poly([(21,10),(23,5),(30,1),(29,6),(25,11)],c[0])
        p.poly([(23,8),(25,5),(29,2),(27,7),(25,9)],c[1])
        p.line([(29,3),(27,7),(25,9)],c[2]);p.dot(28,4,c[3])
        p.line([(20,10),(23,12)],CORD[0],2);p.line([(20,10),(22,11)],CORD[3])
    f=['#3c3c36','#959589','#dedbc7']
    p.poly([(3,25),(5,22),(9,19),(9,22),(6,26),(3,28)],f[0])
    p.poly([(4,25),(6,22),(8,21),(7,24),(5,26)],f[1]);p.line([(5,24),(8,21)],f[2])
    p.poly([(8,26),(10,22),(13,21),(12,25),(9,28)],f[0])
    p.poly([(9,25),(11,23),(12,22),(11,25),(9,27)],f[1]);p.line([(9,26),(11,24)],f[2])
    p.line([(6,25),(9,27)],CORD[0],2);p.line([(6,25),(8,26)],CORD[3])
    p.note=f'Original 32x32 {kind} fletched dart, two visible feather planes representing four feathers; preserved material contrast.'
    return p

def item_designs():
    p=Pixel('Carved wooden atlatl with a raised terminal spur, narrow lit grain and a bound grip.');lever(p)
    items={'atlatl':p}
    for kind in KINDS:
        d=dart(kind);items[kind+'_dart']=d
        loaded=Pixel(f'Loaded atlatl with a {kind} fletched spear. Empty state uses the separate atlatl icon.');lever(loaded,True)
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
