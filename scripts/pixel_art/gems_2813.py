"""Thin, broken mineral margins and vivid opal play of colour, authored at32px."""
from pixel_art.gems_2812 import item_designs as previous_designs


def margins(p, name):
    # Every face/stroke is explicitly placed in the existing specimen silhouette.
    # Narrow coloured edges replace the broad, single dark contour; internal
    # fractures and the previous transparent mineral facets remain intact.
    if name == 'rough_ruby':
        p.poly([(7,4),(13,2),(22,3),(23,4),(13,3),(9,5)], '#a32d48')
        p.poly([(6,6),(7,6),(5,10),(4,14),(3,14),(3,11)], '#c3445c')
        p.poly([(23,4),(27,7),(27,12),(26,10),(25,7)], '#7c1d34')
        p.line([(28,15),(28,22),(25,28),(21,29)], '#7c1d34')
        p.line([(27,14),(27,20),(25,24),(23,27)], '#a32d48')
        p.line([(4,18),(4,23),(8,28),(13,29),(17,30)], '#a32d48')
        p.line([(9,28),(14,29),(18,29),(22,28),(25,27)], '#7c1d34')
        p.line([(10,11),(14,11),(16,11)], '#c3445c')
        p.line([(8,4),(10,4),(12,3)], '#dd6c7c')
    elif name == 'rough_sapphire':
        p.poly([(8,8),(18,1),(24,4),(24,5),(20,3),(18,2),(10,9)], '#2d58ad')
        p.line([(8,9),(6,12),(4,15),(5,18)], '#416fc7')
        p.poly([(24,5),(27,11),(26,24),(25,24),(26,12),(23,6)], '#204181')
        p.line([(25,7),(26,12),(25,21)], '#2d58ad')
        p.line([(5,19),(5,22),(10,28),(16,29),(20,30)], '#2d58ad')
        p.poly([(11,28),(18,29),(20,29),(25,24),(23,27),(21,29),(20,30),(15,29)], '#204181')
        p.line([(19,2),(21,3),(23,4)], '#6592dc')
        p.line([(6,23),(8,26),(10,27)], '#416fc7')
    elif name == 'rough_garnet':
        p.line([(9,3),(14,3),(17,3)], '#aa6251')
        p.poly([(18,3),(21,3),(28,11),(28,12),(26,10),(21,4)], '#83312d')
        p.line([(8,4),(4,8),(2,14),(3,17)], '#934538')
        p.line([(3,11),(3,14),(4,17),(4,20)], '#602325')
        p.poly([(28,13),(29,20),(23,28),(22,28),(27,20),(27,15)], '#602325')
        p.line([(28,18),(28,20),(25,24)], '#83312d')
        p.line([(4,21),(5,24),(13,30),(18,29)], '#83312d')
        p.poly([(8,26),(12,28),(16,29),(22,27),(23,28),(13,30)], '#602325')
        p.line([(6,24),(9,27),(11,28)], '#aa6251')
        p.line([(28,14),(28,19),(25,23),(23,26)], '#83312d')
        p.line([(19,27),(22,26),(25,22)], '#934538')
    elif name == 'rough_opal':
        p.poly([(8,7),(13,5),(17,2),(23,5),(27,8),(26,9),(22,6),(17,4),(14,6),(9,8)], '#c9b086')
        p.line([(15,4),(17,3),(19,4)], '#eee3c9')
        p.poly([(7,8),(4,11),(1,19),(2,20),(4,15),(5,12),(8,9)], '#e1cfaa')
        p.poly([(27,9),(30,16),(28,23),(27,23),(28,18),(28,14),(26,10)], '#c9b086')
        p.line([(28,13),(29,16),(28,20)], '#e1cfaa')
        p.poly([(3,21),(5,25),(12,29),(21,28),(28,23),(25,24),(20,27),(12,28),(7,25)], '#c9b086')
        p.line([(5,24),(9,27),(12,28),(16,28)], '#e4b761')
        p.line([(22,27),(25,25),(27,24)], '#e1cfaa')
        p.poly([(27,11),(29,16),(27,22),(23,25),(20,27),(12,28),(9,26),(13,27),(20,26),(26,22),(28,16)], '#e1cfaa')
        p.line([(28,14),(28,17),(27,20)], '#eee3c9')
    elif name in ('amethyst_shard', 'quartz'):
        violet = name == 'amethyst_shard'
        shade, side, light, root = (('#a17bb4','#8f73a8','#c8aed3','#c3afd8') if violet else ('#d2d6c8','#adb3a7','#eeead6','#cdd6c9'))
        p.line([(15,1),(18,2),(25,11)], shade)
        p.poly([(18,3),(24,11),(25,13),(24,14),(23,12),(19,6)], side)
        p.line([(24,12),(25,12),(25,26),(22,29)], side)
        p.line([(5,16),(5,26),(10,30)], shade)
        p.line([(6,15),(6,25)], light)
        p.line([(10,30),(16,29),(22,29)], root)
        p.line([(23,27),(24,26)], light)
        p.line([(20,6),(22,9),(23,10)], light)
    elif name == 'diamond':
        p.line([(16,1),(2,15)], '#d5dbce')
        p.line([(15,3),(4,15)], '#f2efda')
        p.line([(16,1),(29,15)], '#c1c9bf')
        p.line([(19,5),(26,13)], '#e5e6d4')
        p.line([(2,15),(3,18),(16,30)], '#c1c9bf')
        p.line([(29,15),(28,18),(16,30)], '#a9b5ae')
        p.line([(28,18),(23,23),(20,26)], '#d5dbce')
        p.line([(6,20),(9,23),(11,24)], '#e5e6d4')
        p.line([(15,28),(16,29),(17,28)], '#f2efda')
    elif name == 'emerald':
        p.poly([(8,4),(18,2),(25,5),(25,6),(18,3),(10,5)], '#49a975')
        p.line([(7,6),(4,10),(5,17)], '#318a5e')
        p.poly([(5,11),(6,12),(6,24),(5,23)], '#49a975')
        p.poly([(25,6),(27,10),(26,25),(25,25),(26,11),(24,7)], '#236a4c')
        p.line([(27,12),(26,18),(26,23)], '#318a5e')
        p.poly([(5,24),(5,26),(11,30),(21,29),(26,25),(23,26),(20,28),(12,29),(8,26)], '#318a5e')
        p.line([(10,29),(13,29),(17,29)], '#68bb8b')
        p.line([(11,12),(16,13),(19,13),(22,11)], '#236a4c')
        p.line([(24,10),(26,10)], '#49a975')
    elif name == 'lapis_lazuli':
        p.poly([(7,7),(14,3),(21,4),(24,9),(23,9),(20,5),(14,4),(9,7)], '#2957bb')
        p.line([(6,9),(4,12),(1,16),(2,19)], '#1c4191')
        p.line([(4,13),(3,16),(3,20)], '#4679cf')
        p.poly([(25,11),(28,12),(30,21),(27,27),(26,27),(28,22),(29,20),(27,14)], '#1c4191')
        p.line([(29,18),(29,21),(27,25)], '#2957bb')
        p.poly([(2,22),(2,23),(8,28),(18,29),(27,27),(24,27),(18,28),(9,27),(5,24)], '#1c4191')
        p.line([(6,25),(11,27),(15,27)], '#2957bb')
        p.line([(15,4),(18,5),(20,5)], '#4679cf')
    p.note += ' Narrow hand-placed coloured margins replace the thick uniform dark border without changing the silhouette.'
    # Explicit corner cutouts keep the earlier natural stair-step silhouettes.
    cutouts = {
        'rough_ruby': [(11,29),(12,29),(22,29),(23,29),(15,30),(16,30)],
        'rough_sapphire': [(7,25),(13,29),(14,29),(18,30),(19,30)],
        'rough_garnet': [(7,26),(11,29),(14,30),(15,30)],
        'diamond': [(23,8),(9,24)],
        'amethyst_shard': [(16,1),(7,28),(11,30),(12,30)],
        'quartz': [(16,1),(7,28),(11,30),(12,30)],
        'lapis_lazuli': [(2,14)],
    }
    for x, y in cutouts.get(name, []):
        p.dot(x, y, '#00000000')


def opal_flashes(p):
    # Four chromatic faces, not a glow filter: irregular stepped plates separated
    # by the preserved creamy silica. Ivory glints expose the internal layering.
    green, teal, violet, orange = '#6dde61', '#45d6cd', '#af7bef', '#ffae46'
    p.poly([(17,10),(20,9),(22,10),(21,12),(19,13),(17,12)], green)
    p.line([(18,10),(20,10)], '#c7d77a')
    p.line([(20,12),(21,11)], '#fff5e2')
    p.poly([(6,14),(9,12),(11,13),(10,16),(7,17),(6,16)], teal)
    p.line([(7,14),(9,13)], '#fff5e2')
    p.dot(9,16,'#72b99c')
    p.poly([(12,14),(15,12),(17,13),(16,16),(13,18),(11,17)], violet)
    p.line([(12,15),(14,13),(15,13)], '#e2dbef')
    p.line([(14,17),(16,15)], '#a8b2d7')
    p.poly([(8,20),(11,18),(13,19),(12,21),(10,23),(8,22)], orange)
    p.line([(9,20),(11,19)], '#e4b761')
    p.line([(9,22),(10,22)], '#fff5e2')
    p.poly([(17,18),(20,16),(22,17),(21,20),(18,21),(16,20)], teal)
    p.poly([(19,18),(21,17),(21,19),(19,20)], green)
    p.line([(17,19),(18,18)], '#dce8d6')
    p.line([(17,23),(19,22),(20,22)], violet)
    p.line([(14,22),(15,21)], green)
    p.dot(22,13,orange)
    p.note += ' Saturated green, turquoise, violet and amber internal colour plates with small pale glints make opal play of colour legible at inventory scale.'


def item_designs():
    result = previous_designs()
    for name, p in result.items():
        alpha = p.im.getchannel('A').tobytes()
        margins(p, name)
        if name == 'rough_opal':
            opal_flashes(p)
        assert p.im.getchannel('A').tobytes() == alpha, (name, 'Margin changed specimen silhouette')
        p.pixel_source = 'scripts/pixel_art/gems_2813.py'
    return result
