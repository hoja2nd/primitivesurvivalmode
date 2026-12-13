"""Direct integer UV painting. No reference sampling, noise, interpolation or generated imagery."""
from pathlib import Path
import argparse, hashlib, json
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
TARGET = ROOT / 'src/main/resources/assets/primitive_survival/textures/entity/aurochs.png'
FUR = ['#101012','#19191c','#242427','#303033','#3d3c3d','#4b4846']
CREAM = ['#6e6250','#97866a','#b7a381','#d1bd96','#e5d3ae']
HORN = ['#655b4a','#91816a','#b9a587','#d9c4a0','#edddbb']

def paint():
    im = Image.new('RGBA', (128,96), (0,0,0,0)); d = ImageDraw.Draw(im)
    def rect(x,y,w,h,c): d.rectangle((x,y,x+w-1,y+h-1),fill=c)
    def cube(u,v,w,h,z,colors=FUR):
        # Each of the six UV faces has deliberately drawn muscle folds and short coat strokes.
        faces=[(u+z,v,w,z),(u+z+w,v,w,z),(u,v+z,z,h),(u+z,v+z,w,h),(u+z+w,v+z,z,h),(u+2*z+w,v+z,w,h)]
        for side,(x,y,fw,fh) in enumerate(faces):
            rect(x,y,fw,fh,colors[3 if side==0 else 1 if side==1 else 2])
            if fw>2 and fh>2:
                rect(x,y+fh-1,fw,1,colors[0]);rect(x+fw-1,y,1,fh,colors[1])
                # Fixed clusters, laid out along the growth direction. No pseudo-random fill.
                for ax,ay,ln in [(1,1,3),(5,2,2),(2,5,3),(8,4,2),(12,2,4),(15,6,2),(4,9,3),(10,8,3),(1,13,2),(7,16,3)]:
                    if ax+ln<fw and ay<fh-1:
                        rect(x+ax,y+ay,ln,1,colors[3]);
                        if ay+1<fh-1:rect(x+ax+1,y+ay+1,max(1,ln-1),1,colors[1])
        return faces
    cube(0,0,10,10,20)
    # Narrow ochre dorsal stripe follows the long top face, with irregular fur boundaries.
    for y in range(20):
        rect(24,y,2,1,CREAM[2 if y in (2,3,7,8,13,17) else 3])
    for x,y in [(23,1),(26,4),(23,5),(26,9),(23,11),(26,14),(23,18)]:rect(x,y,1,1,CREAM[1])
    cube(64,0,9,5,10)
    rect(78,0,2,10,CREAM[2]);rect(78,1,1,7,CREAM[3])
    cube(64,18,9,9,7);rect(75,18,2,7,CREAM[1]);rect(76,19,1,5,CREAM[2])
    cube(0,34,8,9,9)
    # Heavy brow, warm eye rim and black pupil on both side faces.
    for x in (2,23):
        rect(x,44,3,1,FUR[0]);rect(x,45,2,1,'#71614b');rect(x,45,1,1,'#030405');rect(x,46,2,1,FUR[1])
    rect(12,34,2,8,CREAM[0]);rect(12,42,2,2,FUR[4])
    cube(38,34,9,4,4, ['#121113','#211f20','#393436','#51494a','#66595b','#79696a'])
    rect(43,39,2,1,'#08080a');rect(48,39,2,1,'#08080a');rect(44,41,5,1,'#211f20')
    cube(68,38,4,6,6);rect(75,45,1,4,FUR[0]);rect(77,45,1,3,FUR[3])
    cube(92,38,5,2,3);rect(96,41,3,1,'#6f5650')
    for u in (0,20):
        faces=cube(u,56,3,10,3)
        for x,y,w,h in faces[2:]:
            rect(x,y+7,w,3,'#292727');rect(x,y+9,w,1,'#121213');rect(x,y+7,1,1,'#59524b')
    cube(48,56,1,12,1);cube(56,56,2,4,2)
    cube(0,76,3,3,6,HORN);cube(20,76,2,2,6,HORN);cube(38,76,1,1,4,['#171717','#292827','#403b34','#62584a','#80705a'])
    return im

def main():
    check=argparse.ArgumentParser();check.add_argument('--check',action='store_true');args=check.parse_args();im=paint()
    if args.check:
        assert TARGET.exists() and Image.open(TARGET).convert('RGBA').tobytes()==im.tobytes(), 'Aurochs UV pixels differ from integer source'
        assert set(im.getchannel('A').tobytes())=={0,255}
        raw=im.tobytes();assert len({raw[i:i+4] for i in range(0,len(raw),4)})<=32
        print('AUROCHS_ART_OK 128x96 exact integer UVs, <=32 colors, binary alpha')
        return
    TARGET.parent.mkdir(parents=True,exist_ok=True);im.save(TARGET)
    out=ROOT/'art/pixels/aurochs-0.12.0';out.mkdir(parents=True,exist_ok=True)
    im.resize((768,576),Image.Resampling.NEAREST).save(out/'uv-nearest.png')
    (out/'manifest.json').write_text(json.dumps({'source':'scripts/Generate-Aurochs.py','size':[128,96],'method':'original integer rectangles, fixed coat clusters and face-specific UV painting','reference':'art/references/aurochs-0.12.0.png','texture_sha256':hashlib.sha256(TARGET.read_bytes()).hexdigest()},indent=2)+'\n')

if __name__=='__main__':main()
