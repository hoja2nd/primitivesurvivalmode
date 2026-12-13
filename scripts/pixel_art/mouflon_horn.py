"""Color-only mapping from the original horn icon to the mouflon horn palette."""
from hashlib import sha256
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ANIMAL_PALETTE = ["362c24", "504236", "625143", "766453", "8c7963",
                  "a38e75", "bba68b", "cbb89b"]
# Two neighboring shades between the animal's darkest used tones keep the original shading distinct.
DECORATION_PALETTE = [ANIMAL_PALETTE[1], "5c4c3e", "5f4f41", *ANIMAL_PALETTE[2:]]
VANILLA_PALETTE = ["292724", "372f2f", "363232", "433e3d", "494845", "595959", "666460", "817e76", "a3a393"]


def icon_policy():
    reference = "art/references/mouflon-horn-26.3/goat_horn.png"
    return dict(reference=reference, nativeAsset="assets/minecraft/textures/item/goat_horn.png",
                nativeSHA256=sha256((ROOT / reference).read_bytes()).hexdigest(),
                colors=dict(zip(VANILLA_PALETTE, DECORATION_PALETTE, strict=True)))
