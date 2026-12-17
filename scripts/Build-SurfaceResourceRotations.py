"""Generate eight native model orientations from the base surface-resource models."""
from pathlib import Path
from surface_fire import with_fire
from copy import deepcopy
import argparse,json
ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets/primitive_survival'
def main():
    p=argparse.ArgumentParser();p.add_argument('--check',action='store_true');args=p.parse_args()
    names=['small_branches','medium_branches','large_branches']+[r+'_pebbles' for r in ['chert','granite','quartzite','stone','shale','hornfels','basalt','limestone','sandstone','obsidian']]
    def write(path,value):
        if args.check:assert json.loads(path.read_text(encoding='utf-8'))==value,path
        else:path.write_text(json.dumps(value,indent=2)+'\n',encoding='utf-8')
    for name in names:
        original=json.loads((A/f'models/block/{name}.json').read_text(encoding='utf-8'))
        if name == 'large_branches':
            first, second = original['elements']
            assert first['from'] == [-8, 0, 6] and first['to'] == second['from'][:1] + [3, 10]
            assert second['from'] == [8, 0, 6] and second['to'] == [24, 3, 10]
            for box, cap in ((first, 'west'), (second, 'east')):
                sizes = {'up': (16, 4), 'down': (16, 4), 'north': (16, 3), 'south': (16, 3), cap: (4, 3)}
                assert box['faces'].keys() == sizes.keys(), 'No end face is drawn at the seam'
                for face, spec in box['faces'].items():
                    u0, v0, u1, v1 = spec['uv']
                    assert (u1-u0, v1-v0) == sizes[face] and spec['texture'] == '#wood'
        # 45-degree element rotation plus the four legal native quadrant rotations.
        diagonal=deepcopy(original)
        for box in diagonal['elements']:
            assert 'rotation' not in box
            box['rotation']=dict(origin=[8,0,8],axis='y',angle=-45,rescale=False)
        write(A/f'models/block/{name}_diagonal.json',diagonal)
        write(A/f'blockstates/{name}.json',with_fire({f'rotation={n}':dict(model='primitive_survival:block/'+name+('_diagonal' if n%2 else ''),y=n//2*90) for n in range(8)}))
    print('SURFACE_ROTATIONS_OK 13 resources, 8 directions, 32px branch length and 1px per bark texel')
if __name__=='__main__':main()
