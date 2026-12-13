"""Direct64px humanoid UV atlas, declared Vindicator skin tones; no image conversion."""
from pathlib import Path
import json,hashlib,sys
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/primitive_survival'
CHECK='--check' in sys.argv
from pixel_art.tribes_2842 import pale_atlas as atlas
for eye in ['green','blue']:
    im=atlas(eye=='blue');p=ASSETS/'textures/entity'/('pale_tribesman_'+eye+'.png');p.parent.mkdir(parents=True,exist_ok=True)
    if CHECK:assert p.exists() and Image.open(p).convert('RGBA').tobytes()==im.tobytes(),p
    else:im.save(p)
    assert im.size==(64,64) and all(p[3] in [0,255] for p in im.get_flattened_data())
    assert len(set(im.get_flattened_data()))<=24
# Research furniture is only the obsidian base. Native textures, no book, red cloth or magic.
model={'parent':'minecraft:block/block','textures':{'particle':'primitive_survival:block/obsidian','obsidian':'primitive_survival:block/obsidian'},'elements':[{'from':[0,0,0],'to':[16,10,16],'faces':{side:{'texture':'#obsidian','uv':[0,0,16,16]} for side in ['up','down','north','south','east','west']}}]}
files={ASSETS/'models/block/research_table.json':model,ASSETS/'blockstates/research_table.json':{'variants':{'':{'model':'primitive_survival:block/research_table'}}},ASSETS/'items/research_table.json':{'model':{'type':'minecraft:model','model':'primitive_survival:block/research_table'}}}
data=ROOT/'src/main/resources/data'
files[data/'primitive_survival/loot_table/blocks/research_table.json']={'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'primitive_survival:research_table'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}
p=data/'minecraft/tags/block/mineable/pickaxe.json';j=json.loads(p.read_text());
if 'primitive_survival:research_table' not in j['values']:j['values'].append('primitive_survival:research_table')
files[p]=j
for p,j in files.items():
    text=json.dumps(j,indent=2)+'\n'
    if CHECK:assert p.read_text()==text,p
    else:p.write_bytes(text.encode())
print('PALE_ART_OK: two final64px atlases; fixed native gray skin, bald, green/blue eyes; inert obsidian base')
