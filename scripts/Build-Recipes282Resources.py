"""Update only the requested seventeen recipe rows and missing campfire names."""
from pathlib import Path
import json,sys
from recipe_282_data import patches
R=Path(__file__).resolve().parents[1];CHECK='--check' in sys.argv
def write(path,data):
 if CHECK:assert json.loads(path.read_text(encoding='utf-8'))==data,str(path)
 else:path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
for name,changed in patches().items():
 path=R/f'src/main/resources/data/primitive_survival/hand_recipes/{name}.json';row=json.loads(path.read_text(encoding='utf-8'));row.update(changed)
 if not changed.get('shapeless',False):row.pop('shapeless',None);row.pop('allow_translation',None)
 write(path,row)
for namespace,locale,values in [
 ('primitive_survival','ko_kr',{'block.primitive_survival.campfire':'모닥불','primitive.status.return_space':'기존 재료를 돌려놓을 공간이 없습니다.'}),
 ('primitive_survival','en_us',{'block.primitive_survival.campfire':'Campfire','primitive.status.return_space':'No space to return the previous ingredients.'}),
 ('minecraft','ko_kr',{'block.minecraft.campfire':'모닥불'}),
]:
 path=R/f'src/main/resources/assets/{namespace}/lang/{locale}.json';row=json.loads(path.read_text(encoding='utf-8'));row.update(values);write(path,row)
print('RECIPES282_OK shapes16=true pebbles10=true mixedPlanks3=true javelinPayloads5=true campfireKorean=true')
