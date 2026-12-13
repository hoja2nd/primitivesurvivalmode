"""Apply the user's exact Blockbench PNGs, preserving the independently verified base rigs."""
from pathlib import Path
import base64,hashlib,importlib.util,io,json
from PIL import Image,ImageDraw

ROOT=Path(__file__).resolve().parents[1]
SOURCE=ROOT/'art/blockbench/user-0.13.2'
BASE=ROOT/'art/blockbench/wildlife-0.13.1'
OUT=ROOT/'art/pixels/wildlife-0.13.2'
ASSETS=ROOT/'src/main/resources/assets/primitive_survival/textures/entity'
LATEST_BEAR=ROOT/'art/blockbench/user-bear-0.13.4/bear.bbmodel'
EYES={'deer':[(5,41,2,2),(14,41,2,2)],'boar':[(4,43,2,2),(17,43,2,2)],
      'bear':[(7,41,2,1),(12,41,2,1)],'aurochs':[(70,59,2,1),(76,59,2,1)],
      'mouflon':[(4,36,2,2),(13,36,2,2)]}

def digest(raw):return hashlib.sha256(raw).hexdigest()

def apply(check=False):
    spec=importlib.util.spec_from_file_location('wildlife_export',ROOT/'scripts/Export-WildlifeBlockbench.py')
    export=importlib.util.module_from_spec(spec);spec.loader.exec_module(export)
    faces=json.loads((ROOT/'art/pixels/wildlife-0.13.1/wildlife-faces.json').read_text())
    manifest={};total=0
    for species,eyes in EYES.items():
        source=SOURCE/(species+'.bbmodel');data=json.loads(source.read_text(encoding='utf-8'))
        original=json.loads((BASE/(species+'.bbmodel')).read_text(encoding='utf-8'))
        assert data['meta']['model_format']=='modded_entity' and data['resolution']=={'width':128,'height':96}
        audit=export.verify_project(data,original,faces,verify_texture=False)
        assert len(data['textures'])==1,'One unambiguous embedded texture per animal'
        embedded=data['textures'][0]['source'];assert embedded.startswith('data:image/png;base64,')
        raw=base64.b64decode(embedded.split(',',1)[1],validate=True)
        im=Image.open(io.BytesIO(raw)).convert('RGBA');old=Image.open(BASE/(species+'.png')).convert('RGBA')
        assert im.size==(128,96) and im.getchannel('A').tobytes()==old.getchannel('A').tobytes(),'Preserve native UV alpha'
        colors=set(im.get_flattened_data());assert len(colors)<=40 and set(im.getchannel('A').tobytes())=={0,255}
        changes=[[x,y,*im.getpixel((x,y))] for y in range(96) for x in range(128) if im.getpixel((x,y))!=old.getpixel((x,y))]
        rebuilt=old.copy()
        for x,y,*rgba in changes:rebuilt.putpixel((x,y),tuple(rgba))
        assert rebuilt.tobytes()==im.tobytes(),'Direct integer pixel edits reproduce embedded source'
        samples=[[x,y,*im.getpixel((x,y))] for ex,ey,w,h in eyes for x in range(ex,ex+w) for y in range(ey,ey+h)]
        manifest[species]={'size':[128,96],'source':source.relative_to(ROOT).as_posix(),
            'sourceSHA256':digest(source.read_bytes()),'sha256':digest(raw),'paletteColors':len(colors)-1,
            'changedPixels':len(changes),'pixels':changes,'eyeSamples':samples,'geometry':audit}
        target=ASSETS/(species+'.png');total+=len(changes)
        if check:
            if species!='bear' or not LATEST_BEAR.exists():assert target.read_bytes()==raw,'Runtime PNG must equal user-embedded PNG bytes: '+species
        else:
            OUT.mkdir(parents=True,exist_ok=True);target.write_bytes(raw)
            im.resize((768,576),Image.Resampling.NEAREST).save(OUT/(species+'-uv.png'))
            sheet=Image.new('RGB',(1568,608),'#363d40');d=ImageDraw.Draw(sheet)
            for x,img,label in [(0,old,'0.13.1 before'),(800,im,'0.13.2 user Blockbench painting')]:
                large=img.resize((768,576),Image.Resampling.NEAREST);sheet.paste(large,(x,24),large);d.text((x+8,4),label,fill='white')
            sheet.save(OUT/(species+'-before-after.png'))
    path=OUT/'manifest.json'
    if check:assert json.loads(path.read_text(encoding='utf-8'))==manifest,'User art manifest differs from original files'
    else:path.write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
    if LATEST_BEAR.exists():
        from wildlife_bear_art import apply as apply_bear
        apply_bear(manifest,check)
    print(f'USER_WILDLIFE_ART_OK 5 archived embedded PNG sources / {total} authored pixels / 744 native textured faces unchanged; latest bear overlay retained')
