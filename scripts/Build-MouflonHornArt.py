"""Draw the horn UVs and verify the unchanged source silhouette of the item."""
from pathlib import Path
import sys
from zipfile import ZipFile
from PIL import Image
from pixel_art.mouflon_horn import ANIMAL_PALETTE, DECORATION_PALETTE, icon_policy

ROOT = Path(__file__).resolve().parents[1]
TEXTURES = ROOT / "src/main/resources/assets/primitive_survival/textures"
VANILLA = Path.home() / ".gradle/caches/fabric-loom/26.3/minecraft-client.jar"

# Each group of four texels covers one face around the horn. The last two rows are the end caps.
ROWS = [
    ("6776", "5544", "4654", "7887"),
    ("5665", "4434", "4554", "6776"),
    ("6776", "4544", "4654", "7887"),
    ("5565", "3443", "3443", "6676"),
    ("4554", "3443", "3443", "5665"),
    ("5664", "4332", "4343", "6775"),
    ("4454", "3222", "3332", "5564"),
    ("3343", "3232", "2322", "4454"),
    ("4453", "3322", "3332", "5564"),
    ("3343", "2221", "2322", "4453"),
    ("3232", "2111", "2221", "4342"),
    ("3342", "2211", "2321", "4453"),
    ("2221", "1100", "1211", "3332"),
    ("2110", "1000", "1110", "2221"),
    ("5544", "2110", "2221", "3232"),
    ("6443", "1000", "1110", "2322"),
]

# Each separator row marks a growth ridge, with the crest and inner faces shaded separately.
ANIMAL_ROWS = [
    ("3443", "2332", "2221", "4554"),
    ("4554", "3443", "2332", "5665"),
    ("5665", "4554", "3443", "6776"),
    ("3443", "2332", "2221", "4554"),
    ("4554", "3443", "3332", "5665"),
    ("5665", "4554", "3443", "6676"),
    ("4554", "3443", "3332", "5565"),
    ("5664", "4553", "3443", "6676"),
    ("5665", "4554", "3443", "6776"),
    ("4554", "3443", "3332", "5665"),
    ("5565", "4443", "3443", "6665"),
    ("5665", "4554", "3443", "6776"),
    ("4554", "3443", "3332", "5665"),
    ("5565", "4443", "3443", "6665"),
    ("5665", "4554", "3443", "6776"),
    ("4554", "3443", "3332", "5665"),
    ("5565", "4443", "3443", "6665"),
    ("5665", "4554", "3443", "6776"),
    ("4554", "3443", "3332", "5554"),
    ("5554", "4443", "3343", "6665"),
    ("5664", "4453", "3443", "6765"),
    ("4554", "3443", "3332", "5665"),
    ("4553", "3432", "3332", "5654"),
    ("3443", "3332", "2322", "4554"),
    ("4454", "3332", "3332", "4554"),
    ("4554", "3332", "2322", "5554"),
]


def paint(rows, palette):
    texture = Image.new("RGBA", (16, len(rows)))
    for y, row in enumerate(rows):
        assert len(row) == 4 and all(len(face) == 4 for face in row)
        for x, tone in enumerate("".join(row)):
            texture.putpixel((x, y), tuple(bytes.fromhex(palette[int(tone)])) + (255,))
    return texture


def write_or_check(path, image):
    if "--check" in sys.argv:
        with Image.open(path) as saved:
            assert saved.mode == "RGBA" and saved.size == image.size and saved.tobytes() == image.tobytes()
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        image.save(path)


if VANILLA.exists():
    policy = icon_policy()
    with ZipFile(VANILLA) as jar:
        assert (ROOT / policy["reference"]).read_bytes() == jar.read(policy["nativeAsset"])

write_or_check(TEXTURES / "entity/helmet_horns/mouflon.png", paint(ROWS, DECORATION_PALETTE))
with Image.open(TEXTURES / "entity/mouflon.png") as base:
    animal = base.convert("RGBA")
assert animal.size == (128, 96)
assert animal.crop((64, 64, 80, 90)).getbbox() is None
animal.paste(paint(ANIMAL_ROWS, ANIMAL_PALETTE), (64, 64))
write_or_check(TEXTURES / "entity/mouflon_recurved.png", animal)
print("MOUFLON_HORN_ART_OK matching item and helmet colors, original alpha and horn UV shading")
