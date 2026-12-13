"""Reproducible item models, held-only tool reversal, recipes and localized atlatl names."""
from pathlib import Path
from zipfile import ZipFile
import json,math,copy
from recipe_282_data import patches as recipe282_patches

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets'
def write(path,data):
    if path.exists() and json.loads(path.read_text(encoding='utf-8'))==data:return
    path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
def model(name):return {'type':'minecraft:model','model':'primitive_survival:item/'+name}
KINDS={'wooden':('minecraft:wooden_spear','나무 창','Wooden Spear'),
       'fire_hardened':('primitive_survival:fire_hardened_spear','끝을 태운 나무 창','Fire-hardened Wooden Spear'),
       'stone':('primitive_survival:stone_spear','돌 창','Stone Spear'),
       'obsidian':('primitive_survival:obsidian_spear','흑요석 창','Obsidian Spear'),
       'iron':('minecraft:iron_spear','철 창','Iron Spear'), 'bronze':('primitive_survival:bronze_spear','청동 창','Bronze Spear')}
for name in ['atlatl']+[kind+suffix for kind in KINDS for suffix in ['_javelin','_dart']]:
    parent='primitive_survival:item/atlatl_grip_loaded' if name.endswith('_javelin') else 'minecraft:item/handheld'
    write(ASSETS/'primitive_survival/models/item'/f'{name}.json',{'parent':parent,'textures':{'layer0':'primitive_survival:item/'+name}})
    definition=model(name)
    if name.endswith('_javelin'):
        definition={'type':'minecraft:condition','property':'minecraft:has_component','component':'minecraft:charged_projectiles','on_true':definition,'on_false':model('javelin_empty')}
    write(ASSETS/'primitive_survival/items'/f'{name}.json',{'model':definition})
# The standalone material/tool and a fired javelin share artwork, not their third-person pose.
write(ASSETS/'primitive_survival/models/item/javelin_empty.json',{'parent':'primitive_survival:item/atlatl_grip_empty','textures':{'layer0':'primitive_survival:item/atlatl'}})

# Preserve the native iron spear's ID, stats and swap animation; use the same
# ordinary/held art presentation as the existing stone and obsidian spears.
write(ASSETS/'primitive_survival/models/item/iron_spear.json',{'parent':'minecraft:item/handheld','textures':{'layer0':'primitive_survival:item/iron_spear'}})
write(ASSETS/'primitive_survival/models/item/iron_spear_in_hand.json',{'parent':'primitive_survival:item/spear_in_hand','textures':{'layer0':'primitive_survival:item/iron_spear'}})
write(ASSETS/'minecraft/items/iron_spear.json',{'model':{'type':'minecraft:select','property':'minecraft:display_context',
    'cases':[{'when':['gui','ground','fixed','on_shelf'],'model':model('iron_spear')}],
    'fallback':model('iron_spear_in_hand')},'swap_animation_scale':1.95})

cache=Path.home()/'.gradle/caches/fabric-loom/26.3/minecraft-merged.jar'
with ZipFile(cache) as jar:
    handheld=json.loads(jar.read('assets/minecraft/models/item/handheld.json'))
    native_display=copy.deepcopy(handheld['display'])
    display={k:v for k,v in handheld['display'].items() if k.startswith(('firstperson_','thirdperson_'))}
    for key,value in display.items():
        value['rotation'][2]=(value['rotation'][2]+180)%360
        if key.startswith('firstperson_'):value['translation'][1]+=8  # Keep downward blades inside the first-person viewport.
    write(ASSETS/'primitive_survival/models/item/handheld_edge_down.json',{'parent':'minecraft:item/handheld','display':display})
    # Translate the approved handle pixel to the hand origin before arm animation.
    # ItemTransform applies translation, XYZ rotation, then scale (left hand flips Y/Z).
    for name,(gx,gy,size) in {'atlatl_grip_loaded':(20,19,32),'atlatl_grip_empty':(23,12,32),'knife_grip':(7,25,32),'native_knife_grip':(3,12,16)}.items():
        grip_display=copy.deepcopy(display)
        for key,value in grip_display.items():
            if name.startswith('atlatl_'):
                if key.startswith('firstperson_'):
                    # Reference view: spoon upper-right, feathers left of it, dart point down-left.
                    value['rotation']=[0,180,255] if key.endswith('righthand') else [0,0,105]
                    value['scale']=[.85 if name.endswith('loaded') else .68]*3
                else:
                    # Half turn about the upright lever: keep the grip/height, face the scoop forward.
                    value['rotation']=[0,90,225] if key.endswith('righthand') else [0,-90,135]
            if 'knife' in name:
                if key.startswith('firstperson_'):
                    # Roll single-edged knives 180 degrees about their grip-to-tip axis.
                    # Keep native placement, size and renderer; double-edged native swords stay native.
                    grip_display[key]=copy.deepcopy(native_display[key])
                    if name=='knife_grip':
                        grip_display[key]['rotation']=[0,90,65] if key.endswith('righthand') else [0,-90,-65]
                    continue
                # Roll the blade about its length so the bare bevel is below the dark spine,
                # while its point remains forward. This is not a point-down reverse grip.
                value['rotation']=[0,90,35] if key.endswith('righthand') else [0,-90,-35]
            x,y,z=(gx/size-.5)*value['scale'][0],(.5-gy/size)*value['scale'][1],0
            rx,ry,rz=value['rotation'];left=key.endswith('lefthand')
            if left:ry=-ry;rz=-rz
            a,b,c=map(math.radians,(rx,ry,rz))
            x,y=x*math.cos(c)-y*math.sin(c),x*math.sin(c)+y*math.cos(c)
            x,z=x*math.cos(b)+z*math.sin(b),-x*math.sin(b)+z*math.cos(b)
            y,z=y*math.cos(a)-z*math.sin(a),y*math.sin(a)+z*math.cos(a)
            value['translation']=[round((16*x if left else -16*x),6),round(-16*y,6),round(-16*z,6)]
        write(ASSETS/'primitive_survival/models/item'/f'{name}.json',{'parent':'minecraft:item/handheld','display':grip_display})
    for path in jar.namelist():
        if path.startswith('assets/minecraft/models/item/') and path.endswith(('_axe.json','_sword.json')):
            data=json.loads(jar.read(path));data['parent']='primitive_survival:item/native_knife_grip' if path.endswith('_sword.json') else 'primitive_survival:item/handheld_edge_down';write(ROOT/'src/main/resources'/path,data)
for name in ['stone_axe','obsidian_axe','iron_axe','stone_knife','obsidian_knife','iron_knife']:
    path=ASSETS/'primitive_survival/models/item'/f'{name}.json'
    data=json.loads(path.read_text());data['parent']='primitive_survival:item/knife_grip' if name.endswith('_knife') else 'primitive_survival:item/handheld_edge_down';write(path,data)

recipes=ROOT/'src/main/resources/data/primitive_survival/hand_recipes'
write(recipes/'atlatl.json',{'station':'hand','category':'tools','tools':[{'knife':1}],
    'materials':[{'item':'primitive_survival:thick_branch','count':1}],
    'result':{'item':'primitive_survival:atlatl','count':1},'shapeless':True,'layouts':[[{'slot':4,'ingredient':0,'count':1}]]})
for kind,(spear,ko,en) in KINDS.items():
    patch=copy.deepcopy(recipe282_patches().get(f'{kind}_javelin',recipe282_patches()['iron_javelin']))
    if kind=='bronze':patch['materials'][-1]['item']=spear
    write(recipes/f'{kind}_javelin.json',{'station':'hand','category':'tools','tools':[{}],
        'materials':patch['materials'],'result':{'item':f'primitive_survival:{kind}_javelin','count':1},'layouts':patch['layouts']})
for language in ['ko_kr','en_us']:
    path=ASSETS/'primitive_survival/lang'/f'{language}.json';data=json.loads(path.read_text(encoding='utf-8'))
    for kind in ['copper','golden','diamond','netherite']:data.pop(f'item.primitive_survival.{kind}_javelin',None)
    data['item.primitive_survival.atlatl']='아틀라틀' if language=='ko_kr' else 'Atlatl'
    data['entity.primitive_survival.javelin']='투창' if language=='ko_kr' else 'Javelin'
    for kind,(spear,ko,en) in KINDS.items():data[f'item.primitive_survival.{kind}_javelin']=f'투창 ({ko})' if language=='ko_kr' else f'Javelin ({en})'
    write(path,data)
print('ATLATL_RESOURCES_OK: five named spear recipes, native charged/empty models and held-only blade reversal')

# Keep the independently authored held-only axe correction on every resource rebuild.
import runpy
runpy.run_path(str(ROOT/"scripts/Build-AxeGrips.py"))
