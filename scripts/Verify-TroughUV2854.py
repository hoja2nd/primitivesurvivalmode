"""Every trough face uses one source texel per model unit; no PNG edits are needed."""
from pathlib import Path
import json
ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
count=faces=0
for row in json.loads((RES/'data/primitive_survival/world/log_troughs.json').read_text()):
    for suffix in ['single','left','middle','right','left_2','right_2']:
        model=json.loads((RES/f"assets/primitive_survival/models/block/{row['id'].split(':')[1]}_{suffix}.json").read_text())
        count+=1
        for e in model['elements']:
            sizes=[b-a for a,b in zip(e['from'],e['to'])]
            for direction,face in e['faces'].items():
                if face['texture']=='#end':
                    assert 'uv' not in face and 'rotation' not in face
                    continue
                assert direction in ['up','down','north','south']
                dimensions=[sizes[0],sizes[2] if direction in ['up','down'] else sizes[1]]
                u,v,U,V=face['uv'];uvsize=[abs(U-u),abs(V-v)]
                if face.get('rotation',0)%180:uvsize.reverse()
                assert uvsize==dimensions,(row['id'],suffix,direction,dimensions,uvsize)
                assert all(n==int(n) and 0<=n<=16 for n in [u,v,U,V])
                faces+=1
assert count==342
print(f'TROUGH2854_UV_OK models={count} grainFaces={faces} texelsPerModelUnit=1 endGrainAutomatic=True')
