"""Shared unfired-clay palette on a directly authored native16px ceramic surface."""
from pixel_art.realistic_items import Pixel,UNFIRED_CLAY
def block_designs():
    c=UNFIRED_CLAY;p=Pixel('Unfired large pottery: the same seven raw-clay tones as all other unfired tools; fine hand-smoothed seams.',16)
    p.rect((0,0,15,15),c[3])
    for pts in [[(1,2),(5,2)],[(9,1),(13,1)],[(3,6),(8,6)],[(11,7),(14,7)],[(0,11),(4,11)],[(7,13),(12,13)]]:p.line(pts,c[2])
    for pts in [[(2,3),(5,3)],[(10,2),(13,2)],[(4,7),(7,7)],[(11,8),(14,8)],[(1,12),(4,12)],[(8,14),(11,14)]]:p.line(pts,c[4])
    p.pixel_source='scripts/pixel_art/unfired_large_pot.py';return {'unfired_large_pot':p}
