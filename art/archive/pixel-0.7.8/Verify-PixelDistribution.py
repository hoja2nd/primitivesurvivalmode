"""Verify the 0.7.8 spear/bow art revision and preserve approved art and all game behavior."""
from pathlib import Path
from io import BytesIO
from zipfile import ZipFile
import hashlib
import json
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
version=next(s.split('=',1)[1] for s in (ROOT/'gradle.properties').read_text().splitlines() if s.startswith('version='))
jar=ROOT/f'dist/mods/primitive-survival-{version}.jar'
previous=ROOT/'dist/previous-mods/primitive-survival-0.7.7.jar'
manifests=[json.loads((ROOT/f'art/{name}').read_text()) for name in ['manifest.json','block-manifest.json']]
expected={row['texture']:row for rows in manifests for row in rows}
assert len(expected)==98
report={'version':version,'jar':str(jar),'bytes':jar.stat().st_size,'sha256':hashlib.sha256(jar.read_bytes()).hexdigest().upper(),'textures':[]}
with ZipFile(jar) as current,ZipFile(previous) as old:
    names=set(current.namelist());old_names=set(old.namelist())
    added={'assets/primitive_survival/textures/item/wooden_spear.png','assets/minecraft/items/wooden_spear.json',
        'assets/primitive_survival/models/item/wooden_spear.json','assets/primitive_survival/models/item/wooden_spear_in_hand.json',
        'assets/primitive_survival/models/item/fire_hardened_spear_in_hand.json'}
    assert names-old_names==added and not old_names-names,f'Unexpected runtime entries added or removed: {names^old_names}'
    for path,row in expected.items():
        raw=current.read(path)
        assert hashlib.sha256(raw).hexdigest().upper()==row['sha256'],f'Release PNG hash mismatch: {path}'
        assert raw==(ROOT/'src/main/resources'/path).read_bytes(),f'Release/source diverged: {path}'
        with Image.open(BytesIO(raw)) as im:
            assert im.size==(row['width'],row['height']),path
            if row['method']!='restored-0.7.3':assert im.mode=='RGBA',path
            im=im.convert('RGBA');palette={tuple(bytes.fromhex(c[1:])) for c in row['palette'].values()}
            assert all(im.getpixel((x,y)) in palette for y in range(im.height) for x in range(im.width)),path
        report['textures'].append(dict(path=path,width=row['width'],height=row['height'],sha256=row['sha256']))
    root='assets/primitive_survival/'
    revised=['bow_drill','fire_hardened_spear']
    changed_pngs={root+f'textures/item/{name}.png' for name in revised}
    allowed=added|changed_pngs|{'assets/primitive_survival/items/fire_hardened_spear.json','fabric.mod.json','THIRD_PARTY.md','META-INF/MANIFEST.MF'}
    data='data/primitive_survival/'
    classes={p for p in names|old_names if p.startswith('dev/primitivesurvival/') and p.endswith('.class')}
    assert len(classes)==184 and all(current.read(p)==old.read(p) for p in classes),'Art correction changes game behavior'
    changed={p for p in names&old_names if current.read(p)!=old.read(p)}
    delta=changed|(names^old_names)
    assert delta<=allowed,f'Unexpected runtime changes: {delta-allowed}'
    assert {p for p in changed if p.endswith('.png')}==changed_pngs,'Approved icons changed'
    assert not any('junit' in p.lower() or 'gametest' in p.lower() for p in names),'Test class leaked into release'
    assert root+'textures/item/wooden_wedge.png' not in names
    assert data+'hand_recipes/wooden_wedge.json' not in names
    for path in names:
        if path.startswith(data+'hand_recipes/') and path.endswith('.json'):
            assert all('wedge' not in option for option in json.loads(current.read(path)).get('tools',[])),path
    pan=json.loads(current.read(data+'hand_recipes/iron_sand.json'))
    assert pan['byproducts']==[dict(item='primitive_survival:placer_gold',count=1,chance=.02),dict(item='minecraft:gold_nugget',count=1,chance=.005)]
    assert json.loads(current.read(data+'recipe/placer_gold_smelting.json'))['result']==dict(id='minecraft:gold_nugget',count=1)
    assert json.loads(current.read('assets/minecraft/items/gold_nugget.json'))['model']['model']=='primitive_survival:item/gold_nugget'
    assert any(v['block']=='minecraft:gold_ore' for v in json.loads(current.read(data+'geology/default.json'))['veins'])
    current_meta=json.loads(current.read('fabric.mod.json'));old_meta=json.loads(old.read('fabric.mod.json'))
    assert current_meta.pop('version')==version;old_meta.pop('version');assert current_meta==old_meta
    report.update(gameClasses=sum(p in names for p in classes),unchangedGameClasses=sum(p in names&old_names and p not in changed for p in classes),recipes=sum(p.startswith(data+'hand_recipes/') and p.endswith('.json') for p in names),changed=sorted(changed),added=sorted(names-old_names),removed=sorted(old_names-names))
    with ZipFile(ROOT/'dist/previous-mods/primitive-survival-0.7.3.jar') as restored:
        blocks=[p for p in expected if '/textures/block/' in p];assert len(blocks)==34
        assert all(current.read(p)==restored.read(p) for p in blocks),'Frozen block PNG differs from 0.7.3'
        report['exactlyRestoredBlocks']=34
mods=sorted(p.name for p in (ROOT/'dist/mods').glob('*.jar'))
assert len(mods)==3 and jar.name in mods
report['mods']=mods
metadata=json.loads((ROOT/'build/resources/gametest/fabric.mod.json').read_text())
assert len(metadata['entrypoints']['fabric-client-gametest'])==10,'Default client entrypoints changed'
report['defaultClientEntrypoints']=10
out=ROOT/f'reports/distribution-{version}.json';out.write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
print(f'DISTRIBUTION_OK: 98 exact textures; 34 frozen blocks; {report["unchangedGameClasses"]} unchanged game classes; {len(delta)} scoped entry changes; 3 mods; {out}')
