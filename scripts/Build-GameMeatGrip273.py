"""Point-reflect the two meat icons only in native held contexts; preserve native grip and size."""
from pathlib import Path
import json,sys,copy
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets/primitive_survival'
BASE={'firstperson':dict(rotation=[0,-90,25],translation=[1.13,3.2,1.13],scale=[.68]*3),'thirdperson':dict(rotation=[0,0,0],translation=[0,3,1],scale=[.55]*3)}
for n in ['game_meat','cooked_game_meat']:
 j={'textures':{'layer0':'primitive_survival:item/'+n},'parent':'minecraft:item/generated'};j['display']={}
 for mode,d in BASE.items():
  for side in ['righthand','lefthand']:
   t=copy.deepcopy(d);t['rotation'][2]+=180;j['display'][mode+'_'+side]=t
 p=A/f'models/item/{n}.json'
 if '--check' in sys.argv:assert json.loads(p.read_text())==j,str(p)
 else:p.write_text(json.dumps(j,indent=2)+'\n')
print('GAME_MEAT_GRIP273_OK held contexts8; icon/ground/fixed unchanged; origin/size retained')
