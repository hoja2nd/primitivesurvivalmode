"""Native shelf models and exact single-species hand recipes; no texture conversion."""
from pathlib import Path
import json,sys
ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/primitive_survival'
DATA=ROOT/'src/main/resources/data/primitive_survival'
WOODS=['oak','spruce','birch','jungle','acacia','dark_oak','mangrove','cherry','pale_oak','poplar','bamboo','crimson','warped','pine','willow','yew']
AVAILABLE=[w for w in WOODS if w not in ['pale_oak','crimson','warped','bamboo']]
KO=['참나무','가문비나무','자작나무','정글나무','아카시아나무','짙은 참나무','맹그로브나무','벚나무','창백한 참나무','포플러나무','대나무','진홍빛','뒤틀린','소나무','버드나무','주목나무']
def write(p,j):
    expected=json.dumps(j,ensure_ascii=False,indent=2)+'\n'
    if '--check' in sys.argv:assert p.read_text(encoding='utf-8')==expected,p
    else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(expected.encode('utf-8'))
for wood in WOODS:
    ns='primitive_survival' if wood in ['pine','willow','yew'] else 'minecraft'
    name=wood+'_record_shelf';plank=ns+':'+wood+'_planks'
    write(ASSETS/'models/block'/f'{name}.json',{'parent':'minecraft:block/orientable','textures':{'front':'primitive_survival:block/'+name+'_front','side':ns+':block/'+wood+'_planks','top':ns+':block/'+wood+'_planks'}})
    write(ASSETS/'blockstates'/f'{name}.json',{'variants':{'facing='+f:{'model':'primitive_survival:block/'+name,**({'y':y} if y else {})} for f,y in [('north',0),('east',90),('south',180),('west',270)]}})
    write(ASSETS/'items'/f'{name}.json',{'model':{'type':'minecraft:model','model':'primitive_survival:block/'+name}})
    recipe=DATA/'hand_recipes/records'/f'{name}.json'
    if wood == 'pale_oak':
        assert not recipe.exists(), recipe
    else:
        row={'book_linked_variants':True,'category':'building','station':'hand','materials':[{'item':plank,'count':6},{'item':'primitive_survival:metal_nail','count':2}],'tools':[{}],'result':{'item':'primitive_survival:'+name,'count':1},'layouts':[[{'slot':slot,'ingredient':0,'count':1} for slot in [1,3,5,6,7,8]]+[{'slot':slot,'ingredient':1,'count':1} for slot in [0,2]]]}
        if wood not in AVAILABLE:row['book_hidden']=True
        if wood in ('crimson','warped'):row['requires_nether_visit']=True
        write(recipe,row)
    write(DATA/'loot_table/blocks'/f'{name}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'primitive_survival:'+name}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
p=DATA/'recipe_book/order.json';j=json.loads(p.read_text(encoding='utf-8'));groups=j['interchangeable_variants'];group={'label':'primitive.recipe.record_shelf','recipes':['primitive_survival:records/'+w+'_record_shelf' for w in AVAILABLE+['crimson','warped']],'cycle_recipe':True};index=next((i for i,g in enumerate(groups) if g['label']=='primitive.recipe.record_shelf'),None)
if index is None:groups.append(group)
else:groups[index]=group
write(p,j)
for lang in ['ko_kr','en_us']:
    p=ASSETS/'lang'/f'{lang}.json';j=json.loads(p.read_text(encoding='utf-8'));j['primitive.recipe.record_shelf']='기록 보관대' if lang=='ko_kr' else 'Record Shelf'
    for wood,ko in zip(WOODS,KO):j['block.primitive_survival.'+wood+'_record_shelf']=(ko+' 기록 보관대') if lang=='ko_kr' else wood.replace('_',' ').title()+' Record Shelf'
    write(p,j)

p=ROOT/"src/main/resources/data/minecraft/tags/block/mineable/axe.json";j=json.loads(p.read_text());j["values"] += ["primitive_survival:"+w+"_record_shelf" for w in WOODS if "primitive_survival:"+w+"_record_shelf" not in j["values"]];write(p,j)
