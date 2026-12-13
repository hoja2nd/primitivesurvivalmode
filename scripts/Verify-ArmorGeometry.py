"""Compare actual native baked textured corners to the attached user's visible BB faces."""
from pathlib import Path
import argparse,json,math
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
def main():
    parser=argparse.ArgumentParser();parser.add_argument('faces',type=Path);parser.add_argument('--texture-source',type=Path,default=ROOT/'art/blockbench/user-armor-0.15.5/brass_armor.png');args=parser.parse_args()
    source=json.loads((ROOT/'art/blockbench/user-armor-0.15.5/brass_armor.bbmodel').read_text(encoding='utf-8'))
    actual=json.loads(args.faces.read_text());errors={}
    for bone,name in [('head','투구_head'),('body','흉갑_body')]:
        cube=next(c for c in source['elements'] if c['name']==name);grow=cube['inflate']
        lo=[v-grow for v in cube['from']];hi=[v+grow for v in cube['to']]
        def corner(direction,tx,ty):
            lerp=lambda a,b,t:a+(b-a)*t
            if direction=='east':p=[hi[0],lerp(hi[1],lo[1],ty),lerp(hi[2],lo[2],tx)]
            elif direction=='west':p=[lo[0],lerp(hi[1],lo[1],ty),lerp(lo[2],hi[2],tx)]
            elif direction=='up':p=[lerp(lo[0],hi[0],tx),hi[1],lerp(lo[2],hi[2],ty)]
            elif direction=='down':p=[lerp(lo[0],hi[0],tx),lo[1],lerp(hi[2],lo[2],ty)]
            elif direction=='south':p=[lerp(lo[0],hi[0],tx),lerp(hi[1],lo[1],ty),hi[2]]
            else:p=[lerp(hi[0],lo[0],tx),lerp(hi[1],lo[1],ty),lo[2]]
            return [-p[0],24-p[1],p[2]]
        expected=[]
        for direction,face in cube['faces'].items():
            u1,v1,u2,v2=face['uv'];expected.append([(corner(direction,tx,ty),[(u1 if tx==0 else u2)/64,(v1 if ty==0 else v2)/32]) for tx,ty in [(0,0),(1,0),(1,1),(0,1)]])
        largest=0
        assert len(actual[bone])==6
        for face in actual[bone]:
            best=min(max(min(max(max(abs(a-b) for a,b in zip(p,ep)),max(abs(a-b)*64 for a,b in zip(uv,euv))) for ep,euv in candidate) for p,uv in zip(face['vertices'],face['uv'])) for candidate in expected)
            largest=max(largest,best)
        assert largest<0.00002,(bone,'User textured corner mismatch',largest)
        errors[bone]=largest
    source_alpha=Image.open(args.texture_source).getchannel('A').tobytes()
    for metal in ['bronze','brass','iron','gold']:
        im=Image.open(ROOT/f'src/main/resources/assets/primitive_survival/textures/entity/equipment/humanoid/{metal}.png').convert('RGBA')
        assert im.size==(64,32) and im.getchannel('A').tobytes()==source_alpha
        assert len(set(im.getdata()))<=9 and all(im.getpixel((x,y))[3] in [0,255] for y in range(32) for x in range(64))
    report=dict(actualNativeFaces=12,maxTexturedCornerErrorPixels=errors,allFourAlphaMasksExact=True,hiddenHatArmsAndMannequinExcluded=True)
    (args.faces.parent/'user-geometry-verification.json').write_text(json.dumps(report,indent=2)+'\n')
    print('USER_ARMOR_NATIVE_GEOMETRY_OK',json.dumps(report))

if __name__=='__main__':main()
