"""Direct final32px worked metal plates and native-style helmet/chest item silhouettes."""
from pixel_art.realistic_items import Pixel
from pixel_art.distillation_revision import PALETTES,metal

def plate(kind):
    c=PALETTES[kind];p=Pixel(kind+' thin hammered rectangular metal plate; crisp cut edges, broad upper plane and narrow beveled reflection.')
    p.poly([(2,14),(20,6),(29,14),(29,15),(11,23),(2,15)],c[0]);p.poly([(3,14),(20,7),(28,14),(11,22)],c[4]);p.line([(3,15),(11,23),(28,15)],c[2])
    p.line([(4,14),(20,7),(27,13)],c[6]);p.line([(6,15),(11,20),(26,14)],c[5]);p.line([(11,22),(28,14)],c[7]);p.line([(9,16),(19,12)],c[5]);p.line([(17,14),(23,12)],c[4]);return p

from pixel_art.greek_armor import armor

def item_designs():
    result={m+'_plate':plate(m) for m in PALETTES}
    for m in ['brass','netherite']:result[m+'_nugget']=metal(m,True)
    for m in ['bronze','brass','iron','gold']:
        result[m+'_helmet']=armor(m);result[m+'_chestplate']=armor(m,True)
    for p in result.values():
        if not hasattr(p,'pixel_source'):p.pixel_source='scripts/pixel_art/plate_armor.py'
    return result
