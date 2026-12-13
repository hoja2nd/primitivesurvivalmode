"""Small carved stone oil dish, authored directly at16px with no image conversion."""
from pixel_art.realistic_items import Pixel

def block_designs():
    stone=Pixel('Warm sandstone/shale bowl: sheltered carved stone, restrained chips and layered grain.',16)
    stone.rect((0,0,15,15),'#81796b')
    stone.poly([(0,1),(6,0),(8,4),(3,7),(0,5)],'#a09580');stone.poly([(8,1),(15,0),(15,7),(10,5)],'#8d8474')
    stone.poly([(0,9),(4,6),(9,9),(7,15),(0,15)],'#726b61');stone.poly([(9,8),(15,6),(15,15),(10,15)],'#9d927f')
    stone.line([(2,10),(5,8),(7,9)],'#5d574f');stone.line([(12,2),(11,4),(13,6)],'#70685d')
    for x,y in [(2,2),(6,8),(14,11),(3,13),(8,15)]:stone.line([(x,y),(min(15,x+1),y)],'#b2a58e')
    resin=Pixel('Still amber resin fuel in a shallow stone dish; warm rim reflection and dark bottom.',16)
    resin.rect((0,0,15,15),'#79502c');resin.rect((1,1,14,14),'#9e6934');resin.rect((3,3,12,12),'#ad793b')
    resin.line([(2,2),(11,2),(14,5)],'#c7924d');resin.line([(2,11),(3,13),(11,13)],'#61422b');resin.line([(4,3),(7,3)],'#d7aa65');resin.dot(12,6,'#c7924d')
    out={'stone_lamp_stone':stone,'stone_lamp_resin':resin}
    for p in out.values():p.pixel_source='scripts/pixel_art/stone_lamp.py'
    return out
