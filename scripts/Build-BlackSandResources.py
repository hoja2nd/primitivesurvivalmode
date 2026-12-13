"""0.27.2: exact color-only native sand/common powder derivatives and additive resources."""
from pathlib import Path
from PIL import Image,ImageDraw
import hashlib,json,sys
from pixel_art.black_sand import SAND_COLORS,POWDER_COLORS
R=Path(__file__).resolve().parents[1];CHECK='--check' in sys.argv;NS='primitive_survival:'
S=R/'src/main/resources';D=S/'data/primitive_survival';A=S/'assets/primitive_survival'
def put(path,value):
 text=json.dumps(value,ensure_ascii=False,indent=2)+'\n'
 if CHECK:assert json.loads(path.read_text(encoding='utf8'))==value,str(path)
 else:path.parent.mkdir(parents=True,exist_ok=True);path.write_text(text,encoding='utf8')
def append(path,values):
 value=json.loads(path.read_text(encoding='utf8')) if path.exists() else {'replace':False,'values':[]}
 for v in values:
  if CHECK:assert v in value['values'],(path,v)
  elif v not in value['values']:value['values'].append(v)
 if not CHECK:put(path,value)
def recolor(source,target,colors,name):
 original=source.read_bytes();im=Image.open(source).convert('RGBA');palette=sorted(set(im.getdata())-{(0,0,0,0)})
 assert len(palette)==len(colors);mapping=dict(zip(palette,colors));mapping[(0,0,0,0)]=(0,0,0,0)
 out=Image.new('RGBA',im.size)
 for y in range(im.height):
  for x in range(im.width):out.putpixel((x,y),mapping[im.getpixel((x,y))])
 assert len(set(out.getdata()))==len(set(im.getdata()))
 archive=R/f'art/{"block-source" if im.width==16 else "source"}/{name}-0.27.2.png'
 if CHECK:
  for p in [target,archive]:assert Image.open(p).convert('RGBA').tobytes()==out.tobytes(),str(p)
 else:
  for p in [target,archive]:p.parent.mkdir(parents=True,exist_ok=True);out.save(p)
 assert source.read_bytes()==original
 return out,dict(source=source.relative_to(R).as_posix(),sourceSHA256=hashlib.sha256(original).hexdigest(),output=target.relative_to(R).as_posix(),size=list(im.size),palette=[dict(source=list(k),target=list(v)) for k,v in mapping.items()],rows=[[list(out.getpixel((x,y))) for x in range(out.width)] for y in range(out.height)])
sand,sand_manifest=recolor(R/'art/references/black-sand-0.27.2/native-sand-26.3.png',A/'textures/block/black_sand.png',SAND_COLORS,'black_sand')
powder,powder_manifest=recolor(A/'textures/item/limestone_powder.png',A/'textures/item/hematite_powder.png',POWDER_COLORS,'hematite_powder')
put(R/'art/pixels/black-sand-0.27.2.json',dict(method='User-requested bijective color substitution only; exact original coordinates and alpha',assets=[sand_manifest,powder_manifest]))
put(A/'blockstates/black_sand.json',{'variants':{'':{'model':NS+'block/black_sand'}}})
put(A/'models/block/black_sand.json',{'parent':'minecraft:block/cube_all','textures':{'all':NS+'block/black_sand'}})
put(A/'items/black_sand.json',{'model':{'type':'minecraft:model','model':NS+'block/black_sand'}})
put(A/'models/item/hematite_powder.json',{'parent':'minecraft:item/generated','textures':{'layer0':NS+'item/hematite_powder'}})
put(A/'items/hematite_powder.json',{'model':{'type':'minecraft:model','model':NS+'item/hematite_powder'}})
put(D/'loot_table/blocks/black_sand.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':NS+'black_sand'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
for kind,tag in [('block','sand'),('block','mineable/shovel'),('item','sand')]:append(S/f'data/minecraft/tags/{kind}/{tag}.json',[NS+'black_sand'])
append(D/'tags/item/pouch_materials.json',[NS+'hematite_powder'])
for lang,values in [('ko_kr',{'block.primitive_survival.black_sand':'검은 모래','item.primitive_survival.hematite_powder':'적철석 가루'}),('en_us',{'block.primitive_survival.black_sand':'Black Sand','item.primitive_survival.hematite_powder':'Hematite Powder'})]:
 path=A/f'lang/{lang}.json';d=json.loads(path.read_text(encoding='utf8'))
 if CHECK:
  for k,v in values.items():assert d.get(k)==v,(lang,k)
 else:d.update(values);put(path,d)
recipe=json.loads((D/'recipe/iron_sand_smelting.json').read_text(encoding='utf8'));recipe['ingredient']=NS+'hematite_powder';put(D/'recipe/hematite_powder_smelting.json',recipe)
put(D/'worldgen/feature/black_sand.json',dict(type=NS+'black_sand',cell_rarity=3,minimum_radius=2,maximum_radius=4,maximum_depth=2))
put(D/'worldgen/placed_feature/black_sand.json',{'feature':NS+'black_sand','placement':[{'type':'minecraft:biome'}]})
put(D/'panning/loot.json',{'byproducts':[{'item':NS+'iron_sand','count':1,'chance':.2},{'item':NS+'placer_gold','count':1,'chance':.02},{'item':'minecraft:gold_nugget','count':1,'chance':.005}],'red_sand_byproducts':[{'item':NS+'hematite_powder','count':1,'chance':.05},{'item':NS+'placer_gold','count':1,'chance':.01},{'item':'minecraft:gold_nugget','count':1,'chance':.0025}],'black_sand_byproducts':[{'item':NS+'iron_sand','count':1,'chance':.3},{'item':NS+'placer_gold','count':1,'chance':.04},{'item':'minecraft:gold_nugget','count':1,'chance':.01}]})
for path in [D/'hand_recipes/glass_batch.json']:
 value=json.loads(path.read_text(encoding='utf8'));ingredient=value['materials'][0]
 if ingredient.get('tag')=='minecraft:sand':
  assert NS+'black_sand' in json.loads((R/'src/main/resources/data/minecraft/tags/item/sand.json').read_text())['values']
 else:
  options=ingredient['items']
  if CHECK:assert NS+'black_sand' in options
  elif NS+'black_sand' not in options:options.append(NS+'black_sand');put(path,value)
path=D/'creative/order.json';value=json.loads(path.read_text(encoding='utf8'))
for group,item,before in [('metals','hematite_powder','iron_sand'),('wood_and_stone','black_sand','fine_sandstone')]:
 items=value['groups'][group]
 if CHECK:assert NS+item in items
 elif NS+item not in items:items.insert(items.index(NS+before),NS+item)
if not CHECK:put(path,value)
if not CHECK:
 preview=Image.new('RGB',(1056,568),(37,35,32));draw=ImageDraw.Draw(preview)
 for i,tile in enumerate([Image.open(R/'art/references/black-sand-0.27.2/native-sand-26.3.png'),sand,Image.open(A/'textures/item/limestone_powder.png'),powder]):
  scale=16 if tile.width==16 else 8;offset=(i%2)*528+8;top=(i//2)*280+24;tile=tile.convert('RGBA')
  for y in range(tile.height):
   for x in range(tile.width):
    c=tile.getpixel((x,y))
    if c[3]:draw.rectangle((offset+x*scale,top+y*scale,offset+(x+1)*scale-1,top+(y+1)*scale-1),fill=c[:3])
 draw.text((8,6),'Native sand | Color-only black sand',fill='white');draw.text((8,286),'Common powder | Color-only hematite powder',fill='white');preview.save(R/'art/preview-black-sand-0.27.2.png')
print('BLACK_SAND272_RESOURCES_OK native16/common32 color-only; source pixels/alpha preserved; three panning tables; same iron smelting; native tags/loot/creative/pouch/glass')
