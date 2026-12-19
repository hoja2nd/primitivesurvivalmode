"""Hand-authored gold cuff, slot silhouette and left wrist UVs. Run with --check to verify."""
from pathlib import Path
import sys
from PIL import Image

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/primitive_survival/textures"
GOLD = {"#":"543316","b":"825021","c":"aa6e29","o":"cf9136","y":"f2bd4c",
        "g":"ffda70","h":"fff2a3","w":"fffbd2","s":"747474","t":"404040"}

def grid(name, width, height, lines):
    rows = lines.strip("\n").splitlines()
    assert len(rows) == height
    assert all(len(row) <= width for row in rows), [(i,len(row)) for i,row in enumerate(rows) if len(row)>width]
    out = Image.new("RGBA",(width,height))
    for y,row in enumerate(rows):
        for x,value in enumerate(row):
            if value != ".": out.putpixel((x,y), (*bytes.fromhex(GOLD[value]),255))
    path = ROOT / (name + ".png")
    if "--check" in sys.argv:
        with Image.open(path) as old:
            assert old.size == out.size and old.convert("RGBA").tobytes() == out.tobytes()
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        out.save(path)

ICON = """
.
.
.
............##########
.........###hgggghhhhy###
.......##hggyyooocccoyygg##
.....##wgyoccbbbbb####bcyyg#
....#whgocbb######....##boyg#
...#whyoob##............#cogh#
..#hgyocb#...............#cyg#
..#gyocb#................#oyg#
.#hgycb#.................#ygh#
.#gyocb#................#yghw#
.#gyocb#...............#yghhy#
.#hgycb#..............#yghgyc#
.#whgyc#............##yghgocc#
.#ghhgyc##.......###yghhgocbc#
.#oyghhggg#######yggghgyocbbo#
.#coygghhhhgggggghhhgyoocbboc#
.#bcooyggghhhwwhhggyooocbboc#
..#bcoooyyggghhggyyooocbboc#
..#cbccoooyyygggyyoooccboo#
...#yobcccooyyyyooocccoyo#
....#gyoobcccooocccboygc#
.....#hgyooobbbbbbooygc#
......##hggyyyyyyggyc##
........##gyygggyoc##
..........#########
.
.
.
.
"""

def bracelet():
    from pixel_art.realistic_items import Pixel
    p = Pixel("Hammered gold wrist band with a rounded rim and shaded inner edge.")
    p.pixel_source = "scripts/pixel_art/gold_bracelet.py"
    for y, line in enumerate(ICON.strip("\n").splitlines()):
        for x, value in enumerate(line):
            if value != ".": p.dot(x, y, "#" + GOLD[value])
    return p

if __name__ == "__main__":
    grid("gui/sprites/slot_hints/bracelet",16,16,"""
.
.
.....tttttt
...ttsssssstt
..tsssttttssst
.tsstt....ttsst
.tst........tst
.tsst......tsst
.tsssttttttssst
.ts.tsssssst.st
..tss.tttt.sst
...tsssssssst
....ttsssstt
......tttt
.
.
""")
    grid("entity/equipment/humanoid/gold_bracelet",16,8,"""
....cyyocyyo
....oggyoggy
....oggyoggy
....cyyocyyo
yggohwgyyggohhgy
coyocygocoyocgyo
.
.
""")

    # Native cube UVs are west/north/east/south. Positive model X is the wearer's left.
    GOLD.update({"A":"ffffff", "B":"cccccc", "C":"989898", "D":"eaeaea"})
    for face, x in (("front",4), ("back",12), ("left",8), ("right",0)):
        rows = ["."] * 4 + ["."*x + "A.B.", "."*x + ".C.D"] + ["."] * 2
        grid("entity/equipment/humanoid/bracelet_" + face,16,8,"\n".join(rows))
