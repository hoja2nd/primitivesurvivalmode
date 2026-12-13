"""Preserve the old bark border/palette and branch shape, inspecting actual native pixels."""
from pathlib import Path
import json,hashlib,sys
from PIL import Image,ImageDraw
from pixel_art.wood_archery import block_designs
R=Path(__file__).resolve().parents[1]
ref=R/'art/references/yew-bark-0.27.3'
old=Image.open(ref/'old-yew-log.png').convert('RGBA')
new=block_designs()['yew_log'].im
assert old.size==new.size==(16,16)
assert {new.getpixel((x,y)) for x in range(16) for y in range(16)}<={old.getpixel((x,y)) for x in range(16) for y in range(16)},'Only the established bark palette is permitted'
changed=[]
for y in range(16):
 for x in range(16):
  a,b=old.getpixel((x,y)),new.getpixel((x,y));assert a[3]==b[3]==255
  if x in (0,15) or y in (0,15):assert a==b,'The established tile border is frozen'
  if a!=b:changed.append([x,y])
assert 35<=len(changed)<=100,'Localized peeling details, not replacement bark'
before=json.loads((ref/'old-yew-branches.json').read_text())
after=json.loads((R/'src/main/resources/assets/primitive_survival/models/block/yew_branches.json').read_text())
assert len(before['elements'])==len(after['elements'])==1
for key in ('from','to'):assert before['elements'][0][key]==after['elements'][0][key]
assert (R/'art/block-source/yew_log.png').read_bytes()==(R/'src/main/resources/assets/primitive_survival/textures/block/yew_log.png').read_bytes()
report=dict(old_sha256=hashlib.sha256((ref/'old-yew-log.png').read_bytes()).hexdigest(),changed_pixels=changed,border='exact',alpha='exact',palette='inherited',model_bounds='exact',source='scripts/pixel_art/wood_archery.py')
path=R/'art/pixels/yew-bark-0.27.3.json'
if '--check' in sys.argv:assert json.loads(path.read_text())==report
else:
 path.write_text(json.dumps(report,indent=2)+'\n')
 preview=Image.new('RGB',(16*24*2,16*24+30),'#292b2e');draw=ImageDraw.Draw(preview)
 for n,im in enumerate((old,new)):
  draw.text((n*384+8,8),'0.27.2' if n==0 else '0.27.3',fill='white')
  for y in range(16):
   for x in range(16):draw.rectangle((n*384+x*24,30+y*24,n*384+(x+1)*24-1,30+(y+1)*24-1),fill=im.getpixel((x,y)))
 preview.save(R/'art/preview-yew-bark-0.27.3.png')
print('YEW_DETAIL273_OK pixels='+str(len(changed))+' border/palette/alpha/branch_bounds/source exact')
