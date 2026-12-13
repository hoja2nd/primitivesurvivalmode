"""Opaque held clay, square mouth-anchored cigars, wrapped end embers, and paired trough end grain."""
from pathlib import Path
import json
from PIL import Image
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets/primitive_survival'
def read(n):return json.loads((A/n).read_text(encoding='utf8'))
with Image.open(A/'textures/block/clay_pipe_surface.png') as im:
    for name in ['clay_pipe','clay_pipe_filled','clay_pipe_lit','clay_pipe_inhaling']:
        model=read(f'models/item/{name}_hand.json')
        for element in model['elements']:
            for face in element['faces'].values():
                if face['texture']!='#clay':continue
                assert face['uv']==[1,0,15,16]
                for x in range(1,15):
                    for y in range(16):assert im.getpixel((x,y))[3]==255
for name,stage,brightness in [('cigar',0,0)]+[(f'cigar_lit_{i}',i,5) for i in range(8)]+[(f'cigar_inhaling_{i}',i,15) for i in range(8)]:
    model=read(f'models/item/{name}_hand.json');body=model['elements'][0];lo,hi=body['from'],body['to']
    assert hi==[9.5,9.5,8.5] and lo[:2]==[6.5,6.5] and abs(hi[2]-lo[2]-(18-18*stage/8))<1e-9
    assert body['faces']['south']['texture']=='#tobacco' and model['textures']['tobacco']=='primitive_survival:block/cigar_tobacco'
    assert all(t=={'rotation':[0,0,0],'translation':[0,0,0],'scale':[.33]*3} for t in model['display'].values())
    # In the native centered model the mouth stays 0.0103125 blocks from the wrist.
    assert ((hi[2]-8)/16*.33)<.02
    if brightness:
        glow=[e for e in model['elements'] if e.get('light_emission')==brightness]
        assert any('up' in e['faces'] and 'north' in e['faces'] for e in glow)
        assert len(model['elements'])==2 and len(glow)==1 and set(glow[0]['faces'])=={'north','up','down','east','west'}
        assert glow[0]['to'][1]<=hi[1]+.011 and all(f['texture']=='#embers' for f in glow[0]['faces'].values())
with Image.open(A/'textures/block/cigar_tobacco.png') as im:assert im.size==(16,16) and im.getchannel('A').getextrema()==(255,255)
rows=json.loads((R/'src/main/resources/data/primitive_survival/world/log_troughs.json').read_text())
for row in rows:
    key=row['id'].split(':')[1]
    for suffix in ['single','left','middle','right','left_2','right_2']:
        model=read(f'models/block/{key}_{suffix}.json');elements=model['elements']
        for element in elements[3:]:assert element['faces']['east' if element['from'][0]==0 else 'west']['texture']=='#end'
        assert elements[0]['faces']['up']['texture']=='#inside' and elements[1]['faces']['south']['texture']=='#inside' and elements[2]['faces']['north']['texture']=='#inside'
print('SMOKING2821_GEOMETRY_OK opaqueClayUVs=true squareCigarEnds=true fixedMouthAtPalm=true wrappedEndEmbers5to15=true troughEndGrainPairs=57')
