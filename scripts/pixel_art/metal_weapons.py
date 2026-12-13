"""Expose the direct weapon coordinate authoring to the existing central pixel catalog."""
from pathlib import Path
import importlib.util
from pixel_art.realistic_items import Pixel
def item_designs():
    path=Path(__file__).resolve().parents[1]/'Build-MetalWeaponsResources.py';spec=importlib.util.spec_from_file_location('metal_weapon_art',path);source=importlib.util.module_from_spec(spec);spec.loader.exec_module(source)
    result={}
    for name,im in source.images().items():
        p=Pixel('Reference leaf blade, solid riveted crescent guard, rounded pommel and integer metal edge highlights.');p.im=im;p.pixel_source='scripts/Build-MetalWeaponsResources.py';result[name]=p
    return result
