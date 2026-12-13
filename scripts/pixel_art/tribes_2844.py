"""Native64px cheek planes, transferred by eye-aligned UV coordinates; other pixels frozen."""
from .tribes_2842 import pale_atlas,detail_masks
from .tribes_2841 import neanderthal_atlas as previous_neanderthal
from .tribes_2839 import HUMAN_SKIN

def cheek_pixels():
    # Pale front x8..15 maps to Neanderthal x9..16; both eye rows are y12.
    out={(10,13):HUMAN_SKIN[2],(15,13):HUMAN_SKIN[2]}
    for x in [9,16]:out[x,13]='#c39a73'
    for p in [(9,14),(10,14),(15,14),(16,14)]:out[p]='#b58c68'
    # Eye-aligned pale temple/cheek transition, softened in the native warm side palette.
    for x in [2,18]:
        out[x,13]=HUMAN_SKIN[1];out[x+1,12]=HUMAN_SKIN[1]
        for y in [10,11,12]:out[x,y]='#a57c5b'
        out[x+1,11]=HUMAN_SKIN[2]
    return out

def neanderthal_atlas():
    im=previous_neanderthal()
    for p,color in cheek_pixels().items():im.putpixel(p,tuple(bytes.fromhex(color[1:]+'ff')))
    return im
