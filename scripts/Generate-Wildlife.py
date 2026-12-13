"""Original species UV art, painted at final integer coordinates; no sampling, scaling or noise.

Each cuboid face has a named anatomy, directional coat clusters and explicitly placed features.
The only enlargement is the nearest-neighbor inspection sheet, never a game texture.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageColor
import argparse, hashlib, json

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/primitive_survival/textures/entity'
OUT=ROOT/'art/pixels/wildlife-0.13.1'
FUR={
 'deer':['#38291e','#523927','#6d4930','#875c39','#9d7046','#b28a58','#c5a16d','#d7b984'],
 'boar':['#1f1b18','#353029','#4b4238','#625648','#786955','#8c7b64','#a18f77','#b6a48c'],
 'bear':['#2b211b','#453024','#5c402d','#775338','#916a48','#ab845b','#c09d75','#d2b68e'],
 'aurochs':['#101316','#1b2024','#292e32','#373c3f','#484c4c','#5b5e59','#737268','#8b8574'],
 'mouflon':['#30211e','#4e2e25','#6e4130','#8d5537','#a97147','#bd895d','#cfa77b','#dec59b'],
}
PALE=['#8d7858','#b7a07a','#d9c6a0','#eee0bb']
HORN=['#50463a','#80715a','#b3a080','#d8c9a5']
HOOF=['#15181a','#303232','#55564f']
SKIN=['#332b29','#69534b','#a68a72']
EYE=['#080b0c','#9e7548','#d6c49a']
EYE_WHITE='#f4f1e8'
# These are short, deliberately grouped coat marks, not a noise/dither generator.
COAT=[(1,1,2),(5,2,3),(10,1,2),(14,3,2),(2,4,3),(8,5,2),(12,6,3),(4,7,2),
      (1,9,2),(6,10,3),(11,9,2),(16,10,2),(2,13,3),(8,14,2),(14,13,3),(4,17,2),(11,18,2)]
# Fixed small contour strokes, placed AFTER the large muscle/saddle patches. No random fill.
FINE=[(1,1,2),(4,0,1),(7,2,2),(11,1,2),(15,0,1),(18,3,1),
      (0,4,1),(3,3,2),(6,5,1),(9,4,2),(13,5,2),(16,6,1),
      (1,7,2),(5,8,2),(8,7,1),(11,9,2),(15,8,2),(18,9,1),
      (0,11,1),(3,10,2),(7,12,2),(10,11,1),(14,13,2),(17,12,1),
      (1,15,2),(5,14,1),(8,16,2),(12,15,1),(15,17,2),(18,16,1)]

class Face:
    def __init__(self,atlas,name,rect):
        self.a,self.name=atlas,name
        self.x,self.y,self.w,self.h=rect
    def rect(self,x,y,w,h,c):
        x0=max(0,x);y0=max(0,y);x1=min(self.w,x+w);y1=min(self.h,y+h)
        if x0<x1 and y0<y1:self.a.draw.rectangle((self.x+x0,self.y+y0,self.x+x1-1,self.y+y1-1),fill=c)
    def dot(self,x,y,c):self.rect(x,y,1,1,c)
    def poly(self,points,c):
        # A face-local integer raster prevents markings from bleeding onto neighboring UV islands.
        tile=Image.new('RGBA',(self.w,self.h));ImageDraw.Draw(tile).polygon(points,fill=c)
        self.a.im.paste(tile,(self.x,self.y),tile)
    def fur(self,c,side):
        if len(c)==4:c=[c[0],c[0],c[1],c[2],c[2],c[3]]
        self.rect(0,0,self.w,self.h,c[4 if side=='top' else 1 if side=='bottom' else 3])
        if side=='bottom':
            self.rect(1,1,self.w-2,max(1,self.h-2),c[2]);return
        self.rect(0,self.h-1,self.w,1,c[2]);self.rect(self.w-1,1,1,self.h-2,c[2])
        if self.w>=6 and self.h>=5:
            self.poly([(0,0),(self.w-1,0),(self.w-2,2),(self.w//2,3),(1,2)],c[4])
            self.poly([(0,self.h-3),(self.w//3,self.h-2),(self.w//2,self.h-3),(self.w-1,self.h-2),(self.w-1,self.h),(0,self.h)],c[2])
        for x,y,length in COAT:
            if x+length<self.w and y<self.h-1:
                self.rect(x,y,length,1,c[5 if side=='top' else 4])
                if y+1<self.h-1:self.rect(x+1,y+1,max(1,length-1),1,c[2])
                if length==3 and x>1:self.dot(x-1,y,c[3])

class Atlas:
    def __init__(self,species):
        self.species=species;self.c=FUR[species];self.im=Image.new('RGBA',(128,96));self.draw=ImageDraw.Draw(self.im);self.parts={};self.used=set()
    def cube(self,name,u,v,w,h,d,colors=None):
        rects=[(u+d,v,w,d),(u+d+w,v,w,d),(u,v+d,d,h),(u+d,v+d,w,h),(u+d+w,v+d,d,h),(u+2*d+w,v+d,w,h)]
        faces={}
        for side,rect in zip(['top','bottom','right','front','left','back'],rects):
            x,y,fw,fh=rect
            assert x+fw<=128 and y+fh<=96,(name,side,rect)
            pixels={(xx,yy) for xx in range(x,x+fw) for yy in range(y,y+fh)}
            assert not pixels&self.used,('UV overlap',name,side);self.used|=pixels
            f=Face(self,name+'.'+side,rect);f.fur(colors or self.c,side);faces[side]=f
        self.parts[name]=dict(uv=[u,v],size=[w,h,d],faces={k:[f.x,f.y,f.w,f.h] for k,f in faces.items()})
        return faces
    def face(self,part,side):return Face(self,part+'.'+side,self.parts[part]['faces'][side])
    def finish(self):
        palette=[ImageColor.getrgb(c)+(255,) for c in self.c]
        for part,data in self.parts.items():
            if part.startswith(('horn','antler','tusk')):continue
            for side in data['faces']:
                f=self.face(part,side)
                if f.w<3 or f.h<3:continue
                # Follow the opposite growth direction on the two lateral faces.
                for x,y,length in FINE:
                    if x+length>=f.w or y>=f.h-1:continue
                    px=f.w-1-x if side=='left' else x
                    for delta in range(length):
                        xx=px-delta if side=='left' else px+delta
                        pixel=self.im.getpixel((f.x+xx,f.y+y))
                        if pixel in palette:
                            tone=palette.index(pixel);f.dot(xx,y,self.c[min(7,tone+1)])
                    xx=px-1 if side=='left' else px+1
                    if 0<=xx<f.w and y+1<f.h-1:
                        pixel=self.im.getpixel((f.x+xx,f.y+y+1))
                        if pixel in palette:f.dot(xx,y+1,self.c[max(0,palette.index(pixel)-1)])
        self.eye_marks=[]
        # WEST's last UV columns and EAST's first columns touch the nose. The old map reversed them.
        # The aurochs' sweeping horns cover the temple; its cow-like eyes belong on the exposed brow.
        for side in ([] if self.species=='aurochs' else ['right','left']):
            f=self.face('head',side);margin=2 if self.species=='boar' else 0;x=f.w-2-margin if side=='right' else margin;y=1
            eye(f,x,y,x+1 if side=='right' else x);self.eye_marks.append([f.x+x,f.y+y,2,2])
        part='brow' if self.species=='aurochs' else 'head';f=self.face(part,'front');y=0 if part=='brow' or self.species=='boar' else 1
        for x,pupil in [(0,1),(f.w-2,f.w-2)]:
            eye(f,x,y,pupil);self.eye_marks.append([f.x+x,f.y+y,2,2])
        return self

def eye(face,x,y,pupil):
    face.rect(x,y,2,2,EYE_WHITE);face.rect(pupil,y,1,2,EYE[0])

def muzzle(faces,colors=SKIN):
    f=faces['front'];f.rect(0,0,f.w,f.h,colors[1]);f.rect(1,0,f.w-2,1,colors[2]);f.rect(0,f.h-1,f.w,1,colors[0])
    f.rect(1,1,1,1,EYE[0]);f.rect(f.w-2,1,1,1,EYE[0]);f.rect(1,f.h-1,f.w-2,1,colors[0])
    for side in ['right','left']:
        f=faces[side];f.rect(0,f.h-1,f.w,1,colors[0]);f.dot(1,0,colors[2])

def hooves(faces,depth):
    for side in ['right','front','left','back']:
        f=faces[side];f.rect(0,f.h-depth,f.w,depth,HOOF[1]);f.rect(0,f.h-1,f.w,1,HOOF[0]);f.dot(0,f.h-depth,HOOF[2])
        if side in ['front','back']:f.rect(f.w//2,f.h-depth,1,depth,HOOF[0])
    f=faces['bottom'];f.rect(0,0,f.w,f.h,HOOF[0])

def horn(a,name,u,v,w,h,d):
    faces=a.cube(name,u,v,w,h,d,HORN)
    for side in ['right','front','left','back']:
        f=faces[side]
        for y in [1,4,7]:
            if y<f.h:f.rect(0,y,f.w,1,HORN[1]);f.rect(0,y+1,max(1,f.w-1),1,HORN[2])
    return faces

def deer():
    a=Atlas('deer');c=a.c
    b=a.cube('body',0,0,8,8,17)
    for side in ['left','right']:
        f=b[side];f.poly([(0,5),(3,6),(7,5),(12,6),(16,5),(16,8),(0,8)],PALE[1]);f.rect(2,6,5,1,PALE[2]);f.rect(11,6,3,1,PALE[2])
        f.rect(3,2,3,1,c[5]);f.rect(4,3,2,1,c[4]);f.rect(11,3,3,1,c[2]);f.dot(12,2,c[5])
    f=b['back'];f.poly([(1,3),(6,3),(7,5),(6,7),(1,7),(0,5)],PALE[2]);f.rect(2,4,4,2,PALE[3])
    neck=a.cube('neck',64,0,5,9,5)
    neck['front'].poly([(1,0),(3,1),(4,7),(3,9),(1,8),(0,3)],c[1]);neck['front'].rect(2,3,1,5,c[2])
    a.cube('chest',64,24,5,7,4)
    head=a.cube('head',0,32,5,6,8)
    head['front'].rect(1,0,3,1,c[1]);head['front'].rect(2,1,1,3,c[5]);head['top'].rect(1,3,3,3,c[4])
    m=a.cube('muzzle',32,32,4,3,5);muzzle(m,[HOOF[0],c[1],PALE[1]])
    for side in ['right','left']:m[side].rect(0,2,4,1,PALE[2])
    ears=a.cube('ear',56,32,2,6,1);ears['front'].rect(0,0,2,6,c[1]);ears['front'].rect(0,1,1,4,PALE[1]);ears['front'].dot(1,2,PALE[2])
    hooves(a.cube('leg',0,52,3,11,3),2);a.cube('thigh',18,52,4,5,5)
    t=a.cube('tail',40,52,3,3,5)
    for side in ['bottom','front','back']:t[side].rect(0,0,t[side].w,t[side].h,PALE[2])
    # Antler bone has longitudinal grain; the concentric horn rings belong to the wild sheep.
    antler=['#635543','#7b6a51','#938267','#b09e7e','#c3b594','#d5c7a6']
    a.cube('antler_base',0,76,2,5,2,antler);a.cube('antler_beam',12,76,1,6,1,antler);a.cube('antler_tine',20,76,1,4,1,antler)
    return a

def boar():
    a=Atlas('boar');c=a.c;b=a.cube('body',0,0,11,10,17)
    for side in ['left','right']:
        f=b[side];f.poly([(1,2),(5,1),(7,3),(6,6),(3,7),(1,5)],c[4]);f.poly([(11,3),(15,2),(16,5),(14,8),(12,7)],c[2])
        for x,y in [(2,3),(5,4),(10,2),(13,4)]:f.rect(x,y,1,3,c[5]);f.dot(x+1,y+2,c[1])
    s=a.cube('withers',64,0,9,4,10)
    for side in ['top','left','right']:s[side].rect(2,1,2,2,c[6]);s[side].rect(6,2,1,2,c[2])
    a.cube('neck',64,18,9,8,6)
    h=a.cube('head',0,34,7,7,8)
    for side in ['right','left']:
        f=h[side];f.rect(2,4,4,1,c[5]);f.rect(4,5,3,1,c[1]);f.dot(1,3,c[6])
    m=a.cube('snout',36,34,6,4,6);muzzle(m,[c[0],c[3],c[5]]);m['top'].rect(1,1,4,1,c[5]);m['top'].rect(2,3,2,2,c[4])
    e=a.cube('ear',64,38,3,4,1);e['front'].rect(1,1,1,2,SKIN[1]);e['front'].dot(1,0,c[0])
    ridge=a.cube('ridge',80,36,2,2,17)
    for side in ['top','left','right']:
        f=ridge[side];f.rect(0,0,f.w,f.h,c[0])
        for x,y in [(0,1),(1,4),(0,7),(1,11),(0,14)]:f.rect(x,y,1,2,c[5])
    hooves(a.cube('leg',0,58,3,6,4),2)
    horn(a,'tusk',20,58,2,3,2);horn(a,'tusk_tip',32,58,1,3,1)
    a.cube('tail',42,58,1,4,1);a.cube('tail_tuft',50,58,1,3,1,[c[0],c[0],c[1],c[1],c[2],c[3]])
    return a

def bear():
    a=Atlas('bear');c=a.c;b=a.cube('body',0,0,14,11,14)
    for side in ['left','right']:
        f=b[side];f.poly([(0,0),(13,0),(12,3),(9,2),(6,4),(3,3),(0,4)],c[4])
        for x,y in [(1,2),(5,1),(9,2),(11,4),(3,5),(7,5),(1,7),(9,8)]:
            f.rect(x,y,2,1,c[6]);f.dot(x+1,y+1,c[4]);f.dot(x,y+2,c[2])
    s=a.cube('shoulders',64,0,12,10,12)
    for side in ['top','left','right']:
        f=s[side];f.poly([(0,0),(f.w-1,0),(f.w-2,3),(f.w//2,5),(2,3)],c[5])
        for x,y in [(1,1),(4,3),(7,1),(9,4),(2,6),(6,7)]:f.rect(x,y,2,1,c[7]);f.dot(x+1,y+1,c[4])
    hump=a.cube('hump',64,25,10,6,9)
    for side in ['top','left','right']:
        f=hump[side]
        for x,y in [(1,1),(4,2),(7,1)]:f.rect(x,y,2,1,c[6]);f.dot(x,y+1,c[4])
    h=a.cube('head',0,32,7,7,7)
    for side in ['left','right']:
        f=h[side];f.poly([(1,4),(4,3),(6,4),(6,6),(3,6)],c[5]);f.rect(1,1,4,1,c[2])
    m=a.cube('muzzle',32,32,5,3,3, [c[2],c[3],c[4],c[5],c[6],c[7]])
    muzzle(m,[HOOF[0],c[1],c[3]]);m['front'].rect(1,0,3,2,HOOF[0]);m['front'].dot(1,0,HOOF[2])
    e=a.cube('ear',52,32,2,2,1);e['front'].rect(0,0,2,2,c[1]);e['front'].dot(0,1,SKIN[1])
    for name,u,d in [('hind_leg',0,8),('front_leg',28,6)]:
        f=a.cube(name,u,52,4,10,d)
        for side in ['right','front','left','back']:f[side].rect(0,7,f[side].w,3,c[2]);f[side].rect(1,7,1,2,c[4])
    a.cube('neck',64,44,10,9,8);a.cube('tail',104,44,2,2,3)
    p=a.cube('paw',64,68,5,3,6)
    for side in ['front','left','right']:p[side].rect(0,1,p[side].w,2,c[1]);p[side].dot(1,1,c[4])
    a.cube('claw',92,68,1,1,2,[HORN[0],HORN[1],HORN[2],HORN[2],HORN[3],HORN[3]])
    return a

def aurochs():
    a=Atlas('aurochs');c=a.c;b=a.cube('body',0,0,10,10,20)
    f=b['top'];f.rect(4,0,2,20,PALE[1]);f.rect(4,1,1,17,PALE[2])
    for x,y in [(3,1),(6,4),(3,7),(6,11),(3,14),(6,18)]:f.dot(x,y,PALE[0])
    for side in ['right','left']:
        f=b[side];f.poly([(0,1),(4,0),(7,2),(7,6),(5,8),(2,7),(0,4)],c[3]);f.poly([(12,2),(16,1),(19,3),(18,7),(14,8),(12,6)],c[2])
        for x,y in [(2,2),(4,4),(7,2),(12,4),(15,3),(17,5)]:f.rect(x,y,2,1,c[5]);f.dot(x,y+1,c[2])
        f.rect(8,5,3,1,c[1]);f.rect(9,7,2,1,c[3]);f.rect(3,8,4,1,c[0])
    w=a.cube('withers',64,0,9,5,10);w['top'].rect(4,0,1,10,PALE[1]);w['top'].rect(3,1,1,7,PALE[0])
    n=a.cube('neck',64,18,9,9,7);n['top'].rect(4,0,1,7,PALE[0])
    for side in ['left','right']:
        f=n[side];f.rect(1,2,1,5,c[1]);f.rect(3,1,1,6,c[4]);f.rect(5,3,1,5,c[0])
    h=a.cube('head',0,34,8,9,9)
    h['top'].rect(3,1,2,6,c[4]);h['front'].rect(3,0,2,4,c[4]);h['front'].rect(2,4,4,2,c[2])
    for side in ['left','right']:h[side].rect(3,5,4,1,c[1]);h[side].rect(5,6,2,1,c[4])
    m=a.cube('muzzle',38,34,9,4,4);muzzle(m,[c[0],SKIN[0],SKIN[1]])
    for side in ['front','left','right']:
        f=m[side];f.rect(0,0,f.w,1,PALE[0]);f.rect(0,0,1,f.h,PALE[1]);f.rect(f.w-1,0,1,f.h,PALE[0]);f.rect(1,f.h-1,f.w-2,1,PALE[0])
    m['front'].rect(2,1,2,1,EYE[0]);m['front'].rect(6,1,2,1,EYE[0])
    a.cube('dewlap',68,38,4,6,6)
    e=a.cube('ear',92,38,5,2,3);e['front'].rect(1,0,3,1,SKIN[1]);e['front'].rect(1,1,3,1,SKIN[0])
    hooves(a.cube('hind_leg',0,56,3,10,3),3);hooves(a.cube('front_leg',20,56,3,10,3),3)
    a.cube('tail',48,56,1,12,1);a.cube('tuft',56,56,2,4,2)
    horn(a,'horn_base',0,76,3,3,6);horn(a,'horn_sweep',20,76,2,2,6)
    a.cube('horn_tip',38,76,1,1,4,[c[0],c[1],c[2],HORN[0],HORN[1],HORN[1]])
    brow=a.cube('brow',68,56,8,2,2);brow['front'].rect(0,1,8,1,c[0]);brow['top'].rect(1,0,6,1,c[4])
    return a

def mouflon():
    a=Atlas('mouflon');c=a.c;b=a.cube('body',0,0,8,9,14)
    for side in ['left','right']:
        f=b[side];f.poly([(2,2),(4,1),(8,2),(9,4),(8,6),(5,7),(3,6)],PALE[2]);f.poly([(4,2),(7,2),(8,3),(7,5),(4,5)],PALE[3])
        f.poly([(0,7),(3,8),(8,7),(13,8),(13,9),(0,9)],PALE[1]);f.rect(10,1,3,2,c[2]);f.rect(11,4,2,2,c[1])
    b['back'].poly([(1,2),(6,2),(7,4),(6,7),(1,7),(0,4)],PALE[2]);b['back'].rect(2,3,4,3,PALE[3])
    n=a.cube('neck',52,0,5,7,6);n['front'].rect(1,1,3,6,c[1]);n['front'].rect(2,3,1,3,c[2])
    h=a.cube('head',0,28,5,6,7)
    h['front'].rect(1,1,3,5,PALE[1]);h['front'].rect(2,1,1,4,PALE[2]);h['top'].rect(2,2,1,3,c[1])
    m=a.cube('muzzle',28,28,4,3,3,PALE);muzzle(m,[c[0],PALE[1],PALE[3]])
    e=a.cube('ear',48,28,3,2,1);e['front'].rect(1,0,1,2,PALE[0]);e['front'].dot(1,1,PALE[2])
    hooves(a.cube('leg',0,48,2,9,2),3);a.cube('thigh',12,48,4,4,4)
    t=a.cube('tail',32,48,3,3,4,PALE);t['top'].rect(1,0,1,4,c[3]);a.cube('beard',50,48,3,3,3,[c[0],c[0],c[1],c[1],c[2],c[3]])
    horn(a,'horn_base',0,68,3,4,3);horn(a,'horn_middle',16,68,2,4,2);horn(a,'horn_tip',28,68,1,3,1)
    return a

def main():
    p=argparse.ArgumentParser();p.add_argument('--check',action='store_true');args=p.parse_args()
    user_art=(ROOT/'art/blockbench/user-0.13.2').is_dir()
    manifest={}
    for draw in [deer,boar,bear,aurochs,mouflon]:
        a=draw().finish();target=(ROOT/'art/blockbench/wildlife-0.13.1' if user_art else ASSETS)/(a.species+'.png');raw=a.im.tobytes()
        assert set(a.im.getchannel('A').tobytes())=={0,255}
        before=Image.open(ROOT/'art/archive/wildlife-0.13.0'/(a.species+'.png')).convert('RGBA')
        assert a.im.getchannel('A').tobytes()==before.getchannel('A').tobytes(),'Existing UV coverage/silhouette changed'
        colors={raw[i:i+4] for i in range(0,len(raw),4)};assert len(colors)<=40,(a.species,len(colors))
        for x,y,w,h in a.eye_marks:
            assert {a.im.getpixel((xx,yy)) for xx in range(x,x+w) for yy in range(y,y+h)}=={ImageColor.getrgb(EYE_WHITE)+(255,),ImageColor.getrgb(EYE[0])+(255,)},'Visible vanilla white/pupil eye contract'
        if args.check or user_art:assert Image.open(target).convert('RGBA').tobytes()==raw,'UV differs from coordinate source: '+a.species
        else:
            a.im.save(target);OUT.mkdir(parents=True,exist_ok=True)
            a.im.resize((768,576),Image.Resampling.NEAREST).save(OUT/(a.species+'-uv.png'))
            old=ROOT/'art/archive/wildlife-0.13.0'/(a.species+'.png')
            if old.exists():
                prev=Image.open(old).convert('RGBA');sheet=Image.new('RGB',(1568,608),'#363d40')
                sheet.paste(prev.resize((prev.width*6,prev.height*6),Image.Resampling.NEAREST),(0,24),prev.resize((prev.width*6,prev.height*6),Image.Resampling.NEAREST))
                enlarged=a.im.resize((768,576),Image.Resampling.NEAREST);sheet.paste(enlarged,(800,24),enlarged)
                ImageDraw.Draw(sheet).text((8,4),'0.13.0 previous',fill='white');ImageDraw.Draw(sheet).text((808,4),'0.13.1 native-style eyes and coat shading',fill='white');sheet.save(OUT/(a.species+'-before-after.png'))
        manifest[a.species]=dict(size=[128,96],paletteColors=len(colors)-1,parts=a.parts,eyeMarks=a.eye_marks,source='scripts/Generate-Wildlife.py',sha256=hashlib.sha256(target.read_bytes()).hexdigest())
    if not args.check and not user_art:(OUT/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
    else:assert json.loads((OUT/'manifest.json').read_text())==manifest
    print('WILDLIFE_ART_OK 5 original 128x96 atlases, <=40 colors, binary alpha, exact face coordinates, no UV overlaps')
    if user_art:
        from wildlife_user_art import apply
        apply(check=args.check)

if __name__=='__main__':main()
