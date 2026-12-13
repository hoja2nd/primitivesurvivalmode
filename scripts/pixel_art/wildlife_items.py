"""Five original 32px spawn eggs: direct integer silhouettes and species coat markings."""
from pixel_art.realistic_items import Pixel

PALETTES={
 'deer':['#30251d','#55402a','#765536','#976e45','#b58a59','#d4ad78','#ead2a6'],
 'boar':['#1f1b18','#353029','#4b4238','#625648','#786955','#98866e','#b6a48c'],
 'bear':['#241c17','#433126','#664a35','#866343','#aa8459','#c2a27c','#d9c3a1'],
 'aurochs':['#0e1113','#1c2024','#30343a','#484a4d','#64635d','#8e8265','#c2ab7e'],
 'mouflon':['#30231e','#54362b','#79503a','#a16c48','#be9063','#d8bc90','#eee1bb'],
}

def egg(species):
    c=PALETTES[species];p=Pixel('Spawn egg for '+species+': tall tapered shell, inset shaded edge, irregular species-colored coat islands; authored directly at 32px.')
    p.poly([(13,2),(18,2),(21,5),(25,11),(28,18),(28,24),(25,29),(21,31),(10,31),(5,28),(3,23),(4,16),(7,9),(10,5)],c[0])
    p.poly([(13,3),(18,3),(21,7),(24,12),(26,19),(25,26),(21,29),(11,29),(7,26),(5,22),(6,16),(9,9)],c[2])
    p.poly([(13,4),(17,4),(20,9),(22,15),(21,23),(17,27),(10,26),(7,22),(8,15),(11,8)],c[3])
    p.poly([(13,5),(16,5),(17,8),(14,10),(10,16),(9,21),(7,19),(9,12)],c[4])
    p.line([(12,6),(10,9)],c[5]);p.line([(6,23),(8,27),(12,29),(20,29),(24,27)],c[1])
    spots=[[(16,10),(20,9),(22,12),(20,15),(16,14)],[(7,17),(11,16),(13,19),(10,22),(7,21)],[(18,22),(22,20),(25,22),(23,26),(18,27)],[(13,27),(15,25),(16,28),(14,29)]]
    for poly in spots:p.poly(poly,c[1]);p.dot(poly[0][0]+1,poly[0][1]+1,c[2])
    if species in ('mouflon','deer'):
        p.poly([(15,17),(19,16),(21,18),(20,21),(16,23),(14,21)],c[6]);p.line([(16,22),(19,21),(20,19)],c[5])
    if species=='aurochs':p.line([(15,5),(16,8),(15,10)],c[6]);p.dot(16,6,c[5])
    if species=='bear':p.line([(18,12),(19,11),(20,12)],c[5]);p.line([(20,24),(22,22),(23,23)],c[4])
    return p

def item_designs():
    result={species+'_spawn_egg':egg(species) for species in PALETTES}
    for design in result.values():design.pixel_source='scripts/pixel_art/wildlife_items.py'
    return result
