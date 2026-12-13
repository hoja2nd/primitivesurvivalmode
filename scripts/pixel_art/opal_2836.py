"""A milky broad rough opal, authored directly at 32px from visual observation.

The body shades and three play-of-colour hues are the unchanged opal-ore
inclusion palette. The attached photograph supplies form only, never pixels.
"""
from pixel_art.realistic_items import Pixel

ORE_COLOURS=['#454a4b','#6b7777','#93a9a6','#d0dbcd','#e7e9d8','#fff8e7','#90c4bb','#c8a4bc','#b1bf81']


def opal():
    p=Pixel('Broad irregular translucent milky opal: pale blue/green silica, soft pink and yellow-green internal colour plates; narrow dark broken matrix below. Photo used for form only. Exact opal-ore inclusion colours retained.')
    edge=[(3,14),(5,10),(9,7),(14,5),(19,4),(24,6),(27,9),(29,13),(28,18),(26,22),(22,25),(15,27),(9,26),(5,23),(2,19)]
    p.poly(edge,'#93a9a6')
    p.poly([(4,14),(6,11),(10,8),(15,6),(20,5),(24,7),(27,10),(28,14),(26,19),(22,23),(15,25),(9,24),(5,21),(3,18)],'#d0dbcd')
    p.poly([(10,9),(16,7),(21,7),(24,10),(22,15),(16,18),(9,19),(5,17),(6,13)],'#e7e9d8')
    p.poly([(20,8),(25,9),(27,12),(27,16),(24,20),(20,23),(16,23),(17,18),(20,15)],'#c5dce1')
    p.poly([(5,18),(10,19),(15,18),(18,20),(16,24),(10,25),(6,22),(4,20)],'#b4c7bd')
    p.poly([(9,11),(13,8),(18,7),(19,10),(16,13),(11,15),(7,15)],'#dce9e3')
    p.poly([(21,12),(25,11),(26,14),(24,16),(21,18),(19,17)],'#e0edf0')
    p.poly([(9,24),(14,25),(20,24),(24,22),(26,20),(26,23),(22,25),(15,27),(10,26)],'#6b7777')
    p.poly([(15,26),(20,25),(23,23),(25,23),(22,25),(17,27)],'#454a4b')
    p.line([(7,23),(11,24),(15,24)],'#93a9a6');p.line([(18,25),(21,24),(23,22)],'#93a9a6')
    # Deliberately placed, interlocking colour windows, not a noise texture.
    for points in [
        [(6,12),(8,10),(10,11),(9,13),(7,14)],
        [(11,17),(13,15),(15,16),(14,19),(12,20)],
        [(17,9),(19,8),(20,10),(19,12),(17,11)],
        [(21,18),(24,17),(24,19),(21,21),(19,20)],
        [(7,20),(9,19),(10,21),(8,23),(6,22)],
    ]:p.poly(points,'#90c4bb')
    for points in [
        [(12,11),(14,10),(15,12),(13,14),(11,13)],
        [(18,14),(20,12),(22,13),(21,15),(19,16)],
        [(15,20),(17,18),(19,19),(18,22),(16,23)],
        [(23,9),(25,10),(25,12),(23,12)],
    ]:p.poly(points,'#c8a4bc')
    for points in [
        [(9,9),(11,8),(12,10),(10,12),(9,11)],
        [(8,16),(10,15),(11,17),(9,19),(7,18)],
        [(15,13),(17,12),(18,14),(16,16),(14,15)],
        [(20,8),(22,8),(22,10),(20,11)],
        [(11,21),(13,20),(14,22),(12,24),(10,23)],
    ]:p.poly(points,'#b1bf81')
    # Pale fracture lips separate overlapping windows while keeping colour visible.
    for points in [[(6,12),(8,11)],[(10,9),(12,8),(14,8)],[(15,6),(18,5),(20,6)],[(12,15),(14,14)],[(18,10),(19,9)],[(20,16),(22,15)],[(8,20),(9,19)],[(14,21),(16,20)],[(21,21),(23,20)],[(25,12),(27,13),(27,15)],[(4,15),(3,18),(5,20)]]:p.line(points,'#fff8e7')
    p.line([(24,7),(26,9),(27,11)],'#e0edf0');p.line([(10,25),(13,26),(15,25)],'#e7e9d8')
    p.dot(17,16,'#e7e9d8');p.dot(11,13,'#d0dbcd');p.dot(22,13,'#c5dce1');p.dot(15,9,'#b4c7bd')
    p.pixel_source='scripts/pixel_art/opal_2836.py'
    return p
