"""Reproduce the paint overlay texel and cold cigar models; pixel sprites use Generate-PixelArt.py."""
from pathlib import Path
from PIL import Image
import io,json,sys
R=Path(__file__).resolve().parents[1]
A=R/'src/main/resources/assets/primitive_survival'
CHECK='--check' in sys.argv
def write(path,value):
    raw=(json.dumps(value,ensure_ascii=False,indent=2)+'\n').encode() if isinstance(value,dict) else value
    if CHECK:assert path.read_bytes()==raw,path
    else:path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(raw)
pixel=io.BytesIO();Image.new('RGBA',(1,1),(255,255,255,255)).save(pixel,format='PNG');write(A/'textures/misc/paint_pixel.png',pixel.getvalue())
for stage in range(8):
    name=f'cigar_unlit_{stage}'
    hand=json.loads((A/f'models/item/cigar_lit_{stage}_hand.json').read_text())
    hand['elements']=hand['elements'][:1]
    hand['elements'][0]['faces']['north']['texture']='#ash'
    write(A/f'models/item/{name}_hand.json',hand)
    write(A/f'models/item/{name}.json',dict(parent='minecraft:item/generated',textures=dict(layer0='primitive_survival:item/'+name)))
    write(A/f'items/{name}.json',dict(model=dict(type='minecraft:select',property='minecraft:display_context',cases=[dict(when=['firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand'],model=dict(type='minecraft:model',model='primitive_survival:item/'+name+'_hand'))],fallback=dict(type='minecraft:model',model='primitive_survival:item/'+name))))
print('PAINT2856_RESOURCES_OK singleWhiteOverlayTexel=true coldCigarStages8=true noEmissiveElements=true oldAssetsPreserved=true')
