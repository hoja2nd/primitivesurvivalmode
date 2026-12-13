"""Reproducible 0.7.6 data migration: retire wedges and add extensible gold panning."""
import json
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
DATA=RES/'data/primitive_survival'
ASSETS=RES/'assets/primitive_survival'

def write(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')

for path in (DATA/'hand_recipes').glob('*.json'):
    row=json.loads(path.read_text(encoding='utf-8-sig'))
    if path.stem=='wooden_wedge':
        path.unlink()
        continue
    tools=row.get('tools',[])
    revised=[option for option in tools if 'wedge' not in option]
    if tools!=revised:
        assert revised, path
        row['tools']=revised
        write(path,row)

for path in (DATA/'tags/item').rglob('*.json'):
    row=json.loads(path.read_text(encoding='utf-8-sig'))
    values=row.get('values',[])
    revised=[value for value in values if value!='primitive_survival:wooden_wedge']
    if values!=revised:
        row['values']=revised
        write(path,row)

path=DATA/'hand_recipes/iron_sand.json'
row=json.loads(path.read_text(encoding='utf-8-sig'))
row['byproducts']=[dict(item='primitive_survival:placer_gold',count=1,chance=.02),dict(item='minecraft:gold_nugget',count=1,chance=.005)]
write(path,row)
write(DATA/'recipe/placer_gold_smelting.json',dict(type='minecraft:smelting',ingredient='primitive_survival:placer_gold',result=dict(id='minecraft:gold_nugget',count=1),experience=.1,cookingtime=200))
for name in ['placer_gold','gold_nugget']:
    write(ASSETS/f'models/item/{name}.json',dict(parent='minecraft:item/generated',textures=dict(layer0=f'primitive_survival:item/{name}')))
    target=ASSETS if name=='placer_gold' else RES/'assets/minecraft'
    write(target/f'items/{name}.json',dict(model=dict(type='minecraft:model',model=f'primitive_survival:item/{name}')))
    # Native compiler checks filename coverage before writing the pixel outputs.
    png=ASSETS/f'textures/item/{name}.png'
    if not png.exists():png.touch()

write(ASSETS/'models/item/wooden_wedge.json',dict(parent='primitive_survival:item/kindling'))
for language,label in [('ko_kr','사금'),('en_us','Placer Gold')]:
    path=ASSETS/f'lang/{language}.json';row=json.loads(path.read_text(encoding='utf-8-sig'))
    row['item.primitive_survival.placer_gold']=label
    row['item.primitive_survival.wooden_wedge']='불쏘시개 (구형 쐐기)' if language=='ko_kr' else 'Kindling (Retired Wedge)'
    write(path,row)

archive=ROOT/'art/archive/pixel-0.7.5'
assert (archive/'item/wooden_wedge.png').is_file(), 'Back up previous art before retirement'
for path in [ASSETS/'textures/item/wooden_wedge.png',ROOT/'art/source/wooden_wedge.png']:
    path.unlink(missing_ok=True)
