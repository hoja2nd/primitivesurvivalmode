"""The existing bowl stays unfired; add its exact silhouette in the shared fired palette."""
from pathlib import Path
import json,sys
from PIL import Image
from pixel_art.realistic_items import UNFIRED_CLAY,FIRED
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets/primitive_survival';D=R/'src/main/resources/data/primitive_survival';CHECK='--check' in sys.argv
def read(p):return json.loads(p.read_text(encoding='utf8'))
def write(p,j):
 if CHECK:assert read(p)==j,str(p)
 else:p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(j,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
write(A/'models/item/fired_bowl.json',{'parent':'minecraft:item/generated','textures':{'layer0':'primitive_survival:item/fired_bowl'}})
write(A/'items/fired_bowl.json',{'model':{'type':'minecraft:model','model':'primitive_survival:item/fired_bowl'}})
write(D/'recipe/clay_bowl_firing.json',{'type':'minecraft:smelting','ingredient':'primitive_survival:clay_bowl','result':{'id':'primitive_survival:fired_bowl','count':1},'experience':.1,'cookingtime':200})
for locale,names in [('ko_kr',['굽지 않은 점토그릇','점토그릇']),('en_us',['Unfired Clay Bowl','Clay Bowl'])]:
 p=A/f'lang/{locale}.json';j=read(p)
 for name,value in zip(['clay_bowl','fired_bowl'],names):j['item.primitive_survival.'+name]=value
 write(p,j)
p=D/'creative/order.json';j=read(p);group=j['groups']['fire_and_pottery'];group=[n for n in group if n!='primitive_survival:fired_bowl'];group.insert(group.index('primitive_survival:clay_bowl')+1,'primitive_survival:fired_bowl');j['groups']['fire_and_pottery']=group;write(p,j)
if CHECK:
 raw=Image.open(A/'textures/item/clay_bowl.png').convert('RGBA');fired=Image.open(A/'textures/item/fired_bowl.png').convert('RGBA');assert raw.size==fired.size==(32,32)
 palette={tuple(bytes.fromhex(a[1:]+'ff')):tuple(bytes.fromhex(b[1:]+'ff')) for a,b in zip(UNFIRED_CLAY,FIRED)};palette[(0,0,0,0)]=(0,0,0,0)
 assert all(fired.getpixel((x,y))==palette[raw.getpixel((x,y))] for y in range(32) for x in range(32)),'Fired bowl must retain every authored pixel and alpha'
 row=read(D/'hand_recipes/clay_bowl.json');assert row['result']=={'item':'primitive_survival:clay_bowl','count':1} and row['materials']==[{'item':'minecraft:clay_ball','count':3}]
print('BOWL2714_RESOURCES_OK rawBowlPreserved=true exactFiredPalette=true nativeSmelting200=true localizedNames=true')
