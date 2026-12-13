"""Direct final-coordinate clay/charcoal paste and native 18px status symbol."""
from pathlib import Path
import json
from PIL import Image, ImageDraw
from pixel_art.realistic_items import Pixel

PALETTE=['#292824','#3c3932','#514b40','#655d4f','#7d7260','#938570','#ad9b81']

def paste():
    c=PALETTE;p=Pixel('Hand-kneaded charcoal and unfired clay: squat irregular grey-brown paste, soft folded ridges and dark charcoal seams. Direct 32px integer coordinates, seven colors.')
    p.poly([(4,14),(6,10),(11,8),(13,4),(18,3),(22,6),(23,10),(27,12),(29,17),(30,23),(27,27),(21,29),(11,29),(5,26),(2,22),(2,18)],c[0])
    p.poly([(4,16),(7,11),(12,10),(14,6),(18,5),(21,7),(22,12),(26,14),(28,19),(28,24),(24,27),(18,28),(10,27),(5,24),(3,21)],c[2])
    p.poly([(5,16),(8,12),(13,12),(15,7),(18,6),(20,8),(20,13),(24,15),(26,19),(25,23),(21,25),(13,25),(7,23),(4,20)],c[3])
    p.poly([(7,15),(10,12),(14,13),(17,9),(19,9),(18,14),(21,17),(20,20),(14,20),(10,23),(7,21),(6,18)],c[4])
    p.poly([(11,12),(14,12),(15,9),(17,7),(19,7),(19,9),(16,11),(15,15),(12,16),(8,16),(8,15)],c[5])
    p.line([(13,12),(14,10),(16,8)],c[6]);p.line([(7,17),(9,19),(13,19),(16,17),(20,17),(23,19)],c[2],2)
    p.line([(9,17),(11,18),(13,18),(16,16),(20,16),(24,19)],c[5])
    p.poly([(24,21),(26,20),(27,23),(24,26),(20,27),(14,27),(11,26),(18,26),(22,24)],c[1])
    p.line([(5,22),(8,24),(11,25)],c[1]);p.line([(6,22),(9,23)],c[4])
    p.line([(21,9),(21,12),(24,14)],c[1]);p.line([(14,22),(17,21),(20,21)],c[2])
    p.dot(9,13,c[2]);p.dot(17,13,c[2]);p.dot(25,17,c[2]);p.dot(12,24,c[1])
    p.pixel_source='scripts/pixel_art/scent_masking.py';return p

def item_designs():return {'scent_masking':paste()}

def effect():
    p=Pixel('Three drifting scent wisps crossed by a clear diagonal blocking stroke. Native 18px status icon.',18)
    dark='#393c35';light='#d5d5b5';shade='#91977a'
    for x in [3,8,13]:
        p.line([(x,13),(x+1,11),(x+1,9),(x-1,7),(x-1,5),(x,3)],dark,3)
        p.line([(x,13),(x+1,11),(x+1,9),(x-1,7),(x-1,5),(x,3)],shade)
    p.line([(2,16),(16,2)],dark,4);p.line([(2,15),(15,2)],light,2)
    return p

def effect_grid():
    im=effect().im;colors=sorted(set(im.getdata()));symbols={c:str(i) for i,c in enumerate(colors)}
    return {'width':18,'height':18,'pixel_source':'scripts/pixel_art/scent_masking.py','palette':{symbols[c]:'#'+bytes(c).hex() for c in colors},'rows':[''.join(symbols[im.getpixel((x,y))] for x in range(18)) for y in range(18)]}

def verify_effect_art(root):
    path=root/'src/main/resources/assets/primitive_survival/textures/mob_effect/scent_masking.png'
    with Image.open(path) as im:
        assert im.size==(18,18) and im.mode=='RGBA' and im.tobytes()==effect().im.tobytes()
        assert len(set(im.getdata()))<=8 and all(c[3] in (0,255) for c in im.getdata())
    assert path.read_bytes()==(root/'art/effect-source/scent_masking.png').read_bytes()
    assert json.loads((root/'art/pixels/scent-mask-effect.json').read_text())==effect_grid()

if __name__=='__main__':
    root=Path(__file__).resolve().parents[2]
    for path in [root/'src/main/resources/assets/primitive_survival/textures/mob_effect/scent_masking.png',root/'art/effect-source/scent_masking.png']:
        path.parent.mkdir(parents=True,exist_ok=True);effect().im.save(path)
    (root/'art/pixels/scent-mask-effect.json').write_text(json.dumps(effect_grid(),indent=2)+'\n')
    preview=Image.new('RGB',(480,290),'#282b29');draw=ImageDraw.Draw(preview)
    for im,ox,oy,scale in [(paste().im,12,12,8),(effect().im,290,60,9)]:
        for y in range(im.height):
            for x in range(im.width):
                c=im.getpixel((x,y))
                if c[3]:draw.rectangle((ox+x*scale,oy+y*scale,ox+(x+1)*scale-1,oy+(y+1)*scale-1),fill=c[:3])
    preview.save(root/'art/preview-scent-masking-0.15.0.png')
    verify_effect_art(root)
