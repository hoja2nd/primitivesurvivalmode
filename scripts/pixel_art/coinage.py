"""Native 32px metal castings and a nine-cavity ceramic mold, drawn at integer coordinates."""
from pixel_art.realistic_items import Pixel, UNFIRED_CLAY, FIRED

METALS={
 'tin':['#343b3c','#5d6a6d','#88989a','#aebdbb','#d3dbd0','#f0f0dc'],
 'lead':['#242730','#3e4250','#5e6472','#818895','#a8afba','#c9cdd0'],
 'bronze':['#35281f','#5d4229','#8c683b','#b18b52','#d1af71','#ead399'],
 'brass':['#373020','#695a2f','#9e8a44','#c0ad61','#dece88','#f0e4b0'],
 'gold':['#4c321c','#805324','#b78735','#d7ab4b','#f0cd70','#fff1b5'],
}

def ingot(kind):
    c=METALS[kind];p=Pixel(kind.title()+' cast ingot: tapered mold face, distinct top/side planes, cooled casting lip and restrained metal scoring.')
    p.poly([(2,18),(10,8),(25,5),(30,11),(28,23),(12,29),(3,25)],c[0])
    p.poly([(4,18),(11,10),(24,7),(28,11),(13,23)],c[3])
    p.poly([(4,20),(12,25),(12,27),(5,24)],c[1])
    p.poly([(14,24),(28,13),(26,22),(14,27)],c[2])
    p.line([(5,18),(12,11),(24,8),(26,10)],c[4])
    p.line([(6,19),(13,23),(27,12)],c[0])
    p.line([(9,16),(13,12),(21,10)],c[2])
    p.line([(12,14),(16,12)],c[4]);p.dot(12,12,c[5])
    p.line([(16,24),(22,20)],c[3]);p.line([(24,17),(25,16)],c[4])
    p.line([(7,22),(10,24)],c[2]);p.dot(26,21,c[1])
    return p

def nugget(kind):
    c=METALS[kind];p=Pixel('Soft '+kind+' prill: irregular cooled blob, shallow flattened creases and muted metallic facets.')
    p.poly([(4,20),(7,13),(11,9),(19,7),(25,11),(28,18),(27,24),(21,28),(12,28),(5,25)],c[0])
    p.poly([(6,19),(10,13),(13,11),(19,9),(24,12),(23,17),(18,21),(9,23)],c[2])
    p.poly([(8,24),(17,22),(24,17),(26,19),(25,23),(20,26),(13,26)],c[1])
    p.poly([(11,15),(15,12),(19,11),(21,13),(18,16),(14,17)],c[3])
    p.line([(10,13),(14,11),(18,10)],c[4]);p.dot(15,11,c[5])
    p.line([(7,19),(8,17)],c[3]);p.line([(13,22),(17,21),(21,18)],c[0])
    p.line([(16,23),(20,22),(23,20)],c[2]);p.dot(23,14,c[4])
    if kind=='lead':p.line([(10,18),(13,19),(17,17)],c[1]);p.dot(11,20,c[3])
    return p

def mold(fired):
    c=FIRED if fired else UNFIRED_CLAY
    p=Pixel(('Fired' if fired else 'Unfired')+' nine-coin open casting plate: nine circular cavities in three rows, recessed tree-like runner and branching feeder grooves, beveled ceramic slab.')
    p.poly([(3,2),(27,2),(30,5),(30,28),(27,31),(2,29),(1,6)],c[0])
    p.poly([(3,3),(27,3),(28,5),(28,27),(3,27)],c[3])
    p.poly([(3,28),(28,28),(27,30),(3,28)],c[1])
    p.line([(29,6),(29,27),(27,29)],c[2]);p.line([(3,3),(26,3)],c[5]);p.line([(2,6),(2,25)],c[4])
    # Main pour channel and staggered branch runners enter each cavity from below.
    p.line([(15,3),(15,27)],c[0]);p.line([(16,4),(16,26)],c[2])
    for y in [8,16,24]:
        p.line([(15,y+3),(12,y+4),(7,y+4),(7,y+2)],c[0])
        p.line([(15,y+3),(18,y+4),(23,y+4),(23,y+2)],c[0])
        p.line([(8,y+3),(12,y+3)],c[4]);p.line([(19,y+3),(22,y+3)],c[4])
    p.poly([(13,3),(17,3),(16,5),(14,5)],c[0])
    for y in [8,16,24]:
        for x in [7,15,23]:
            p.oval((x-3,y-3,x+3,y+3),c[0])
            p.oval((x-2,y-2,x+2,y+2),c[1])
            p.line([(x-2,y+1),(x-1,y+2),(x+1,y+2),(x+2,y+1)],c[4])
            p.line([(x-1,y-1),(x+1,y-1)],c[0]);p.dot(x,y,c[2])
    p.line([(4,28),(7,29)],c[2]);p.dot(26,4,c[6]);p.dot(4,5,c[4])
    return p

def coin(fake):
    c=METALS['brass' if fake else 'gold'];p=Pixel(('Brass counterfeit' if fake else 'Gold')+' coin: thick cast rim, inset round face and an embossed emmer ear; shared die silhouette.')
    p.oval((3,5,28,30),c[0]);p.oval((3,3,28,27),c[1]);p.oval((4,3,27,26),c[3])
    p.oval((6,5,25,24),c[0]);p.oval((7,6,24,23),c[2]);p.oval((8,7,23,22),c[3])
    p.line([(7,6),(10,4),(19,4),(23,6)],c[5]);p.line([(5,9),(4,13),(4,17)],c[4])
    p.line([(8,25),(12,28),(21,27),(26,23)],c[1]);p.line([(13,27),(19,27)],c[4])
    p.line([(16,10),(16,21)],c[0]);p.line([(15,9),(15,21)],c[5])
    for y in [11,15,19]:
        p.line([(14,y),(11,y-2),(11,y)],c[1]);p.line([(14,y-1),(12,y-2)],c[4])
        p.line([(17,y),(20,y-2),(20,y)],c[1]);p.line([(17,y-1),(19,y-2)],c[5])
    p.dot(15,8,c[4]);p.dot(10,21,c[4]);p.dot(21,21,c[4]);p.dot(24,12,c[2])
    return p

def item_designs():
    result={kind+'_ingot':ingot(kind) for kind in ['tin','lead','bronze','brass']}
    result.update({kind+'_nugget':nugget(kind) for kind in ['tin','lead']})
    result.update(unfired_coin_mold=mold(False),coin_mold=mold(True),gold_coin=coin(False),counterfeit_gold_coin=coin(True))
    for design in result.values():design.pixel_source='scripts/pixel_art/coinage.py'
    return result
