"""Native64px pale atlas: one dark nose color, original leather features, retained soft shading."""
from .tribes_2841 import pale_atlas as previous_pale,neanderthal_atlas,detail_masks
from .tribes_2839 import LEATHER,SKIN

def nose_pixels():
    # Exactly the six faces of the existing 2x3x2 nose UV; no padding or face pixels.
    return {(x,y) for x in range(50,54) for y in range(2)}|{(x,y) for x in range(48,56) for y in range(2,5)}

def feature_pixels():
    out={}
    def rect(x0,y0,x1,y1,color):
        for y in range(y0,y1+1):
            for x in range(x0,x1+1):out[x,y]=color
    rect(16,28,39,29,LEATHER[0])                    # Belt around the torso.
    rect(23,28,24,29,LEATHER[3])                    # Original buckle.
    for u,v in [(40,16),(32,48)]:rect(u,v+13,u+15,v+13,LEATHER[1])
    for u,v in [(0,16),(16,48)]:
        rect(u,v+13,u+15,v+15,LEATHER[0])           # Dark boots.
        rect(u+4,v+12,u+7,v+12,LEATHER[1])         # Boot edge.
        rect(u+8,v,u+11,v+3,LEATHER[0])            # Matching dark soles.
    rect(23,22,23,26,LEATHER[1])                   # Front opening/sewn edging.
    rect(24,22,24,26,LEATHER[3])
    for p in [(21,20),(22,21)]:out[p]=LEATHER[3]
    for p in [(25,21),(26,20)]:out[p]=LEATHER[1]
    return out

def pale_atlas(blue=False):
    im=previous_pale(blue)
    for p in nose_pixels():im.putpixel(p,tuple(bytes.fromhex(SKIN[0][1:]+'ff')))
    for p,color in feature_pixels().items():im.putpixel(p,tuple(bytes.fromhex(color[1:]+'ff')))
    return im
