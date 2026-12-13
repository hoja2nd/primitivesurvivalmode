"""User-requested exact native saddle bridle colors: identical pixels, alpha, UVs and geometry."""
from pathlib import Path
from PIL import Image
import json,hashlib,sys
R=Path(__file__).resolve().parents[1];CHECK='--check' in sys.argv
HEMP=['#735635','#866641','#99784e','#ae8d5c','#c2a371','#d8bc89']
KNOT=['#8e704c','#a58a62','#c5ad80']
SOURCE={
 'horse':[(78,44,19),(89,51,23),(97,58,29),(111,66,31),(118,73,40),(138,85,46),(81,81,81),(99,99,99),(113,113,113)],
 'camel':[(81,33,12),(127,57,25),(167,78,33),(218,102,44),(235,117,57),(241,139,92),(85,72,67),(127,111,99),(176,153,136)]}
def rgba(s):return tuple(int(s[i:i+2],16) for i in (1,3,5))+(255,)
assets=[]
for kind,colors in SOURCE.items():
 source=R/f'art/references/rope-bridle-0.27.6/native-{kind}_saddle.png';target=R/f'src/main/resources/assets/primitive_survival/textures/entity/{kind}_rope_bridle.png'
 original=source.read_bytes();im=Image.open(source).convert('RGBA');mapping={(0,0,0,0):(0,0,0,0)}|{a+(255,):rgba(b) for a,b in zip(colors,HEMP+KNOT)}
 assert set(im.getdata())==set(mapping);out=Image.new('RGBA',im.size)
 for y in range(im.height):
  for x in range(im.width):out.putpixel((x,y),mapping[im.getpixel((x,y))])
 assert all(im.getpixel((x,y))[3]==out.getpixel((x,y))[3] for y in range(im.height) for x in range(im.width))
 if CHECK:assert Image.open(target).convert('RGBA').tobytes()==out.tobytes(),target
 else:target.parent.mkdir(parents=True,exist_ok=True);out.save(target)
 palette=list(mapping.values());assets.append(dict(source=source.relative_to(R).as_posix(),sha256=hashlib.sha256(original).hexdigest(),output=target.relative_to(R).as_posix(),size=list(im.size),mapping=[dict(source=list(a),target=list(b)) for a,b in mapping.items()],rows=[''.join(format(palette.index(out.getpixel((x,y))),'x') for x in range(im.width)) for y in range(im.height)]))
 assert source.read_bytes()==original
 if not CHECK:
  preview=out.resize((out.width*6,out.height*6),Image.Resampling.NEAREST);p=R/f'art/pixels/rope-bridle-0.27.6/{kind}-actual-pixels.png';p.parent.mkdir(parents=True,exist_ok=True);preview.save(p)
for kind in ['donkey','mule']:
 assert Image.open(R/f'art/references/rope-bridle-0.27.6/native-{kind}_saddle.png').convert('RGBA').tobytes()==Image.open(R/'art/references/rope-bridle-0.27.6/native-horse_saddle.png').convert('RGBA').tobytes()
manifest=R/'art/pixels/rope-bridle-0.27.6/manifest.json';data=dict(method='Only declared bijective color substitution; all native geometry, UVs, coordinates and alpha remain exact; donkey/mule share identical native horse pixels.',assets=assets)
if CHECK:assert json.loads(manifest.read_text(encoding='utf8'))==data
else:manifest.write_text(json.dumps(data,indent=2)+'\n',encoding='utf8')
print('ROPE_BRIDLE276_PIXELS_OK atlases=2 nativeSizes=64/128 exactCoordinates=true exactAlpha=true nativeEquineShared=true')
