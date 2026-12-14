"""Expose the direct weapon coordinate authoring to the existing central pixel catalog."""
from pathlib import Path
import importlib.util
from pixel_art.realistic_items import Pixel
def item_designs():
    path=Path(__file__).resolve().parents[1]/'Build-MetalWeaponsResources.py';spec=importlib.util.spec_from_file_location('metal_weapon_art',path);source=importlib.util.module_from_spec(spec);spec.loader.exec_module(source)
    result={}
    for name,im in source.images().items():
        p=Pixel('Direct metal weapon coordinates, with a shared iron and bronze longsword design.');p.im=im;p.pixel_source='scripts/Build-MetalWeaponsResources.py';result[name]=p
    from pixel_art.coinage import METALS
    gold = METALS['gold']
    sword = Pixel('Exact iron longsword silhouette and value positions, in the gold palette.')
    sword.im = source.recolor_longsword(result['iron_longsword'].im, [*gold[:-1], '#ffe397', gold[-1]])
    sword.pixel_source = 'scripts/pixel_art/metal_weapons.py'
    result['gold_longsword'] = sword
    return result
