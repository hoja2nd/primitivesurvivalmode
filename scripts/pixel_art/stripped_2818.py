"""Four native16px debarked timbers, with continuous long grain and no painted frame."""
from pixel_art.realistic_items import Pixel
PALETTES={'pine':['#916535','#b37d40','#c99454','#dfb571','#ebc98c'],'coca':['#77533e','#987253','#b48b67','#d0a17a','#e2bb91'],'tea':['#81775d','#a99e7c','#c4b995','#ded1ab','#e8dcb6'],'yew':['#936944','#a37750','#ac7f52','#c8925e','#cc9c66']}
def block_designs():
    out={}
    for wood,c in PALETTES.items():
        p=Pixel('Debarked '+wood+' timber: long open grain, small cut fibres and knots, no bark rim; opposite grain ends tile.',16,True);p.rect((0,0,15,15),c[2])
        for box,color in [((1,0,2,15),c[1]),((5,0,6,15),c[3]),((10,0,10,15),c[1]),((13,0,14,15),c[3])]:p.rect(box,color)
        p.line([(2,3),(3,5),(3,8),(2,10)],c[0]);p.line([(4,3),(5,5),(5,8),(4,11)],c[4]);p.line([(11,5),(12,7),(12,10),(11,12)],c[0]);p.line([(13,5),(14,7),(14,11)],c[4]);p.line([(7,2),(7,5)],c[1]);p.line([(8,10),(8,13)],c[3]);p.dot(3,6,c[1]);p.dot(12,8,c[1]);p.pixel_source='scripts/pixel_art/stripped_2818.py';out['stripped_'+wood+'_log']=p
    return out
