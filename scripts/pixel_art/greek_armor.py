"""User references: uncrested Corinthian cheek/nasal helmet and cast muscle cuirass.
Every item mark is an integer on the final32px grid; worn atlas uses native64x32 UV texels.
"""
from PIL import Image,ImageDraw
from pixel_art.realistic_items import Pixel
from pixel_art.distillation_revision import PALETTES
from pathlib import Path
import json

# Scoped armor palette: dark worked iron with narrow polished ridges; other metals
# retain the existing material colors shared with ingots and plates.
ARMOR_PALETTES={**PALETTES,'iron':['#242b2e','#333c40','#475254','#596669','#728184','#9aa7a8','#c5ceca','#edf0df']}

def armor(kind,chest=False):
    c=ARMOR_PALETTES[kind];p=Pixel(kind+' '+('Greek cast muscle cuirass, open shoulder straps and armholes, pectoral/abdominal relief, rolled rounded waist and side ties.' if chest else 'Uncrested Corinthian helmet, curved dome, two angular eye openings, central nasal, long cheek guards and flared neck.')+' Direct final32 pixel art from user-supplied silhouette references; fitted 0.15.5 shell with finer hammered facets and narrow rolled-edge reflections.')
    if chest:
        p.poly([(7,3),(11,3),(12,6),(19,6),(20,3),(24,3),(25,7),(23,11),(24,17),(26,25),(24,28),(20,30),(11,30),(7,28),(5,25),(7,17),(8,11),(6,7)],c[0])
        p.poly([(8,4),(10,4),(11,8),(20,8),(21,4),(23,4),(23,8),(21,11),(22,17),(24,25),(22,27),(19,28),(12,28),(9,26),(7,25),(9,17),(10,11),(8,8)],c[4])
        p.line([(8,4),(10,5),(11,8),(20,8),(21,5),(23,4)],c[6]);p.line([(10,10),(8,15),(8,19)],c[6]);p.line([(21,10),(23,15),(23,20)],c[2])
        for points,shade in [([(10,10),(14,10),(15,12),(14,15),(10,16),(9,14)],5),([(17,10),(20,10),(22,13),(21,15),(17,15),(16,13)],3)]:p.poly(points,c[shade])
        p.line([(10,16),(13,17),(15,16)],c[1]);p.line([(17,16),(20,17),(22,16)],c[1]);p.line([(11,11),(13,11)],c[6]);p.line([(18,11),(20,12)],c[5]);p.line([(15,10),(15,14)],c[3])
        p.poly([(11,19),(14,18),(15,20),(14,22),(11,22)],c[5]);p.poly([(17,18),(20,19),(20,22),(17,21)],c[3]);p.line([(12,23),(14,24),(16,23),(19,24)],c[3]);p.dot(16,25,c[1]);p.dot(16,24,c[5])
        p.line([(8,25),(10,27),(13,29),(19,29),(23,27),(25,25)],c[6]);p.line([(11,28),(14,29),(18,29),(22,27)],c[5])
        for x,y in [(8,6),(22,6),(7,20),(6,24),(23,20),(24,24)]:p.dot(x,y,c[7]);p.dot(x,y+1,c[2])
        p.line([(6,19),(5,21),(6,22)],'#49382b');p.line([(24,19),(26,21),(25,23)],'#49382b')
        # Narrow rolled edges, attachment rivets and short hand-worked facets.
        p.line([(9,8),(10,10),(9,13)],c[6]);p.line([(21,8),(22,10)],c[5])
        p.line([(11,13),(13,12),(14,13)],c[6]);p.line([(18,13),(20,13)],c[5])
        p.dot(10,15,c[4]);p.dot(20,14,c[4]);p.line([(11,18),(13,18)],c[2])
        p.line([(10,20),(10,22)],c[6]);p.line([(18,19),(20,20)],c[4])
        p.line([(9,24),(10,25)],c[3]);p.line([(20,25),(22,24)],c[3])
        p.dot(8,7,c[7]);p.dot(22,7,c[6]);p.dot(7,23,c[6]);p.dot(24,23,c[5])
        p.line([(10,27),(14,28),(18,28)],c[7]);p.line([(19,27),(22,26)],c[4])
    else:
        p.poly([(11,2),(20,2),(25,5),(28,10),(28,17),(27,21),(29,25),(24,28),(20,29),(18,25),(18,18),(14,18),(13,26),(8,30),(3,27),(5,22),(5,15),(4,11),(6,6)],c[0])
        p.poly([(11,3),(20,3),(24,6),(26,10),(26,16),(24,20),(27,25),(22,27),(20,26),(20,17),(18,13),(12,13),(12,23),(8,28),(5,26),(7,21),(7,14),(6,10),(8,6)],c[4])
        p.poly([(10,5),(15,4),(19,4),(23,6),(24,10),(18,9),(12,10),(8,11),(8,8)],c[5]);p.line([(9,6),(12,4),(19,4)],c[6]);p.line([(23,8),(25,11),(25,15)],c[3])
        # Actual openings and continuous nasal/cheek metal, no crest or fantasy spikes.
        p.poly([(7,13),(12,14),(14,16),(11,18),(8,17)],'#251f1a');p.poly([(18,13),(24,12),(23,16),(19,18),(17,16)],'#251f1a')
        p.line([(7,12),(11,13),(14,15)],c[6]);p.line([(18,12),(23,11)],c[6]);p.poly([(14,12),(17,12),(17,22),(15,24),(14,22)],c[3]);p.line([(14,13),(14,22),(15,23)],c[6]);p.line([(16,14),(16,21)],c[4])
        p.poly([(8,19),(12,18),(11,25),(8,28),(6,26)],c[5]);p.line([(7,20),(6,25),(8,27)],c[6]);p.poly([(20,19),(23,18),(23,23),(26,25),(21,27)],c[3]);p.line([(21,19),(21,25)],c[5]);p.line([(23,27),(27,25)],c[5])
        for x,y in [(7,11),(25,17),(9,26)]:p.dot(x,y,c[7])
        p.line([(10,7),(13,6),(17,6)],c[6]);p.line([(20,5),(23,7)],c[4])
        p.line([(7,10),(10,9)],c[5]);p.line([(23,9),(25,12)],c[2])
        p.dot(11,5,c[7]);p.dot(23,10,c[5]);p.dot(8,22,c[6]);p.dot(21,23,c[2])
        p.line([(8,18),(10,18)],c[2]);p.line([(20,18),(22,17)],c[1])
        p.line([(16,13),(16,19)],c[2]);p.line([(15,14),(15,19)],c[5])
        p.line([(6,26),(8,28)],c[7]);p.line([(21,26),(24,25)],c[5])
    p.pixel_source='scripts/pixel_art/greek_armor.py';return p

def atlas(kind):
    c=[tuple(bytes.fromhex(color[1:]+'ff')) for color in ARMOR_PALETTES[kind]];im=Image.new('RGBA',(64,32))
    mask=json.loads((Path(__file__).resolve().parents[2]/'art/pixels/armor-0.15.5/user-shape.json').read_text(encoding='utf-8'))['alpha']
    def patch(x,y,rows):
        for dy,row in enumerate(rows.split()):
            for dx,tone in enumerate(row):
                if mask[y+dy][x+dx]=='#':im.putpixel((x+dx,y+dy),c[int(tone)])
    # All final-texel tonal grids are authored explicitly; the user's cutouts are immutable.
    patch(8,0,'34455543 45666543 56665543 66555433 65554432 55544332 45443322 34332221')
    patch(16,0,'23344332 34455432 45554432 45544332 34433221 33322221 23222211 12222111')
    patch(0,8,'35655443 45554433 46544332 45543332 45433322 35433222 34543221 23433211')
    patch(8,8,'45666543 56555443 45565432 35643432 35643432 35643432 35643432 23433221')
    patch(16,8,'34443332 45543322 45433221 35432221 34432211 34322211 34433221 23322111')
    patch(24,8,'34455443 45455432 56544332 45543332 45433322 35433222 34543322 23433211')
    patch(20,16,'56655654 45533543 45433443 34322332')
    patch(28,16,'34433432 34322332 34322332 23311221')
    patch(16,20,'5443 4332 6432 5332 4332 5322 6432 5332 4332 4332 5443 3553')
    patch(20,20,'56655654 65544343 65543543 56433543 45322432 34222321 45533543 46543532 35432432 34431332 45544543 35666532')
    patch(28,20,'4332 3321 5321 4321 3321 4321 5321 4321 3321 3321 4332 3442')
    # The back has scapular ridges and a center spine, rather than copied front pectorals.
    patch(32,20,'46533543 56433453 65433443 56422343 45322332 44322332 45333443 54333443 45322343 34322332 45433443 35666532')
    # Small fixed rivets and edge reflections, never random speckle.
    for x,y,tone in [(2,9,6),(18,9,5),(26,10,5),(8,8,7),(11,10,6),(15,14,4),(21,22,7),(26,22,5),(18,23,7),(30,23,6),(18,27,6),(30,27,5),(22,30,7),(35,30,6)]:
        if mask[y][x]=='#':im.putpixel((x,y),c[tone])
    assert all(bool(im.getpixel((x,y))[3])==(mask[y][x]=='#') for y in range(32) for x in range(64)), 'User armor silhouette changed'
    # The returned iron project supersedes these 0.15.5 texels for every material.
    # Import exact integer tone positions, including the user's two new cutouts.
    from pixel_art.user_armor import apply_user_pixels
    return apply_user_pixels(im,kind,ARMOR_PALETTES)
