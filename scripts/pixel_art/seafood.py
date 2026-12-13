"""Native32px seafood fillets: explicit flesh segments and a thin natural skin edge."""
from pixel_art.realistic_items import Pixel
def fillet(cooked):
    colors=['#35291f','#62402a','#92603a','#c28a4b','#e0b77b','#f0d3a0','#bbb398'] if cooked else ['#354246','#536970','#819c9b','#adb9ab','#d0cdb4','#eee2ca','#f6ead9']
    p=Pixel(('Roasted' if cooked else 'Raw')+' boneless seafood fillet; tapered moist flesh, segmented fibers and narrow skin edge.')
    p.poly([(3,24),(5,17),(11,10),(20,4),(25,3),(29,7),(28,15),(23,22),(15,27),(7,29),(3,27)],colors[0])
    p.poly([(5,24),(7,18),(13,11),(21,6),(25,5),(27,8),(26,14),(21,21),(14,25),(7,27)],colors[2])
    p.poly([(6,22),(10,15),(17,9),(23,6),(26,8),(24,14),(18,21),(11,25),(7,25)],colors[4])
    for pts in [[(8,20),(10,20),(12,23)],[(11,16),(14,17),(16,21)],[(15,12),(18,14),(20,17)],[(20,8),(23,10),(24,13)]]:p.line(pts,colors[1]);p.line([(x,y-1) for x,y in pts],colors[5])
    p.line([(7,25),(13,24),(19,20),(24,14),(26,9)],colors[3]);p.line([(5,25),(7,27),(14,26),(22,22),(27,15)],colors[1])
    for x,y in [(6,19),(9,15),(14,10),(21,6),(25,7),(12,25),(23,19)]:p.dot(x,y,colors[6])
    if cooked:
        for pts in [[(9,20),(11,23)],[(15,15),(17,19)],[(21,10),(23,13)]]:p.line(pts,colors[0])
    p.pixel_source='scripts/pixel_art/seafood.py';return p
def item_designs():return {'seafood_meat':fillet(False),'cooked_seafood_meat':fillet(True)}
