"""Layer the user's latest saved bear PNG over the frozen five-animal 0.13.2 sources."""
from pathlib import Path
import base64,copy,hashlib,importlib.util,io,json
from PIL import Image,ImageDraw

ROOT=Path(__file__).resolve().parents[1]
SOURCE=ROOT/'art/blockbench/user-bear-0.13.4/bear.bbmodel'
OUT=ROOT/'art/pixels/bear-0.13.4'
TARGET=ROOT/'src/main/resources/assets/primitive_survival/textures/entity/bear.png'

def apply(prior,check=False):
    model=json.loads(SOURCE.read_text(encoding='utf-8'))
    spec=importlib.util.spec_from_file_location('bear_export',ROOT/'scripts/Export-WildlifeBlockbench.py')
    export=importlib.util.module_from_spec(spec);spec.loader.exec_module(export)
    original=json.loads((ROOT/'art/blockbench/wildlife-0.13.1/bear.bbmodel').read_text())
    faces=json.loads((ROOT/'art/pixels/wildlife-0.13.1/wildlife-faces.json').read_text())
    geometry=export.verify_project(model,original,faces,verify_texture=False)
    assert model['resolution']=={'width':128,'height':96} and len(model['textures'])==1
    source=model['textures'][0]['source'];assert source.startswith('data:image/png;base64,')
    raw=base64.b64decode(source.split(',',1)[1],validate=True)
    old_model=json.loads((ROOT/'art/blockbench/user-0.13.2/bear.bbmodel').read_text())
    old_raw=base64.b64decode(old_model['textures'][0]['source'].split(',',1)[1],validate=True)
    im=Image.open(io.BytesIO(raw)).convert('RGBA');old=Image.open(io.BytesIO(old_raw)).convert('RGBA')
    assert im.size==(128,96) and im.getchannel('A').tobytes()==old.getchannel('A').tobytes()
    assert len(set(im.get_flattened_data()))<=40 and set(im.getchannel('A').tobytes())=={0,255}
    changes=[[x,y,*im.getpixel((x,y))] for y in range(96) for x in range(128) if im.getpixel((x,y))!=old.getpixel((x,y))]
    rebuilt=old.copy()
    for x,y,*rgba in changes:rebuilt.putpixel((x,y),tuple(rgba))
    assert rebuilt.tobytes()==im.tobytes()
    manifest=copy.deepcopy(prior)
    manifest['bear']=dict(size=[128,96],source=SOURCE.relative_to(ROOT).as_posix(),sourceSHA256=hashlib.sha256(SOURCE.read_bytes()).hexdigest(),sha256=hashlib.sha256(raw).hexdigest(),paletteColors=len(set(im.get_flattened_data()))-1,changedPixels=len(changes),pixels=changes,eyeSamples=[[x,y,*im.getpixel((x,y))] for x,y,*_ in prior['bear']['eyeSamples']],geometry=geometry)
    if check:
        assert TARGET.read_bytes()==raw,'Latest bear runtime PNG must equal the saved user project bytes'
        assert json.loads((OUT/'manifest.json').read_text())==manifest
        assert (SOURCE.parent/'bear.png').read_bytes()==raw
    else:
        OUT.mkdir(parents=True,exist_ok=True);TARGET.write_bytes(raw);(SOURCE.parent/'bear.png').write_bytes(raw)
        (OUT/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
        sheet=Image.new('RGB',(1568,608),'#363d40');draw=ImageDraw.Draw(sheet)
        for x,texture,label in [(0,old,'0.13.3 previous bear'),(800,im,'0.13.4 user saved bear')]:
            zoom=texture.resize((768,576),Image.Resampling.NEAREST);sheet.paste(zoom,(x,24),zoom);draw.text((x+8,4),label,fill='white')
        sheet.save(OUT/'before-after.png')
    print(f'USER_BEAR_ART_OK exact embedded PNG / {len(changes)} changed pixels / {geometry["textured_faces"]} unchanged native faces')
