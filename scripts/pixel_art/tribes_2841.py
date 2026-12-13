"""Pale leather only: matching front/back ground, small low-contrast connected folds."""
from .tribes_2840 import pale_atlas as old_pale,neanderthal_atlas as old_neand,detail_masks
from .tribes_2839 import HUMAN_SKIN

LEATHER_SOFT=['#664d34','#72563a','#7e5e3e','#8c6947','#a07c55']
MICRO=['#795b3d','#836341','#886744','#8f6d49']

def pale_atlas(blue=False):
    im=old_pale(blue,LEATHER_SOFT,True)
    palette={tuple(bytes.fromhex(c[1:]+'ff')) for c in LEATHER_SOFT+MICRO}
    def marks(points,tone):
        color=tuple(bytes.fromhex(MICRO[tone][1:]+'ff'))
        for p in points:
            # Never paint the fixed gray skin, hands, eyes or an unused UV texel.
            assert im.getpixel(p) in palette,p
            im.putpixel(p,color)
    # Chest and back: the same base, with light folds kept to short joined marks.
    marks([(21,23),(21,24),(22,24),(25,26),(26,26)],0)
    marks([(25,23),(26,23),(26,24),(21,27),(22,27)],2)
    marks([(22,22),(22,23),(25,25),(26,25)],1)
    marks([(33,23),(34,23),(34,24),(37,26),(38,26)],0)
    marks([(36,23),(37,23),(37,24),(33,27),(34,27)],2)
    marks([(33,22),(34,22),(36,25),(37,25)],1)
    marks([(18,23),(18,24),(29,25),(30,25)],0)
    marks([(17,25),(18,26),(30,22),(30,23)],1)
    for u,v in [(40,16),(32,48)]:
        marks([(u+4,v+7),(u+4,v+8),(u+5,v+9)],0)
        marks([(u+6,v+6),(u+6,v+7),(u+6,v+10)],1)
        marks([(u+5,v+11),(u+6,v+11)],2)
        marks([(u+12,v+6),(u+13,v+6),(u+13,v+7)],1)
        marks([(u+14,v+9),(u+14,v+10)],0)
        marks([(u+12,v+11),(u+13,v+11)],2)
    for u,v in [(0,16),(16,48)]:
        marks([(u+5,v+5),(u+5,v+6),(u+6,v+7)],0)
        marks([(u+6,v+9),(u+7,v+9),(u+7,v+10)],1)
        marks([(u+4,v+11),(u+5,v+11)],2)
        marks([(u+12,v+5),(u+13,v+5),(u+13,v+6)],1)
        marks([(u+14,v+8),(u+14,v+9)],0)
        marks([(u+12,v+10),(u+13,v+10)],2)
    return im

def neanderthal_atlas():
    im=old_neand()
    # Native head front occupies x9..16. Both single-pixel pupils face the centre.
    im.putpixel((14,12),tuple(bytes.fromhex(HUMAN_SKIN[7][1:]+'ff')))
    im.putpixel((15,12),tuple(bytes.fromhex(HUMAN_SKIN[4][1:]+'ff')))
    return im
