"""Integer-pixel wildlife coats, trophy UVs and item icons."""

from argparse import ArgumentParser
from io import BytesIO
import json
from pathlib import Path
from zipfile import ZipFile

from PIL import Image, ImageColor, ImageDraw


ROOT = Path(__file__).resolve().parents[2]
TEXTURES = ROOT / "src/main/resources/assets/primitive_survival/textures"
NATIVE_CLIENT = Path.home() / ".gradle/caches/fabric-loom/26.3/minecraft-client.jar"
SILVER_FOX_TONES = {
    "#06040e": "#171921", "#563f34": "#3c3e48", "#8e3f24": "#30323a",
    "#b05122": "#494b54", "#cc6920": "#5f626c", "#e27c21": "#777d87",
    "#e78f41": "#999ea8", "#b48f83": "#858991", "#d5b69f": "#b2b5bb",
    "#e7d9d3": "#dedfdf", "#f9f4f4": "#ffffff",
}
PALETTES = {
    # Outline, dark pattern, shade, midtone, upper tone, cheek, muzzle, nose.
    "red_fox": ("#21191b", "#492c25", "#81432a", "#b86a37", "#db9a53", "#ebd0a4", "#ffe7bc", "#171718"),
    "silver_fox": ("#171921", "#282a32", "#41434d", "#585c65", "#8f959d", "#b4b9bb", "#eff0e7", "#17171b"),
    "snow_fox": ("#35454f", "#546776", "#879eab", "#b1c4ce", "#dce9eb", "#e4eff0", "#f8faf6", "#26323c"),
    "grizzly": ("#241a16", "#413028", "#5a4132", "#7d5b42", "#a27d58", "#be986d", "#dbc499", "#282220"),
    "polar_bear": ("#4a4643", "#827f7a", "#a5a49c", "#c8c6b7", "#e3dfcd", "#f0e7cf", "#fff3dd", "#252b31"),
    "panda": ("#202226", "#26282d", "#45464b", "#c2bcb0", "#e2dbca", "#eee5d2", "#f6edd8", "#232428"),
    "tiger": ("#291e19", "#332620", "#96512b", "#ca7334", "#e7a052", "#e9c887", "#f3e1ba", "#302a29"),
    "white_tiger": ("#2c292b", "#423637", "#a79b91", "#d4c7b2", "#e9deca", "#f3e8d4", "#fff5e0", "#27272d"),
}
SHADE_ACCENTS = {
    # Warm shadow under the fur, lit tips, reflected shade on light fur, soft edge of dark marks.
    "red_fox": ("#593327", "#f1b771", "#ae8a6b", "#6f4936"),
    "silver_fox": ("#32343f", "#acaeb8", "#858895", "#4f505c"),
    "snow_fox": ("#697f90", "#f0f7f7", "#a0b4bf", "#8298a4"),
    "grizzly": ("#493125", "#b89164", "#927457", "#6d5440"),
    "polar_bear": ("#929ca0", "#f2ecd9", "#b7b3a7", "#a9ada8"),
    "panda": ("#31343c", "#f0e8d5", "#979ba0", "#535660"),
    "tiger": ("#663523", "#f5b466", "#b58c61", "#5d3a2c"),
    "white_tiger": ("#88868b", "#fbf1df", "#c1b4ac", "#6f6263"),
}
FRONT = "north"
SIDES = ("west", "east")
FOX_NOSE = "#221e23"
TROPHY_EYES = {
    # Outer eye texel followed by the inner texel, sampled from each adult mob.
    "red_fox": ("#06040e", "#f9f4f4"),
    "silver_fox": (SILVER_FOX_TONES["#06040e"], SILVER_FOX_TONES["#f9f4f4"]),
    "snow_fox": ("#373a26", "#fffef8"),
    "grizzly": ("#ffffff", "#15181a"),
    "polar_bear": ("#182018", "#eeeede"),
    "panda": ("#ffffff", "#3f4043"),
    "tiger": ("#ffffff", "#302a29"),
    "white_tiger": ("#ffffff", "#27272d"),
}
WHITE_TIGER_FACE = ROOT / "art/pixels/trophy-furs-0.29.2/white-tiger-user-face.json"
TIGER_UV = {
    "ribs": (0, 0, 10, 9, 15), "shoulders": (52, 0, 11, 9, 8), "rump": (91, 0, 10, 8, 7),
    "waist": (0, 26, 8, 7, 12), "neck": (42, 26, 7, 7, 7), "head": (72, 25, 7, 6, 7),
    "muzzle": (102, 26, 5, 3, 3), "ear": (120, 25, 2, 2, 1), "chin": (103, 34, 3, 1, 3),
    "forearm": (0, 47, 4, 7, 5), "foreleg": (20, 47, 3, 6, 3), "thigh": (35, 47, 5, 7, 6),
    "hock": (59, 47, 3, 7, 3), "paw": (73, 47, 4, 2, 5),
    "tail": (0, 64, 3, 3, 8), "middle": (24, 64, 2, 2, 8), "tip": (47, 65, 2, 2, 6),
}
TIGER_STRIPES = {
    "ribs": (1,5,9,13), "shoulders": (1,5), "rump": (1,4,6), "waist": (2,5,9),
    "neck": (1,4), "tail": (2,5,7), "middle": (1,4,7), "tip": (1,3,5),
}


def palette(kind):
    return PALETTES[kind] + SHADE_ACCENTS[kind]


def net(u, v, width, height, depth):
    return {
        "up": (u + depth, v, width, depth),
        "down": (u + depth + width, v, width, depth),
        "west": (u, v + depth, depth, height),
        "north": (u + depth, v + depth, width, height),
        "east": (u + depth + width, v + depth, depth, height),
        "south": (u + 2 * depth + width, v + depth, width, height),
    }


def section(image, bounds, palette, painter):
    for name, (x, y, w, h) in net(*bounds).items():
        face = Image.new("RGBA", (w, h), palette[3])
        painter(ImageDraw.Draw(face), name, w, h, palette)
        image.paste(face, (x, y))


def fur(draw, face, w, h, c):
    # Lights face out and up. Broken groups of pixels follow the fur and soften the planes.
    x, y = w - 1, h - 1
    if face == "down":
        draw.rectangle((0, 0, x, y), c[8])
        draw.polygon([(0, 0), (w // 2, 0), (w // 2, 1), (x, min(2, y)), (0, min(2, y))], c[2])
        if w >= 4 and h >= 3:
            draw.point((x - 1, y - 1), c[11])
        return
    if face == "up":
        draw.rectangle((0, 0, x, y), c[4])
        draw.polygon([(max(0, x - 2), 0), (x, 0), (x, y), (w // 2, y),
                      (w // 2, max(0, y - 2)), (max(0, x - 2), max(0, y - 2))], c[3])
        draw.line([(0, 0), (min(x, 2), 0), (min(x, 3), min(y, 1))], c[9])
        if w >= 5 and h >= 4:
            draw.line([(1, 2), (2, 2), (3, 3)], c[9])
            draw.line([(w // 2, y - 1), (x - 1, y - 2), (x, y - 2)], c[2])
        return
    if face == "south":
        draw.rectangle((0, 0, x, y), c[2])
    draw.polygon([(0, 0), (x, 0), (max(0, x - 2), 1), (w // 2, 1),
                  (max(0, w // 2 - 1), min(2, y)), (0, min(y, 1))], c[4])
    draw.polygon([(0, y), (0, max(0, y - 1)), (w // 3, y), (x, max(0, y - 1)), (x, y)], c[2])
    if w >= 4 and h >= 3:
        draw.line([(0, 0), (1, 0), (2, 1)], c[9])
        draw.line([(x - 1, y), (x, y)], c[8])
    if w >= 6 and h >= 5:
        draw.line([(1, y - 2), (2, y - 3), (3, y - 3)], c[4])
        draw.line([(x - 2, 2), (x - 1, 3), (x, 3)], c[11])
        draw.line([(w // 2, y - 1), (w // 2 + 1, y), (w // 2 + 2, y)], c[8])


def cream_fur(draw, face, w, h, c):
    tone = c[10] if face in ("down", "south") else c[5]
    draw.rectangle((0, 0, w - 1, h - 1), tone)
    if w == 1 and h == 1:
        return
    draw.polygon([(0, 0), (w // 2, 0), (w // 2, min(1, h - 1)), (0, min(2, h - 1))], c[6])
    draw.line([(w // 2, h - 1), (w - 1, h - 1)], c[10])


def coat_planes(draw, face, w, h, highlight, shade):
    if w < 4 or h < 3:
        return
    right, bottom = w - 1, h - 1
    if face == "up":
        draw.polygon([(1,1),(w//2,1),(w//2+1,2),(w//2-1,3),(0,3)], highlight)
        draw.polygon([(w//2,bottom-1),(right,bottom-3),(right,bottom),(w//2-1,bottom)], shade)
    else:
        draw.line([(0,1),(w//3,0),(w//2,1),(right-1,1)], highlight)
        draw.polygon([(right-1,bottom-2),(right,bottom-3),(right,bottom),(w//2,bottom),(w//2-1,bottom-1)], shade)
        if h >= 6:
            draw.line([(0,3),(1,4),(1,5),(2,5)], highlight)
            draw.line([(0,bottom),(1,bottom),(2,bottom-1)], shade)


def wearable_fur(draw, face, w, h, c):
    fur(draw, face, w, h, c)
    highlight = {"up": c[9], "down": c[2]}.get(face, c[4])
    coat_planes(draw, face, w, h, highlight, c[1] if face == "down" else c[8])


def panda_cap(draw, face, w, h, c):
    draw.rectangle((0,0,w-1,h-1), c[1])
    draw.polygon([(0,0),(w-1,0),(w-2,1),(w//2,1),(w//2-1,h//2),(0,h//2)], c[8])
    coat_planes(draw, face, w, h, c[2] if face == "up" else c[11], c[0])


def head_face(kind, sleeping):
    def paint(draw, face, w, h, c):
        fur(draw, face, w, h, c)
        striped = "tiger" in kind
        fox = kind.endswith("fox")
        if face == FRONT:
            y = max(1, (h - 1) // 2)
            if kind == "panda":
                draw.polygon([(0,0),(2,0),(3,y),(2,h-1),(0,h-1)], c[1])
                draw.polygon([(w-1,0),(w-3,0),(w-4,y),(w-3,h-1),(w-1,h-1)], c[1])
            elif striped or fox:
                draw.polygon([(0,y),(2,y+1),(3,h-1),(0,h-1)], c[5])
                draw.polygon([(w-1,y),(w-3,y+1),(w-4,h-1),(w-1,h-1)], c[5])
                if striped:
                    center = w // 2
                    draw.line([(0, 0), (1, 1), (2, 1), (center, 0), (w - 3, 1), (w - 2, 1), (w - 1, 0)], c[1])
                    draw.point((center, 1), c[11])
                    draw.line([(0, h - 2), (1, h - 2)], c[11])
                    draw.line([(w - 2, h - 2), (w - 1, h - 2)], c[11])
            for x in (1, w-2):
                inner_x = x + (1 if x == 1 else -1)
                draw.line([(x, y), (inner_x, y)], c[0])
                if not sleeping:
                    iris = "#82aab7" if kind == "white_tiger" else "#bda677"
                    draw.point((x, y), iris)
                if (striped or fox) and h >= 4:
                    draw.point((x, y + 1), c[6])
        elif face in SIDES and (fox or striped):
            draw.polygon([(0,h-2),(w//2,h-1),(w-1,max(1,h-2)),(w-1,h-1),(0,h-1)], c[5])
            draw.line([(1, h - 1), (max(1, w - 2), h - 1)], c[10])
            if striped:
                draw.line([(max(0,w-2),0),(w-3,1),(w-2,2),(w-3,3)], c[1])
                draw.line([(0,1),(2,2),(3,2),(2,3)], c[1])
                draw.point((w // 2, 1), c[9])
    return paint


def muzzle(draw, face, w, h, c):
    cream_fur(draw, face, w, h, c)
    if face == FRONT:
        draw.line([((w - 1)//2,0),(w//2,0)], c[7])
        draw.point(((w - 1)//2,h-1), c[1])
        if w >= 5 and h >= 3:
            draw.line([(1, 1), (2, 2), (3, 2), (4, 1)], c[10])
            draw.point((1, 1), c[6])
            draw.point((w - 2, 1), c[6])
    elif face == "up":
        draw.line([(w//2-1,h-1),(w//2,h-1)], c[7])
        draw.line([(0,0),(w-1,0)], c[4])


def ear(draw, face, w, h, c):
    draw.rectangle((0,0,w-1,h-1), c[1])
    draw.point((w - 1, 0), c[11])
    if face == FRONT:
        draw.line([(0,1),(w-1,1)], c[4])
        draw.point((w - 1, h - 1), c[8])
    if face == "south":
        draw.point((w//2,h//2), c[5])


def fox_face(kind):
    def paint(draw, face, w, h, c):
        wearable_fur(draw, face, w, h, c)
        if face == FRONT:
            draw.polygon([(0,2),(1,2),(3,3),(6,3),(8,2),(9,2),(9,3),(0,3)], c[5])
            draw.line([(0,3),(2,3)], c[10])
            draw.line([(7,3),(9,3)], c[10])
            outer, inner = TROPHY_EYES[kind]
            for x, toward_center in ((1,1),(w-2,-1)):
                draw.point((x,1), outer)
                draw.point((x+toward_center,1), inner)
        if face in SIDES:
            draw.polygon([(0,2),(2,2),(3,3),(w-1,3),(0,3)], c[5])
            draw.line([(0,3),(1,3),(2,3)], c[6])
    return paint


def fox_muzzle(draw, face, w, h, c):
    cream_fur(draw, face, w, h, c)
    if face == FRONT:
        draw.line([(1,0),(2,0)], FOX_NOSE)
        draw.point((1,1), c[10])
    elif face == "up":
        draw.line([(1,h-1),(2,h-1)], FOX_NOSE)


def fox_ear(draw, face, w, h, c):
    draw.rectangle((0,0,w-1,h-1), c[1])
    if face in (FRONT, "up"):
        draw.point((0,1), c[4])
    if face == "south":
        draw.point((1,1), c[2])


def bear_face(kind):
    def paint(draw, face, w, h, c):
        wearable_fur(draw, face, w, h, c)
        if face == FRONT:
            outer, inner = TROPHY_EYES[kind]
            if kind == "panda":
                for x, inward in ((1, 1), (w - 2, -1)):
                    draw.polygon([(x,1),(x+2*inward,1),(x+3*inward,2),(x+2*inward,4),
                                  (x-inward,3),(x-inward,2)], "#1b1b22")
                    draw.line([(x,1),(x+inward,1),(x+2*inward,2)], "#131319")
                    draw.point((x+inward,2), outer)
                    draw.point((x+2*inward,2), inner)
                draw.line([(4,1),(6,1),(7,2)], c[9])
            else:
                for x, inward in ((1,1),(w-2,-1)):
                    draw.point((x,1), outer)
                    draw.point((x+inward,1), inner)
                    draw.point((x,0), c[9])
                draw.polygon([(2,3),(w-3,3),(w-2,4),(1,4)], c[10])
        elif face in SIDES:
            draw.line([(0, h-2),(2,h-2),(3,h-1),(w-1,h-1)], c[10])
    return paint


def bear_ear(kind):
    def paint(draw, face, w, h, c):
        base = c[1] if kind == "panda" else c[3]
        shade = c[11] if kind == "panda" else c[2]
        draw.rectangle((0,0,w-1,h-1), base)
        if face == FRONT:
            draw.line([(0,0),(w-1,0)], shade)
            draw.point((w//2,h-1), c[0] if kind == "panda" else c[10])
        elif face == "up":
            draw.point((w//2,0), c[11] if kind == "panda" else c[4])
    return paint


def striped_fur(draw, face, w, h, c):
    fur(draw, face, w, h, c)
    if face == "down":
        draw.rectangle((0,0,w-1,h-1), c[6])
    elif face in SIDES or face == "up":
        length = w if face in SIDES else h
        for n, ridge in enumerate(range(2, length - 1, 4)):
            if face == "up":
                draw.line([(0,ridge),(w//2,ridge-1),(w-1,ridge+1)], c[1], width=1)
            else:
                draw.polygon([(ridge,0),(ridge+1,0),(ridge-1,h//2),(ridge+(n%2),h-2)], c[1])
        if face in SIDES:
            draw.line([(0,h-1),(w-1,h-1)], c[5])


def tiger_cover_face(kind):
    base = head_face(kind, True)
    def paint(draw, face, w, h, c):
        base(draw, face, w, h, c)
        if face == FRONT:
            y = max(1, (h - 1) // 2)
            outer, inner = TROPHY_EYES[kind]
            for x, inward in ((1,1),(w-2,-1)):
                draw.point((x,y), outer)
                draw.point((x+inward,y), inner)
    return paint


def tiger_flank(stripes, cream=False):
    """Each set of stripe starts follows the same cross section across the sides and back."""
    def paint(draw, face, w, h, c):
        fur(draw, face, w, h, c)
        if face == "down" and cream:
            cream_fur(draw, face, w, h, c)
        if face in SIDES and cream and h >= 4:
            draw.polygon([(0, h-2), (w//3, h-2), (w//3+1, h-3), (w//2, h-3),
                          (w-2, h-2), (w-1, h-2), (w-1, h-1), (0, h-1)], c[5])
            draw.line([(0, h-1), (w-1, h-1)], c[10])
        if face not in (*SIDES, "up", "down"):
            return
        for index, anchor in enumerate(stripes):
            turn = 1 if index % 2 == 0 else -1
            if face in SIDES:
                x = anchor if face == "east" else w - 1 - anchor
                edge = max(0, min(w - 1, x + turn))
                end = h - 1 if not cream else max(0, h - 2 - (index % 3 != 0))
                draw.line([(x, 0), (edge, h//2), (x, end)], c[1])
                draw.point((edge, 0), c[11])
                draw.point((x, min(end, h//2)), c[11])
                if index % 3 == 0 and end > 3:
                    draw.line([(edge, 0), (x, 2)], c[1])
            elif face == "up":
                other = max(0, min(h - 1, anchor + turn))
                draw.line([(0, anchor), (w//2, other), (w-1, anchor)], c[1])
                if w >= 5:
                    draw.point((w//2, min(h-1, other + 1)), c[11])
            elif not cream:
                draw.line([(0, h-1-anchor), (w-1, h-1-anchor)], c[1])
    return paint


def tiger_leg(draw, face, w, h, c):
    fur(draw, face, w, h, c)
    for y in (2, h - 2):
        if face in (*SIDES, FRONT) and 0 < y < h - 1:
            draw.line([(0, y), (w//2, max(0, y - 1)), (w-1, y)], c[1])
            draw.point((w//2, min(h-1, y)), c[11])


def tiger_paw(draw, face, w, h, c):
    fur(draw, face, w, h, c)
    if face == FRONT:
        draw.line([(0, 1), (w-1, 1)], c[5])
        for x in (1, w - 2):
            draw.point((x, h - 1), c[1])


def tiger_belly(image, c):
    draw = ImageDraw.Draw(image)
    lengths = {"ribs": ((4,3,4,2), (3,4,3,4)), "waist": ((3,2,3), (2,3,3))}
    for part, (west_lengths, east_lengths) in lengths.items():
        faces = net(*TIGER_UV[part])
        under_x, under_y, width, depth = faces["down"]
        for face, start, inward, runs in (("west", 0, 1, west_lengths), ("east", width-1, -1, east_lengths)):
            side_x, side_y, _, height = faces[face]
            for index, (anchor, run) in enumerate(zip(TIGER_STRIPES[part], runs, strict=True)):
                side_column = anchor if face == "east" else depth-1-anchor
                # Extend the existing stripe's last texel to the seam, staying on the cream fur.
                draw.line((side_x+side_column, side_y+height-1-(index % 3 != 0),
                           side_x+side_column, side_y+height-1), c[1])
                x, y = under_x+start, under_y+anchor
                turn = 1 if (index % 2 == 0) == (face == "west") else -1
                draw.line([(x,y),(x+inward,y),(x+inward*(run-1),y+turn)], c[1])
                draw.point((x+inward*run, y+turn), c[11])


def tiger_shading(image, c):
    """Break broad planes with a few placed fur locks, leaving the stripe pixels intact."""
    def rgba(color):
        return tuple(bytes.fromhex(color[1:])) + (255,)

    bright = {rgba(c[src]): rgba(c[dst]) for src,dst in ((2,3),(3,4),(4,9),(5,6),(8,2),(10,5))}
    shadow = {rgba(c[src]): rgba(c[dst]) for src,dst in ((2,8),(3,2),(4,3),(5,10),(6,5),(9,4))}
    # Positions in each face's own UV. Unequal shaped patches follow shoulder, flank and hip.
    strokes = {
        "ribs": ([(1,1),(3,0),(6,1),(7,2),(5,4),(3,3),(1,4)],
                 [(3,6),(5,5),(7,6),(11,5),(13,7),(12,8),(7,8),(5,7)]),
        "shoulders": ([(1,0),(3,0),(4,2),(3,4),(1,3)],
                      [(3,6),(5,5),(7,6),(7,8),(5,7),(3,8)]),
        "waist": ([(1,1),(3,0),(6,1),(8,0),(10,2),(6,3),(4,2),(2,3)],
                  [(1,5),(4,4),(7,5),(9,4),(11,5),(11,6),(1,6)]),
        "rump": ([(1,0),(4,0),(5,2),(3,3),(1,2)],
                 [(2,6),(4,5),(6,6),(6,7),(3,7)]),
        "neck": ([(0,1),(2,0),(3,2),(2,3),(0,3)], [(3,4),(4,5),(6,4),(6,6),(3,6)]),
        "forearm": ([(0,1),(1,0),(3,0),(4,2),(2,4),(1,3)], [(1,5),(3,4),(4,5),(3,6),(1,6)]),
        "thigh": ([(0,0),(3,0),(4,1),(3,3),(2,2),(0,3)], [(1,5),(3,4),(5,5),(5,6),(1,6)]),
    }
    base = image.copy()
    for name, (light, shade) in strokes.items():
        faces = net(*TIGER_UV[name])
        for face in (*SIDES, "up"):
            x, y, width, height = faces[face]
            mask = Image.new("L", (width,height))
            draw = ImageDraw.Draw(mask)
            if face == "up":
                draw.polygon([(1,1),(width//2,0),(width//2+1,2),(width//2,4),(1,3)], fill=1)
                draw.polygon([(width-3,height-4),(width-1,height-5),(width-1,height-1),(width//2,height-2)], fill=2)
            else:
                draw.polygon(light, fill=1)
                draw.polygon(shade, fill=2)
            for row in range(height):
                for column in range(width):
                    effect = mask.getpixel((column,row))
                    if not effect:
                        continue
                    pixel = (x+column,y+row)
                    color = base.getpixel(pixel)
                    # A textured single-pixel edge is already doing work. Only split broad color.
                    same_neighbors = sum(
                        base.getpixel((x+px,y+py)) == color
                        for px,py in ((column-1,row),(column+1,row),(column,row-1),(column,row+1))
                        if 0 <= px < width and 0 <= py < height
                    )
                    if same_neighbors >= 2:
                        replacement = (bright if effect == 1 else shadow).get(color)
                        if replacement is not None:
                            image.putpixel(pixel, replacement)
    protected = {rgba(c[i]) for i in (0, 1, 7, 11)}
    assert all(image.getpixel((x,y)) == base.getpixel((x,y))
               for y in range(image.height) for x in range(image.width) if base.getpixel((x,y)) in protected)
    return image


def trophy(kind):
    image = Image.new("RGBA", (128, 64))
    c = palette(kind)
    if kind.endswith("fox"):
        section(image, (0,0,12,4,10), c, wearable_fur)
        section(image, (46,0,10,4,7), c, fox_face(kind))
        section(image, (82,0,4,2,3), c, fox_muzzle)
        section(image, (100,0,2,2,1), c, fox_ear)
        section(image, (0,21,2,2,6), c, cream_fur)
        section(image, (20,22,4,7,4), c, wearable_fur)
        section(image, (40,22,5,7,5), c, wearable_fur)
        section(image, (64,22,3,4,3), c, cream_fur)
    elif "tiger" in kind:
        section(image, (0,0,12,4,10), c, striped_fur)
        section(image, (46,0,8,4,7), c, tiger_cover_face(kind))
        section(image, (79,0,4,2,4), c, muzzle)
        section(image, (100,0,2,3,1), c, ear)
        section(image, (0,21,3,4,6), c, striped_fur)
    else:
        panda = kind == "panda"
        section(image, (0,0,12,4,10), c, panda_cap if panda else wearable_fur)
        section(image, (46,0,12 if panda else 8,5,8), c, bear_face(kind))
        section(image, (89,0,6 if panda else 5,3,2 if panda else 4), c, muzzle)
        section(image, (110,0,3 if panda else 2,3 if panda else 2,1), c, bear_ear(kind))
    return image


def tiger(kind):
    image = Image.new("RGBA", (128, 96))
    c = palette(kind)
    for name, stripes in TIGER_STRIPES.items():
        section(image, TIGER_UV[name], c, tiger_flank(stripes, name in ("ribs", "waist", "neck")))
    for name in ("forearm", "foreleg", "thigh", "hock"):
        section(image, TIGER_UV[name], c, tiger_leg)
    for name, painter in {"head": head_face(kind, False), "muzzle": muzzle, "chin": cream_fur,
                          "ear": ear, "paw": tiger_paw}.items():
        section(image, TIGER_UV[name], c, painter)

    occupied = set()
    for patch in TIGER_UV.values():
        for x, y, w, h in net(*patch).values():
            face = {(px, py) for py in range(y, y+h) for px in range(x, x+w)}
            assert face.isdisjoint(occupied), patch
            assert all(image.getpixel(pixel)[3] == 255 for pixel in face), patch
            occupied.update(face)
    tiger_shading(image, c)
    tiger_belly(image, c)
    face_edits = json.loads(WHITE_TIGER_FACE.read_text(encoding="utf8"))
    assert tuple(face_edits["resolution"]) == image.size
    recolor = {white + "ff": tone + "ff" for white, tone in zip(palette("white_tiger"), c)}
    for x, y, white in face_edits["pixels"]:
        color = tuple(bytes.fromhex(recolor.get(white, white)[1:]))
        assert image.getpixel((x,y))[3] == color[3] == 255
        image.putpixel((x,y), color)
    return image


def native_entity_atlas(path):
    with ZipFile(NATIVE_CLIENT) as jar:
        return Image.open(BytesIO(jar.read(f"assets/minecraft/textures/entity/{path}.png"))).convert("RGBA")


def native_fox(baby, sleeping):
    suffix = ("_sleep" if sleeping else "") + ("_baby" if baby else "")
    native = native_entity_atlas(f"fox/fox{suffix}")
    tones = {ImageColor.getrgb(source): ImageColor.getrgb(color) for source, color in SILVER_FOX_TONES.items()}
    image = Image.new("RGBA", native.size)
    for y in range(native.height):
        for x in range(native.width):
            r, g, b, alpha = native.getpixel((x, y))
            if alpha:
                image.putpixel((x, y), (*tones[r, g, b], alpha))
    return image


def bear_hat_icon(kind):
    c = palette(kind)
    image = Image.new("RGBA", (32, 32))
    draw = ImageDraw.Draw(image)
    panda = kind == "panda"
    left = 4 if panda else 6
    right = 31 - left
    draw.polygon([(left-2,17),(left+1,14),(right-1,14),(right+2,17),(right+1,23),
                  (right-3,27),(left+3,27),(left-1,23)], c[0])
    draw.polygon([(left-1,18),(right,18),(right+1,21),(right-3,25),(left+3,25),(left-1,22)], c[2])
    draw.line([(left,21),(left+3,24),(right-3,24),(right,21)], c[4])
    ear_width = 7 if panda else 5
    for x in (left, right - ear_width + 1):
        draw.rectangle((x, 5, x + ear_width - 1, 12), c[0])
        draw.rectangle((x + 1, 6, x + ear_width - 2, 9), c[1] if panda else c[2])
        draw.line((x + 1, 6, x + ear_width - 3, 6), c[2] if panda else c[4])
    draw.polygon([(left+2,9),(right-2,9),(right,12),(right,20),(right-4,25),(left+4,25),(left,20),(left,12)], c[0])
    draw.polygon([(left+2,10),(right-2,10),(right-1,13),(right-1,19),(right-4,23),(left+4,23),(left+1,19),(left+1,13)], c[3])
    draw.polygon([(left+3,11),(right-4,11),(right-3,12),(19,13),(12,13),(left+2,15)], c[4])
    draw.line([(left+4,12),(left+6,11),(16,11),(18,12)], c[9])
    draw.polygon([(left+1,17),(left+5,20),(right-5,20),(right-1,17),(right-1,19),(right-4,23),(left+4,23),(left+1,19)], c[2])
    if panda:
        draw.polygon([(8,14),(13,14),(14,17),(12,20),(8,19),(7,16)], c[1])
        draw.polygon([(23,14),(18,14),(17,17),(19,20),(23,19),(24,16)], c[1])
        draw.line([(8,15),(9,14),(11,14)], "#131319")
        draw.line([(23,15),(22,14),(20,14)], "#131319")
    outer, inner = TROPHY_EYES[kind]
    for x, inward in ((10,1),(21,-1)):
        draw.line((x,15,x,16), outer)
        draw.line((x+inward,15,x+inward,16), inner)
    muzzle_width = 6 if panda else 5
    tip = 28 if kind == "polar_bear" else 25
    x1, x2 = 16 - muzzle_width, 15 + muzzle_width
    draw.polygon([(x1+1,17),(x2-1,17),(x2,20),(x2,tip-2),(x2-2,tip),(x1+2,tip),(x1,tip-2),(x1,20)], c[0])
    draw.rectangle((x1+1,19,x2-1,tip-2), c[5])
    draw.line((x1+2,19,x2-2,19), c[6])
    draw.rectangle((14,tip-5,17,tip-4), c[7])
    draw.line((14,tip-2,17,tip-2), c[2])
    return image


def egg_icon(kind):
    c = palette(kind)
    im = Image.new("RGBA", (32,32))
    d = ImageDraw.Draw(im)
    d.polygon([(14,2),(18,2),(23,6),(27,14),(28,24),(25,29),(20,31),(11,31),(6,28),(4,22),(6,12),(10,5)], c[0])
    d.polygon([(14,3),(18,3),(22,8),(26,16),(26,24),(22,28),(10,28),(6,23),(8,14),(11,7)], c[3])
    d.polygon([(5,22),(10,24),(13,27),(22,26),(27,21),(26,27),(22,29),(11,29),(7,27)], c[2])
    d.polygon([(14,4),(18,5),(15,7),(13,11),(10,12),(11,8)], c[4])
    d.line([(13,6),(15,5),(16,5)],c[9])
    d.line([(10,15),(9,18),(9,20)],c[4])
    if kind == "silver_fox":
        d.polygon([(7,20),(10,15),(16,15),(21,13),(24,15),(21,19),(15,21),(10,23)], c[1])
        d.polygon([(12,22),(17,20),(24,19),(26,21),(24,23),(20,24),(15,25),(9,26)], c[5])
        d.line([(12,24),(19,22),(24,21)],c[6])
    else:
        for points in [[(9,11),(16,13),(20,11)],[(7,18),(13,19),(19,17),(24,18)],[(9,24),(15,23),(21,25),(25,23)]]:
            d.line(points,c[1],width=2)
    d.point((22,14),c[9])
    d.line([(20,28),(22,27),(24,24)],c[8])
    return im


def hat_icon(kind):
    if kind in ("grizzly", "polar_bear", "panda"):
        return bear_hat_icon(kind)
    fox = kind.endswith("fox")
    c = palette(kind)
    im = Image.new("RGBA", (32,32))
    d = ImageDraw.Draw(im)
    if fox:
        d.polygon([(13,16),(19,16),(21,22),(20,27),(18,31),(14,31),(12,28),(11,22)],c[0])
        d.polygon([(14,17),(18,17),(20,22),(19,26),(17,29),(14,29),(12,25),(12,21)],c[2])
        d.polygon([(14,20),(15,19),(16,20),(15,23),(14,25),(13,25),(13,22)],c[4])
        d.polygon([(13,26),(15,27),(18,26),(18,29),(16,30),(14,29)],c[5])
        d.line([(14,27),(15,28),(17,28)],c[6])
        d.point((17,29),c[10])
    d.polygon([(6,12),(9,8),(23,8),(27,11),(30,17),(27,21),(23,23),(9,23),(5,20),(4,17)], c[0])
    d.polygon([(7,13),(11,10),(23,10),(28,15),(28,19),(24,21),(9,21),(6,18)], c[3])
    d.line([(7,16),(10,13),(14,13),(16,11),(23,12),(26,15)],c[4],width=2)
    d.line([(7,17),(8,16),(9,16)],c[9])
    d.polygon([(7,19),(12,18),(17,20),(24,19),(27,17),(27,20),(24,21),(10,21)],c[2])
    d.line([(8,20),(11,21),(13,20)],c[8])
    for left in (True, False):
        ear_shape = [(7,10),(7,4),(8,3),(12,3),(13,4),(13,9)] if fox else [(6,9),(6,5),(8,3),(12,3),(14,7),(12,10)]
        points = ear_shape if left else [(32-x,y) for x,y in ear_shape]
        d.polygon(points,c[0])
        center = 10 if left else 22
        if fox:
            d.rectangle((center-1,5,center+1,8),c[5])
            d.line((center-1,5,center+1,5),c[8])
        else:
            d.line([(center-1,6),(center+1,7)],c[4],width=2)
    face = [(8,9),(10,7),(22,7),(24,9),(24,14),(22,17),(19,18),(13,18),(10,17),(8,14)] if fox else [(9,9),(13,6),(19,6),(23,9),(24,13),(22,17),(19,19),(17,21),(15,21),(13,19),(10,17),(8,13)]
    d.polygon(face, c[3])
    d.polygon([(11,9),(14,7),(18,7),(21,9),(19,10),(14,10)],c[4])
    d.line([(12,8),(14,7),(16,7),(17,8)],c[9])
    d.line([(21,10),(22,12),(21,13)],c[2])
    cheek = [(8,11),(10,13),(12,14),(14,16),(16,18),(18,16),(20,14),(22,13),(24,11),(23,16),(19,18),(17,20),(15,20),(12,18),(9,16)]
    d.polygon(cheek,c[5] if fox or "tiger" in kind else c[4])
    if fox:
        outer, inner = TROPHY_EYES[kind]
        for x, inward in ((11,1),(20,-1)):
            inner_end = x + 2 * inward
            d.rectangle((min(x,inner_end),12,max(x,inner_end),13),inner)
            d.line((x,12,x,13),outer)
        d.rectangle((13,15,19,19),c[0])
        d.rectangle((14,15,18,18),c[6])
        d.line((14,15,18,15),c[5])
        d.line((15,18,17,18),FOX_NOSE)
        return im
    if "tiger" in kind:
        for line in [[(12,8),(14,9),(16,8),(18,9),(20,8)],[(8,12),(11,12)],[(24,12),(21,12)],
                     [(9,15),(12,15)],[(23,15),(20,15)]]:
            d.line(line,c[1])
    outer, inner = TROPHY_EYES[kind]
    for x, inward in ((11,1),(21,-1)):
        d.line((x,11,x+inward,12),outer)
        d.point((x+2*inward,12),inner)
    d.polygon([(14,16),(18,16),(19,18),(17,20),(15,20),(13,18)],c[6])
    d.line([(9,14),(10,15),(12,16)],c[10])
    d.line([(20,16),(22,15),(23,13)],c[10])
    d.point((15,17),c[5])
    d.line([(15,19),(17,19)],c[7])
    return im


def pelt_atlas(kind):
    if kind == "silver_fox":
        return native_fox(False, False)
    if kind.endswith("fox"):
        return native_entity_atlas("fox/fox_snow" if kind == "snow_fox" else "fox/fox")
    if kind == "panda":
        return native_entity_atlas("panda/panda")
    if kind == "polar_bear":
        return native_entity_atlas("bear/polarbear")
    if kind == "grizzly":
        return Image.open(TEXTURES / "entity/bear.png").convert("RGBA")
    return tiger(kind)


def pelt_face(atlas, box, side):
    x, y, w, h = net(*box)[side]
    return atlas.crop((x, y, x + w, y + h))


def pelt_head(kind, atlas, image):
    """Copy the upright head onto the lower neck of the rotated skin."""
    if kind.endswith("fox"):
        parts = (
            ((8,1,2,2,1), (12,-2)), ((15,1,2,2,1), (18,-2)),
            ((1,5,8,6,6), (12,0)), ((6,18,4,2,3), (14,4)),
        )
    elif kind == "panda":
        parts = (
            ((52,25,5,4,1), (8,-3)), ((52,25,5,4,1), (20,-3)),
            ((0,6,13,10,9), (10,0)), ((45,16,7,5,2), (13,5)),
        )
    elif kind in ("grizzly", "polar_bear"):
        if kind == "grizzly":
            ear, head, muzzle = (52,32,2,2,1), (0,32,7,7,7), (32,32,5,3,3)
        else:
            ear, head, muzzle = (26,0,2,2,1), (0,0,7,7,7), (0,44,5,3,3)
        parts = ((ear, (12,-1)), (ear, (19,-1)), (head, (13,0)), (muzzle, (14,4)))
    else:
        parts = (
            (TIGER_UV["ear"], (12,-2)), (TIGER_UV["ear"], (19,-2)),
            (TIGER_UV["head"], (13,0)), (TIGER_UV["chin"], (15,5)),
            (TIGER_UV["muzzle"], (14,3)),
        )
    # The rotated torso's neck ends at row 21.
    for box, (x, dy) in parts:
        face = pelt_face(atlas, box, FRONT)
        image.paste(face, (x, 22 + dy), face)


def pelt_trunk(atlas, box, pitched):
    """Unfold the back and two flank faces. Rotation is an exact texel permutation."""
    back = pelt_face(atlas, box, "south" if pitched else "up")
    left, right = (pelt_face(atlas, box, side) for side in ("west", "east"))
    if not pitched:
        left = left.transpose(Image.Transpose.TRANSPOSE)
        right = right.transpose(Image.Transpose.TRANSPOSE)
    width = min(28, left.width + back.width + right.width)
    band = (width - back.width) // 2
    strip = Image.new("RGBA", (width, back.height))
    strip.paste(left.crop((left.width - band, 0, left.width, left.height)), (0,0))
    strip.paste(back, (band,0))
    strip.paste(right.crop((0, 0, width - band - back.width, right.height)), (band + back.width,0))
    return strip


def pelt_icon(kind):
    atlas = pelt_atlas(kind)
    image = Image.new("RGBA", (32, 32))
    fox = kind.endswith("fox")
    if fox:
        trunk = pelt_trunk(atlas, (24,15,6,11,6), True)
        tail = pelt_face(atlas, (30,0,4,9,5), FRONT)
        image.paste(tail, (14,21), tail)
    elif kind == "panda":
        trunk = pelt_trunk(atlas, (0,25,19,26,13), True)
    elif kind == "polar_bear":
        trunk = pelt_trunk(atlas, (0,19,14,14,11), True)
    elif kind in ("tiger", "white_tiger"):
        ribs = pelt_trunk(atlas, TIGER_UV["ribs"], False)
        rear = pelt_trunk(atlas, TIGER_UV["rump"], False)
        trunk = Image.new("RGBA", (ribs.width, ribs.height + 4))
        trunk.paste(ribs, (0,0))
        trunk.paste(rear.crop((0,3,ribs.width,rear.height)), (0,ribs.height))
    else:
        trunk = pelt_trunk(atlas, (0,0,14,11,14), False)

    # Cut a hide outline from the unwrapped skin so its shoulders and haunches read as one piece.
    width, height = trunk.width, min(trunk.height, 21)
    trunk = trunk.crop((0,0,width,height))
    x, y, mid = width - 1, height - 1, width // 2
    q = height // 4
    shape = Image.new("L", trunk.size)
    ImageDraw.Draw(shape).polygon(
        [(mid-3,0),(mid+2,0),(x-4,1),(x-1,q),(x,q+1),(x-2,q+3),(x-5,q+2),
         (x-7,y-q-1),(x-5,y-2),(x-2,y-1),(x-3,y),(x-7,y),(mid+3,y-1),(mid,y),
         (mid-3,y-1),(6,y),(3,y),(2,y-1),(5,y-2),(6,y-q-1),(4,q+2),(2,q+3),
         (0,q+1),(1,q),(4,1)], fill=255,
    )
    image.paste(trunk, ((32-width)//2, 10), shape)
    image = image.transpose(Image.Transpose.ROTATE_180)
    pelt_head(kind, atlas, image)
    return image


def item_images():
    for kind in PALETTES:
        fox = kind.endswith("fox")
        yield f"item/{kind + '_pelt' if fox else kind + '_head_hide'}.png", pelt_icon(kind)
        yield f"item/{kind}_hat.png", hat_icon(kind)
    for kind in ("tiger", "white_tiger", "silver_fox"):
        yield f"item/{kind}_spawn_egg.png", egg_icon(kind)


def images():
    yield from item_images()
    for kind in PALETTES:
        yield f"entity/trophy_fur/{kind}.png", trophy(kind)
    for kind in ("tiger", "white_tiger"):
        yield f"entity/{kind}.png", tiger(kind)
    for baby in (False, True):
        for sleeping in (False, True):
            suffix = ("_baby" if baby else "") + ("_sleep" if sleeping else "")
            yield f"entity/silver_fox{suffix}.png", native_fox(baby, sleeping)
    for family in ("humanoid", "humanoid_baby"):
        yield f"entity/equipment/{family}/fur_hat_anchor.png", Image.new("RGBA", (64,32))


def item_designs():
    from pixel_art.realistic_items import Pixel

    result = {}
    for path, image in item_images():
        name = Path(path).stem
        note = ("Upright live adult head below the rotated torso, assembled from native UV pixels."
                if name.endswith(("_pelt", "_head_hide"))
                else "Animal face, shaped pelt edges and species markings arranged in direct integer pixels.")
        design = Pixel(note)
        design.im = image
        design.pixel_source = "scripts/pixel_art/trophy_furs.py"
        result[name] = design
    return result


def main():
    parser = ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    for name, image in images():
        target = TEXTURES / name
        assert image.getchannel("A").getextrema() in ((0,0),(0,255))
        assert set(image.getchannel("A").tobytes()) <= {0,255}
        if name.startswith("item/"):
            assert image.size == (32,32) and image.getbbox()
        output = BytesIO()
        image.save(output, format="PNG", optimize=not name.startswith("item/"))
        if args.check:
            assert target.read_bytes() == output.getvalue(), name
        else:
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(output.getvalue())
    print("TROPHY_FURS_ART_OK")


if __name__ == "__main__":
    main()
