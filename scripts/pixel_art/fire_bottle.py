"""Pale cream liquid, braided cord and a torch-colored flame for the ordinary bottle."""
from pixel_art.nether_flask import glass_bottle, inner_wick
from pixel_art.realistic_items import Pixel


def bottle(lit):
    p = Pixel('Braided cord extending into pale cream liquid. ' + ('Torch-colored flame.' if lit else 'Unlit.'))
    p.pixel_source = 'scripts/pixel_art/fire_bottle.py'
    glass_bottle(p)
    rim, deep, shade, liquid, cream, light = '#827766', '#baab8d', '#e4d9ba', '#f8efd7', '#fff7e3', '#fffdf5'
    shine, straw, rope, twist = '#e4f4f1', '#ffdb91', '#bc8749', '#73502f'

    p.poly([(8,17),(11,15),(21,15),(24,17),(24,25),(21,28),(11,28),(8,25)], rim)
    p.poly([(9,17),(23,17),(23,25),(20,27),(12,27),(9,24)], deep)
    p.poly([(9,17),(22,17),(22,24),(18,26),(12,26),(9,23)], shade)
    p.poly([(9,17),(22,17),(21,21),(17,24),(12,24),(9,21)], liquid)
    p.poly([(9,17),(11,16),(21,16),(23,17),(20,18),(12,18)], cream)
    p.line([(10,17),(13,16),(19,16)], light)
    p.line([(12,20),(12,22),(14,24)], cream)
    p.line([(12,27),(18,27),(20,26)], liquid)
    p.line([(10,16),(9,17),(9,20)], light)
    p.dot(9,22,shine)
    p.line([(23,22),(23,24)], light)

    p.rect((12,3,20,5), rim)
    p.line([(13,4),(19,4)], twist)
    p.line([(14,5),(16,2),(20,2),(24,5)], rim, 3)
    p.line([(14,5),(16,2),(20,2),(24,5)], rope, 2)
    for x,y in [(15,3),(18,2),(21,3)]:
        p.line([(x,y),(x-1,y+1)], straw)
        p.dot(x+1,y+1,twist)
    p.dot(24,5,rim)
    inner_wick(p, twist, rope, straw, deep, shade)
    if lit:
        p.poly([(22,6),(21,3),(24,4),(26,0),(27,4),(29,2),(29,6),(27,9),(24,9)], '#ff0000')
        p.poly([(23,6),(22,4),(24,5),(26,2),(27,6),(29,4),(28,7),(26,9),(24,8)], '#ff6a00')
        p.poly([(23,6),(25,7),(25,4),(27,6),(27,8),(24,8)], '#ffd800')
        p.line([(25,7),(26,8),(26,6)], '#fff5c6')
        p.dot(30,1,'#ff6a00')
    return p


def bottles():
    return {'fire_bottle': bottle(False), 'lit_fire_bottle': bottle(True)}
