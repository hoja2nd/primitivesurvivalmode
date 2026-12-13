"""Keep the approved bronze body/UVs; replace only the old fire planes with the shared wick flame."""
from pathlib import Path
import json,sys
R=Path(__file__).resolve().parents[1];A=R/'src/main/resources/assets/primitive_survival';P='primitive_survival:';CHECK='--check' in sys.argv
def write(path,value):
 if CHECK:assert json.loads(path.read_text(encoding='utf8'))==value,path
 else:path.write_text(json.dumps(value,indent=2)+'\n',encoding='utf8')
for n in ['bronze_lantern_lit','bronze_lantern_hanging_lit']:
 path=A/f'models/block/{n}.json';model=json.loads((A/f'models/block/{n.removesuffix("_lit")}.json').read_text(encoding='utf8'))
 write(path,model)
body={'type':'minecraft:model','model':P+'block/bronze_lantern_lit'}
def composite(first):return {'type':'minecraft:composite','models':[body,{'type':'minecraft:special','base':P+'block/bronze_lantern_lit','model':{'type':P+'bronze_lantern_flame','first_person':first}}]}
write(A/'items/bronze_lantern_lit.json',{'model':{'type':'minecraft:select','property':'minecraft:display_context','cases':[{'when':['firstperson_righthand','firstperson_lefthand'],'model':composite(True)}],'fallback':composite(False)}})
print('BELT_LANTERN_RESOURCES_OK approved body/UVs; only old fire planes replaced with the shared flame')
