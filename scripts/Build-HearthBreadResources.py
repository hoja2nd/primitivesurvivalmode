"""Bind the native bread item to directly authored32px hearth bread without changing food data."""
from pathlib import Path
import json,sys
ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources';CHECK='--check' in sys.argv
def write(path,data):
    if CHECK:assert json.loads(path.read_text(encoding='utf8'))==data,path
    else:path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,indent=2)+'\n',encoding='utf8',newline='\n')
write(RES/'assets/minecraft/items/bread.json',{'model':{'type':'minecraft:model','model':'primitive_survival:item/hearth_bread'}})
write(RES/'assets/primitive_survival/models/item/hearth_bread.json',{'parent':'minecraft:item/generated','textures':{'layer0':'primitive_survival:item/hearth_bread'}})
if not CHECK:
    from PIL import Image,ImageDraw
    texture=RES/'assets/primitive_survival/textures/item/hearth_bread.png'
    if texture.exists():
        with Image.open(texture) as native:
            preview=Image.new('RGBA',(256,236),'#30343a');preview.alpha_composite(native.convert('RGBA').resize((192,192),Image.Resampling.NEAREST),(32,10))
        ImageDraw.Draw(preview).text((84,216),'Hearth bread',fill='white')
        target=ROOT/'art/previews/hearth-bread2852.png';target.parent.mkdir(parents=True,exist_ok=True);preview.save(target)
print('HEARTH_BREAD_OK native bread ID/model binding; data/stats/recipes unchanged')
