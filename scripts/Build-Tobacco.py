"""Native integer pixel authorship; no resampling, image generation or source-photo conversion."""
from pathlib import Path
import io,json,sys,hashlib
from PIL import Image,ImageDraw
from pixel_art.realistic_items import Pixel,FIRED,UNFIRED_CLAY
R=Path(__file__).resolve().parents[1];RES=R/'src/main/resources';A=RES/'assets/primitive_survival';D=RES/'data/primitive_survival';CHECK='--check' in sys.argv
GREEN=['#263626','#3c5232','#587346','#789254','#9dab68','#bfc98a']
DRY=['#3e3021','#62452a','#876338','#ad8750','#c5a46c','#dfc08b']
POT=['#452620','#563028','#693b31','#7d4639','#83493b','#945344','#9f5949']
HONEY=['#6d390e','#975316','#be781c','#d99a29','#efba44','#f8d46f']
def write(p,data):
 if isinstance(data,(dict,list)):data=(json.dumps(data,ensure_ascii=False,indent=2)+'\n').encode()
 if CHECK:assert p.read_bytes()==data,p
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(data)
def js(path,v):write(RES/path,v)
grids={}
def png(name,p):
 im=p.im;assert im.size in [(32,32),(16,16)]
 colors=sorted(set(im.getdata())-{(0,0,0,0)});assert len(colors)<=24 and all(c[3]==255 for c in colors)
 alphabet='0123456789abcdefghijklmn';pal={'.':'#00000000'}|{alphabet[i]:'#'+bytes(c).hex() for i,c in enumerate(colors)};lookup={tuple(bytes.fromhex(v[1:])):k for k,v in pal.items()}
 rows=[''.join(lookup[im.getpixel((x,y))] for x in range(im.width)) for y in range(im.height)]
 grids[name]={'palette':pal,'rows':rows,'note':p.note};buf=io.BytesIO();im.save(buf,format='PNG');write(A/'textures'/name,buf.getvalue())
def leaf(c):
 p=Pixel('Nicotiana attenuata elongated tapered blade, wavy margins, midrib and paired side veins.')
 p.poly([(4,28),(7,18),(10,12),(15,7),(21,5),(27,3),(28,9),(25,16),(19,21),(12,24),(7,26)],c[0]);p.poly([(6,25),(9,18),(13,12),(19,8),(26,5),(25,12),(21,18),(14,22)],c[2]);p.poly([(9,22),(15,12),(25,6),(22,14),(15,20)],c[3]);p.line([(5,28),(13,19),(25,6)],c[4]);p.line([(12,20),(10,16)],c[1]);p.line([(16,16),(15,11)],c[1]);p.line([(19,13),(19,9)],c[1]);p.line([(13,20),(18,20)],c[1]);p.line([(17,16),(23,15)],c[1]);p.dot(22,9,c[5]);p.dot(10,22,c[5]);return p
def powder():
 from pixel_art.minerals import powder as shared_powder
 p=shared_powder('limestone_powder',DRY[:5]);p.note='Exact common powder banks and alpha silhouette; coarse folded tobacco flakes, fibrous broken edges and fine leaf veins.'
 alpha=p.im.getchannel('A').copy()
 for points,c in [([(6,23),(8,19),(10,20),(9,24)],DRY[3]), ([(11,18),(14,15),(16,16),(14,20)],DRY[4]), ([(17,17),(19,18),(21,21),(18,22)],DRY[1]), ([(10,24),(14,22),(15,24),(12,26)],DRY[2]), ([(20,24),(23,22),(26,24),(23,26)],DRY[3])]:p.poly(points,c)
 for points,c in [([(7,23),(9,20)],DRY[5]), ([(12,18),(15,16)],DRY[5]), ([(18,18),(20,21)],DRY[3]), ([(11,24),(14,23)],DRY[4]), ([(22,25),(24,23)],DRY[5]), ([(17,25),(19,27)],DRY[0])]:p.line(points,c)
 p.im.putalpha(alpha)
 for y in range(32):
  for x in range(32):
   if alpha.getpixel((x,y))==0:p.im.putpixel((x,y),(0,0,0,0))
 assert p.im.getchannel('A').tobytes()==shared_powder('limestone_powder').im.getchannel('A').tobytes()
 return p
def pipe(c,filled=False,lit=False):
 p=Pixel('Reusable clay pipe: long thin tapered mouthpiece, small hollow upright bowl, hand shaped rim.')
 p.poly([(3,25),(18,14),(19,8),(22,6),(28,7),(30,10),(29,19),(26,22),(21,21),(19,18),(5,28),(3,28)],c[0]);p.poly([(4,26),(20,15),(20,10),(27,9),(28,11),(27,19),(24,21),(21,18),(20,16),(5,27)],c[2]);p.line([(5,25),(20,14)],c[4]);p.poly([(21,11),(27,11),(27,17),(25,19),(22,18)],c[3]);p.line([(21,11),(22,17)],c[5]);p.oval((19,6,29,12),c[4]);p.oval((21,8,27,10),c[0]);p.line([(22,7),(26,7)],c[6]);
 if filled:
  p.line([(21,9),(27,9)],DRY[0]);p.line([(22,8),(24,9)],DRY[3]);p.line([(24,8),(26,9)],DRY[2]);p.dot(22,9,DRY[5]);p.dot(25,8,DRY[4]);p.dot(26,10,DRY[1])
 if lit:
  p.dot(23,9,'#b6401e');p.dot(24,9,'#d55924');p.dot(25,8,'#f2ad4d');p.dot(26,9,'#d55924')
 return p
png('item/tobacco_leaf.png',leaf(GREEN));png('item/dried_tobacco_leaf.png',leaf(DRY));png('item/tobacco_powder.png',powder())
p=Pixel('Small native tobacco seeds, six separate dark brown seed grains.');
for x,y in [(8,12),(15,8),(22,13),(10,22),(20,23),(16,17)]:p.poly([(x,y),(x+2,y-1),(x+3,y+1),(x+2,y+3),(x,y+2)],DRY[0]);p.line([(x+1,y),(x+2,y+1)],DRY[3])
png('item/tobacco_seeds.png',p)
for name in ['clay_pipe_surface','clay_pipe_tobacco','clay_pipe_embers']:
 if name=='clay_pipe_surface':
  p=Pixel('Exact original 16px decorated-pot side texture, reused without resampling or recoloring.',16);p.im=Image.open(R/'art/references/raw-large-pot-0.26.1/side.png').convert('RGBA');png('block/'+name+'.png',p);continue
 p=Pixel('Native 16px clay wall or tobacco-filled bowl surface; model UVs use authored opaque pixels.',16)
 p.rect((0,0,15,15),FIRED[3] if name.endswith('surface') else DRY[1])
 for box,c in [((0,0,15,2),FIRED[5]),((0,3,1,15),FIRED[4]),((14,3,15,15),FIRED[2]),((3,6,4,8),FIRED[4]),((10,12,12,13),FIRED[2])]:
  if name.endswith('surface'):p.rect(box,c)
 if not name.endswith('surface'):
  for line,c in [([(2,3),(5,5)],DRY[3]),([(9,2),(11,4)],DRY[4]),([(3,11),(7,9)],DRY[2]),([(10,10),(12,13)],DRY[3])]:p.line(line,c)
  for points,c in [([(1,7),(4,6),(5,8),(2,9)],DRY[2]),([(7,1),(9,2),(8,5),(6,4)],DRY[3]),([(9,8),(13,7),(14,10),(11,11)],DRY[2]),([(5,12),(8,11),(9,14),(6,15)],DRY[3])]:p.poly(points,c)
  for points,c in [([(2,7),(4,8)],DRY[4]),([(7,2),(8,4)],DRY[5]),([(10,9),(13,8)],DRY[4]),([(6,13),(8,14)],DRY[4]),([(1,13),(3,12)],DRY[0])]:p.line(points,c)
 if name.endswith('embers'):p.line([(7,6),(9,7)],'#d55924');p.dot(8,6,'#f2ad4d')
 png('block/'+name+'.png',p)
p=Pixel('Separate binary-alpha coal patches only; ambient leaves stay dark while these coals glow during inhalation.',16)
for box,c in [((6,5,8,6),'#82341f'),((7,6,9,7),'#d55924'),((8,6,8,6),'#f2ad4d'),((3,10,4,11),'#a94424'),((11,3,12,4),'#d55924'),((12,3,12,3),'#f2ad4d')]:p.rect(box,c)
png('block/clay_pipe_glow.png',p)
for name,c,fill,lit in [('unfired_clay_pipe',UNFIRED_CLAY,False,False),('clay_pipe',POT,False,False),('clay_pipe_filled',POT,True,False),('clay_pipe_lit',POT,True,True)]:png('item/'+name+'.png',pipe(c,fill,lit))
# Preserve every glass-shell pixel. Author the honey silhouette only inside the existing vessel.
p=Pixel('Existing approved glass bottle shell, amber honey visible inside the same body.');p.im=Image.open(A/'textures/item/glass_bottle.png').convert('RGBA');p.d=ImageDraw.Draw(p.im)
p.poly([(11,18),(21,18),(23,21),(22,27),(19,29),(12,29),(9,26),(9,21)],HONEY[1]);p.poly([(11,20),(21,20),(22,23),(21,26),(18,28),(12,27),(10,25),(10,22)],HONEY[3]);p.line([(11,18),(20,18),(22,19)],HONEY[5]);p.line([(12,21),(12,24)],HONEY[4]);p.dot(20,25,HONEY[2]);png('item/honey_bottle.png',p)
for stage in range(4):
 p=Pixel('Native 16px tobacco crop; upright stem, alternating lanceolate leaves and pale tubular mature flowers.',16)
 top=[12,8,4,1][stage];p.line([(8,15),(8,top)],GREEN[1]);p.line([(9,15),(9,top)],GREEN[3])
 for x,y,dx in [(8,13,-5),(9,11,5),(8,8,-4),(9,6,4),(8,4,-3)][:stage+2]:
  if y<top:continue
  p.poly([(x,y),(x+dx,y-3),(x+dx,y-1),(x+(1 if dx>0 else -1),y+1)],GREEN[2]);p.line([(x,y),(x+dx,y-2)],GREEN[4])
 if stage==3:
  p.line([(8,3),(5,1)],GREEN[2]);p.line([(9,4),(12,2)],GREEN[2]);p.rect((4,0,6,1),'#dedac0');p.rect((11,1,13,2),'#dedac0');p.dot(5,0,'#f2efd6');p.dot(12,1,'#f2efd6')
 png(f'block/tobacco_stage_{stage}.png',p)
p=Pixel('Movement buff icon: small tobacco leaf with two forward motion strokes.',16);p.poly([(3,13),(4,6),(9,2),(13,2),(12,7),(8,11)],GREEN[2]);p.line([(4,12),(11,4)],GREEN[5]);p.line([(1,5),(3,5)],DRY[4]);p.line([(0,8),(2,8)],DRY[4]);png('mob_effect/tobacco_focus.png',p)
write(R/'art/pixels/tobacco-0.28.20.json',grids)
if not CHECK:
 preview=Image.new('RGBA',(8*160,3*160),'#b3b3ad')
 for i,name in enumerate(grids):
  im=Image.open(A/'textures'/name);d=ImageDraw.Draw(preview);ox=i%8*160;oy=i//8*160
  for y in range(im.height):
   for x in range(im.width):
    c=im.getpixel((x,y))
    if c[3]:d.rectangle((ox+x*4,oy+y*4,ox+x*4+3,oy+y*4+3),fill=c)
  d.text((ox,oy+132),Path(name).stem,fill='black')
 preview.save(R/'art/previews/tobacco-0.28.20.png')
# GUI sprites and a small hollow three-dimensional bowl/stem for hands.
for name in ['tobacco_leaf','dried_tobacco_leaf','tobacco_powder','tobacco_seeds','unfired_clay_pipe','clay_pipe','clay_pipe_filled','clay_pipe_lit','honey_bottle']:
 js(Path('assets/primitive_survival/models/item')/(name+'.json'),{'parent':'minecraft:item/generated','textures':{'layer0':'primitive_survival:item/'+name}})
 model={'type':'minecraft:model','model':'primitive_survival:item/'+name}
 if name.startswith('clay_pipe'):
  model={'type':'minecraft:select','property':'minecraft:display_context','cases':[{'when':['firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand'],'model':{'type':'minecraft:model','model':'primitive_survival:item/'+name+'_hand'}}],'fallback':model}
  def cuboid(lo,hi,texture='clay'):
   return {'from':lo,'to':hi,'faces':{f:{'uv':([1,0,15,16] if texture=='clay' else [0,0,16,16]),'texture':'#'+texture} for f in ['up','down','north','south','east','west']}}
  # Four thin walls form a genuine 1x1 open bore all the way from the lip to the bowl.
  boxes=[([5,7,5],[11,8,11]),([5,8,5],[6,13,11]),([10,8,5],[11,13,11]),([6,8,5],[10,13,6]),
         ([6,8,10],[7.5,13,11]),([8.5,8,10],[10,13,11]),([7.5,8,10],[8.5,9.5,11]),([7.5,10.5,10],[8.5,13,11]),
         ([6.5,8.5,11],[7.5,11.5,22]),([8.5,8.5,11],[9.5,11.5,22]),([7.5,8.5,11],[8.5,9.5,22]),([7.5,10.5,11],[8.5,11.5,22])]
  elements=[cuboid(lo,hi) for lo,hi in boxes]
  if name!='clay_pipe':
   for lo,hi in [([6,12.5,6],[10,12.65,10]),([6.5,12.65,6.5],[8,12.95,8]),([8,12.65,7],[9.5,13.05,9.5]),([6.5,12.65,8.5],[8,12.9,9.5])]:elements.append(cuboid(lo,hi,'fill'))
  textures={'clay':'primitive_survival:block/clay_pipe_surface','fill':'primitive_survival:block/'+('clay_pipe_embers' if name.endswith('_lit') else 'clay_pipe_tobacco'),'glow':'primitive_survival:block/clay_pipe_glow','particle':'primitive_survival:block/clay_pipe_surface'}
  display={ctx:{'rotation':[0,0,0],'translation':[0,0,0],'scale':[.33,.33,.33]} for ctx in ['firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand']}
  def hand_model(brightness=0):
   result={'textures':textures,'elements':list(elements),'display':display}
   if brightness:
    result['elements'].append({'from':[6,13.1,6],'to':[10,13.1,10],'shade':False,'light_emission':brightness,'faces':{'up':{'uv':[0,0,16,16],'texture':'#glow'}}})
    # Tiny raised coals have glowing sides as well as tops, visible at mouth height.
    for lo,hi,uv in [([7,13.05,7],[7.5,13.4,7.5],[7,6,9,8]),([8.5,13.05,8.5],[9,13.35,9],[11,3,13,5])]:
     result['elements'].append({'from':lo,'to':hi,'shade':False,'light_emission':brightness,'faces':{f:{'uv':uv,'texture':'#glow'} for f in ['up','down','north','south','east','west']}})
   return result
  js(Path('assets/primitive_survival/models/item')/(name+'_hand.json'),hand_model(5 if name.endswith('_lit') else 0))
  if name.endswith('_lit'):
   js(Path('assets/primitive_survival/models/item/clay_pipe_inhaling_hand.json'),hand_model(15))
   model['cases'][0]['model']={'type':'minecraft:condition','property':'minecraft:using_item','on_true':{'type':'minecraft:model','model':'primitive_survival:item/clay_pipe_inhaling_hand'},'on_false':model['cases'][0]['model']}
 if name!='honey_bottle':js(Path('assets/primitive_survival/items')/(name+'.json'),{'model':model})
js(Path('assets/minecraft/models/item/honey_bottle.json'),{'parent':'minecraft:item/generated','textures':{'layer0':'primitive_survival:item/honey_bottle'}})
for stage in range(4):js(Path('assets/primitive_survival/models/block')/f'tobacco_stage_{stage}.json',{'parent':'minecraft:block/cross','textures':{'cross':f'primitive_survival:block/tobacco_stage_{stage}'},'render_type':'minecraft:cutout'})
js(Path('assets/primitive_survival/blockstates/tobacco_crop.json'),{'variants':{f'age={n}':{'model':f'primitive_survival:block/tobacco_stage_{[0,0,1,1,2,2,2,3][n]}'} for n in range(8)}})
js(Path('data/primitive_survival/worldgen/feature/wild_tobacco.json'),{'type':'primitive_survival:wild_tobacco'})
js(Path('data/primitive_survival/worldgen/placed_feature/wild_tobacco.json'),{'feature':'primitive_survival:wild_tobacco','placement':[{'type':'minecraft:count','count':12},{'type':'minecraft:in_square'},{'type':'minecraft:heightmap','heightmap':'MOTION_BLOCKING'},{'type':'minecraft:biome'}]})
mature={'type':'minecraft:match_block','blocks':'primitive_survival:tobacco_crop','state':{'age':'7'}}
js(Path('data/primitive_survival/loot_table/blocks/tobacco_crop.json'),{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'primitive_survival:tobacco_seeds'}]},{'rolls':1,'condition':mature,'entries':[{'type':'minecraft:item','name':'primitive_survival:tobacco_leaf','modifier':{'type':'minecraft:set_count','count':2}}]},{'rolls':1,'condition':mature,'entries':[{'type':'minecraft:item','name':'primitive_survival:tobacco_seeds'}]}]})
def recipe(name,inputs,result,station='hand',**extra):
 row={'station':station,'category':'technology','materials':[{'item':x,'count':n} for x,n in inputs],'tools':[{}],'result':{'item':'primitive_survival:'+result,'count':1},**extra};js(Path('data/primitive_survival/hand_recipes')/(name+'.json'),row)
recipe('unfired_clay_pipe',[('minecraft:clay_ball',4)],'unfired_clay_pipe',layouts=[[{'slot':s,'ingredient':0,'count':1} for s in [5,6,7,8]]])
recipe('tobacco_powder',[('primitive_survival:dried_tobacco_leaf',1)],'tobacco_powder',shapeless=True)
for name,source,target in [('clay_pipe_firing','unfired_clay_pipe','clay_pipe'),('dry_tobacco_leaf','tobacco_leaf','dried_tobacco_leaf')]:js(Path('data/primitive_survival/recipe')/(name+'.json'),{'type':'minecraft:smelting','ingredient':'primitive_survival:'+source,'result':{'id':'primitive_survival:'+target,'count':1},'experience':.1,'cookingtime':200})
ko={'tobacco_leaf':'담뱃잎','dried_tobacco_leaf':'말린 담뱃잎','tobacco_powder':'담뱃잎 가루','tobacco_seeds':'담배 씨앗','unfired_clay_pipe':'굽지 않은 점토 파이프','clay_pipe':'점토 파이프'}
for lang in ['ko_kr','en_us']:
 p=A/'lang'/f'{lang}.json';d=json.loads(p.read_text(encoding='utf8'));d.update({'item.primitive_survival.'+n:(v if lang=='ko_kr' else n.replace('_',' ').title()) for n,v in ko.items()});d.update({'block.primitive_survival.tobacco_crop':'담배 (Nicotiana attenuata)' if lang=='ko_kr' else 'Tobacco (Nicotiana attenuata)','effect.primitive_survival.tobacco_focus':'담배의 집중' if lang=='ko_kr' else 'Tobacco Focus','primitive.pipe.fuel':'담배 잔량: %s%%' if lang=='ko_kr' else 'Tobacco remaining: %s%%','primitive.pipe.lit':'점화됨' if lang=='ko_kr' else 'Lit','primitive.pipe.unlit':'불이 꺼짐' if lang=='ko_kr' else 'Unlit','primitive.pipe.guide':'보조 손 가루로 충전 · 점화 도구 소지 후 우클릭 점화 · 유지해 흡입' if lang=='ko_kr' else 'Offhand powder to fill; carry ignition and use to light; hold use to inhale'});write(p,d)
print('TOBACCO_NATIVE_PIXELS_AND_RESOURCES_OK',len(grids),'textures')
