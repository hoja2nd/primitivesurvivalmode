"""Mercury suspension with sulfur grains and three pinpoints of diamond dust."""
from pixel_art.realistic_items import Pixel


def glass_bottle(p):
    rim, glass, edge, shine = '#293f4b', '#537482', '#91b6c1', '#e4f4f1'
    # Preserve the mercury bottle's stepped shoulders, broad foot and narrow neck.
    p.poly([(12,6),(20,6),(21,12),(26,16),(26,26),(22,30),(10,30),(6,26),(6,16),(11,12)], rim)
    p.poly([(13,7),(19,7),(20,13),(25,17),(25,25),(21,29),(11,29),(7,25),(7,17),(12,13)], glass)
    p.poly([(14,8),(17,8),(18,13),(22,16),(10,17),(14,12)], edge)
    p.line([(14,9),(14,12),(10,15)], shine)
    p.line([(19,12),(23,16)], edge)
    p.line([(7,17),(7,24),(10,27)], edge)
    p.line([(25,20),(25,25),(22,28)], edge)

    p.rect((10,5,22,8),rim)
    p.rect((11,6,21,7),edge)
    p.line([(12,6),(15,6)],shine)
    p.line([(19,7),(21,7)],glass)


def inner_wick(p, shadow, fiber, glint, wet_edge, wet_core):
    # Through the lip and clear neck, then a softer bend beneath the meniscus.
    p.line([(15,4),(15,8),(16,10),(16,13),(15,15)], shadow)
    p.line([(16,4),(16,8),(17,10),(17,13),(16,15)], fiber)
    for x,y in [(15,6),(16,9),(16,12),(15,14)]:
        p.dot(x,y,fiber)
        p.dot(x+1,y,glint)
    p.line([(15,16),(15,17),(13,19),(13,20)], wet_edge)
    p.line([(16,16),(16,17),(14,19),(14,20)], wet_core)


def vessel(lit):
    p = Pixel('Wick dipping into cloudy silver mercury, yellow sulfur and pale blue diamond dust. '
              + ('Blue flame at the wick tip.' if lit else 'Unlit sulfur wick.'))
    p.pixel_source = 'scripts/pixel_art/nether_flask.py'
    shine = '#e4f4f1'
    deep, shade, mid, light, silver = '#424854', '#636d7a', '#8e98a3', '#b8c1c7', '#e0e3df'
    ochre, amber, yellow = '#815219', '#df9f20', '#ffdf48'
    ice = '#91f4ff'

    glass_bottle(p)

    # Broad, opaque bands and a broken meniscus read as metal even at slot size.
    p.poly([(8,17),(13,16),(22,16),(24,18),(24,25),(21,28),(11,28),(8,25)], deep)
    p.poly([(9,18),(15,17),(23,18),(23,25),(20,27),(12,27),(9,24)], shade)
    p.poly([(9,18),(17,17),(23,18),(23,21),(17,23),(12,26),(9,24)], mid)
    p.poly([(9,18),(13,16),(21,16),(23,18),(18,19),(13,19),(10,21)], light)
    p.line([(10,17),(13,16),(18,16)], silver)
    p.line([(15,18),(19,18),(21,17)], mid)
    p.line([(14,26),(18,24),(21,24)], light)
    p.line([(12,27),(17,27)], mid)
    p.line([(10,16),(9,17),(9,20)], shine)
    p.dot(9,22,shine)
    p.line([(23,22),(23,24)], silver)

    inner_wick(p, ochre, amber, yellow, shade, mid)

    # One isolated texel per grain. Contrast the pale dust against the darker metal.
    for x,y,color in [(12,18,'#ffd52c'), (20,19,'#ffeba0'), (16,21,'#ffe756'),
                      (11,24,'#ffef71'), (20,26,'#ffc52e')]:
        p.dot(x,y,color)
    for x,y,color in [(17,18,'#65d5ff'), (12,21,ice), (19,23,'#c4f6ff')]:
        p.dot(x,y,color)

    # Glass lip, short plug and bent sulfur-coated wick.
    p.rect((12,3,20,5),deep)
    p.line([(13,4),(19,4)],shade)
    p.dot(15,5,ochre)
    p.dot(16,5,amber)
    p.line([(14,3),(16,3),(18,5),(21,4),(23,5)],ochre,2)
    p.line([(14,3),(16,3),(18,4),(21,3),(23,4)],amber)
    p.line([(14,3),(16,3)],yellow)
    p.line([(19,4),(21,3)],yellow)
    p.dot(23,4,deep)
    if lit:
        # The glass and suspended particles are identical in both states.
        p.poly([(22,4),(22,2),(24,3),(26,0),(26,3),(29,1),(28,6),(26,8),(24,8),(22,6)],'#164992')
        p.poly([(23,4),(25,2),(25,5),(28,3),(27,6),(25,7),(23,6)],'#138de0')
        p.poly([(23,5),(24,4),(25,5),(27,4),(26,7),(24,7)],'#2ce0fd')
        p.line([(24,6),(25,7),(25,5)],shine)
        p.dot(29,7,ice)
    return p


def flasks():
    return {'nether_flask': vessel(False), 'lit_nether_flask': vessel(True)}
