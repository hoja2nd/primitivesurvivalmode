"""Direct integer 64x64 entity UV layers and append-only character preset catalog."""
from pathlib import Path
import argparse,hashlib,json
from PIL import Image,ImageDraw

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'src/main/resources/assets/primitive_survival/textures/appearance'
DATA=ROOT/'src/main/resources/data/primitive_survival/appearance/presets.json'
ART=ROOT/'art/pixels/appearance-0.16.1'
TONES=[(v,v,v,255) for v in (48,96,160,224)]
FIELDS={
 'skin': [('pale','밝은 살구','Pale peach',['#a8705a','#c18b70','#dfa991','#efd0ac']),('light','살구','Peach',['#926046','#b48060','#d59b79','#e5ba93']),('warm','황갈색','Warm tan',['#774e34','#9c6d45','#be8a59','#d5ab7a']),('olive','올리브색','Olive',['#65543b','#8b7850','#ae986a','#cab88c']),('brown','갈색','Brown',['#54392d','#79533d','#9f7152','#bf926d']),('deep','짙은 갈색','Deep brown',['#352924','#513a30','#71513c','#967456'])],
 'eyes': [('brown','갈색','Brown',['#261b12','#4b3320','#75502a','#a97d43']),('dark_brown','짙은 갈색','Dark brown',['#171510','#2a2319','#4d3b24','#7c5e39']),('hazel','녹갈색','Hazel',['#20241a','#464c28','#79804a','#a9ab6a']),('green','녹색','Green',['#172720','#305344','#59816a','#8fab83']),('blue','파란색','Blue',['#17252e','#315365','#608da1','#a0bec3']),('gray','회색','Gray',['#242729','#4b5657','#859393','#bbc6be']),('amber','호박색','Amber',['#2c2213','#705122','#b18b3e','#d6b867']),('black','검정','Black',['#121313','#222624','#3c4540','#697269'])],
 'hair': [('black','검정','Black',['#141719','#252c2c','#3a4442','#58615a']),('brown','갈색','Brown',['#2c211a','#493426','#705238','#92714d']),('dark_brown','짙은 갈색','Dark brown',['#201b17','#34281e','#523c29','#785a3d']),('auburn','적갈색','Auburn',['#35211b','#5d3625','#8b5235','#af8050']),('red','붉은색','Red',['#4d2a1d','#82452c','#b17342','#ce9f65']),('blond','금발','Blond',['#695132','#977b48','#c3a469','#e4c88b']),('gray','회색','Gray',['#3f4140','#686d65','#93998c','#c2c6b2']),('white','백발','White',['#77796d','#a1a58f','#cdd0b6','#e9e7cf'])],
 'hairstyle':[('bald','민머리','Bald'),('short','짧은 머리','Cropped'),('shaggy','헝클어진 머리','Shaggy'),('long','긴 머리','Long'),('tied','묶은 머리','Tied')],
 'beard':[('none','없음','None'),('stubble','짧은 턱수염','Stubble'),('moustache','콧수염','Moustache'),('short','짧은 수염','Short beard'),('full','풍성한 수염','Full beard')],
 'body_hair':[('none','없음','None'),('light','적음','Light'),('dense','많음','Dense')],
 'eye_shape':[('square','사각 눈','Square'),('soft','둥근 눈','Soft'),('narrow','가는 눈','Narrow')]
}
# Keep the original six numeric IDs and palettes byte-for-byte: saved characters
# retain their complexion. New undertones and depths are append-only choices.
FIELDS['skin'] += [
 ('ivory','상아색','Ivory',['#b18c78','#cba996','#e3c5b1','#f1ddc8']),
 ('fair_rose','밝은 분홍빛','Fair rose',['#af7b70','#cc9a8d','#e3b5a7','#f1d0c0']),
 ('fair_beige','밝은 베이지','Fair beige',['#ab8064','#c79e7f','#dfba97','#eed3b0']),
 ('neutral_beige','중간 베이지','Neutral beige',['#946b52','#b18a6d','#cca88a','#e3c4a4']),
 ('rose_beige','분홍빛 베이지','Rose beige',['#986a5a','#b88a77','#d1a48e','#e4bfa6']),
 ('golden_tan','황금빛 갈색','Golden tan',['#855c39','#a77b4c','#c49861','#dab684']),
 ('copper_tan','붉은빛 갈색','Copper tan',['#794b37','#9b674a','#b98663','#d4a583']),
 ('olive_brown','올리브빛 갈색','Olive brown',['#66513b','#896e4d','#a88c64','#c2aa83']),
 ('neutral_brown','차분한 갈색','Neutral brown',['#574338','#765b49','#98775e','#b79a7d']),
 ('rich_umber','진한 적갈색','Rich umber',['#4f3027','#714a38','#94674d','#b7896a']),
 ('deep_brown','깊은 갈색','Deep brown',['#35251f','#50382c','#72503d','#936d55']),
 ('deep_neutral','매우 짙은 갈색','Deep neutral',['#29211e','#3e3029','#594337','#795d4c'])
]
def blank():return Image.new('RGBA',(64,64))
def rect(im,box,tone):ImageDraw.Draw(im).rectangle(box,fill=TONES[tone])
def dot(im,x,y,tone):im.putpixel((x,y),TONES[tone])
def faces(im,x,y,w,h,d):
    rect(im,(x+d,y,x+d+w-1,y+d-1),3);rect(im,(x+d+w,y,x+d+w*2-1,y+d-1),0)
    for offset,width,tone in [(0,d,1),(d,w,2),(d+w,d,1),(2*d+w,w,1)]:
        rect(im,(x+offset,y+d,x+offset+width-1,y+d+h-1),tone)
        for py in range(y+d+2,y+d+h-1):
            if width>3:dot(im,x+offset,py,max(0,tone-1));dot(im,x+offset+width-1,py,max(0,tone-1))
        if width>3:rect(im,(x+offset+1,y+d+1,x+offset+width-2,y+d+1),min(3,tone+1))
def build():
    images={};skin=blank();faces(skin,0,0,8,8,8);faces(skin,16,16,8,12,4)
    for x,y in [(40,16),(0,16),(32,48),(16,48)]:faces(skin,x,y,4,12,4)
    for x,y,tone in [(11,12,3),(12,12,2),(11,13,1),(12,13,1),(11,14,0),(12,14,0),(9,13,2),(14,13,1)]:dot(skin,x,y,tone)
    images['skin']=skin
    cloth=blank();draw=ImageDraw.Draw(cloth);colors=['#35281d','#57412c','#7e5e3e','#a58053','#c4a774']
    # Fixed sleeveless hide tunic, open V neck, stitched belt and short hide trousers.
    for x,w in [(16,4),(20,8),(28,4),(32,8)]:draw.rectangle((x,20,x+w-1,31),fill=colors[2]);draw.line((x,20,x,31),fill=colors[1])
    for dy,row in enumerate(['##....##','###..###','########']):
        for dx,c in enumerate(row):
            if c=='.':cloth.putpixel((20+dx,20+dy),(0,0,0,0))
    draw.line((21,23,21,28),fill=colors[3]);draw.line((26,24,26,29),fill=colors[1]);draw.line((33,22,38,27),fill=colors[1])
    for x in [17,21,29,33,37]:draw.point((x,30),fill=colors[4])
    draw.rectangle((16,29,39,30),fill=colors[0]);draw.line((16,29,39,29),fill=colors[3]);draw.rectangle((23,29,24,30),fill=colors[4])
    for x,y in [(0,20),(16,52)]:
        draw.rectangle((x,y,x+15,y+3),fill=colors[2]);draw.line((x,y+3,x+15,y+3),fill=colors[1])
        for side in range(4):draw.line((x+side*4,y+10,x+side*4+3,y+10),fill=colors[1]);draw.line((x+side*4,y+11,x+side*4+3,y+11),fill=colors[2])
    for x in [20,21,26,27]:draw.rectangle((x,16,x,19),fill=colors[2])
    images['clothing']=cloth
    for shape in ['square','soft','narrow']:
        im=blank()
        # Vanilla Steve's eyes: face-local (1,4),(2,4),(5,4),(6,4),
        # atlas y=12. Shape changes eyelids/iris shade, never eye position.
        for x,outer in [(9,True),(10,False),(13,False),(14,True)]:
            im.putpixel((x,12),(255,255,255,255) if outer else TONES[{'square':1,'soft':2,'narrow':0}[shape]])
            # 32/192 are skin shadow/highlight tokens, not additional eye texels.
            if shape!='square':
                value=192 if shape=='soft' and outer else 32
                im.putpixel((x,11),(value,value,value,255))
        images['eyes_'+shape]=im
    for style in ['bald','short','shaggy','long','tied']:
        im=blank()
        for x in [9,10,13,14]:dot(im,x,10,0)
        if style!='bald':
            rect(im,(8,0,15,7),2);rect(im,(9,1,13,3),3)
            for x in [0,8,16,24]:rect(im,(x,8,x+7,9),1)
            for x in [0,16,24]:rect(im,(x,10,x+7,11),2)
            for x,y in [(9,8),(12,8),(14,9),(2,9),(19,10),(27,10)]:dot(im,x,y,3)
        if style in ['shaggy','long','tied']:
            rect(im,(40,0,47,7),2);rect(im,(41,1,44,4),3)
            for x in [32,40,48,56]:rect(im,(x,8,x+7,9),1)
            for x in [33,36,49,52,57,60]:rect(im,(x,9,x+1,11),2)
            for x,y in [(40,10),(43,10),(47,10),(56,12),(61,12)]:dot(im,x,y,2)
        if style=='long':
            for x in [0,16,24,32,48,56]:rect(im,(x,10,x+7,15),1);rect(im,(x+1,10,x+2,14),2);rect(im,(x+5,11,x+5,15),0)
            for x in [8,15]:rect(im,(x,10,x,14),1)
        if style=='tied':rect(im,(24,10,31,15),1);rect(im,(58,11,61,14),0);rect(im,(59,11,60,13),2)
        images['hair_'+style]=im
    for beard in ['none','stubble','moustache','short','full']:
        im=blank()
        if beard in ['stubble','short','full']:
            for x in [9,10,11,12,13,14]:dot(im,x,15,1)
            for x,y in [(9,14),(14,14),(10,15),(13,15)]:dot(im,x,y,2)
        if beard in ['moustache','short','full']:
            for x in [10,11,12,13]:dot(im,x,13,1 if x in [10,13] else 0)
        if beard in ['short','full']:
            for x in [10,11,12,13]:dot(im,x,14,2)
            for x in [1,2,3,4,5,6,17,18,19,20,21,22]:dot(im,x,15,1)
        if beard=='full':
            # A skin row separates the outer eye corners from the cheek beard.
            for x in [9,14]:rect(im,(x,14,x,15),1)
            rect(im,(16,0,23,7),1);rect(im,(18,1,21,5),2)
        images['beard_'+beard]=im
    for amount in ['none','light','dense']:
        im=blank()
        if amount!='none':
            for x,y in [(23,20),(24,21),(45,25),(46,27),(37,57),(38,59),(5,26),(21,58)]:dot(im,x,y,1)
        if amount=='dense':
            for x,y in [(24,20),(23,21),(22,20),(25,20),(44,24),(45,27),(46,26),(37,56),(38,58),(36,59),(4,25),(6,27),(20,57),(22,59)]:dot(im,x,y,0)
        images['body_hair_'+amount]=im
    return images
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');check=parser.parse_args().check
    catalog={field:[dict(id=v[0],**({'palette':v[3]} if len(v)>3 else {})) for v in variants] for field,variants in FIELDS.items()}
    if check:assert json.loads(DATA.read_text())==catalog
    else:DATA.parent.mkdir(parents=True,exist_ok=True);DATA.write_text(json.dumps(catalog,indent=2)+'\n')
    for lang,index in [('ko_kr',1),('en_us',2)]:
        path=ROOT/f'src/main/resources/assets/primitive_survival/lang/{lang}.json';values=json.loads(path.read_text(encoding='utf-8'))
        for entry in FIELDS['skin'][6:]:values['primitive.appearance.option.skin.'+entry[0]]=entry[index]
        if check:assert json.loads(path.read_text(encoding='utf-8'))==values
        else:path.write_text(json.dumps(values,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    manifest={};images=build()
    eye_points={(9,12),(10,12),(13,12),(14,12)}
    for name,im in images.items():
        if name.startswith('beard_'):assert all(im.getpixel(p)[3]==0 for p in eye_points),name
        if name.startswith('eyes_'):
            assert {(x,y) for y in range(64) for x in range(64) if im.getpixel((x,y))[3] and im.getpixel((x,y))[0] not in (32,192)}==eye_points,name
    for name,im in images.items():
        assert im.size==(64,64) and all(p[3] in (0,255) for p in im.getdata())
        assert len(set(im.getdata()))<=6
        path=OUT/(name+'.png')
        if check:assert Image.open(path).convert('RGBA').tobytes()==im.tobytes(),name
        else:OUT.mkdir(parents=True,exist_ok=True);im.save(path)
        symbols={pixel:hex(i)[2:] for i,pixel in enumerate(sorted(set(im.getdata())))}
        manifest[name]=dict(sha256=hashlib.sha256(path.read_bytes()).hexdigest(),pixels=[''.join('.' if im.getpixel((x,y))[3]==0 else symbols[im.getpixel((x,y))] for x in range(64)) for y in range(64)])
    if check:assert json.loads((ART/'layers.json').read_text())==manifest
    else:ART.mkdir(parents=True,exist_ok=True);(ART/'layers.json').write_text(json.dumps(manifest,indent=2)+'\n')
    print('APPEARANCE_ART_OK',len(images),'direct 64x64 integer UV layers; binary alpha; reproducible full grids and palettes')
if __name__=='__main__':main()
