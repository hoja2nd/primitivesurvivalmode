"""Beta1 coordinate code exposed to the central reproducibility and palette checks."""
from pathlib import Path
import importlib.util
from pixel_art.realistic_items import Pixel

def designs():
    path=Path(__file__).resolve().parents[1]/'Build-Beta1Resources.py'
    spec=importlib.util.spec_from_file_location('beta1_resources',path);module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)
    _,images=module.outputs();result={'item':{},'block':{}}
    for path,im in images.items():
        if 'assets/primitive_survival/textures/item/' in path.as_posix():category='item'
        elif 'assets/primitive_survival/textures/block/' in path.as_posix():category='block'
        else:continue
        p=Pixel('Three independently shaded stone weights with woven rope.' if category=='item' else 'Culture-colored woven standard with three repeated angular stitched emblems.',size=im.width)
        p.im=im;p.pixel_source='scripts/Build-Beta1Resources.py';result[category][path.stem]=p
    return result
