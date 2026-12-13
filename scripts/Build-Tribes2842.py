"""Write/check only the two pale64px atlases; preserve all shading outside explicit feature/nose UVs."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,sys
from pixel_art.tribes_2842 import pale_atlas,nose_pixels,feature_pixels,neanderthal_atlas,detail_masks
ROOT=Path(__file__).resolve().parents[1];CHECK='--check' in sys.argv
assets=ROOT/'src/main/resources/assets/primitive_survival/textures/entity'
features=feature_pixels();nose=nose_pixels();allowed=set(features)|nose
assert len(nose)==32 and not set(features)&nose
for name,expected in {'neanderthal':neanderthal_atlas(),**detail_masks()}.items():
    folder=assets.parent/'appearance' if name.startswith('tribal_') else assets
    actual=Image.open(folder/(name+'.png')).convert('RGBA')
    assert actual.tobytes()==expected.tobytes() and expected.size==(64,64) and len(set(expected.get_flattened_data()))<=24,'Keep unchanged neanderthal and player/tribal detail art reproducible'
manifest={};images=[]
for blue in [False,True]:
    name='pale_tribesman_'+('blue' if blue else 'green');im=pale_atlas(blue)
    previous=Image.open(ROOT/'art/archive/pale-0.28.41'/(name+'.png')).convert('RGBA')
    old=Image.open(ROOT/'art/archive/tribes-0.28.40'/(name+'.png')).convert('RGBA')
    colors=set(im.get_flattened_data());assert im.size==(64,64) and len(colors)<=24 and {p[3] for p in colors}<={0,255}
    assert im.getchannel('A').tobytes()==previous.getchannel('A').tobytes()
    changed={(x,y) for y in range(64) for x in range(64) if im.getpixel((x,y))!=previous.getpixel((x,y))}
    assert changed<=allowed,'Only the requested nose and clothing features may change'
    assert {im.getpixel(p) for p in nose}=={(104,110,110,255)},'Uniform dark nose'
    assert all(im.getpixel(p)==old.getpixel(p) for p in features),'Existing clothing feature colors restored exactly'
    assert im.getpixel((22,25))==im.getpixel((34,25))==(126,94,62,255),'Soft front/back base is unchanged'
    for y in range(64):
        for x in range(64):
            if (x,y) not in allowed:assert im.getpixel((x,y))==previous.getpixel((x,y)),'Preserve skin, eyes and soft microfolds'
    path=assets/(name+'.png')
    if CHECK:assert Image.open(path).convert('RGBA').tobytes()==im.tobytes(),path
    else:im.save(path)
    manifest[name]={'size':[64,64],'palette':[list(c) for c in sorted(colors)],'noseUV':[list(p) for p in sorted(nose)],'featureUV':[list(p) for p in sorted(features)],'changedPixels':len(changed),'rows':[' '.join(''.join(f'{n:02x}' for n in im.getpixel((x,y))) for x in range(64)) for y in range(64)]};images.append((name,previous,im))
path=ROOT/'art/pixels/tribes-0.28.42.json';raw=(json.dumps(manifest,indent=2)+'\n').encode()
if CHECK:assert path.read_bytes()==raw
else:
    path.write_bytes(raw);preview=Image.new('RGBA',(1024,282),'#3e3e3e');d=ImageDraw.Draw(preview)
    for i,(name,before,after) in enumerate(images):
        for j,(label,im) in enumerate([('0.28.41',before),('0.28.42',after)]):
            x=(i*2+j)*256;preview.paste(im.resize((256,256),Image.Resampling.NEAREST),(x,22));d.text((x+4,5),name+' '+label,fill='white')
    preview.save(ROOT/'art/previews/tribes-0.28.42.png')
print('TRIBES2842_ART_OK: two64px atlases; uniform32px dark nose; exact original feature colors; all other texels preserved')
