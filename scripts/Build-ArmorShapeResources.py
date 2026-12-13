"""Import the user's visible armor cuboids without resizing, UV changes or mannequin parts."""
from pathlib import Path
import argparse,base64,hashlib,json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
SOURCE=ROOT/'art/blockbench/user-armor-0.15.5/brass_armor.bbmodel'
OUT=ROOT/'art/pixels/armor-0.15.5'
RUNTIME=ROOT/'src/main/resources/assets/primitive_survival/armor_models/greek_upper.json'

def shape():
    data=json.loads(SOURCE.read_text(encoding='utf-8'))
    assert data['resolution']==dict(width=64,height=32)
    result={};contract={}
    for part,bone,base,size,uv in [('투구_head','head',[-4,-8,-4],[8,8,8],[0,0]),('흉갑_body','body',[-4,0,-2],[8,12,4],[16,16])]:
        c=next(c for c in data['elements'] if c['name']==part)
        assert c.get('visibility',True) and c.get('rotation',[0,0,0])==[0,0,0]
        lo=[v-c.get('inflate',0) for v in c['from']];hi=[v+c.get('inflate',0) for v in c['to']]
        target_from=[-hi[0],24-hi[1],lo[2]];target_to=[-lo[0],24-lo[1],hi[2]]
        result[bone]=dict(base_from=base,base_size=size,uv=uv,target_from=[round(x,6) for x in target_from],target_to=[round(x,6) for x in target_to])
        contract[bone]={k:c[k] for k in ['uuid','from','to','inflate','origin','faces']}
    assert {c['name'] for c in data['elements'] if not c.get('locked') and c.get('visibility',True)}=={'투구_head','흉갑_body'}
    return dict(texture_size=[64,32],parts=result),contract

def write(path,value,check):
    if check:assert json.loads(path.read_text(encoding='utf-8'))==value,path
    else:path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');check=parser.parse_args().check
    model,contract=shape();write(RUNTIME,model,check)
    im=Image.open(SOURCE.with_suffix('.png')).convert('RGBA')
    mask=[''.join('#' if im.getpixel((x,y))[3] else '.' for x in range(64)) for y in range(32)]
    write(OUT/'user-shape.json',dict(sourceSHA256=hashlib.sha256(SOURCE.read_bytes()).hexdigest(),parts=contract,alpha=mask),check)
    print('ARMOR_SHAPE_OK exact user helmet and sleeveless cuirass / hidden arms and hat excluded / original 64x32 alpha and UV retained')

if __name__=='__main__':main()
