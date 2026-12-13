"""Apply the user's grey wolf PNG and copy only iris/pupil pixels to the other coats."""
from pathlib import Path
from PIL import Image,ImageDraw
import argparse,base64,hashlib,io,json

ROOT=Path(__file__).resolve().parents[1]
SOURCE=ROOT/'art/blockbench/user-wolf-0.13.3'
BASE=ROOT/'art/archive/wolf-0.13.2'
OUT=ROOT/'art/pixels/wolf-0.13.3'
TARGET=ROOT/'src/main/resources/assets/minecraft/textures/entity/wolf'
VARIANTS=['pale','ashen','black','chestnut','rusty','snowy','spotted','striped','woods']
EYES=[(4,6),(5,6),(8,6),(9,6)]
BABY_EYES=[(6,19),(9,19)]

def sha(raw):return hashlib.sha256(raw).hexdigest()
def close(a,b):
    if isinstance(a,list) and isinstance(b,list):return len(a)==len(b) and all(close(x,y) for x,y in zip(a,b))
    if isinstance(a,(int,float)) and isinstance(b,(int,float)):return abs(a-b)<1e-4
    return a==b

def check_model():
    old=json.loads((ROOT/'art/blockbench/wolf-26.3/wolf.bbmodel').read_text(encoding='utf-8'))
    new=json.loads((SOURCE/'wolf.bbmodel').read_text(encoding='utf-8'))
    assert base64.b64decode(new['textures'][0]['source'].split(',',1)[1])==(SOURCE/'wolf-pale.png').read_bytes()
    before={e['uuid']:e for e in old['elements']};after={e['uuid']:e for e in new['elements']}
    assert before.keys()==after.keys()
    for key,a in before.items():
        b=after[key]
        for field,default in [('from',[]),('to',[]),('origin',[]),('rotation',[0,0,0]),('stretch',[1,1,1]),('inflate',0),('mirror_uv',False),('uv_offset',[0,0])]:
            assert close(a.get(field,default),b.get(field,default)),('User changed model geometry; import it before artwork',a['name'],field)
        assert all(close(a['faces'][f]['uv'],b['faces'][f]['uv']) for f in a['faces'])
    def graph(model):
        groups={g['uuid']:g for g in model.get('groups',[])};result={}
        def visit(nodes,parent=None):
            for n in nodes:
                if isinstance(n,str):result[n]=[parent];continue
                g=groups.get(n['uuid'],n);result[n['uuid']]=[parent,g['name'],g['origin'],g.get('rotation',[0,0,0]),g.get('visibility',True)];visit(n['children'],n['uuid'])
        visit(model['outliner']);return result
    old_graph,new_graph=graph(old),graph(new)
    assert old_graph.keys()==new_graph.keys() and all(close(v,new_graph[k]) for k,v in old_graph.items()),'Rig changed'

def main():
    p=argparse.ArgumentParser();p.add_argument('--check',action='store_true');args=p.parse_args();check_model()
    user_raw=(SOURCE/'wolf-pale.png').read_bytes();user=Image.open(io.BytesIO(user_raw)).convert('RGBA')
    assert user.size==(64,32) and set(user.getchannel('A').tobytes())=={0,255}
    frozen=json.loads((BASE/'manifest.json').read_text());manifest={'sourceSHA256':sha(user_raw),'modelSHA256':sha((SOURCE/'wolf.bbmodel').read_bytes()),'adultEyePixels':EYES,'babyEyePixels':BABY_EYES,'textures':{}}
    targets=[]
    for variant in VARIANTS:
        for baby in [False,True]:
            name='wolf'+('' if variant=='pale' else '_'+variant)+'_angry'+('_baby' if baby else '')+'.png'
            before_raw=(BASE/name).read_bytes();assert sha(before_raw)==frozen['textures'][name]
            before=Image.open(io.BytesIO(before_raw)).convert('RGBA');im=before.copy();mask=BABY_EYES if baby else EYES
            if variant=='pale' and not baby:
                im=user.copy();raw=user_raw
            else:
                for x,y in mask:im.putpixel((x,y),user.getpixel((4,6)) if baby else user.getpixel((x,y)))
                buffer=io.BytesIO();im.save(buffer,format='PNG');raw=buffer.getvalue()
            assert im.getchannel('A').tobytes()==before.getchannel('A').tobytes(),'UV alpha changed'
            changed=[(x,y) for y in range(im.height) for x in range(im.width) if im.getpixel((x,y))!=before.getpixel((x,y))]
            if variant!='pale' or baby:assert set(changed)==set(mask),(name,'Changed outside eyes',changed)
            manifest['textures'][name]={'variant':variant,'baby':baby,'size':list(im.size),'sha256':sha(raw),'baselineSHA256':sha(before_raw),'changedPixels':changed,'eyeColors':[[x,y,*im.getpixel((x,y))] for x,y in mask]}
            target=TARGET/name
            if args.check:assert target.read_bytes()==raw,'Wolf texture differs from original user art/masked coat source: '+name
            else:TARGET.mkdir(parents=True,exist_ok=True);target.write_bytes(raw)
            if not baby:targets.append((variant,before,im))
    if args.check:assert json.loads((OUT/'manifest.json').read_text())==json.loads(json.dumps(manifest))
    else:
        OUT.mkdir(parents=True,exist_ok=True);(OUT/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
        sheet=Image.new('RGB',(1152,9*220),'#30383b');d=ImageDraw.Draw(sheet)
        for row,(variant,before,im) in enumerate(targets):
            for col,img in enumerate([before,im]):
                # Inspection enlargement only; runtime pixels stay at native 64x32 / 32x32.
                large=img.crop((0,0,20,10)).resize((400,200),Image.Resampling.NEAREST)
                sheet.paste(large,(col*576,row*220+18),large);d.text((col*576,row*220),variant+(' original' if col==0 else ' user eyes'),fill='white')
        sheet.save(OUT/'coat-preservation-preview.png')
    print('WOLF_USER_ART_OK grey PNG byte-identical; 8 other adult coats change exactly 4 eye pixels; 9 baby coats change only 2 iris pixels')

if __name__=='__main__':main()
