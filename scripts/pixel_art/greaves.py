"""Paired hammered greaves. Native 32px icons and separate leg-shell UV grids."""
from pathlib import Path
import sys
from PIL import Image

if __name__ == "__main__":
    sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from pixel_art.realistic_items import Pixel
from pixel_art.greek_armor import ARMOR_PALETTES

METALS = {k: ARMOR_PALETTES[k] for k in ("bronze", "brass", "iron", "gold")}
from pixel_art.meteor_palette import FINISH, METAL
METALS["meteoric_iron"] = METAL
METALS["meteoric_iron_etched"] = ["#30383c","#455055","#606e73","#7d8a8c","#a1aca9","#c4cdc5","#e1e6d6","#f1f2df"]
ICON = """
....00000....
..006776500..
.05665444320.
.06433332210.
.05345654310.
.04567765420.
.03676544310.
.02564332210.
.01343221110.
.04211112310.
.05532354320.
.05543665420.
0255436533210
0355436532210
0345436532210
0245436522110
.03443652210.
.02443652210.
.02343652210.
..034365210..
..024365210..
..024365210..
..024365210..
..035465320..
..067655430..
..000000000..
"""
# Front and knee at the top, side flanges below. Leather uses a fixed palette
# in the spare UV area, including on the etched meteoric variant.
SHELL = """
.34543212.
4433231332
2255331221
2255331221
2255321221
2255321221
3466442332
.
.
.
.56643211..6543.
3576422111354121
2465322111.5421.
1233211111254121
..........254121
..........254121
..........365232
.
....32
....32
....32
....32
4553235422
3442234322
2442234312
2432224312
2332223312
3553245422
"""
LEATHER = {"d":"#512913","s":"#774021","b":"#aa5e30","h":"#d78c50"}
TIES = (".bs.", "dsbh", "dsbb", "dsbs", "dsbb", "dsbh", "dsbb", "....", ".hb.", "sbds")

def pixels(grid, metal):
    for y, line in enumerate(grid.strip().splitlines()):
        for x, digit in enumerate(line):
            if digit == ".":
                continue
            tone = int(digit)
            if metal.endswith("_etched") and tone in (2,3,4,5) and (y + abs(x-6)) % 5 == 0:
                tone += 2
            yield x, y, METALS[metal][tone]

def name(metal):
    return metal.removesuffix("_etched") + "_greaves" + ("_etched" if metal.endswith("_etched") else "")

def greaves():
    items = {}
    for metal in METALS:
        p = Pixel("Paired knee caps with raised shin ridges and rolled ankle rims.")
        p.pixel_source = "scripts/pixel_art/greaves.py"
        for x, y, color in pixels(ICON, metal):
            p.dot(2+x, 4+y, color)
            p.dot(29-x, 2+y, color)
        items[name(metal)] = p
    return items

if __name__ == "__main__":
    root = Path(__file__).resolve().parents[2] / "src/main/resources/assets/primitive_survival/textures/entity/equipment/humanoid_leggings"
    for metal in METALS:
        tex = Image.new("RGBA",(16,32))
        for x,y,color in pixels(SHELL, metal):
            tex.putpixel((x,y), (*bytes.fromhex(color[1:]),255))
        for y,row in enumerate(TIES,18):
            for x,tone in enumerate(row,10):
                if tone != ".":
                    strap=LEATHER[tone]
                    if metal=="meteoric_iron":strap=FINISH[strap]
                    tex.putpixel((x,y), (*bytes.fromhex(strap[1:]),255))
        path = root / (name(metal)+".png")
        if "--check" in sys.argv:
            with Image.open(path) as old:
                assert old.size == tex.size and old.convert("RGBA").tobytes() == tex.tobytes(), path
        else:
            root.mkdir(parents=True,exist_ok=True)
            tex.save(path)
