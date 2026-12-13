"""0.15.2 rectangular nailed boards and the distinct ore-retort copperwork; native pixels only."""
from pixel_art.realistic_items import Pixel,WOOD,STEEL

def shield():
    p=Pixel('Rectangular four-board shield, warm vertical timber grain and eight small forged nail heads; no metal straps or edging.')
    p.rect((5,2,26,29),WOOD[0]);p.rect((6,3,25,28),WOOD[2])
    for left,right,shade in [(6,10,3),(11,15,2),(16,20,3),(21,25,2)]:
        p.rect((left,3,right,28),WOOD[shade]);p.line([(left,3),(left,28)],WOOD[4]);p.line([(right,4),(right,28)],WOOD[1])
    p.line([(6,3),(25,3)],WOOD[5]);p.line([(6,28),(25,28)],WOOD[1])
    for points in [[(8,8),(8,14),(9,17),(9,22)],[(13,10),(13,19)],[(18,8),(18,13),(17,17),(17,22)],[(23,10),(23,19),(24,22)]]:p.line(points,WOOD[2])
    p.line([(7,18),(8,20),(8,23)],WOOD[5]);p.line([(22,7),(22,12)],WOOD[4]);p.line([(12,22),(13,24)],WOOD[0])
    for x in [8,13,18,23]:
        for y in [6,25]:p.rect((x,y,x+1,y+1),'#30373b');p.dot(x,y,STEEL[1]);p.dot(x+1,y+1,'#52595c')
    return p

def board(back=False):
    p=Pixel('Four vertical shield planks with restrained grain; '+('wooden rear braces and leather arm straps.' if back else 'eight single-pixel steel nail heads without metal bands.'),16)
    p.rect((0,0,15,15),WOOD[2])
    for x in [0,4,8,12]:
        p.line([(x,0),(x,15)],WOOD[0]);p.line([(x+1,0),(x+1,15)],WOOD[4]);p.line([(x+3,2),(x+3,12)],WOOD[1])
    for a in [[(2,5),(2,9)],[(6,2),(6,6)],[(10,7),(10,11)],[(14,3),(14,8)]]:p.line(a,WOOD[3])
    p.line([(0,0),(15,0)],WOOD[5]);p.line([(0,15),(15,15)],WOOD[0])
    if back:
        for y in [3,12]:p.line([(0,y),(15,y)],WOOD[3]);p.line([(0,y+1),(15,y+1)],WOOD[1])
        for x in [6,10]:p.line([(x,5),(x,10)],'#382a20');p.line([(x+1,5),(x+1,10)],'#70523a')
    else:
        for x in [2,6,10,14]:
            for y in [3,12]:p.dot(x,y,STEEL[1]);p.dot(x,y+1,'#30373b')
    return p

def retort(dark=False):
    from pixel_art.crafting_282 import clay
    return clay(dark)
def legacy_copper_retort(dark=False):
    c=['#211e1c','#392c25','#573a2d','#794a32','#9a603b','#bd8151','#d9a36d','#edc18a','#374539','#5c6d50']
    p=Pixel('Ore retort copperwork: heat-darkened broad sheets, folded edges, small corner rivets and sparse patina; '+('oxidized cooling fins and access seams.' if dark else 'separate from the bright liquor boiler.'),16)
    p.rect((0,0,15,15),c[1] if dark else c[3]);p.rect((1,2,14,12),c[2] if dark else c[4]);p.line([(0,0),(15,0)],c[0]);p.line([(1,1),(14,1)],c[6]);p.line([(0,14),(15,14)],c[1]);p.line([(0,15),(15,15)],c[0])
    p.line([(1,3),(1,12)],c[5]);p.line([(14,3),(14,12)],c[1]);p.line([(3,4),(11,4)],c[5]);p.line([(4,9),(8,9),(9,10)],c[3]);p.line([(10,6),(12,6)],c[6]);p.line([(4,11),(7,11)],c[2])
    for x,y in [(3,2),(12,2),(3,13),(12,13)]:p.dot(x,y,c[7]);p.dot(x,y+1,c[0])
    p.line([(2,10),(3,11),(3,12)],c[8]);p.dot(4,12,c[9]);p.line([(12,11),(13,12)],c[8])
    return p

def item_designs():
    p=shield();p.pixel_source='scripts/pixel_art/equipment_revision.py';return {'primitive_shield':p}
def block_designs():
    d={'shield_planks':board(),'shield_back':board(True),'distiller_clay':retort(),'distiller_inner':retort(True)}
    for p in d.values():p.pixel_source='scripts/pixel_art/equipment_revision.py'
    return d
