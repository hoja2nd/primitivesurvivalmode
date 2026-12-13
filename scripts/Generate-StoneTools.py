"""Rebuild the data-driven rock capabilities and flake/weapon recipes. Art is compiled separately."""
import copy,json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
DATA=ROOT/'data/primitive_survival'
ART=ROOT/'assets/primitive_survival'
def write(path,value):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
def tag(name,values):write(DATA/'tags/item'/f'{name}.json',dict(replace=False,values=values))
flakes=['chert','quartzite','hornfels','obsidian']
tag('flakes',[f'primitive_survival:{r}_flake' for r in flakes])
tag('ordinary_flakes',[f'primitive_survival:{r}_flake' for r in flakes if r!='obsidian'])
tag('knappable_pebbles',[f'primitive_survival:{r}_pebble' for r in flakes])
tag('tools/knife',['primitive_survival:stone_knife','primitive_survival:iron_knife','primitive_survival:obsidian_knife'])
tag('tools/axe',['#minecraft:axes','primitive_survival:stone_axe','primitive_survival:obsidian_axe'])
for r in flakes[1:]:
    row=json.loads((DATA/'hand_recipes/chert_flakes.json').read_text())
    row['materials'][0]['item']=f'primitive_survival:{r}_pebble'
    row['result']['item']=f'primitive_survival:{r}_flake'
    write(DATA/'hand_recipes'/f'{r}_flakes.json',row)
for kind in ['knife','axe','spear']:
    path=DATA/'hand_recipes'/f'stone_{kind}.json'
    row=json.loads(path.read_text())
    row['materials'][0].pop('item',None);row['materials'][0]['tag']='primitive_survival:ordinary_flakes'
    if kind=='spear':row['result']['item']='primitive_survival:stone_spear'
    write(path,row)
    obsidian=copy.deepcopy(row);obsidian['materials'][0].pop('tag');obsidian['materials'][0]['item']='primitive_survival:obsidian_flake'
    obsidian['result']['item']=f'primitive_survival:obsidian_{kind}'
    write(DATA/'hand_recipes'/f'obsidian_{kind}.json',obsidian)
