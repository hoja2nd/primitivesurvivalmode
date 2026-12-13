"""Direct native pixel cigar assets and eight square-prism mouth-anchored stages; shared smoking rig."""
from pathlib import Path
import json,sys,io
from pixel_art.realistic_items import Pixel
R=Path(__file__).resolve().parents[1];S=R/'src/main/resources';A=S/'assets/primitive_survival';CHECK='--check' in sys.argv
C=['#352719','#543a23','#755431','#957044','#b18b58','#cfad79'];ASH=['#292724','#514b42','#827a6a','#afa48c']
def write(p,d):
 raw=(json.dumps(d,ensure_ascii=False,indent=2)+'\n').encode() if isinstance(d,(dict,list)) else d
 if CHECK:assert p.read_bytes()==raw,p
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(raw)
grids={}
def png(path,p):
 im=p.im;colors=sorted(set(im.getdata())-{(0,0,0,0)});assert len(colors)<=24;keys='0123456789abcdefghijklmn';pal={'.':'#00000000'}|{keys[i]:'#'+bytes(c).hex() for i,c in enumerate(colors)};lookup={tuple(bytes.fromhex(v[1:])):k for k,v in pal.items()};grids[path]={'palette':pal,'rows':[''.join(lookup[im.getpixel((x,y))] for x in range(im.width)) for y in range(im.height)],'note':p.note};b=io.BytesIO();im.save(b,format='PNG');write(A/'textures'/path,b.getvalue())
def icon(stage,lit):
 p=Pixel('Hand-rolled coarse tobacco leaf cylinder; fixed mouth end, progressively consumed glowing far end.');x=27-stage*3;y=4+stage*3
 p.poly([(3,26),(x-2,y),(x,y-1),(x+3,y+2),(6,29),(3,29)],C[0]);p.poly([(4,26),(x,y),(x+1,y+2),(6,28)],C[2]);p.line([(5,26),(x,y+1)],C[4]);
 for v in [9,15,21]:
  if v<x:p.line([(v-2,28-v),(v+1,30-v)],C[1]);p.dot(v,28-v,C[5])
 for v in [7,10,13,16,19,22]:
  if v<x:p.dot(v,29-v,C[3]);p.dot(v-1,28-v,C[1])
 p.dot(4,27,C[4]);p.dot(5,28,C[1])
 if lit:p.line([(x-1,y),(x+2,y+3)],ASH[1]);p.line([(x,y),(x+2,y+2)],'#a54626');p.dot(x+1,y+1,'#e28d3d');p.dot(x+1,y,'#f3ba69')
 return p
png('item/cigar.png',icon(0,False))
for i in range(8):png(f'item/cigar_lit_{i}.png',icon(i,True))
p=Pixel('Native16px cured leaf wrapper, prominent central veins and branching fine ribs, overlapping leaf edges.',16)
p.rect((0,0,15,15),C[2])
for pts,c in [([(1,14),(5,10),(8,6),(13,1)],C[4]), ([(2,14),(6,10),(9,6),(14,1)],C[1]), ([(3,12),(2,8),(1,5)],C[3]), ([(6,9),(4,6),(4,3)],C[3]), ([(8,6),(7,3),(8,1)],C[3]), ([(5,11),(9,12),(12,10)],C[3]), ([(8,7),(12,8),(14,6)],C[3]), ([(11,4),(14,4)],C[3]), ([(1,3),(5,1)],C[1]), ([(8,14),(14,9)],C[1]), ([(10,14),(14,11)],C[4])]:p.line(pts,c)
for x,y,c in [(3,9,C[5]),(4,5,C[4]),(6,7,C[0]),(8,4,C[5]),(10,6,C[4]),(12,3,C[5]),(9,11,C[5]),(13,7,C[0]),(5,12,C[0]),(2,11,C[4]),(11,10,C[0]),(12,12,C[3]),(7,13,C[3])]:p.dot(x,y,c)
png('block/cigar_surface.png',p)
p=Pixel('Native16px square cut mouthpiece densely filled with coarse dried tobacco crumbs and curled leaf fragments.',16)
p.rect((0,0,15,15),C[0]);p.rect((1,1,14,14),C[1])
for box,c in [((2,2,4,3),C[4]),((6,1,8,2),C[2]),((10,2,12,3),C[5]),((2,5,3,7),C[2]),((5,4,7,5),C[3]),((9,5,11,6),C[4]),((13,5,14,7),C[2]),((4,7,6,8),C[5]),((8,8,10,9),C[2]),((11,8,13,9),C[3]),((2,10,4,11),C[3]),((6,10,7,12),C[4]),((10,11,12,12),C[5]),((3,13,5,14),C[2]),((8,13,9,14),C[3]),((13,12,14,14),C[2])]:p.rect(box,c)
for x,y,c in [(3,2,C[5]),(6,4,C[4]),(10,5,C[5]),(5,7,C[3]),(8,8,C[3]),(3,10,C[4]),(6,12,C[5]),(11,11,C[3]),(4,13,C[4]),(13,13,C[3])]:p.dot(x,y,c)
png('block/cigar_tobacco.png',p)
p=Pixel('Native16px coarse cool ash and small retained red coals at the consumed cigar end.',16);p.rect((0,0,15,15),ASH[1]);p.rect((2,2,13,13),ASH[2]);
for box,c in [((3,4,5,6),ASH[0]),((9,2,11,4),ASH[3]),((8,9,10,11),ASH[1]),((3,11,5,12),ASH[3]),((11,6,13,8),'#9c492c'),((6,5,8,7),'#c56c32')]:p.rect(box,c)
png('block/cigar_ash.png',p)
p=Pixel('Native16px continuous charcoal/red-orange ember bed; dense glowing fragments wrap the square burning end and its four side bands.',16)
E=['#291915','#4c2018','#76271b','#9e341e','#c64a22','#e46c2d','#f49c43','#ffd16b']
p.rect((0,0,15,15),E[1])
for box,c in [((0,0,5,2),E[3]),((8,0,13,2),E[2]),((2,3,6,5),E[4]),((8,4,11,6),E[5]),((13,3,15,7),E[3]),((0,7,3,10),E[5]),((5,7,8,9),E[2]),((10,8,14,10),E[4]),((2,12,6,15),E[3]),((8,12,11,15),E[5]),((13,12,15,15),E[2])]:p.rect(box,c)
for pts,c in [([(0,4),(2,5),(3,4),(5,4)],E[6]), ([(9,0),(10,1),(12,1)],E[6]), ([(6,8),(7,9),(9,8)],E[4]), ([(11,9),(12,8),(14,9),(15,8)],E[6]), ([(1,13),(3,12),(4,13)],E[5]), ([(8,14),(9,13),(10,14)],E[7])]:p.line(pts,c)
for x,y,c in [(2,4,E[7]),(9,1,E[7]),(9,5,E[7]),(1,8,E[7]),(13,8,E[7]),(4,14,E[6]),(10,13,E[6]),(6,1,E[0]),(7,5,E[0]),(4,10,E[0]),(12,13,E[0])]:p.dot(x,y,c)
png('block/cigar_embers.png',p)
write(R/'art/pixels/cigars-0.28.22.json',grids)
display={ctx:{'rotation':[0,0,0],'translation':[0,0,0],'scale':[.33]*3} for ctx in ['firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand']}
def hand(stage,brightness):
 # The mouth end stays at the palm in every stage; only the burning end recedes.
 mouth=8.5;front=mouth-18+18*stage/8
 def box(lo,hi,tex,uv=[0,0,16,16],emission=0,faces=None):
  e={'from':lo,'to':hi,'faces':{f:{'uv':uv,'texture':'#'+tex} for f in (faces or ['up','down','north','south','east','west'])}}
  if emission:e.update(shade=False,light_emission=emission)
  return e
 body=box([6.5,6.5,front],[9.5,9.5,mouth],'body');body['faces']['south']['texture']='#tobacco';els=[body]
 if brightness:
  els.append(box([6.49,6.49,front-.025],[9.51,9.51,front+.6],'embers',emission=brightness,faces=['north','up','down','east','west']))
 textures={'body':'primitive_survival:block/cigar_surface','tobacco':'primitive_survival:block/cigar_tobacco','ash':'primitive_survival:block/cigar_ash','glow':'primitive_survival:block/clay_pipe_glow','particle':'primitive_survival:block/cigar_surface'}
 if brightness:textures['embers']='primitive_survival:block/cigar_embers'
 return {'textures':textures,'elements':els,'display':display}
def models(name,stage,lit):
 write(A/f'models/item/{name}.json',{'parent':'minecraft:item/generated','textures':{'layer0':f'primitive_survival:item/{name}'}});write(A/f'models/item/{name}_hand.json',hand(stage,5 if lit else 0));held={'type':'minecraft:model','model':f'primitive_survival:item/{name}_hand'}
 if lit:
  write(A/f'models/item/cigar_inhaling_{stage}_hand.json',hand(stage,15));held={'type':'minecraft:condition','property':'minecraft:using_item','on_true':{'type':'minecraft:model','model':f'primitive_survival:item/cigar_inhaling_{stage}_hand'},'on_false':held}
 write(A/f'items/{name}.json',{'model':{'type':'minecraft:select','property':'minecraft:display_context','cases':[{'when':list(display),'model':held}],'fallback':{'type':'minecraft:model','model':f'primitive_survival:item/{name}'}}})
models('cigar',0,False)
for i in range(8):models(f'cigar_lit_{i}',i,True)
write(S/'data/primitive_survival/hand_recipes/cigar.json',{'station':'hand','category':'technology','materials':[{'item':'primitive_survival:dried_tobacco_leaf','count':3},{'item':'primitive_survival:tobacco_powder','count':3}],'tools':[{}],'result':{'item':'primitive_survival:cigar','count':1},'layouts':[[*({'slot':i,'ingredient':1,'count':1} for i in [3,4,5]),*({'slot':i,'ingredient':0,'count':1} for i in [6,7,8])]]})
for lang,name in [('ko_kr','시가'),('en_us','Cigar')]:
 p=A/f'lang/{lang}.json';d=json.loads(p.read_text(encoding='utf8'));d['item.primitive_survival.cigar']=name;write(p,d)
if not CHECK:
 from PIL import Image,ImageDraw
 names=['item/cigar.png']+[f'item/cigar_lit_{i}.png' for i in range(8)]+['block/cigar_surface.png','block/cigar_ash.png','block/cigar_tobacco.png','block/cigar_embers.png']
 preview=Image.new('RGB',(6*150,((len(names)+5)//6)*170),'#252a2f');draw=ImageDraw.Draw(preview)
 for i,name in enumerate(names):
  im=Image.open(A/'textures'/name).convert('RGBA');ox=(i%6)*150+8;oy=(i//6)*170+8;step=4 if im.width==32 else 8
  for y in range(im.height):
   for x in range(im.width):
    c=im.getpixel((x,y));back='#40464d' if (x+y)%2 else '#333940'
    draw.rectangle((ox+x*step,oy+y*step,ox+(x+1)*step-1,oy+(y+1)*step-1),fill=tuple(c[:3]) if c[3] else back)
  draw.text((ox,oy+135),Path(name).stem,fill='#eeeeee')
 preview.save(R/'art/previews/cigars-0.28.22.png')
print('CIGAR2820_RESOURCES_OK native13 textures; six-cell recipe; eight square-prism mouth-anchored stages; same held transforms and5/15 wrapped ember band, no raised flames')
