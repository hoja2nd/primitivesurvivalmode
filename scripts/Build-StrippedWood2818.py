"""Register the four additional stripped logs and their current cut-face textures."""
from pathlib import Path
import json,sys
from pixel_art.stripped_2818 import block_designs
from pixel_art.wood_detail_2867 import detail_side
R=Path(__file__).resolve().parents[1];RES=R/'src/main/resources';CHECK='--check' in sys.argv
def write(p,data):
    raw=(json.dumps(data,ensure_ascii=False,indent=2)+'\n').encode()
    if CHECK:assert p.read_text(encoding="utf8")==raw.decode(),p
    else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(raw)
def js(n,d):write(RES/n,d)
for wood,p in block_designs().items():
    base=wood.removeprefix('stripped_');kind=base.removesuffix('_log');ident='primitive_survival:'+wood;end=f'stripped_{kind}_log_top'
    detail_side(wood,p)
    tex=RES/f'assets/primitive_survival/textures/block/{wood}.png'
    if not CHECK:tex.parent.mkdir(parents=True,exist_ok=True);p.im.save(tex)
    else:
        from PIL import Image
        assert Image.open(tex).convert('RGBA').tobytes()==p.im.tobytes()
    assert len(set(p.im.getdata()))<=24 and all(v[3]==255 for v in p.im.getdata());assert all(p.im.getpixel((x,0))==p.im.getpixel((x,15)) for x in range(16))
    js(f'assets/primitive_survival/models/block/{wood}.json',{'parent':'minecraft:block/cube_column','textures':{'side':f'primitive_survival:block/{wood}','end':f'primitive_survival:block/{end}'}})
    js(f'assets/primitive_survival/blockstates/{wood}.json',{'variants':{'axis=y':{'model':'primitive_survival:block/'+wood},'axis=z':{'model':'primitive_survival:block/'+wood,'x':90},'axis=x':{'model':'primitive_survival:block/'+wood,'x':90,'y':90}}})
    js(f'assets/primitive_survival/items/{wood}.json',{'model':{'type':'minecraft:model','model':'primitive_survival:block/'+wood}})
    js(f'data/primitive_survival/loot_table/blocks/{wood}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':ident}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
    n=RES/f'data/primitive_survival/hand_recipes/{kind}_planks.json';row=json.loads(n.read_text());row['materials'][0]={'items':['primitive_survival:'+base,ident],'count':1}
    row['result']['item']='primitive_survival:'+kind+'_planks'
    write(n,row)
for registry in ['block','item']:
    for tag in ['logs','logs_that_burn']:
        p=RES/f'data/minecraft/tags/{registry}/{tag}.json';d=json.loads(p.read_text())
        for name in block_designs():
            if 'primitive_survival:'+name not in d['values']:d['values'].append('primitive_survival:'+name)
        write(p,d)
p=RES/'data/minecraft/tags/block/mineable/axe.json';d=json.loads(p.read_text())
for name in block_designs():
    if 'primitive_survival:'+name not in d['values']:d['values'].append('primitive_survival:'+name)
write(p,d)
ko={'pine':'소나무','coca':'코카나무','tea':'차나무','yew':'주목나무'}
for lang in ['ko_kr','en_us']:
    p=RES/f'assets/primitive_survival/lang/{lang}.json';d=json.loads(p.read_text())
    for wood in ko:d[f'block.primitive_survival.stripped_{wood}_log']='껍질 벗긴 '+ko[wood]+' 원목' if lang=='ko_kr' else 'Stripped '+wood.title()+' Log'
    write(p,d)
print('STRIPPED_WOOD2818_OK four native16 tiles, separate wood-colored end grains, tags, fuel-compatible items and same plank recipes')
