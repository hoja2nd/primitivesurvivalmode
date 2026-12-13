"""Record the native cuboid builders and embed the matching runtime PNGs in .bbmodel files."""

import argparse
import importlib.util
import json
import os
from pathlib import Path
import re
import tempfile


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "src/client/java/dev/primitivesurvival/client"
TEXTURES = ROOT / "src/main/resources/assets/primitive_survival/textures/entity"
MODELS = {
    "red_fox_hat": ("붉은여우 모자", "red_fox"),
    "silver_fox_hat": ("은여우 모자", "silver_fox"),
    "snow_fox_hat": ("북극여우 모자", "snow_fox"),
    "grizzly_helmet_hide": ("그리즐리 투구 장식", "grizzly"),
    "polar_bear_helmet_hide": ("북극곰 투구 장식", "polar_bear"),
    "panda_helmet_hide": ("판다 투구 장식", "panda"),
    "tiger_helmet_hide": ("호랑이 투구 장식", "tiger"),
    "white_tiger_helmet_hide": ("백호 투구 장식", "white_tiger"),
    "tiger": ("호랑이", "tiger"),
    "white_tiger": ("백호", "white_tiger"),
}
ANIMALS = {"tiger", "white_tiger"}


def read_builder(java, name):
    start = re.search(r"    private static [A-Za-z]+ " + name + r"\(", java).start()
    depth = 0
    for position in range(java.index("{", start), len(java)):
        depth += (java[position] == "{") - (java[position] == "}")
        if depth == 0:
            return java[start:position + 1].replace("private static", "public static", 1)
    raise ValueError(f"Unclosed builder method {name}")


def recorder(scratch):
    shared = Path(__file__).with_name("Export-WildlifeBlockbench.py")
    spec = importlib.util.spec_from_file_location("wildlife_blockbench", shared)
    exporter = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(exporter)
    exporter.ROOT = Path(scratch)
    exporter.SOURCES = [SOURCE / "WildlifeModels.java"]
    exporter.SPECIES = {name: title for name, (title, _) in MODELS.items()}
    headwear = (SOURCE / "TrophyFurModels.java").read_text(encoding="utf8")
    exporter.JAVA["dev/primitivesurvival/client/RecordingFurGeometry.java"] = (
        "package dev.primitivesurvival.client;\n"
        "import net.minecraft.client.model.geom.PartPose;\n"
        "import net.minecraft.client.model.geom.builders.*;\n"
        "public final class RecordingFurGeometry {\n"
        + "\n".join(read_builder(headwear, method)
                    for method in ("box", "geometry", "foxFace", "bearFace", "tigerFace")) + "\n}\n"
    )
    calls = []
    for name, (_, kind) in MODELS.items():
        builder = 'WildlifeModels.layer("tiger")' if name in ANIMALS else (
            f'RecordingFurGeometry.geometry("{kind}", net.minecraft.client.model.geom.PartPose.ZERO, 0)'
        )
        calls.append(f'  result.put("{name}", {builder}.record());')
    driver = exporter.JAVA["Export.java"].split(" public static void main", 1)[0]
    exporter.JAVA["Export.java"] = (
        driver + " public static void main(String[] args){\n  var result = new LinkedHashMap<String,Object>();\n"
        + "\n".join(calls) + "\n  System.out.print(json(result));\n }\n}\n"
    )
    return exporter


def main():
    props = (ROOT / "gradle.properties").read_text(encoding="utf8")
    version = re.search(r"(?m)^version=(.+)$", props).group(1)
    wildlife = (ROOT / "src/main/java/dev/primitivesurvival/entities/Wildlife.java").read_text(encoding="utf8")
    tiger_scale = float(re.search(r"\bTIGER_SCALE\s*=\s*([\d.]+)", wildlife).group(1))
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--java-home", type=Path, default=os.environ.get("JAVA_HOME"))
    parser.add_argument("--check", action="store_true")
    selection = parser.add_mutually_exclusive_group()
    selection.add_argument("--animals-only", action="store_true", help="Export only the two living tiger models.")
    selection.add_argument("--model", choices=MODELS, help="Export a single named model.")
    args = parser.parse_args()
    if args.java_home is None:
        parser.error("Set JAVA_HOME or pass --java-home.")
    folder = ROOT / f"art/blockbench/trophy-furs-{version}"
    if not args.check:
        folder.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="primitive-trophy-furs-") as scratch:
        exporter = recorder(scratch)
        models = exporter.record_models(args.java_home)

    selected = [name for name in MODELS if (not args.animals_only or name in ANIMALS) and args.model in (None, name)]
    for name in selected:
        title, coat = MODELS[name]
        model = models[name]
        animal = name in ANIMALS
        if not animal:
            head = model["root"]["children"]["head"]
            model["root"]["children"] = {"head": head}
            head["children"].pop("hat")
        texture = (TEXTURES if animal else TEXTURES / "trophy_fur") / f"{coat}.png"
        project = exporter.project(name, model, texture)
        project["name"] = f"{title} — PrimitiveSurvival {version}"
        project["primitive_survival"]["version"] = version
        project["primitive_survival"].pop("native_tree")
        project["primitive_survival"]["native_axis_recesses"] = "Editable cuboids retain runtime positions and UVs."
        if animal:
            project["primitive_survival"]["render_scale"] = tiger_scale
        data = (json.dumps(project, ensure_ascii=False, separators=(",", ":")) + "\n").encode("utf8")
        path = folder / f"{name}.bbmodel"
        if args.check:
            assert path.read_bytes() == data, path
        else:
            path.write_bytes(data)
    print(f"TROPHY_FURS_BLOCKBENCH_OK {len(selected)} projects for {version}")


if __name__ == "__main__":
    main()
