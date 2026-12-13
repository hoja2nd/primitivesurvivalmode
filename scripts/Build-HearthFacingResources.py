"""Reproduce only the two hearth blockstate orientation tables; artwork and models stay untouched."""
from pathlib import Path
import json, sys

root = Path(__file__).resolve().parents[1]
for name in ['small_hearth', 'large_hearth']:
    variants = {}
    for facing, angle in [('north', 0), ('east', 90), ('south', 180), ('west', 270)]:
        for lit in [False, True]:
            variants[f'facing={facing},lit={str(lit).lower()}'] = {
                'model': f'primitive_survival:block/{name}' + ('_on' if lit else ''), 'y': angle}
    path = root/f'src/main/resources/assets/primitive_survival/blockstates/{name}.json'
    data = json.dumps({'variants': variants}, indent=2)+'\n'
    if '--check' in sys.argv:
        assert path.read_text() == data, f'Stale hearth orientations: {name}'
    else:
        path.write_text(data, encoding='utf-8', newline='\n')
print('HEARTH_FACING_RESOURCES_OK two hearths / four directions / both fire states')
