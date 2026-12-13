"""Wire each stripped log to its own cap and verify the retained grain."""
from argparse import ArgumentParser
from pathlib import Path
import json

from PIL import Image

from pixel_art.wood_detail_2867 import RAW_ENDS, STRIPPED_MODELS, stripped_end

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/primitive_survival"


def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    check = parser.parse_args().check
    for kind, raw_name in RAW_ENDS.items():
        raw_path = ASSETS / "textures/block" / (raw_name + ".png")
        raw = Image.open(raw_path).convert("RGBA")
        cap, rim = stripped_end(kind, raw)
        end = f"stripped_{kind}_log_top"
        runtime = ASSETS / "textures/block" / (end + ".png")
        actual = Image.open(runtime).convert("RGBA")
        assert raw.size == actual.size == (16, 16)
        assert actual.tobytes() == cap.im.tobytes(), end
        for y in range(16):
            for x in range(16):
                assert actual.getpixel((x, y))[3] == 255
                if (x, y) not in rim:
                    assert actual.getpixel((x, y)) == raw.getpixel((x, y)), (kind, x, y)
        model = ASSETS / "models/block" / (STRIPPED_MODELS[kind] + ".json")
        model_data = json.loads(model.read_text(encoding="utf8"))
        ref = f"primitive_survival:block/{end}"
        if check:
            assert model_data["textures"]["end"] == ref, model
        else:
            model_data["textures"]["end"] = ref
            model.write_text(json.dumps(model_data, indent=2) + "\n", encoding="utf8")
    print("WOOD_CAPS2867_OK five separate caps, exact inner grains, opaque 16px")


if __name__ == "__main__":
    main()
