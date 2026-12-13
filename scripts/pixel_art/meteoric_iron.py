"""Expose the same direct meteorite coordinate authorship to the central pixel catalog."""
from pathlib import Path
from functools import lru_cache
import importlib.util
from pixel_art.realistic_items import Pixel
@lru_cache(maxsize=1)
def art():
    path=Path(__file__).resolve().parents[1]/'Build-MeteoricIronResources.py'
    spec=importlib.util.spec_from_file_location('meteoric_resource_art',path);module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);return module
def pixel(image,note):
    p=Pixel(note,size=image.width);p.im=image;p.pixel_source='scripts/Build-MeteoricIronResources.py';return p
def item_designs():
    source=art();result={'meteoric_iron_chunk':pixel(source.chunk(),'Angular iron-nickel fragment; dark fusion crust, shallow regmaglypt pits and a small fixed rust patch. No crystalline pattern before finishing.')}
    for etched in [False,True]:
        suffix='_etched' if etched else '';note='Parallel intersecting Widmanstatten lamellae on polished meteoric iron.' if etched else 'Rough dark weathered metal; sparse rust; knife has only its cutting edge ground.'
        result['meteoric_iron_knife'+suffix]=pixel(source.knife(etched),note)
        for kind,chest in [('helmet',False),('chestplate',True)]:result['meteoric_iron_'+kind+suffix]=pixel(source.equipment(chest,etched),note+' Preserve the user-approved Greek helmet/cuirass silhouette.')
    return result
def block_designs():return {'meteoric_iron':pixel(art().surface(),'Black and dark brown meteoritic fusion crust with explicitly drawn concave regmaglypts and localized rust. No Widmanstatten pattern on the raw exterior.')}
