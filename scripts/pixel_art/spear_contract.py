"""Frozen native-coordinate body grids: new spear materials may replace only the point."""
import json
from PIL import Image
from pixel_art.atlatl import ATTACHED_HEADS


def verify_contract(root):
    contract=json.loads((root/'art/pixels/spear-body-contract.json').read_text(encoding='utf-8'))
    assert contract['version']=='0.8.3'
    checked=0
    for kind in ATTACHED_HEADS:
        for category,suffix in [('ordinary','_spear'),('dart','_dart'),('javelin','_javelin')]:
            body=contract['bodies'][category]
            palette={s:tuple(bytes.fromhex(c[1:])) for s,c in body['palette'].items()}
            name=kind+suffix
            with Image.open(root/'src/main/resources/assets/primitive_survival/textures/item'/f'{name}.png') as im:
                assert im.size==(32,32)
                for y,row in enumerate(body['rows']):
                    for x,s in enumerate(row):
                        if s!='?':assert im.getpixel((x,y))==palette[s],f'{name}: approved body changed at {x},{y}; only the point may vary'
            checked+=1
    return checked
