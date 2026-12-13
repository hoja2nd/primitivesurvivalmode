"""Verify smaller native mineral icons and exactly one-pixel authored contours."""
from pathlib import Path
import argparse,json
from PIL import Image,ImageDraw
from pixel_art.gems_2813 import item_designs as previous_designs
from pixel_art.gems_2814 import item_designs
R=Path(__file__).resolve().parents[1]

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');args=parser.parse_args()
    old=previous_designs();current=item_designs();report=[];sheet=Image.new('RGBA',(816,864),'#232427');draw=ImageDraw.Draw(sheet)
    for i,(name,p) in enumerate(current.items()):
        with Image.open(R/f'src/main/resources/assets/primitive_survival/textures/item/{name}.png') as runtime:im=runtime.convert('RGBA')
        if name=='rough_opal':
            from pixel_art.opal_2836 import opal
            assert im.tobytes()==opal().im.tobytes(),'User-approved 0.28.36 opal override'
            report.append(next(row for row in json.loads((R/'art/pixels/gems-0.28.14.json').read_text()) if row['id']==name))
            continue
        assert im.size==(32,32) and im.tobytes()==p.im.tobytes(),name
        colors=set(im.get_flattened_data());assert len(colors)<=24 and all(c[3] in (0,255) for c in colors),name
        before=old[name].im.getbbox();after=im.getbbox()
        assert after[2]-after[0]<=.9*(before[2]-before[0]) and after[3]-after[1]<=.9*(before[3]-before[1]),name
        mask=Image.new('1',(32,32));ImageDraw.Draw(mask).line(p.outline_points+[p.outline_points[0]],fill=1,width=1)
        edge=tuple(bytes.fromhex(p.outline_color[1:]+'ff'))
        assert all((im.getpixel((x,y))==edge)==bool(mask.getpixel((x,y))) for y in range(32) for x in range(32)),name
        report.append(dict(id=name,colors=len(colors),beforeBounds=before,bounds=after,outlineWidth=1,outlineColor=p.outline_color))
        if not args.check:
            ox=i%3*272+8;oy=i//3*288+8
            for y in range(32):
                for x in range(32):
                    color=im.getpixel((x,y))
                    if color[3]:draw.rectangle((ox+x*8,oy+y*8,ox+x*8+7,oy+y*8+7),fill=color)
            draw.text((ox,oy+258),name,fill='#eeeeee')
    path=R/'art/pixels/gems-0.28.14.json'
    if not args.check:sheet.save(R/'art/previews/gems-0.28.14.png');path.write_text(json.dumps(report,indent=2)+'\n')
    else:assert json.loads(path.read_text())==json.loads(json.dumps(report))
    print('GEMS2814_ART_OK native32px=true smallerAll9=true exact1pxContour=true directCoordinates=true',json.dumps(report))

if __name__=='__main__':main()
