"""Reuse the authored mercury vessel, with a faceted seal and exposed sulfur wick."""
from pixel_art.minerals import extra


def flasks():
    result = {}
    for lit in (False, True):
        p = extra('mercury_bottle')
        p.pixel_source = 'scripts/pixel_art/nether_flask.py'
        p.note = 'Mercury vessel with a diamond stopper and a sulfur wick' + (' aflame.' if lit else '.')
        p.poly([(10,6),(13,3),(19,3),(22,6),(16,12)], '#194954')
        p.poly([(11,6),(13,4),(19,4),(21,6),(16,10)], '#259ba2')
        p.poly([(12,6),(14,4),(18,4),(16,10)], '#77e8dd')
        p.line([(12,6),(20,6)], '#b8f9ed')
        p.line([(14,5),(16,5)], '#ebfffb')
        p.poly([(9,4),(10,2),(13,1),(19,1),(22,3),(21,5),(14,4),(11,5)], '#795021')
        p.poly([(10,4),(11,2),(16,2),(20,3),(17,4),(14,3)], '#d89d23')
        p.line([(11,3),(13,2),(15,2)], '#ffec72')
        p.dot(19,3,'#ffda46')
        p.line([(20,3),(23,4),(25,3)], '#a66c23')
        p.line([(21,3),(23,3),(25,2)], '#ffdc55')
        if lit:
            p.poly([(23,5),(25,0),(26,3),(29,1),(28,6),(26,8)], '#e74618')
            p.poly([(24,5),(25,2),(26,5),(28,3),(27,6),(26,7)], '#ff9e27')
            p.line([(25,5),(26,6),(26,4)], '#fff6a5')
            p.dot(30,4,'#ff9e27')
            p.dot(22,0,'#f35318')
        result[('lit_' if lit else '') + 'nether_flask'] = p
    return result
