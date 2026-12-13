"""Independently reconstruct the chosen character and compare actual NativeImage GPU-source texels."""
from pathlib import Path
import argparse,json
from PIL import Image
ROOT=Path(__file__).resolve().parents[1]
def main():
    parser=argparse.ArgumentParser();parser.add_argument('png',type=Path);parser.add_argument('--profile',default='4,4,3,3,4,2,0');args=parser.parse_args()
    catalog=json.loads((ROOT/'src/main/resources/data/primitive_survival/appearance/presets.json').read_text())
    profile=[int(v) for v in args.profile.split(',')];assert len(profile)==7;expected=Image.new('RGBA',(64,64));folder=ROOT/'src/main/resources/assets/primitive_survival/textures/appearance'
    def palette(field,index):return [tuple(bytes.fromhex(c[1:]+'ff')) for c in catalog[field][index]['palette']]
    layers=[('skin',palette('skin',profile[0])),('body_hair_'+catalog['body_hair'][profile[5]]['id'],palette('hair',profile[2])),('clothing',None),('hair_'+catalog['hairstyle'][profile[3]]['id'],palette('hair',profile[2])),('beard_'+catalog['beard'][profile[4]]['id'],palette('hair',profile[2])),('eyes_'+catalog['eye_shape'][profile[6]]['id'],palette('eyes',profile[1]))]
    for name,colors in layers:
        im=Image.open(folder/(name+'.png')).convert('RGBA')
        for y in range(64):
            for x in range(64):
                pixel=im.getpixel((x,y))
                if pixel[3]:
                    if colors:pixel=(244,241,223,255) if pixel[0]==255 else palette('skin',profile[0])[1 if pixel[0]==32 else 3] if pixel[0] in (32,192) else colors[[48,96,160,224].index(pixel[0])]
                    expected.putpixel((x,y),pixel)
    actual=Image.open(args.png).convert('RGBA');assert actual.size==(64,64) and actual.tobytes()==expected.tobytes(),'Actual composed skin differs from authored layer/palette texels'
    base=Image.open(folder/'skin.png').convert('RGBA');assert all(actual.getpixel((x,y))[3]==255 for y in range(64) for x in range(64) if base.getpixel((x,y))[3]),'An opaque inner body texel disappeared'
    assert all(actual.getpixel((x,y))[3] in [0,255] for y in range(64) for x in range(64))
    from math import prod
    report=dict(nativeImagePixelsCompared=4096,exactAuthoredComposition=True,allInnerBodyFacesOpaque=True,binaryAlpha=True,presetCombinations=prod(len(v) for v in catalog.values()),profile=profile)
    (args.png.parent/'visual-verification.json').write_text(json.dumps(report,indent=2)+'\n');print('APPEARANCE_VISUALS_OK',json.dumps(report))
if __name__=='__main__':main()
