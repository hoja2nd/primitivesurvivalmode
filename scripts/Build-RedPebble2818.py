"""Red sandstone hammer product, with the shared pebble shape and existing crafting capabilities."""
from pathlib import Path
import json,sys
from PIL import Image
from pixel_art.red_pebble_2818 import item_designs
R=Path(__file__).resolve().parents[1];S=R/'src/main/resources';CHECK='--check' in sys.argv
def write(n,d):
    p=S/n;raw=(json.dumps(d,ensure_ascii=False,indent=2)+'\n').encode()
    if CHECK:assert p.read_text(encoding='utf8')==raw.decode(),p
    else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(raw)
ident='primitive_survival:red_sandstone_pebble'
write('assets/primitive_survival/items/red_sandstone_pebble.json',{'model':{'type':'minecraft:model','model':'primitive_survival:item/red_sandstone_pebble'}})
write('assets/primitive_survival/models/item/red_sandstone_pebble.json',{'parent':'minecraft:item/generated','textures':{'layer0':'primitive_survival:item/red_sandstone_pebble'}})
p=S/'data/primitive_survival/mining/rules.json';d=json.loads(p.read_text());d['rocks']['minecraft:red_sandstone']=ident
if 'minecraft:red_sandstone' not in d['stone_hammer_rocks']:d['stone_hammer_rocks'].append('minecraft:red_sandstone')
write(p.relative_to(S),d)
for name in ['bola','bow_drill']:
    p=S/f'data/primitive_survival/hand_recipes/{name}.json';d=json.loads(p.read_text())
    for m in d['materials']:
        if 'primitive_survival:sandstone_pebble' in m.get('items',[]) and ident not in m['items']:m['items'].insert(m['items'].index('primitive_survival:sandstone_pebble')+1,ident)
    write(p.relative_to(S),d)
p=S/'data/primitive_survival/tags/item/lamp_stones.json';d=json.loads(p.read_text())
if ident not in d['values']:d['values'].append(ident)
write(p.relative_to(S),d)
for lang in ['ko_kr','en_us']:
    p=S/f'assets/primitive_survival/lang/{lang}.json';d=json.loads(p.read_text());d['item.primitive_survival.red_sandstone_pebble']='붉은 사암 돌멩이' if lang=='ko_kr' else 'Red Sandstone Pebble';write(p.relative_to(S),d)
base=Image.open(S/'assets/primitive_survival/textures/item/sandstone_pebble.png').convert('RGBA');out=item_designs()['red_sandstone_pebble'].im
assert base.getchannel('A').tobytes()==out.getchannel('A').tobytes();mapping={}
for y in range(32):
    for x in range(32):
        a,b=base.getpixel((x,y)),out.getpixel((x,y));assert a not in mapping or mapping[a]==b;mapping[a]=b
assert len(set(mapping.values()))==len(mapping)
if CHECK:assert Image.open(S/'assets/primitive_survival/textures/item/red_sandstone_pebble.png').convert('RGBA').tobytes()==out.tobytes()
print('RED_PEBBLE2818_OK exact sandstone shape and per-pixel palette substitution; native hammer drop only')
