"""Nine exact existing 32px well areas; reuse the existing white texel without editing any PNG."""
from pathlib import Path
import json,sys
R=Path(__file__).resolve().parents[1]
A=R/'src/main/resources/assets/primitive_survival'
CHECK='--check' in sys.argv
def write(path,value):
 raw=(json.dumps(value,ensure_ascii=False,indent=2)+'\n').encode()
 if CHECK:assert path.read_bytes()==raw,path
 else:path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(raw)
from PIL import Image
assert Image.open(A/'textures/item/paint.png').convert('RGBA').getpixel((6,3))==(255,255,255,255),'Tint must sample the accepted white paint texel already in the item atlas'
models=[dict(type='minecraft:model',model='primitive_survival:item/paint_box')]
for i in range(9):
 x=9+i%3*6;y=6+i//3*6
 element=dict(to=[(x+4)/2,16-y/2,8.51],shade=False,faces={d:dict(uv=[6.25,3.25,6.75,3.75],texture='#paint',tintindex=0) for d in ['north','south']});element['from']=[x/2,16-(y+4)/2,7.49]
 name=f'paint_palette_well_{i}'
 write(A/f'models/item/{name}.json',dict(parent='minecraft:item/generated',gui_light='front',textures=dict(paint='primitive_survival:item/paint',particle='primitive_survival:item/paint_box'),elements=[element]))
 models.append(dict(type='minecraft:condition',property='primitive_survival:palette_well_present',index=i,on_true=dict(type='minecraft:model',model='primitive_survival:item/'+name,tints=[dict(type='primitive_survival:palette_well',index=i)]),on_false=dict(type='minecraft:empty')))
write(A/'items/paint_box.json',dict(model=dict(type='minecraft:composite',models=models)))
legacy=A/'models/item/paint_palette_wells.json'
if CHECK:assert not legacy.exists(),'Obsolete unconditional well overlay must not return'
elif legacy.exists():legacy.unlink()
p=R/'src/main/resources/data/primitive_survival/recipe_book/order.json';policy=json.loads(p.read_text(encoding='utf8'))
group=dict(label='primitive.recipe.paint',recipes=[f'primitive_survival:painting/paint_{i}' for i in range(10)]+['primitive_survival:painting/paint_mix'],cycle_layout=True)
groups=policy['interchangeable_variants'];existing=next((i for i,g in enumerate(groups) if g['label']==group['label']),None)
if existing is None:groups.append(group)
else:groups[existing]=group
write(p,policy)
for lang,label in [('ko_kr','물감'),('en_us','Paint')]:
 p=A/f'lang/{lang}.json';data=json.loads(p.read_text(encoding='utf8'));data['primitive.recipe.paint']=label;write(p,data)
print('PALETTE2857_RESOURCES_OK nineWells=true existingPNGExact=true elevenPaintRecipesOneEntry=true')
