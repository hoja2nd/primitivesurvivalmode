from PIL import Image,ImageDraw
from pixel_art.realistic_items import Pixel
from pixel_art.stripped_2818 import PALETTES
PALETTES=PALETTES|{'willow':['#b29562','#c6ad79','#d8c390','#e6d3a4','#f0e0b9']}
# Every path is a deliberate growth-ring contour at the final16px coordinates.
RINGS={
 'pine':[[(0,3),(2,1),(12,1),(14,3),(14,12),(12,14),(3,14),(1,12),(1,4)],[(3,5),(5,3),(10,3),(12,5),(12,10),(10,12),(5,12),(3,10),(3,5)],[(5,6),(6,5),(9,5),(10,6),(10,9),(9,10),(6,10),(5,9),(5,6)]],
 'coca':[[(1,3),(4,1),(11,1),(14,4),(14,11),(11,14),(4,14),(1,11),(1,3)],[(3,5),(5,3),(10,3),(12,5),(12,10),(10,12),(5,12),(3,10),(3,5)],[(5,7),(6,5),(9,5),(10,7),(9,10),(6,10),(5,8),(7,7),(8,8)]],
 'tea':[[(0,5),(2,2),(6,1),(12,2),(14,5),(14,11),(11,14),(5,14),(1,11),(0,5)],[(3,6),(4,4),(7,3),(11,5),(12,9),(10,12),(5,12),(3,9),(3,6)],[(5,7),(7,5),(9,6),(10,9),(8,10),(6,9),(5,7)]],
 'yew':[[(1,1),(13,1),(14,3),(14,13),(12,14),(2,14),(1,12),(1,1)],[(3,3),(11,3),(12,5),(12,11),(10,12),(4,12),(3,10),(3,3)],[(5,5),(9,5),(10,7),(10,9),(8,10),(6,9),(5,5)]],
 'willow':[[(1,4),(3,1),(11,1),(14,4),(14,11),(11,14),(4,14),(1,11),(1,4)],[(3,6),(5,3),(10,3),(12,6),(12,10),(10,12),(5,12),(3,10),(3,6)],[(5,7),(7,5),(9,6),(10,9),(8,10),(6,9),(5,7)]]}

def block_designs():
    out={}
    for wood,paths in RINGS.items():
        c=PALETTES[wood];im=Image.new('RGBA',(16,16),c[2]);d=ImageDraw.Draw(im)
        for i,points in enumerate(paths):
            d.line(points,fill=c[1],width=1)
            # Separate pale early-wood follows the ring rather than an outer painted border.
            if i<2:d.line([(x,y+1) for x,y in points[:3] if y<14],fill=c[3],width=1)
        d.point((8,8),fill=c[0]);d.point((7,7),fill=c[3])
        p=Pixel("Debarked "+wood+" end grain: connected growth rings without an unstripped bark border.",16,False)
        p.im=im;p.pixel_source="scripts/pixel_art/trough_ends_2840.py";out["trough_debarked_"+wood+"_end"]=p
    return out
