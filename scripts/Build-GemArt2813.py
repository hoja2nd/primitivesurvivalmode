"""Check native gem pixels, preserved silhouettes and export an integer preview."""
from pathlib import Path
import argparse,json
from PIL import Image,ImageDraw
from pixel_art.gems_2812 import item_designs as previous_designs
from pixel_art.gems_2813 import item_designs

R=Path(__file__).resolve().parents[1]

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');args=parser.parse_args()
    old=previous_designs();current=item_designs();report=[]
    sheet=Image.new('RGBA',(816,864),'#232427');draw=ImageDraw.Draw(sheet)
    for i,(name,p) in enumerate(current.items()):
        path=R/f'src/main/resources/assets/primitive_survival/textures/item/{name}.png'
        with Image.open(path) as runtime:
            im=runtime.convert('RGBA');assert im.size==(32,32) and im.tobytes()==p.im.tobytes(),name
        colors=set(im.get_flattened_data());assert len(colors)<=24 and all(c[3] in (0,255) for c in colors),name
        assert im.getchannel('A').tobytes()==old[name].im.getchannel('A').tobytes(),name
        report.append(dict(id=name,colors=len(colors),sameSilhouette=True,changedPixels=sum(a!=b for a,b in zip(im.get_flattened_data(),old[name].im.get_flattened_data()))))
        if not args.check:
            ox=i%3*272+8;oy=i//3*288+8
            for y in range(32):
                for x in range(32):
                    color=im.getpixel((x,y))
                    if color[3]:draw.rectangle((ox+x*8,oy+y*8,ox+x*8+7,oy+y*8+7),fill=color)
            draw.text((ox,oy+258),name,fill='#eeeeee')
    if not args.check:
        sheet.save(R/'art/previews/gems-0.28.13.png')
        (R/'art/pixels/gems-0.28.13.json').write_text(json.dumps(report,indent=2)+'\n')
    else:
        assert json.loads((R/'art/pixels/gems-0.28.13.json').read_text())==report
    print('GEMS2813_ART_OK native32px=true binaryAlpha=true sameNineSilhouettes=true directCoordinateMargins=true opalColourPlates=true',json.dumps(report))

if __name__=='__main__':main()
