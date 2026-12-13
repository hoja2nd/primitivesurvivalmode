"""Direct 32-pixel shovels drawn from the supplied stone and metal references."""
from pixel_art.realistic_items import CORD, OXIDE, ROCK, STEEL, WOOD, Pixel
from pixel_art.weapons_283 import BRONZE


def handle(p, neck):
    p.poly([(3, 27), (neck[0] - 2, neck[1] - 1), neck, (6, 29), (4, 30)], WOOD[0])
    p.line([(4, 28), (neck[0] - 1, neck[1])], WOOD[3], 2)
    p.line([(4, 27), (neck[0] - 1, neck[1] - 1)], WOOD[4])
    p.grain([[(7, 24), (10, 21)], [(12, 19), (15, 16)]], WOOD[5])
    p.grain([[(6, 27), (8, 25)], [(10, 23), (13, 20)]], WOOD[2])
    p.dot(4, 29, WOOD[2])


def stone_shovel():
    p = Pixel('Straight wood shaft, chipped flat stone blade and crossed cord at the joint.')
    s = ROCK['hornfels']
    handle(p, (20, 13))
    p.poly([(14, 11), (18, 8), (23, 3), (25, 3), (28, 6), (30, 9),
            (30, 11), (22, 19), (20, 19), (20, 17), (16, 14)], s[0])
    p.poly([(16, 11), (24, 4), (28, 8), (29, 10), (22, 17), (20, 16)], s[1])
    p.poly([(17, 11), (21, 7), (23, 7), (25, 9), (23, 12), (20, 13)], s[2])
    p.line([(23, 5), (25, 5), (28, 8)], s[3])
    p.line([(29, 10), (27, 12), (24, 15)], s[2])
    p.grain([[(24, 7), (25, 8)], [(22, 15), (23, 14)]], s[3])
    p.line([(17, 15), (20, 12), (22, 11)], WOOD[0], 3)
    p.line([(17, 15), (20, 12), (22, 11)], WOOD[3])
    p.line([(16, 14), (18, 13), (20, 16)], CORD[1], 2)
    p.line([(16, 14), (18, 13), (20, 15)], CORD[3])
    p.line([(17, 17), (18, 15), (21, 13)], CORD[2])
    p.dot(18, 14, CORD[4])
    return p


def metal_shovel(palette, head):
    p = Pixel('Rounded shovel blade, scooped shoulders and a long socket with a narrow ground edge.')
    dark, shadow, body, ridge, gleam, edge, bevel = palette
    if head:
        p.poly([(3, 26), (11, 18), (12, 16), (9, 11), (6, 9), (10, 5), (16, 2),
                (21, 2), (26, 4), (29, 8), (30, 12), (29, 17), (24, 23),
                (21, 21), (16, 19), (14, 20), (7, 30), (5, 30)], dark)
        p.poly([(8, 9), (13, 5), (17, 3), (21, 3), (25, 5), (28, 9), (29, 13),
                (27, 17), (24, 21), (20, 19), (17, 17), (15, 17), (12, 15)], shadow)
        p.poly([(11, 9), (16, 6), (20, 5), (25, 7), (27, 10), (27, 14),
                (24, 18), (20, 17), (17, 15)], body)
        p.line([(6, 27), (12, 20), (18, 14), (22, 11)], body, 3)
        p.line([(5, 26), (12, 19), (17, 14), (20, 11)], ridge)
        p.line([(7, 27), (11, 23), (15, 19)], shadow)
        p.grain([[(11, 13), (12, 14)], [(18, 6), (21, 6)], [(24, 14), (24, 17)]], ridge)
        p.line([(17, 3), (21, 3), (25, 5), (28, 9), (29, 12)], edge)
        p.line([(22, 3), (25, 5), (27, 7)], bevel)
        p.line([(29, 13), (27, 17), (24, 21)], gleam)
    else:
        handle(p, (16, 17))
        p.poly([(12, 18), (18, 11), (18, 10), (16, 7), (18, 5), (22, 3), (25, 3),
                (28, 5), (29, 8), (28, 11), (24, 15), (21, 13), (19, 14),
                (15, 20), (13, 20)], dark)
        p.poly([(17, 7), (21, 5), (24, 4), (27, 5), (28, 8), (27, 11),
                (24, 14), (21, 12), (19, 11)], shadow)
        p.poly([(19, 7), (22, 5), (25, 5), (27, 7), (27, 9), (25, 12), (22, 11)], body)
        p.line([(13, 18), (18, 12), (22, 8), (24, 7)], body, 2)
        p.line([(13, 17), (18, 12), (22, 8)], ridge)
        p.line([(14, 19), (17, 16), (19, 13)], shadow)
        p.grain([[(20, 6), (22, 5)], [(25, 9), (25, 11)]], ridge)
        p.line([(22, 4), (25, 4), (27, 5), (28, 8)], edge)
        p.line([(25, 4), (27, 5)], bevel)
        p.line([(28, 8), (27, 11), (24, 14)], gleam)
    return p


def item_designs():
    iron = OXIDE + STEEL[:2]
    bronze = BRONZE
    result = {'stone_shovel': stone_shovel()}
    for name, palette in [('iron', iron), ('bronze', bronze)]:
        result[name + '_shovel'] = metal_shovel(palette, head=False)
        result[name + '_shovel_head'] = metal_shovel(palette, head=True)
    for sprite in result.values():
        sprite.pixel_source = 'scripts/pixel_art/shovels.py'
    return result
