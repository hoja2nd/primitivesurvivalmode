"""Check literal recolors, protected blade pixels, tang geometry and shared spear bodies."""
from pathlib import Path
from PIL import Image
from pixel_art.weapons_283 import item_designs,rgba
from pixel_art.meteor_palette import COLD
from pixel_art.realistic_items import OXIDE,STEEL,SPEAR_HEAD_BOUNDS
R=Path(__file__).resolve().parents[1];refs=R/'art/references/weapons-0.28.3';runtime=R/'src/main/resources/assets/primitive_survival/textures/item'
for name,p in item_designs().items():assert Image.open(runtime/(name+'.png')).convert('RGBA').tobytes()==p.im.tobytes(),name
metal={rgba(c) for c in OXIDE+STEEL}
for name in ['bronze_axe','bronze_axe_head','bronze_spear_head','bronze_spear','bronze_dart','bronze_javelin']:
 old=Image.open(refs/(name.replace('bronze','iron')+'.png')).convert('RGBA');new=Image.open(runtime/(name+'.png')).convert('RGBA')
 if name=='bronze_spear_head':
  # The original reference has a transparent pixel on the axis through the socket.
  assert old.getpixel((17,17))[3]==0 and new.getpixel((17,17))==rgba('#856033')
  assert Image.open(runtime/'iron_spear_head.png').convert('RGBA').getpixel((17,17))==rgba(OXIDE[2])
 else:assert old.getchannel('A').tobytes()==new.getchannel('A').tobytes(),name
 for y in range(32):
  for x in range(32):
   if name=='bronze_spear_head' and (x,y)==(17,17):continue
   assert old.getpixel((x,y))[3]==new.getpixel((x,y))[3],(name,x,y)
   head=SPEAR_HEAD_BOUNDS[0]<=x<=SPEAR_HEAD_BOUNDS[2] and SPEAR_HEAD_BOUNDS[1]<=y<=SPEAR_HEAD_BOUNDS[3]
   if old.getpixel((x,y)) not in metal or name in ['bronze_spear','bronze_dart','bronze_javelin'] and not head:assert old.getpixel((x,y))==new.getpixel((x,y)),(name,x,y)
grip={rgba(c) for c in ['#302a23','#a99b78','#352a20','#846748','#b6a17a','#c6b58e']}
for name in ['meteoric_iron_knife','meteoric_iron_longsword']:
 old=Image.open(refs/(name+'.png')).convert('RGBA');new=Image.open(runtime/(name+'_blade.png')).convert('RGBA')
 for y in range(32):
  for x in range(32):
   c=old.getpixel((x,y))
   if c[3] and c not in grip:assert COLD.get(c,c)==new.getpixel((x,y)),(name,x,y)
 points={(x,y) for y in range(32) for x in range(32) if new.getpixel((x,y))[3]};first=next(iter(points));seen={first};queue=[first]
 for x,y in queue:
  for point in [(x-1,y),(x+1,y),(x,y-1),(x,y+1)]:
   if point in points and point not in seen:seen.add(point);queue.append(point)
 assert seen==points,(name,'Disconnected blade/tang')
old=Image.open(R/'art/archive/spear-head-0.28.2/runtime.png').convert('RGBA');new=Image.open(runtime/'iron_spear_head.png').convert('RGBA');assert sum(p[3]>0 for p in new.get_flattened_data())==326 and sum(p[3]>0 for p in old.get_flattened_data())==119 and new.getbbox()==(3,3,32,32)
for y in range(32):
 for x in range(32):
  a,b=34-y,34-x
  if 0<=a<32 and 0<=b<32:assert new.getpixel((x,y))==new.getpixel((a,b))
for x,y in [(x,y) for y in range(3,6) for x in range(29,32)]:
 assert new.getpixel((x,y))==rgba(STEEL[2])
 assert Image.open(runtime/'bronze_spear_head.png').convert('RGBA').getpixel((x,y))==rgba('#fff0b5')
print('WEAPON283_ART_OK exactRecolors6=true preservedBladeShapes2=true connectedTangs2=true sharpenedTipColors2=true spearBodyExact=true largerThickerHead326=true symmetry=true sourceRuntimeExact=true')
