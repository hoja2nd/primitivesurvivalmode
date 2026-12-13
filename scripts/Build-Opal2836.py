"""Check native 32px opal, exact ore hues, frozen other gems, and integer previews."""
from pathlib import Path
import argparse,hashlib,json
from PIL import Image,ImageDraw
from pixel_art.opal_2836 import opal,ORE_COLOURS
from pixel_art.gems_2814 import item_designs

ROOT=Path(__file__).resolve().parents[1]


def main():
    args=argparse.ArgumentParser();args.add_argument('--check',action='store_true');check=args.parse_args().check
    path=ROOT/'src/main/resources/assets/primitive_survival/textures/item/rough_opal.png';actual=Image.open(path).convert('RGBA');expected=opal().im
    assert actual.size==(32,32) and actual.tobytes()==expected.tobytes()
    colors=set(actual.get_flattened_data());assert len(colors)<=24 and {c[3] for c in colors}<={0,255}
    ore=Image.open(ROOT/'src/main/resources/assets/primitive_survival/textures/block/opal_ore.png').convert('RGBA');ore_colors=set(ore.get_flattened_data())
    inherited={tuple(bytes.fromhex(c[1:]+'ff')) for c in ORE_COLOURS};assert inherited<=colors and inherited<=ore_colors
    for name,p in item_designs().items():
        if name!='rough_opal':assert Image.open(ROOT/f'src/main/resources/assets/primitive_survival/textures/item/{name}.png').convert('RGBA').tobytes()==p.im.tobytes(),name
    report=dict(size=[32,32],colors=len(colors),oreColors=ORE_COLOURS,source='scripts/pixel_art/opal_2836.py',binaryAlpha=True,sha256=hashlib.sha256(path.read_bytes()).hexdigest(),reference='art/references/opal-0.28.36/user-opal.png',method='direct integer pixels; reference form only; no image conversion')
    out=ROOT/'art/pixels/opal-0.28.36.json'
    if check:assert json.loads(out.read_text())==report
    else:
        out.write_text(json.dumps(report,indent=2)+'\n');sheet=Image.new('RGBA',(672,368),'#20262b');draw=ImageDraw.Draw(sheet)
        old=Image.open(ROOT/'art/archive/opal-0.28.35/rough_opal.png').convert('RGBA')
        for i,im in enumerate([old,actual]):
            ox=8+i*336
            for y in range(32):
                for x in range(32):
                    c=im.getpixel((x,y))
                    if c[3]:draw.rectangle((ox+x*10,8+y*10,ox+x*10+9,8+y*10+9),fill=c)
            draw.text((ox,336),'0.28.35' if i==0 else '0.28.36 - opal ore colours',fill='#eeeeee')
        sheet.save(ROOT/'art/previews/opal-0.28.36.png')
    print('OPAL2836_ART_OK',json.dumps(report))


if __name__=='__main__':main()
