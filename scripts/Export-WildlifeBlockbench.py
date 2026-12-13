"""Export the actual model-builder calls to portable, texture-embedded Blockbench projects.

The tiny recording builders run the ORIGINAL Java definitions, including their loops.
They do not load Minecraft, touch a running game, or rewrite any runtime resource.
Native baked-face exports independently check the resulting geometry and box UVs.
"""
from pathlib import Path
import argparse
import base64
import hashlib
import json
import math
import os
import subprocess
import uuid

ROOT = Path(__file__).resolve().parents[1]
SPECIES = {"deer": "사슴", "boar": "멧돼지", "bear": "그리즐리", "aurochs": "오록스", "mouflon": "무플론"}
SOURCES = ["WildlifeModels.java", "AurochsModel.java"]
NS = uuid.UUID("30c44a9c-a25b-4c89-81c3-7e1e95fecae9")
BUILDERS = "net.minecraft.client.model.geom.builders"
JAVA = {
    "net/minecraft/client/model/geom/PartPose.java": '''
package net.minecraft.client.model.geom;
public record PartPose(float x,float y,float z,float xRot,float yRot,float zRot) {
 public static final PartPose ZERO=offset(0,0,0);
 public static PartPose offset(float x,float y,float z){return offsetAndRotation(x,y,z,0,0,0);}
 public static PartPose offsetAndRotation(float x,float y,float z,float a,float b,float c){return new PartPose(x,y,z,a,b,c);}
 public float[] values(){return new float[]{x,y,z,xRot,yRot,zRot};}
}''',
    "CubeDeformation.java": '''
public record CubeDeformation(float growX,float growY,float growZ) {}''',
    "CubeListBuilder.java": '''
import java.util.*;
public final class CubeListBuilder {
 public final List<Map<String,Object>> cubes=new ArrayList<>();
 private int u,v; private boolean mirror;
 public static CubeListBuilder create(){return new CubeListBuilder();}
 public CubeListBuilder texOffs(int u,int v){this.u=u;this.v=v;return this;}
 public CubeListBuilder mirror(){mirror=true;return this;}
 public CubeListBuilder addBox(float x,float y,float z,float w,float h,float d){return addBox(x,y,z,w,h,d,new CubeDeformation(0,0,0));}
 public CubeListBuilder addBox(float x,float y,float z,float w,float h,float d,CubeDeformation grow){
  cubes.add(Map.of("uv",new int[]{u,v},"from",new float[]{x,y,z},"size",new float[]{w,h,d},"grow",new float[]{grow.growX(),grow.growY(),grow.growZ()},"mirror",mirror));return this;
 }
}''',
    "PartDefinition.java": '''
import java.util.*;
import net.minecraft.client.model.geom.PartPose;
public final class PartDefinition {
 public final Map<String,PartDefinition> children=new LinkedHashMap<>();
 public CubeListBuilder boxes=CubeListBuilder.create(); public PartPose pose=PartPose.ZERO;
 public PartDefinition addOrReplaceChild(String name,CubeListBuilder boxes,PartPose pose){
  var part=new PartDefinition();part.boxes=boxes;part.pose=pose;children.put(name,part);return part;
 }
 public Map<String,Object> record(){var kids=new LinkedHashMap<String,Object>();children.forEach((k,v)->kids.put(k,v.record()));return Map.of("pose",pose.values(),"cubes",boxes.cubes,"children",kids);}
}''',
    "MeshDefinition.java": '''
public final class MeshDefinition { private final PartDefinition root=new PartDefinition(); public PartDefinition getRoot(){return root;} }''',
    "MeshTransformer.java": '''
public record MeshTransformer(float factor) {public static MeshTransformer scaling(float factor){return new MeshTransformer(factor);}}''',
    "LayerDefinition.java": '''
import java.util.*;
public final class LayerDefinition {
 public MeshDefinition mesh;public int width,height;public float scale=1;
 public static LayerDefinition create(MeshDefinition m,int w,int h){var l=new LayerDefinition();l.mesh=m;l.width=w;l.height=h;return l;}
 public LayerDefinition apply(MeshTransformer t){scale=t.factor();return this;}
 public Map<String,Object> record(){return Map.of("root",mesh.getRoot().record(),"resolution",new int[]{width,height},"meshScale",scale);}
}''',
    "Export.java": '''
import java.util.*;
import dev.primitivesurvival.client.*;
public class Export {
 static String json(Object o){
  if(o instanceof Map<?,?> m){var a=new ArrayList<String>();m.forEach((k,v)->a.add(json(k.toString())+":"+json(v)));return "{"+String.join(",",a)+"}";}
  if(o instanceof Iterable<?> l){var a=new ArrayList<String>();l.forEach(v->a.add(json(v)));return "["+String.join(",",a)+"]";}
  if(o.getClass().isArray()){var a=new ArrayList<String>();for(int i=0;i<java.lang.reflect.Array.getLength(o);i++)a.add(json(java.lang.reflect.Array.get(o,i)));return "["+String.join(",",a)+"]";}
  if(o instanceof Number || o instanceof Boolean)return o.toString();
  return "\\\""+o.toString().replace("\\\\","\\\\\\\\").replace("\\\"","\\\\\\\"")+"\\\"";
 }
 public static void main(String[] args){
  var result=new LinkedHashMap<String,Object>();
  for(var species:List.of("deer","boar","bear","aurochs","mouflon"))result.put(species,(species.equals("aurochs")?AurochsModel.layer():WildlifeModels.layer(species)).record());
  System.out.print(json(result));
 }
}''',
}


def ident(value):
    return str(uuid.uuid5(NS, value))


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def record_models(java_home):
    work = ROOT / ".local/blockbench-export"
    work.mkdir(parents=True, exist_ok=True)
    sources = []
    for name, code in JAVA.items():
        if "/" not in name and name != "Export.java":
            name = BUILDERS.replace(".", "/") + "/" + name
            code = "package " + BUILDERS + ";\n" + code
        path = work / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(code, encoding="utf-8")
        sources.append(str(path))
    for name in SOURCES:
        sources.append(str(ROOT / "src/client/java/dev/primitivesurvival/client" / name))
    subprocess.run([str(java_home / "bin/javac.exe"), "-encoding", "UTF-8", "-d", str(work / "classes"), *sources], check=True)
    return json.loads(subprocess.check_output([str(java_home / "bin/java.exe"), "-cp", str(work / "classes"), "Export"], text=True, encoding="utf-8"))


def add(a, b):
    return [x + y for x, y in zip(a, b)]


def rotate(point, angles):
    x, y, z = point
    for axis, angle in enumerate(angles):
        c, s = math.cos(angle), math.sin(angle)
        if axis == 0:
            y, z = y * c - z * s, y * s + z * c
        elif axis == 1:
            x, z = x * c + z * s, -x * s + z * c
        else:
            x, y = x * c - y * s, x * s + y * c
    return [x, y, z]


def box_uv(u, v, w, h, d, mirror=False):
    # Blockbench reflects native entity X and Y. The first atlas side is BB east.
    faces = {
        "east": [u, v + d, u + d, v + d + h],
        "west": [u + d + w, v + d, u + d + w + d, v + d + h],
        "up": [u + d + w, v + d, u + d, v],
        "down": [u + d + 2 * w, v, u + d + w, v + d],
        "south": [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h],
        "north": [u + d, v + d, u + d + w, v + d + h],
    }
    if mirror:
        faces = {k: [uv[2], uv[1], uv[0], uv[3]] for k, uv in faces.items()}
        faces["east"], faces["west"] = faces["west"], faces["east"]
    return {k: {"uv": uv, "texture": 0} for k, uv in faces.items()}


def project(species, data, texture=None):
    elements, outliner = [], []
    def part(name, value, parent_origin, path):
        pose = value["pose"]
        origin = add(parent_origin, [-pose[0], -pose[1], pose[2]])
        group = {"name": name.replace("-", "minus_"), "origin": origin,
                 "rotation": [math.degrees(-pose[3]), math.degrees(-pose[4]), math.degrees(pose[5])],
                 "uuid": ident(species + path), "export": True, "isOpen": path in ["/body", "/head"],
                 "visibility": True, "children": []}
        for index, cube in enumerate(value["cubes"]):
            x, y, z = cube["from"]
            w, h, d = cube["size"]
            uid = ident(species + path + "/cube" + str(index))
            elem = {"name": name + ("_cube" if len(value["cubes"]) == 1 else "_" + str(index)),
                    "type": "cube", "box_uv": True,
                    "from": add(origin, [-x - w, -y - h, z]),
                    "to": add(origin, [-x, -y, z + d]), "origin": origin,
                    "rotation": [0, 0, 0], "uv_offset": cube["uv"], "inflate": 0,
                    "stretch": [1 + 2 * grow / size for grow, size in zip(cube["grow"], cube["size"])],
                    "mirror_uv": cube["mirror"], "autouv": 0, "color": 0,
                    "faces": box_uv(*cube["uv"], w, h, d, cube["mirror"]), "uuid": uid}
            elements.append(elem)
            group["children"].append(uid)
        for child, definition in value["children"].items():
            group["children"].append(part(child, definition, origin, path + "/" + child))
        return group
    for name, definition in data["root"]["children"].items():
        outliner.append(part(name, definition, [0, 24, 0], "/" + name))
    if texture is None:
        texture = ROOT / f"src/main/resources/assets/primitive_survival/textures/entity/{species}.png"
    return {"meta": {"format_version": "4.10", "model_format": "modded_entity", "box_uv": True},
            "name": SPECIES[species] + " — PrimitiveSurvival 0.13.1", "model_identifier": species,
            "modded_entity_version": "1.17", "modded_entity_flip_y": True,
            "resolution": {"width": data["resolution"][0], "height": data["resolution"][1]},
            "elements": elements, "outliner": outliner,
            "textures": [{"name": species + ".png", "id": "0", "uuid": ident(species + "/texture"),
                          "mode": "bitmap", "particle": False, "render_mode": "default",
                          "visible": True, "use_as_default": True,
                          "source": "data:image/png;base64," + base64.b64encode(texture.read_bytes()).decode("ascii")}],
            "primitive_survival": {"version": "0.13.1", "species": species,
                                   "mesh_scale": data["meshScale"],
                                   "render_scale": {"deer": 1.15, "boar": 1.15, "aurochs": 2.0}.get(species, 1.0),
                                   "native_axis_recesses": "Preserved by per-axis stretch; return .bbmodel, not a Java export.",
                                   "native_tree": data}}


def verify_geometry(species, data, native):
    # Reconstruct vertices from recorded builder calls and compare to real 26.3 baked faces.
    expected = {}
    def visit(value, path, chain):
        pose = value["pose"]
        chain = chain + [pose]
        for index, cube in enumerate(value["cubes"]):
            corners = []
            for mask in range(8):
                point = [cube["from"][i] + (cube["size"][i] + cube["grow"][i] if mask & (1 << i) else -cube["grow"][i]) for i in range(3)]
                for p in reversed(chain):
                    point = add(rotate(point, p[3:]), p[:3])
                scale = data["meshScale"]
                point = [p * scale for p in point]
                point[1] += 24.016 * (1 - scale)
                corners.append(point)
            expected[path, index] = corners
        for name, child in value["children"].items():
            visit(child, path + "/" + name, chain)
    for name, definition in data["root"]["children"].items():
        visit(definition, "/" + name, [])
    real = {}
    for face in native[species]:
        real.setdefault((face["part"], face["cube"]), []).extend(face["vertices"])
    assert expected.keys() == real.keys(), (species, "part/cube topology")
    largest = 0
    for key, corners in expected.items():
        for p in real[key]:
            largest = max(largest, min(max(abs(a - b) for a, b in zip(p, c)) for c in corners))
        # Every native cuboid uses the same unmodified six rectangles from the atlas.
    assert largest < 0.00002, (species, "native vertex mismatch", largest)
    return {"cubes": len(expected), "native_faces": len(native[species]), "max_vertex_error_px": largest}


def verify_project(model, original, native, verify_texture=True):
    """Validate actual BB coordinates AND textured corners against independent native faces.

    Supports both the delivered 4.10 schema and files actually saved by Blockbench 5.
    Mirror UVs, hierarchical Euler rotations and the tiny per-axis recesses are covered.
    """
    species = original["primitive_survival"]["species"]
    scale = original["primitive_survival"]["mesh_scale"]
    groups = {g["uuid"]: g for g in model.get("groups", [])}
    elements = {c["uuid"]: c for c in model["elements"]}
    original_parts = {}
    def map_original(nodes, path=""):
        for node in nodes:
            if isinstance(node, dict):
                newpath = path + "/" + node["name"].replace("minus_", "-")
                for child in node["children"]:
                    if isinstance(child, str):
                        original_parts[child] = newpath
                map_original([n for n in node["children"] if isinstance(n, dict)], newpath)
    map_original(original["outliner"])
    real = {}
    for face in native[species]:
        real.setdefault(face["part"], []).append(face)
    result = {}
    def visit(nodes, chain):
        for node in nodes:
            if isinstance(node, dict):
                group = groups.get(node["uuid"], node)
                visit(node["children"], chain + [group])
                continue
            cube = elements[node]
            assert cube.get("rotation", [0, 0, 0]) == [0, 0, 0], "Unexpected cube rotation in baseline"
            bounds = []
            for i in range(3):
                center = (cube["from"][i] + cube["to"][i]) / 2
                half = ((cube["to"][i] - cube["from"][i]) / 2 + cube.get("inflate", 0)) * cube.get("stretch", [1, 1, 1])[i]
                bounds.append([center - half, center + half])
            lo, hi = [b[0] for b in bounds], [b[1] for b in bounds]
            def corner(direction, tx, ty):
                lerp = lambda a, b, t: a + (b - a) * t
                if direction == "east": p = [hi[0], lerp(hi[1], lo[1], ty), lerp(hi[2], lo[2], tx)]
                elif direction == "west": p = [lo[0], lerp(hi[1], lo[1], ty), lerp(lo[2], hi[2], tx)]
                elif direction == "up": p = [lerp(lo[0], hi[0], tx), hi[1], lerp(lo[2], hi[2], ty)]
                elif direction == "down": p = [lerp(lo[0], hi[0], tx), lo[1], lerp(hi[2], lo[2], ty)]
                elif direction == "south": p = [lerp(lo[0], hi[0], tx), lerp(hi[1], lo[1], ty), hi[2]]
                else: p = [lerp(hi[0], lo[0], tx), lerp(hi[1], lo[1], ty), lo[2]]
                for group in reversed(chain):
                    p = add(rotate([p[i] - group["origin"][i] for i in range(3)], [math.radians(v) for v in group.get("rotation", [0, 0, 0])]), group["origin"])
                p = [-p[0] * scale, (24 - p[1]) * scale + 24.016 * (1 - scale), p[2] * scale]
                return p
            faces = []
            for direction, face in cube["faces"].items():
                uv = face["uv"]
                faces.append([(corner(direction, tx, ty), [(uv[0] if tx == 0 else uv[2]) / 128, (uv[1] if ty == 0 else uv[3]) / 96]) for tx, ty in [(0, 0), (1, 0), (1, 1), (0, 1)]])
            result[original_parts[node]] = faces
    visit(model["outliner"], [])
    assert real.keys() == result.keys(), "Saved project lost or duplicated parts"
    largest = 0
    for part, native_faces in real.items():
        for f in native_faces:
            # UV and vertex must identify the SAME face, not just matching the cuboid bounds.
            error = min(max(min(max(max(abs(a - b) for a, b in zip(vertex, p)), max(abs(a - b) * 128 for a, b in zip(uv, puv))) for p, puv in candidate) for vertex, uv in zip(f["vertices"], f["uv"])) for candidate in result[part])
            largest = max(largest, error)
    assert largest < 0.0002, (species, "Blockbench/native textured corner mismatch", largest)
    if verify_texture:
        assert model["textures"][0]["source"] == original["textures"][0]["source"], "Saved project changed embedded texture"
    return {"textured_faces": len(native[species]), "max_textured_corner_error_px": largest}


def main():
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument("--java-home", type=Path, default=Path(os.environ.get("JAVA_HOME", "")))
    args.add_argument("--output", type=Path, default=ROOT / "art/blockbench/wildlife-0.13.1")
    options = args.parse_args()
    if not (options.java_home / "bin/javac.exe").is_file():
        args.error("Provide a JDK 25 directory with --java-home, or set JAVA_HOME.")
    data = record_models(options.java_home)
    native = json.loads((ROOT / "art/pixels/wildlife-0.13.1/wildlife-faces.json").read_text(encoding="utf-8"))
    options.output.mkdir(parents=True, exist_ok=True)
    manifest = {"version": "0.13.1", "source": {}, "animals": {}}
    for name in SOURCES:
        path = ROOT / "src/client/java/dev/primitivesurvival/client" / name
        manifest["source"][name] = hashlib.sha256(path.read_text(encoding="utf-8").encode()).hexdigest()
    for species, label in SPECIES.items():
        model = project(species, data[species])
        path = options.output / (species + ".bbmodel")
        path.write_text(json.dumps(model, ensure_ascii=False, indent=2, sort_keys=True) + "\n", encoding="utf-8")
        audit = verify_geometry(species, data[species], native)
        audit.update(verify_project(model, model, native))
        embedded = base64.b64decode(model["textures"][0]["source"].split(",", 1)[1])
        texture = ROOT / f"src/main/resources/assets/primitive_survival/textures/entity/{species}.png"
        assert embedded == texture.read_bytes(), "Embedded PNG must remain byte-identical"
        (options.output / (species + ".png")).write_bytes(embedded)
        manifest["animals"][species] = dict(label=label, file=path.name, sha256=sha(path), texture_sha256=sha(texture), **audit)
        print(species, audit)
    (options.output / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("BLOCKBENCH_EXPORT_OK: 5 models, embedded original 128x96 textures, native topology and vertices verified")


if __name__ == "__main__":
    main()
