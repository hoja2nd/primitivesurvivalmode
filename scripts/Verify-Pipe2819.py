"""Geometric airflow and localized emissive-coal contracts, independent of rendering."""
from pathlib import Path
import json
from PIL import Image
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets/primitive_survival'
def read(n):return json.loads((A/n).read_text(encoding='utf-8'))
models=[read(f'models/item/{n}_hand.json') for n in ['clay_pipe','clay_pipe_filled','clay_pipe_lit','clay_pipe_inhaling']]
for m in models:
    assert all(f['uv']==[1,0,15,16] for e in m['elements'] for f in e['faces'].values() if f['texture']=='#clay')
    for x in [7.625,7.875,8.125,8.375]:
        for y in [9.625,9.875,10.125,10.375]:
            for z in [10.25+i*.5 for i in range(24)]:
                assert not any(all(lo<v<hi for lo,v,hi in zip(e['from'],[x,y,z],e['to'])) for e in m['elements']),('Blocked airway',x,y,z)
    assert m['elements'][:12]==models[0]['elements'][:12]
    assert all(v=={'rotation':[0,0,0],'translation':[0,0,0],'scale':[.33]*3} for v in m['display'].values())
assert not any(e['faces']['up']['texture']=='#fill' for e in models[0]['elements'])
assert all(sum(e['faces'].get('up',{}).get('texture')=='#fill' for e in m['elements'])==4 for m in models[1:])
for m,brightness in zip(models,[0,0,5,15]):
    glow=[e for e in m['elements'] if e.get('light_emission',0)]
    assert len(glow)==(3 if brightness else 0)
    if glow:assert all(e['light_emission']==brightness and e['faces']['up']['texture']=='#glow' and not e['shade'] for e in glow)
with Image.open(A/'textures/block/clay_pipe_glow.png') as im:
    assert im.size==(16,16) and set(im.getchannel('A').getdata())=={0,255} and sum(a>0 for a in im.getchannel('A').getdata())<32
with Image.open(A/'textures/block/clay_pipe_surface.png') as pipe,Image.open(R/'art/references/raw-large-pot-0.26.1/side.png') as pot:assert pipe.convert('RGBA').tobytes()==pot.convert('RGBA').tobytes()
lit=read('items/clay_pipe_lit.json')['model']['cases'][0]['model'];assert lit['property']=='minecraft:using_item' and lit['on_true']['model'].endswith('clay_pipe_inhaling_hand') and lit['on_false']['model'].endswith('clay_pipe_lit_hand')
print('PIPE2819_GEOMETRY_OK open1x1x12 airway, four tobacco leaf surfaces, localized5/15 coals, opaque clay UVs, original held transforms')
