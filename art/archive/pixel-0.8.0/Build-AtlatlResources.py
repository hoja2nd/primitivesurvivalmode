"""Reproducible item models, held-only tool reversal, recipes and localized atlatl names."""
from pathlib import Path
from zipfile import ZipFile
import json

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets'
def write(path,data):
    path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
def model(name):return {'type':'minecraft:model','model':'primitive_survival:item/'+name}
KINDS={'wooden':('minecraft:wooden_spear','나무 창','Wooden Spear'),
       'fire_hardened':('primitive_survival:fire_hardened_spear','끝을 태운 나무 창','Fire-hardened Wooden Spear'),
       'stone':('primitive_survival:stone_spear','돌 창','Stone Spear'),
       'obsidian':('primitive_survival:obsidian_spear','흑요석 창','Obsidian Spear'),
       'copper':('minecraft:copper_spear','구리 창','Copper Spear'),
       'iron':('minecraft:iron_spear','철 창','Iron Spear'),
       'golden':('minecraft:golden_spear','금 창','Golden Spear'),
       'diamond':('minecraft:diamond_spear','다이아몬드 창','Diamond Spear'),
       'netherite':('minecraft:netherite_spear','네더라이트 창','Netherite Spear')}
for name in ['atlatl']+[kind+suffix for kind in KINDS for suffix in ['_javelin','_dart']]:
    write(ASSETS/'primitive_survival/models/item'/f'{name}.json',{'parent':'minecraft:item/handheld','textures':{'layer0':'primitive_survival:item/'+name}})
    definition=model(name)
    if name.endswith('_javelin'):
        definition={'type':'minecraft:condition','property':'minecraft:has_component','component':'minecraft:charged_projectiles','on_true':definition,'on_false':model('atlatl')}
    write(ASSETS/'primitive_survival/items'/f'{name}.json',{'model':definition})

cache=Path.home()/'.gradle/caches/fabric-loom/26.3/minecraft-merged.jar'
with ZipFile(cache) as jar:
    handheld=json.loads(jar.read('assets/minecraft/models/item/handheld.json'))
    display={k:v for k,v in handheld['display'].items() if k.startswith(('firstperson_','thirdperson_'))}
    for key,value in display.items():
        value['rotation'][2]=(value['rotation'][2]+180)%360
        if key.startswith('firstperson_'):value['translation'][1]+=8  # Keep downward blades inside the first-person viewport.
    write(ASSETS/'primitive_survival/models/item/handheld_edge_down.json',{'parent':'minecraft:item/handheld','display':display})
    for path in jar.namelist():
        if path.startswith('assets/minecraft/models/item/') and path.endswith(('_axe.json','_sword.json')):
            data=json.loads(jar.read(path));data['parent']='primitive_survival:item/handheld_edge_down';write(ROOT/'src/main/resources'/path,data)
for name in ['stone_axe','obsidian_axe','iron_axe','stone_knife','obsidian_knife','iron_knife']:
    path=ASSETS/'primitive_survival/models/item'/f'{name}.json'
    data=json.loads(path.read_text());data['parent']='primitive_survival:item/handheld_edge_down';write(path,data)

recipes=ROOT/'src/main/resources/data/primitive_survival/hand_recipes'
write(recipes/'atlatl.json',{'station':'hand','category':'tools','tools':[{'knife':1}],
    'materials':[{'item':'primitive_survival:thick_branch','count':1}],
    'result':{'item':'primitive_survival:atlatl','count':1},'layouts':[[{'slot':4,'ingredient':0,'count':1}]]})
for kind,(spear,ko,en) in KINDS.items():
    write(recipes/f'{kind}_javelin.json',{'station':'hand','category':'tools','tools':[{}],
        'materials':[{'item':'primitive_survival:atlatl','count':1},{'item':'primitive_survival:rope','count':1},
                     {'item':'primitive_survival:resin','count':1},{'item':'minecraft:feather','count':4},{'item':spear,'count':1}],
        'result':{'item':f'primitive_survival:{kind}_javelin','count':1},
        'layouts':[[{'slot':6,'ingredient':0,'count':1},{'slot':4,'ingredient':1,'count':1},{'slot':8,'ingredient':2,'count':1},
                    *[{'slot':slot,'ingredient':3,'count':1} for slot in [0,1,3,5]],{'slot':2,'ingredient':4,'count':1}]]})
for language in ['ko_kr','en_us']:
    path=ASSETS/'primitive_survival/lang'/f'{language}.json';data=json.loads(path.read_text(encoding='utf-8'))
    data['item.primitive_survival.atlatl']='아틀라틀' if language=='ko_kr' else 'Atlatl'
    data['entity.primitive_survival.javelin']='투창' if language=='ko_kr' else 'Javelin'
    for kind,(spear,ko,en) in KINDS.items():data[f'item.primitive_survival.{kind}_javelin']=f'투창 ({ko})' if language=='ko_kr' else f'Javelin ({en})'
    write(path,data)
print('ATLATL_RESOURCES_OK: nine named spear recipes, native charged/empty models and held-only blade reversal')
