"""Exact existing-item alpha for slot hints, and the rectangular forearm shield model."""
from pathlib import Path
import json,hashlib,argparse,math
from PIL import Image
from equipment_visual_models import shield_model

ROOT=Path(__file__).resolve().parents[1];ASSETS=ROOT/'src/main/resources/assets/primitive_survival'
SOURCES={'bottle':'glass_bottle','pot':'fired_pot','bellows':'bellows'}

def verify_shield_forearm_transform(model):
    assert model==shield_model(),'Native hand attachment with approved first-person offsets'
    for hand in ['righthand','lefthand']:
        assert model['display']['thirdperson_'+hand]=={'rotation':[-90,-90,0],'translation':[3.5,-2,4],'scale':[1,1,1]}

def hints():
    manifest={}
    for name,item in SOURCES.items():
        source=ASSETS/f'textures/item/{item}.png';im=Image.open(source).convert('RGBA');assert im.size==(32,32)
        out=Image.new('RGBA',(32,32));alpha=im.getchannel('A')
        for y in range(32):
            for x in range(32):
                if not alpha.getpixel((x,y)):continue
                edge=any(not(0<=a<32 and 0<=b<32) or not alpha.getpixel((a,b)) for a,b in [(x-1,y),(x+1,y),(x,y-1),(x,y+1)])
                top=y==0 or not alpha.getpixel((x,y-1))
                out.putpixel((x,y),(185,185,185,255) if top else (85,85,85,255) if edge else (108,108,108,255))
        manifest[name]={'source':source.relative_to(ROOT).as_posix(),'sourceAlphaSHA256':hashlib.sha256(alpha.tobytes()).hexdigest(),'size':[32,32]}
        yield name,out,manifest
def main():
    parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');args=parser.parse_args();manifest={}
    for name,im,manifest in hints():
        path=ASSETS/f'textures/gui/sprites/slot_hints/{name}.png'
        if args.check:
            actual=Image.open(path).convert('RGBA');assert actual.tobytes()==im.tobytes(),name
        else:path.parent.mkdir(parents=True,exist_ok=True);im.save(path)
    path=ROOT/'art/pixels/equipment-0.15.2/slot-hints.json';model=ASSETS/'models/item/primitive_shield_in_hand.json'
    if args.check:
        assert json.loads(path.read_text())==manifest
        assert json.loads(model.read_text())==shield_model()
        verify_shield_forearm_transform(json.loads(model.read_text()))
        for lang,expected in [('ko_kr','술 증류기'),('en_us','Liquor Still')]:
            data=json.loads((ASSETS/f'lang/{lang}.json').read_text(encoding='utf-8'));assert data['block.primitive_survival.copper_still']==expected
        assert json.loads((ASSETS/'lang/ko_kr.json').read_text(encoding='utf-8'))['item.minecraft.quartz']=='석영'
    else:
        path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(manifest,indent=2)+'\n');model.write_text(json.dumps(shield_model(),indent=2)+'\n')
    blocking=ASSETS/'models/item/primitive_shield_blocking_in_hand.json'
    definition=ASSETS/'items/primitive_shield.json'
    value=json.loads(definition.read_text())
    value['model']['fallback']={'type':'minecraft:condition','property':'minecraft:using_item','on_true':{'type':'minecraft:model','model':'primitive_survival:item/primitive_shield_blocking_in_hand'},'on_false':{'type':'minecraft:model','model':'primitive_survival:item/primitive_shield_in_hand'}}
    if args.check:
        assert json.loads(blocking.read_text())==shield_model(True)
        assert json.loads(definition.read_text())==value
    else:
        blocking.write_text(json.dumps(shield_model(True),indent=2)+'\n')
        definition.write_text(json.dumps(value,indent=2)+'\n')
    print('EQUIPMENT_VISUALS_OK exact32px item-alpha slot hints=3 rectangular nailed-wood model=1 names=2')
if __name__=='__main__':main()
