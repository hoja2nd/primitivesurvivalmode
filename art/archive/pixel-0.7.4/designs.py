"""Native pixel designs. All coordinates refer to final 32px items / 16px tiles.

No input images, scaling, randomness, filtering, quantization or dithering.
Edit these coordinates/palettes; Generate-PixelArt.py exports the exact color grid.
"""
from PIL import Image, ImageDraw


WOOD = ['#30221b', '#543524', '#795035', '#a57245', '#c69860', '#e3bd80']
CORD = ['#59412b', '#947249', '#c6a371', '#ead19a']
IRON = ['#30363e', '#515b66', '#7c8a95', '#adbac1', '#d8e1dd', '#f4f2df']
OBSIDIAN = ['#211d2c', '#302c43', '#49425f', '#67627b', '#90869e', '#b3abb8']
CLAY = ['#432d28', '#71483b', '#a16b51', '#c38e68', '#ddb38a', '#eed1a8']
FIRE = ['#542a27', '#a34229', '#da682a', '#f49d37', '#f8d45b', '#fff1a4']
ROCKS = {
    'stone': ['#303137', '#50535a', '#72767a', '#989b99', '#babbb1', '#dad8c8'],
    'chert': ['#39352d', '#625d4b', '#878169', '#aba386', '#d1c7a4', '#eee0bc'],
    'shale': ['#2b303a', '#414b58', '#606c78', '#85919a', '#adb6ba', '#ced2ce'],
    'hornfels': ['#2e2929', '#4a4142', '#665a5a', '#897874', '#b09c8b', '#d3baa0'],
    'obsidian': OBSIDIAN,
    'quartzite': ['#4a3f42', '#75666b', '#a08c8e', '#c5b0aa', '#e4d2c3', '#fff0d8'],
    'granite': ['#493c39', '#74605a', '#a77d70', '#ce9d87', '#e5c5a6', '#f6dfbd', '#56575a'],
    'basalt': ['#25292d', '#3d4348', '#555e62', '#738082', '#94a09f', '#b1b9ad'],
    'limestone': ['#514a38', '#7d7456', '#a99f7a', '#ccc29a', '#e6dfb9', '#faf0cf'],
    'sandstone': ['#64472e', '#997043', '#be945c', '#d9b579', '#edd19a', '#ffe5b5'],
}
MATERIAL_NOTES = {
    'chert': 'Waxy fine-grained silica; broad conchoidal fracture bands and pale cortex.',
    'shale': 'Flat slab with parallel thin bedding and offset broken edges.',
    'hornfels': 'Dense contact-metamorphic stone; compact angular fracture faces.',
    'obsidian': 'Volcanic glass; dark broad facets with narrow sharp reflection ribbons.',
    'quartzite': 'Interlocking quartz mosaic; coarse light crystalline clusters.',
    'granite': 'Coarse pink feldspar, light quartz and dark mica clusters.',
    'basalt': 'Fine dark volcanic groundmass with sparse short vesicle shapes.',
    'limestone': 'Pale carbonate beds and sparse curved fossil impressions.',
    'sandstone': 'Warm cemented grains grouped in thin cross-bedded bands.',
    'stone': 'Neutral compact rock; large readable broken planes.',
}


class Pixel:
    def __init__(self, size, note, tileable=False, fill=None):
        self.im = Image.new('RGBA', (size, size), fill or (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.im)
        self.note, self.tileable = note, tileable

    def poly(self, points, color):
        self.d.polygon(points, fill=color)

    def rect(self, box, color):
        self.d.rectangle(box, fill=color)

    def line(self, points, color, width=1):
        self.d.line(points, fill=color, width=width)

    def dot(self, x, y, color):
        self.im.putpixel((x, y), Image.new('RGBA', (1, 1), color).getpixel((0, 0)))

    def oval(self, box, color):
        self.d.ellipse(box, fill=color)

    def periodic_edges(self):
        # Explicit equal boundary pixels for these repeating surfaces, at native size.
        for i in range(15):
            self.im.putpixel((15, i), self.im.getpixel((0, i)))
            self.im.putpixel((i, 15), self.im.getpixel((i, 0)))
        self.im.putpixel((15, 15), self.im.getpixel((0, 0)))


def handle(p, end=(5, 28), start=(20, 13), thick=5):
    p.line([end, start], WOOD[0], thick + 2)
    p.line([(end[0], end[1]-1), (start[0], start[1]-1)], WOOD[2], thick)
    p.line([(end[0]-1, end[1]-1), (start[0]-1, start[1]-1)], WOOD[4], 2)
    p.line([(8, 25), (11, 22)], WOOD[3], 2)


def binding(p, x=19, y=14):
    for dx, dy in [(0, 0), (-2, 3), (-4, 6)]:
        p.line([(x+dx-2, y+dy-2), (x+dx+2, y+dy+2)], CORD[0], 3)
        p.line([(x+dx-2, y+dy-2), (x+dx+1, y+dy+1)], CORD[2], 1)


def knife(material='iron', blade_only=False):
    c = IRON if material == 'iron' else ROCKS[material]
    p = Pixel(32, f'{material} knife: continuous cutting edge, broad face, distinct short grip.')
    if blade_only:
        p.poly([(6,28),(7,23),(13,17),(16,10),(25,2),(29,1),(29,6),(24,14),(18,21),(13,23),(9,29)], c[0])
        p.poly([(9,26),(15,19),(18,20),(12,23)], c[2])
    else:
        handle(p, (5,27), (16,16), 5)
    p.poly([(13,17),(15,10),(25,2),(29,1),(29,6),(24,14),(19,20)], c[0])
    p.poly([(15,16),(17,10),(25,3),(27,3),(26,8),(20,16),(18,18)], c[2])
    p.poly([(18,15),(23,9),(26,3),(28,2),(28,6),(23,14),(19,18)], c[4])
    p.line([(16,14),(20,9),(24,5)], c[3])
    p.line([(20,17),(24,12),(27,7)], c[5])
    if material != 'iron':
        p.line([(17,12),(20,12),(22,9)], c[1])
        p.line([(19,15),(22,13),(23,10)], c[3])
    if not blade_only:
        if material == 'iron':
            p.line([(12,15),(20,23)], IRON[0], 3)
            p.line([(12,15),(20,23)], IRON[3])
            p.dot(7,25,IRON[4])
        else:
            binding(p, 13, 19)
    return p


def axe(material='iron', head_only=False):
    c = IRON if material == 'iron' else ROCKS[material]
    p = Pixel(32, f'{material} axe: flared chopping blade, narrow socket, long diagonal haft.')
    if not head_only:
        handle(p, (5,28), (21,6), 4)
    offset = -5 if head_only else 0
    def poly(points, color): p.poly([(x+offset,y+(5 if head_only else 0)) for x,y in points],color)
    poly([(15,5),(21,2),(27,3),(30,7),(30,13),(27,19),(23,21),(18,18),(19,13),(14,10)],c[0])
    poly([(17,6),(21,4),(26,5),(27,8),(26,14),(23,18),(20,16),(21,11),(16,9)],c[2])
    poly([(27,5),(29,8),(29,13),(26,18),(23,20),(22,17),(25,12)],c[4])
    poly([(28,7),(29,9),(28,14),(25,19),(24,18),(27,12)],c[5])
    poly([(18,6),(21,5),(23,6),(22,9),(19,10),(17,9)],c[1])
    poly([(19,6),(21,6),(21,8),(19,8)],c[0])
    if material != 'iron':
        poly([(22,5),(24,7),(22,11),(24,14),(22,16),(20,14),(21,10)],c[1])
    if not head_only and material != 'iron': binding(p,18,12)
    return p


def hammer(material='iron', head_only=False):
    c = IRON if material == 'iron' else ROCKS[material]
    p=Pixel(32, f'{material} hammer: two square striking ends, center socket and separate wooden haft.')
    if not head_only: handle(p,(5,28),(21,11),5)
    dy=5 if head_only else 0
    def poly(points,color): p.poly([(x-3 if head_only else x,y+dy) for x,y in points],color)
    poly([(11,6),(16,1),(20,1),(30,11),(30,15),(25,20),(21,19),(11,9)],c[0])
    poly([(13,6),(17,3),(20,3),(28,11),(24,16),(21,16),(13,8)],c[2])
    poly([(13,6),(17,3),(19,3),(27,11),(24,12),(21,10)],c[4])
    poly([(25,12),(28,10),(29,12),(29,15),(25,18),(23,16)],c[3])
    poly([(26,12),(28,12),(27,15),(25,16)],c[5])
    poly([(18,7),(20,5),(23,8),(21,11)],c[1])
    if material!='iron' and not head_only: binding(p,19,13)
    return p


def pickaxe(head_only=False):
    p=Pixel(32,'Iron pickaxe: long curved two-ended head, visible central socket; tool and part share pixels.')
    if not head_only: handle(p,(6,28),(19,9),4)
    dy=6 if head_only else 0
    def poly(points,color):p.poly([(x,y+dy) for x,y in points],color)
    poly([(2,13),(4,8),(9,4),(15,2),(21,3),(26,7),(30,13),(30,17),(27,17),(23,11),(19,8),(13,7),(8,9),(4,14)],IRON[0])
    poly([(4,11),(6,8),(10,5),(15,4),(21,5),(25,8),(28,13),(28,14),(24,10),(19,6),(13,5),(8,7)],IRON[3])
    poly([(7,7),(11,4),(15,3),(20,4),(23,6),(20,5),(14,5)],IRON[5])
    poly([(10,7),(14,6),(19,7),(24,11),(27,15),(25,11),(20,8),(14,7)],IRON[1])
    poly([(15,6),(19,7),(20,10),(18,13),(14,10)],IRON[0])
    poly([(16,7),(18,8),(18,10),(16,10)],IRON[2])
    return p


def spear(material):
    p=Pixel(32,f'{material} spear: slim full-length shaft and pointed, symmetric tip.')
    handle(p,(3,29),(25,7),3)
    if material in ('wood','charred'):
        c=WOOD if material=='wood' else ['#261f20','#423437','#665047','#967456','#be9b6b','#e1c48b']
        p.poly([(21,9),(25,4),(30,1),(28,7),(24,11)],c[0])
        p.poly([(23,9),(26,5),(29,2),(27,7)],c[3])
        p.line([(25,6),(28,3)],c[5])
    else:
        c=ROCKS[material]
        p.poly([(19,9),(23,4),(30,1),(29,8),(25,13),(22,12)],c[0])
        p.poly([(21,9),(25,5),(29,2),(27,8),(24,11)],c[2])
        p.poly([(25,5),(29,2),(28,7),(25,11),(24,9)],c[4])
        p.line([(22,8),(25,7),(26,4)],c[1])
        binding(p,21,12)
    return p


def rock(name, flake=False):
    c=ROCKS[name]
    p=Pixel(32,MATERIAL_NOTES[name]+(' Sharp detached flake.' if flake else ' Weathered pebble.'))
    if flake:
        p.poly([(3,25),(7,17),(14,12),(18,5),(27,2),(29,8),(25,19),(17,25),(9,29)],c[0])
        p.poly([(6,24),(10,17),(16,14),(20,6),(26,4),(25,13),(20,21),(11,27)],c[2])
        p.poly([(26,5),(28,5),(26,14),(23,19),(17,24),(10,27),(16,22),(22,17)],c[4])
        p.line([(10,23),(15,18),(19,17),(22,12),(23,7)],c[1],2)
        p.line([(9,21),(14,16),(17,15),(20,10)],c[3])
        p.line([(20,21),(24,16),(26,10)],c[5])
    else:
        shape=[(2,19),(5,11),(11,5),(21,4),(27,9),(29,18),(26,25),(18,28),(8,27),(3,23)]
        if name=='shale':shape=[(2,20),(6,13),(17,6),(25,8),(29,13),(27,21),(20,26),(6,28),(2,25)]
        p.poly(shape,c[0])
        p.poly([(4,19),(7,12),(12,7),(21,6),(26,10),(27,17),(22,23),(11,25),(5,23)],c[2])
        p.poly([(7,12),(13,7),(21,6),(25,10),(20,12),(12,13),(7,18),(4,19)],c[3])
        p.poly([(6,23),(13,24),(22,21),(27,17),(26,23),(18,26),(9,25)],c[1])
        if name in ('chert','obsidian','stone','hornfels'):
            p.line([(8,19),(11,15),(17,13),(22,14),(24,17)],c[1],2)
            p.line([(9,18),(12,14),(18,12),(22,13)],c[4])
            p.line([(13,22),(16,18),(21,17)],c[3])
        if name=='obsidian':
            p.poly([(8,12),(13,8),(20,7),(17,10),(12,12)],c[5])
            p.line([(22,10),(25,12),(26,16)],c[4])
        if name=='granite':
            for x,y in [(9,11),(17,8),(23,15),(13,20),(19,19),(7,19)]:
                p.poly([(x,y),(x+3,y-1),(x+4,y+2),(x+1,y+3)],c[4])
            for x,y in [(12,11),(19,14),(9,22),(23,20)]:p.rect((x,y,x+1,y+1),c[6])
        if name=='quartzite':
            for x,y in [(9,11),(15,8),(20,12),(12,18),(21,19)]:
                p.poly([(x,y),(x+3,y-1),(x+4,y+2),(x+2,y+4),(x-1,y+2)],c[4])
                p.line([(x,y),(x+2,y)],c[5])
        if name in ('shale','sandstone'):
            for y in [13,17,21]:
                p.line([(6,y+4),(13,y+1),(23,y-3),(26,y-2)],c[1],2)
                p.line([(7,y+3),(14,y),(23,y-4)],c[4])
        if name=='basalt':
            for x,y in [(9,14),(17,11),(22,18),(13,22)]:
                p.rect((x,y,x+2,y+1),c[1]);p.dot(x,y+2,c[3])
        if name=='limestone':
            p.line([(7,20),(12,21),(17,19),(18,16),(15,14),(12,16),(14,18),(16,17)],c[4],2)
            p.line([(8,11),(14,10),(21,11)],c[5])
    return p


def branch(kind):
    p=Pixel(32,f'{kind} branch: bark ribbons, cut end, bent natural silhouette.')
    if kind=='small':
        p.line([(3,27),(13,17),(20,13),(28,4)],WOOD[0],4)
        p.line([(3,26),(13,16),(20,12),(28,3)],WOOD[3],2)
        p.line([(13,16),(11,8),(13,4)],WOOD[0],3)
        p.line([(13,15),(12,8),(13,4)],WOOD[4])
        p.line([(20,12),(25,13),(29,11)],WOOD[2],2)
    else:
        handle(p,(4,28),(27,4),7 if kind=='thick' else 5)
        p.line([(17,15),(15,9),(17,6)],WOOD[0],5 if kind=='thick' else 3)
        p.line([(17,14),(16,9),(17,6)],WOOD[3],2)
        p.line([(22,9),(27,11),(29,9)],WOOD[1],3)
        p.line([(22,8),(27,10),(29,9)],WOOD[4])
        p.poly([(25,3),(27,1),(30,4),(28,7)],WOOD[0])
        p.line([(26,3),(29,5)],WOOD[5],2)
    return p


def vessel(kind):
    c=CLAY if kind!='fired' else ['#3d2826','#713d31','#a85a3d','#cf8155','#e8ab74','#f5cf98']
    p=Pixel(32,f'{kind} earthenware: elliptical open lip, hollow interior and shaded rounded wall.')
    if kind=='bowl':
        p.poly([(2,11),(6,7),(24,7),(29,11),(28,20),(23,26),(9,26),(4,21)],c[0])
        p.poly([(4,13),(27,13),(26,20),(22,24),(10,24),(6,20)],c[2])
        p.poly([(5,14),(9,15),(11,23),(8,21)],c[4])
        p.oval((3,8,28,17),c[4]);p.oval((6,10,25,15),c[0]);p.line([(8,14),(23,14)],c[1])
    else:
        p.poly([(9,3),(22,3),(24,8),(23,12),(28,17),(28,24),(24,29),(7,29),(3,24),(3,17),(8,12),(7,8)],c[0])
        p.poly([(9,10),(21,10),(21,13),(26,18),(26,23),(23,27),(8,27),(5,23),(5,18),(10,13)],c[2])
        p.poly([(7,17),(11,14),(10,25),(7,23)],c[4]);p.poly([(23,18),(26,20),(24,25),(21,27)],c[1])
        p.oval((7,3,23,11),c[4]);p.oval((10,5,20,8),c[0]);p.line([(11,7),(19,7)],c[1])
        if kind=='fired':
            p.line([(8,18),(15,21),(23,18)],c[5]);p.line([(8,20),(15,23),(23,20)],c[1])
    return p


def torch(lit):
    p=Pixel(32,'Bound resin torch; identical haft and wrapping in lit/unlit variants.')
    handle(p,(6,28),(22,9),5)
    p.poly([(15,9),(19,4),(25,4),(28,8),(24,15),(20,17)],WOOD[0])
    p.poly([(17,9),(20,6),(24,6),(26,8),(23,13),(20,14)],CORD[1])
    for x,y in [(18,9),(20,7),(20,12)]:p.line([(x,y),(x+4,y+4)],CORD[3],2)
    p.poly([(21,5),(24,5),(25,7),(23,9),(20,8)],'#cf892d')
    if lit:
        p.poly([(19,11),(16,7),(18,4),(19,0),(22,4),(26,2),(26,6),(29,8),(27,13),(23,15)],FIRE[0])
        p.poly([(19,10),(18,7),(20,3),(22,6),(25,4),(25,8),(27,9),(25,13),(22,13)],FIRE[2])
        p.poly([(20,10),(21,6),(23,9),(25,7),(25,11),(23,13)],FIRE[4])
        p.line([(22,10),(22,12)],FIRE[5],2)
    return p


def meat(deer=False,cooked=False):
    c=['#442b26','#714330','#a16c45','#c99360','#e4bb80','#f4d5a1'] if cooked else ['#4a2324','#833d3c','#b85750','#d97f6b','#eda18a','#f5c9a5']
    p=Pixel(32,('Venison cut' if deer else 'Game meat cut')+' with designed muscle bands, fat cap and clear outline.')
    p.poly([(2,17),(4,11),(11,6),(21,3),(27,6),(29,12),(27,22),(21,27),(10,29),(4,25)],c[0])
    p.poly([(4,17),(7,12),(13,8),(22,5),(26,8),(27,13),(25,21),(20,25),(10,27),(6,23)],c[2])
    p.poly([(7,11),(13,7),(22,4),(26,7),(26,10),(21,8),(13,11),(8,15)],c[5])
    p.line([(8,20),(12,16),(19,13),(23,14),(22,20),(17,23),(11,24)],c[1],2)
    p.line([(10,20),(14,17),(19,16)],c[3],2)
    if deer:p.line([(5,22),(11,25),(17,24),(22,21)],c[4])
    if cooked:
        for x,y in [(10,16),(15,12),(20,10)]:p.line([(x,y),(x+4,y+5)],c[0],2)
    else:p.line([(14,10),(17,12),(18,17),(21,20)],c[4])
    return p


def special(name):
    p=Pixel(32,name.replace('_',' ')+': native integer-pixel silhouette and intentional material clusters.')
    if name=='antler':
        for points in [[(7,29),(12,22),(15,14),(23,6),(26,2)],[(15,16),(12,12),(11,6),(13,2)],[(18,11),(22,12),(28,9),(29,5)],[(12,23),(7,19),(4,13),(5,8)]]:
            p.line(points,'#473b2b',5);p.line([(x-1,y-1) for x,y in points],'#b49a6b',3);p.line([(x-1,y-2) for x,y in points],'#e7d3a1')
    elif name=='plant_fiber':
        for points in [[(5,27),(8,19),(6,10),(9,3)],[(10,29),(13,20),(12,12),(15,2)],[(16,28),(19,18),(18,10),(22,3)],[(21,26),(24,18),(23,12),(28,5)]]:
            p.line(points,'#48452a',4);p.line([(x-1,y) for x,y in points],'#a8a566',2);p.line([(x-1,y-1) for x,y in points],'#d6cf8b')
        p.line([(6,21),(23,23)],CORD[0],4);p.line([(6,20),(23,22)],CORD[2],2)
    elif name=='rope':
        p.oval((3,3,28,27),CORD[0]);p.oval((5,5,26,25),CORD[2]);p.oval((9,9,22,21),CORD[0]);p.oval((12,12,19,18),(0,0,0,0))
        for x,y in [(7,6),(12,4),(18,4),(23,7),(24,13),(22,20),(17,23),(11,23),(6,19),(5,13)]:p.line([(x,y),(x+2,y+3)],CORD[1],2);p.dot(x,y,CORD[3])
        p.line([(24,20),(28,25),(26,29),(23,28)],CORD[0],4);p.line([(24,20),(28,25),(26,28)],CORD[2],2)
    elif name=='resin':
        c=['#4c2b19','#8a481b','#be7022','#e6a237','#f4c863','#fff0a0']
        p.poly([(3,21),(7,12),(11,10),(14,3),(22,4),(24,10),(29,16),(27,25),(20,29),(9,28)],c[0])
        p.poly([(5,21),(9,13),(13,12),(16,5),(21,6),(22,12),(27,17),(25,23),(19,27),(10,26)],c[2])
        p.poly([(9,15),(14,13),(17,7),(20,7),(19,14),(13,17),(9,23),(7,22)],c[3])
        p.line([(11,15),(15,12),(17,7)],c[5],2);p.line([(23,17),(24,20),(21,24)],c[4],2)
    elif name in ('iron_piece','metal_nail'):
        if name=='metal_nail':
            p.poly([(4,28),(6,23),(21,8),(18,5),(22,1),(29,8),(25,12),(23,10),(8,26)],IRON[0])
            p.poly([(6,25),(22,9),(24,10),(8,26)],IRON[2]);p.line([(6,25),(23,8)],IRON[4],2)
            p.poly([(20,5),(23,3),(27,7),(24,10)],IRON[3]);p.line([(22,4),(25,7)],IRON[5])
        else:
            p.poly([(3,22),(7,16),(8,9),(18,3),(25,6),(29,15),(23,24),(12,28)],IRON[0])
            p.poly([(6,21),(10,17),(10,11),(18,6),(23,8),(26,15),(21,22),(12,25)],IRON[2])
            p.poly([(10,11),(18,6),(23,8),(20,12),(13,15)],IRON[4]);p.line([(18,7),(21,8)],IRON[5],2)
            p.poly([(13,16),(20,14),(23,17),(20,21),(13,24)],IRON[1])
    elif name in ('hematite','iron_bloom','iron_sand'):
        c=['#302b2c','#514044','#79534a','#a16b52','#c89870','#ddbd8a','#899394']
        p.poly([(2,22),(5,13),(12,5),(23,4),(28,12),(29,22),(22,28),(9,28)],c[0])
        p.poly([(4,21),(7,14),(13,7),(22,6),(26,13),(27,21),(21,26),(10,26)],c[2])
        if name=='iron_sand':
            p.poly([(3,23),(11,15),(17,11),(21,15),(29,23),(25,28),(8,28)],c[1])
            for x,y in [(8,23),(13,19),(17,15),(19,21),(24,24),(13,25),(20,26)]:p.rect((x,y,x+2,y+1),c[0]);p.dot(x,y-1,c[6])
        elif name=='hematite':
            for pts in [[(6,20),(10,12),(14,9),(15,17),(11,24)],[(16,11),(21,7),(25,12),(22,19),(18,20)],[(16,23),(22,21),(24,24),(20,26)]]:
                p.poly(pts,c[3]);p.line(pts[:2],c[5],2)
            p.line([(8,19),(11,15),(12,11)],c[1],2)
        else:
            for x,y in [(9,12),(18,9),(23,17),(12,22),(19,24)]:
                p.poly([(x-2,y),(x,y-3),(x+4,y-1),(x+3,y+3),(x,y+4)],IRON[1]);p.line([(x,y-2),(x+2,y-1)],IRON[3],2)
    elif name=='kindling':
        for end,start in [((3,23),(25,5)),((7,29),(28,12)),((4,12),(24,27))]:
            p.line([end,start],WOOD[0],5);p.line([(end[0],end[1]-1),(start[0],start[1]-1)],WOOD[3],3)
        p.poly([(9,13),(13,11),(23,20),(21,23)],WOOD[5]);p.line([(11,14),(20,21)],WOOD[2])
    elif name=='wooden_wedge':
        p.poly([(4,27),(10,8),(20,2),(28,9),(18,28)],WOOD[0]);p.poly([(6,25),(12,9),(20,4),(25,9),(16,26)],WOOD[3])
        p.poly([(12,9),(20,4),(25,9),(18,13)],WOOD[5]);p.poly([(18,13),(25,10),(17,25),(15,26)],WOOD[1])
        p.line([(12,13),(8,24)],WOOD[4]);p.line([(15,15),(12,24)],WOOD[2])
    elif name=='sunflower_seeds':
        for x,y in [(6,4),(17,2),(23,13),(10,14),(3,20),(16,23)]:
            p.poly([(x,y+2),(x+3,y),(x+6,y+2),(x+5,y+6),(x+2,y+8),(x,y+5)],'#34302b')
            p.line([(x+2,y+2),(x+3,y+5),(x+2,y+6)],'#e1d3aa',2);p.line([(x+4,y+1),(x+5,y+3)],'#85745a')
    elif name=='ember':
        p.poly([(2,22),(6,13),(14,11),(23,14),(29,23),(24,29),(9,29)],'#2b2527')
        for pts in [[(5,22),(10,16),(14,19),(12,25),(7,27)],[(15,17),(21,16),(26,23),(21,27),(16,24)]]:
            p.poly(pts,FIRE[1]);p.line(pts[:3],FIRE[3],2)
        p.poly([(9,18),(7,13),(12,8),(13,2),(17,8),(21,5),(23,11),(20,19),(15,22)],FIRE[1])
        p.poly([(11,17),(10,13),(14,9),(15,5),(17,12),(20,9),(20,15),(16,20)],FIRE[3])
        p.poly([(13,17),(15,11),(17,16),(16,19)],FIRE[5])
    elif name=='bellows':
        p.poly([(3,22),(7,12),(13,8),(19,10),(24,15),(23,22),(15,28),(7,28)],WOOD[0])
        p.poly([(5,22),(9,14),(14,11),(18,12),(21,16),(20,21),(14,25),(8,25)],'#8b4a31')
        p.poly([(7,21),(11,15),(15,13),(18,15),(17,19),(12,23)],'#b77a4b')
        p.line([(4,22),(9,27),(15,27),(22,21)],WOOD[4],3)
        p.poly([(19,11),(24,5),(27,2),(30,5),(24,14)],IRON[0]);p.poly([(21,11),(26,5),(28,5),(23,12)],IRON[3])
        p.line([(10,11),(6,4),(9,2),(15,8)],WOOD[0],4);p.line([(10,10),(7,4),(9,3),(14,8)],WOOD[3],2)
    elif name=='bow_drill':
        p.line([(3,27),(28,27)],WOOD[0],5);p.line([(3,26),(28,26)],WOOD[3],3)
        p.line([(17,5),(17,25)],WOOD[0],4);p.line([(16,5),(16,24)],WOOD[4],2)
        p.poly([(11,6),(12,2),(20,2),(22,6),(19,9),(14,9)],ROCKS['stone'][0]);p.poly([(13,5),(15,3),(19,4),(20,6),(15,7)],ROCKS['stone'][3])
        p.line([(3,21),(4,13),(9,9),(17,11),(25,17),(28,22)],WOOD[0],3);p.line([(4,20),(5,13),(9,10),(16,12),(25,18)],WOOD[3])
        p.line([(4,21),(17,17),(27,22)],CORD[2]);p.line([(16,16),(18,18),(16,20)],CORD[0])
    elif name=='sand_separator':
        p.poly([(2,12),(19,3),(29,11),(29,23),(13,30),(2,23)],WOOD[0])
        p.poly([(4,12),(19,5),(27,11),(13,18)],CORD[0]);p.poly([(4,15),(13,21),(27,14),(27,22),(13,28),(4,22)],WOOD[2])
        p.line([(3,12),(13,19),(28,12)],WOOD[5],3);p.line([(13,19),(13,28)],WOOD[4],2)
        for x,y in [(9,12),(14,9),(19,7)]:p.line([(x,y),(x+7,y+4)],CORD[2])
        for x,y in [(7,13),(12,15),(17,13),(22,11)]:p.line([(x,y),(x+5,y-3)],CORD[1])
    elif name=='primitive_shield':
        p.poly([(4,3),(27,3),(28,18),(24,24),(16,30),(8,25),(3,18)],WOOD[0]);p.poly([(6,5),(25,5),(26,17),(22,23),(16,27),(9,23),(5,17)],WOOD[3])
        for x in [10,16,22]:p.line([(x,6),(x,22 if x!=16 else 26)],WOOD[1])
        for x in [7,12,18]:p.line([(x,7),(x,18)],WOOD[4])
        p.line([(5,10),(26,10)],IRON[0],4);p.line([(5,9),(26,9)],IRON[2],2)
        p.line([(8,21),(23,21)],IRON[0],3);p.line([(8,20),(23,20)],IRON[2])
        for x,y in [(7,9),(23,9),(10,20),(21,20)]:p.dot(x,y,IRON[5])
    elif name=='fiber_bed':
        p.poly([(1,15),(20,5),(30,11),(30,23),(10,30),(1,23)],WOOD[0]);p.poly([(3,17),(20,8),(28,12),(10,22)],CORD[0])
        p.poly([(3,15),(20,6),(28,11),(10,20)],CORD[2]);p.poly([(10,21),(28,13),(28,19),(10,27)],CORD[1])
        p.poly([(3,16),(10,21),(10,27),(3,22)],CORD[0]);p.line([(4,15),(20,7),(26,11)],CORD[3])
        for x,y in [(7,15),(11,13),(15,11),(19,9)]:p.line([(x,y),(x+6,y+3)],CORD[1])
        p.poly([(4,14),(9,11),(16,14),(10,17)],'#e0ce9c')
        p.rect((3,23,5,28),WOOD[2]);p.rect((26,21,28,25),WOOD[2])
    elif name in ('small_hearth','large_hearth'):
        c=CLAY if name=='small_hearth' else ROCKS['stone']
        p.poly([(2,13),(7,6),(21,3),(28,9),(30,25),(22,29),(7,29),(1,23)],c[0])
        p.poly([(4,13),(8,8),(21,5),(26,10),(27,24),(21,27),(8,27),(3,22)],c[2])
        p.poly([(8,8),(21,5),(26,10),(17,13),(4,13)],c[4]);p.poly([(21,14),(27,11),(27,24),(21,27)],c[1])
        p.poly([(7,17),(10,14),(17,14),(20,17),(20,24),(7,24)],'#2d2424')
        p.line([(9,22),(12,19),(15,22),(17,19)],FIRE[2],2);p.line([(11,23),(16,23)],FIRE[4],2)
        if name=='large_hearth':
            for y in [10,15,20,25]:p.line([(3,y),(8,y+2),(20,y+2),(27,y-1)],c[0])
            for x,y in [(8,12),(23,14),(5,22),(24,24)]:p.line([(x,y),(x,y+4)],c[0])
    else:raise ValueError(name)
    return p


def rock_tile(name):
    c=ROCKS[name]
    p=Pixel(16,MATERIAL_NOTES[name]+' Repeating block surface.',True,c[2])
    # Authored connected mineral/bed/fracture clusters, never random color noise.
    if name in ('shale','sandstone','limestone'):
        for pts in [[(0,3),(5,3),(7,2),(14,2)],[(0,8),(4,7),(9,7),(11,8),(14,8)],[(0,12),(6,12),(8,11),(14,11)]]:
            p.line(pts,c[1]);p.line([(x,y+1) for x,y in pts],c[3])
        if name=='sandstone':
            p.line([(2,5),(6,4),(10,4)],c[4]);p.line([(8,10),(12,9),(14,9)],c[4])
        if name=='limestone':p.line([(4,8),(3,6),(5,4),(8,4),(10,6),(9,8),(7,8),(6,6),(8,6)],c[4])
    elif name in ('granite','quartzite'):
        clusters=[([(1,2),(4,1),(5,3),(4,5),(1,4)],3), ([(7,1),(10,1),(11,4),(8,5),(6,3)],4), ([(12,5),(14,4),(14,8),(12,9),(10,7)],3), ([(2,8),(5,7),(7,9),(5,12),(2,11)],4), ([(8,10),(11,9),(12,12),(10,14),(7,13)],3), ([(0,13),(2,12),(4,14),(0,14)],1)]
        for points,k in clusters:
            p.poly(points,c[1]);p.poly([(x,y-1) for x,y in points[0:3]],c[k])
            p.line(points[:2],c[5])
        if name=='granite':
            for box in [(5,5,6,6),(11,2,12,3),(1,7,2,8),(12,12,13,13)]:p.rect(box,c[6])
    elif name=='basalt':
        p.poly([(0,1),(5,0),(8,3),(5,6),(0,5)],c[3]);p.poly([(8,8),(14,6),(14,11),(10,14),(7,12)],c[1])
        for x,y in [(3,8),(10,3),(1,12),(12,11)]:p.line([(x,y),(x+1,y)],c[0]);p.dot(x,y+1,c[3])
    elif name=='obsidian':
        p.poly([(0,2),(6,0),(9,3),(7,8),(2,7)],c[1]);p.poly([(8,9),(14,5),(14,12),(11,14),(6,13)],c[0])
        p.line([(1,3),(5,2),(7,3)],c[3]);p.line([(9,11),(12,8),(14,7)],c[4]);p.line([(2,12),(4,10),(6,10)],c[3])
    elif name=='chert':
        p.poly([(0,1),(5,0),(9,3),(8,7),(4,9),(0,7)],c[3]);p.poly([(8,10),(12,6),(14,7),(14,13),(10,14)],c[1])
        p.line([(1,5),(3,3),(6,3),(7,5)],c[4]);p.line([(2,6),(4,5),(6,5)],c[2]);p.line([(9,12),(11,9),(13,9)],c[3])
    else:
        p.poly([(0,2),(5,0),(8,3),(6,7),(1,8)],c[3]);p.poly([(8,9),(12,6),(14,8),(14,13),(9,14),(6,12)],c[1])
        p.line([(0,3),(4,2),(6,3)],c[4]);p.line([(8,11),(11,8),(13,9)],c[3])
    p.periodic_edges()
    return p


def block_designs():
    out={name:rock_tile(name) for name in ROCKS if name!='stone'}
    for name,base,c in [('hematite_ore','hornfels',['#50322e','#9f5c41','#cc8960','#e0b98a']),('copper_vein','stone',['#574333','#b16a3f','#df9d60','#5a8876'])]:
        p=rock_tile(base)
        p.note='Connected '+name.replace('_',' ')+' in host stone, with deliberately shaped mineral seams.'
        for points in [[(0,5),(4,4),(6,6),(8,5)],[(8,5),(10,8),(13,9),(15,8)],[(5,14),(6,11),(9,10)]]:
            p.line(points,c[0],3);p.line(points,c[1],2);p.line([(x,y-1) for x,y in points],c[2])
        if name=='copper_vein':p.line([(10,7),(12,8),(14,7)],c[3])
        p.periodic_edges();out[name]=p
    p=Pixel(16,'Pine bark: continuous vertical furrows and broad warm ridges.',True,WOOD[2])
    for x in [1,5,10,13]:
        p.line([(x,0),(x,4),(x-1,7),(x,11),(x,15)],WOOD[1],2);p.line([(x+1,0),(x+1,4),(x,7),(x+1,11),(x+1,15)],WOOD[3])
    p.line([(7,2),(8,4),(7,6),(6,5),(7,3)],WOOD[0]);p.line([(3,9),(3,12),(4,13)],WOOD[4]);p.periodic_edges();out['pine_log']=p
    q=Pixel(16,'Same direct-pixel pine bark with a localized opaque amber resin patch.',False)
    q.im.paste(p.im);q.poly([(6,4),(9,3),(11,5),(11,9),(9,12),(6,11),(5,8)],'#80431e');q.poly([(7,5),(9,4),(10,6),(9,10),(7,10)],'#d48a2d');q.line([(7,5),(7,8)],'#f2c96a');out['pine_log_resin']=q
    p=Pixel(16,'Pine end grain: concentric squared growth rings.',True,WOOD[3])
    for box,k in [((1,1,14,14),1),((2,2,13,13),4),((4,4,11,11),2),((5,5,10,10),4),((7,7,8,8),1)]:p.rect(box,WOOD[k])
    p.line([(8,0),(8,3),(10,4)],WOOD[1]);p.periodic_edges();out['pine_log_top']=p
    p=Pixel(16,'Pine boards with staggered joints and continuous grain ribbons.',True,WOOD[3])
    for y in [0,7,14]:p.line([(0,y),(15,y)],WOOD[1]);p.line([(0,y+1),(15,y+1)],WOOD[4])
    p.line([(4,1),(4,6)],WOOD[1]);p.line([(11,8),(11,13)],WOOD[1])
    p.line([(6,3),(10,3),(12,4),(14,4)],WOOD[2]);p.line([(1,11),(4,10),(7,11),(8,11)],WOOD[2]);p.periodic_edges();out['pine_planks']=p
    p=Pixel(16,'Overlapping dark pine needle sprays, grouped into readable branch clusters.',True,'#233a2b')
    for x,y in [(1,2),(7,1),(10,7),(2,9),(6,13)]:
        p.line([(x,y+3),(x+3,y),(x+4,y+3)],'#365638',2);p.line([(x+1,y+2),(x+3,y+1)],'#587342');p.dot(min(x+2,14),min(y+3,14),'#172d25')
    p.periodic_edges();out['pine_leaves']=p
    p=Pixel(16,'Small pine seedling with tiered needle branches and an exposed trunk.')
    p.line([(7,14),(7,3)],WOOD[1],2);p.line([(8,13),(8,8)],WOOD[3])
    for pts in [[(7,0),(4,5),(11,5)],[(7,3),(2,9),(13,9)],[(7,6),(1,12),(14,12)]]:
        p.poly(pts,'#243b29');p.line(pts[:2],'#65824b');p.line([(5,8),(8,6),(10,8)],'#41613a')
    out['pine_sapling']=p
    p=Pixel(16,'Dry herb tuft: individual bent stems, seed heads, transparent gaps.')
    for points in [[(7,15),(5,9),(2,5),(2,2)],[(8,15),(8,6),(10,2),(10,0)],[(9,15),(11,9),(14,7),(14,3)],[(7,14),(4,11),(1,10)]]:
        p.line(points,'#6e6436',2);p.line([(x,y-1) for x,y in points if y>0],'#c8b46c')
    out['dry_plant']=p
    p=Pixel(16,'Woven fiber bed mat with deliberate crossed straw bundles.',True,CORD[1])
    for y in [1,5,9,13]:p.line([(0,y),(15,y)],CORD[0]);p.line([(0,y+1),(15,y+1)],CORD[2])
    for x,y in [(2,2),(7,6),(11,10),(3,13)]:p.line([(x,y),(x+2,min(y+2,14))],CORD[3])
    p.periodic_edges();out['fiber_bed_mat']=p
    p=Pixel(16,'Amber resin with broad translucent-looking color planes; alpha itself is binary.')
    p.poly([(2,5),(5,2),(11,2),(14,6),(13,12),(9,14),(4,13),(1,9)],'#7a421d');p.poly([(4,5),(6,3),(10,3),(12,6),(11,11),(8,12),(4,10)],'#ce8b2b');p.rect((7,7,8,8),'#e8b64f');p.line([(5,5),(7,4),(9,4)],'#ffe39a');out['hardened_resin']=p
    p=Pixel(16,'Native torch UV: 2px centered shaft, wrapping and compact flame.')
    p.rect((7,5,8,15),WOOD[2]);p.line([(7,6),(7,15)],WOOD[4]);p.rect((6,4,9,7),CORD[0]);p.line([(6,5),(9,5)],CORD[2]);p.poly([(6,4),(7,0),(8,2),(10,1),(10,4),(8,6)],FIRE[2]);p.rect((7,3,8,5),FIRE[4]);out['torch_block']=p
    for name,kind in [('kiln_clay','clay'),('bloomery_clay','clay'),('forge_stone','stone')]:
        c=CLAY if kind=='clay' else ROCKS['stone'];p=Pixel(16,'Staggered native '+kind+' masonry, connected mortar and broad lit faces.',True,c[2])
        for y in [0,5,10,15]:p.line([(0,y),(15,y)],c[0]);p.line([(0,min(y+1,15)),(15,min(y+1,15))],c[3])
        for x,y in [(4,1),(11,1),(8,6),(2,11),(12,11)]:p.line([(x,y),(x,y+3)],c[1])
        p.line([(6,3),(9,3)],c[4]);p.line([(10,8),(14,8)],c[3]);p.periodic_edges();out[name]=p
    for name,lit in [('hearth',False),('hearth_lit',True)]:
        p=Pixel(16,'Dark hearth opening with authored coal shapes'+(' and flame tongues.' if lit else '.'),False,'#292424')
        p.poly([(0,12),(3,8),(6,11),(9,9),(13,12),(15,10),(15,15),(0,15)],'#473533');p.line([(1,13),(5,12),(7,14),(11,12)],'#71503b',2)
        if lit:
            for x,y in [(3,6),(9,3),(12,8)]:p.poly([(x-1,14),(x-2,10),(x,y),(x+2,10),(x+2,14)],FIRE[2]);p.line([(x,13),(x,y+4)],FIRE[4])
        out[name]=p
    for size,c in [('small',CLAY),('large',ROCKS['stone'])]:
        for side in ['side','top','front','front_on']:
            p=Pixel(16,f'{size} hearth {side}: integer masonry, opening and ember pixels.',side=='side',c[2])
            if size=='large':
                for y in [0,5,10,15]:p.line([(0,y),(15,y)],c[0]);p.line([(0,min(y+1,15)),(15,min(y+1,15))],c[3])
                for x,y in [(4,1),(11,1),(8,6),(3,11),(12,11)]:p.line([(x,y),(x,y+3)],c[1])
            else:
                p.line([(0,3),(5,2),(9,3),(15,3)],c[3]);p.line([(0,11),(4,10),(9,11),(15,10)],c[1]);p.line([(3,5),(6,4),(11,5)],c[4])
            if side=='top':
                p.poly([(4,2),(11,2),(14,5),(14,11),(11,14),(4,14),(1,11),(1,5)],c[0]);p.poly([(5,4),(10,4),(12,6),(12,10),(10,12),(5,12),(3,10),(3,6)],'#322a27');p.line([(5,6),(10,6)],c[1])
            elif side.startswith('front'):
                p.poly([(4,5),(11,5),(13,8),(13,13),(2,13),(2,8)],c[0]);p.poly([(5,7),(10,7),(11,9),(11,12),(4,12),(4,9)],'#292424')
                if side=='front_on':
                    p.poly([(4,12),(5,7),(7,10),(9,6),(11,12)],FIRE[2]);p.line([(6,11),(7,9),(8,12),(9,10)],FIRE[4])
            if p.tileable:p.periodic_edges()
            out[f'{size}_hearth_{side}']=p
    return out


def designs():
    items={}
    for name in ROCKS:items[name+'_pebble']=rock(name)
    for name in ['chert','hornfels','obsidian','quartzite']:items[name+'_flake']=rock(name,True)
    for material,prefix in [('chert','stone'),('obsidian','obsidian'),('iron','iron')]:
        items[prefix+'_knife']=knife(material);items[prefix+'_axe']=axe(material)
    items['stone_hammer']=hammer('granite');items['iron_hammer']=hammer()
    items['iron_pickaxe']=pickaxe()
    items['iron_pickaxe_head']=pickaxe(True);items['iron_axe_head']=axe(head_only=True)
    items['iron_hammer_head']=hammer(head_only=True);items['iron_knife_blade']=knife(blade_only=True)
    for name,material in [('stone_spear','chert'),('obsidian_spear','obsidian'),('fire_hardened_spear','charred')]:items[name]=spear(material)
    for name,kind in [('small_branch','small'),('branch','medium'),('thick_branch','thick')]:items[name]=branch(kind)
    for name,kind in [('clay_bowl','bowl'),('clay_pot','clay'),('fired_pot','fired')]:items[name]=vessel(kind)
    items['torch']=torch(True);items['unlit_torch']=torch(False)
    for name,deer,cooked in [('game_meat',False,False),('venison',True,False),('cooked_game_meat',False,True),('cooked_venison',True,True)]:items[name]=meat(deer,cooked)
    for name in ['antler','plant_fiber','rope','resin','iron_piece','metal_nail','hematite','iron_bloom','iron_sand','kindling','wooden_wedge','sunflower_seeds','ember','bellows','bow_drill','sand_separator','primitive_shield','fiber_bed','small_hearth','large_hearth']:items[name]=special(name)
    return {'item':items,'block':block_designs()}
