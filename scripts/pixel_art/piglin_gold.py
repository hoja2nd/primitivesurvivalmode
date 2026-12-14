"""Piglin axes and spears share the bronze tool silhouettes."""
from pixel_art.realistic_items import Pixel
from pixel_art.weapons_283 import BRONZE, rgba
from pixel_art.coinage import METALS


def gold_drops(items):
    gold = METALS['gold']
    colors = {rgba(c): rgba(g) for c, g in zip(BRONZE, [*gold[:-1], '#ffe397', gold[-1]], strict=True)}
    result = {}
    for kind in ('axe', 'spear'):
        source = items['bronze_' + kind].im
        p = Pixel('Bronze ' + kind + ' geometry, grip and transparency preserved with gold metal colors.')
        p.im = source.copy()
        for y in range(32):
            for x in range(32):
                color = source.getpixel((x, y))
                if color in colors:
                    p.im.putpixel((x, y), colors[color])
        p.pixel_source = 'scripts/pixel_art/piglin_gold.py'
        result['gold_' + kind] = p
    return result
