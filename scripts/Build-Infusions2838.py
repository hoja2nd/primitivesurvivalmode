"""All raw-herb subsets share one infusion item; no finished-medicine mixing recipe."""
from pathlib import Path
import argparse,itertools,json
ROOT=Path(__file__).resolve().parents[1];DATA=ROOT/'src/main/resources/data/primitive_survival';P='primitive_survival:'
HERBS=['chili','tea','coca','ginseng','willow','reishi']
ITEMS=[P+'chili',P+'tea_leaves',P+'coca_leaves',P+'ginseng',P+'willow_bark','minecraft:shelf_mushroom']
def expected():
    for n in range(1,7):
        for indices in itertools.combinations(range(6),n):
            herbs=[HERBS[i] for i in indices];name='ultimate' if n==6 else 'infuse_'+'_'.join(herbs)
            row=dict(station='hand',category='technology',materials=[dict(item=P+'neutral_spirit',count=1)]+[dict(item=ITEMS[i],count=1) for i in indices],tools=[{}],result=dict(item=P+('ultimate_potion' if n==6 else 'stimulant_liquor'),count=1),layouts=[[dict(slot=slot,ingredient=i,count=1) for i,slot in enumerate([4,0,1,2,3,5,6][:n+1])]],herbs=herbs,shapeless=True)
            if n<6:row.update(duration=600,legacy_station='fermentation_vat')
            if name=='ultimate':
                yield 'nether_wart',dict(station='hand',category='technology',
                    materials=[dict(item=P+'neutral_spirit',count=1),dict(item='minecraft:nether_wart',count=1)],
                    tools=[{}],result=dict(item=P+'stimulant_liquor',count=1),
                    layouts=[[dict(slot=4,ingredient=0,count=1),dict(slot=0,ingredient=1,count=1)]],
                    herbs=['nether_wart'],shapeless=True,duration=600,legacy_station='fermentation_vat')
            yield name,row
def build(check=False):
    ids=[]
    for name,row in expected():
        path=DATA/f'hand_recipes/brewing/{name}.json';ids.append(P+'brewing/'+name)
        if check:assert json.loads(path.read_text())==row,name
        else:path.write_text(json.dumps(row,indent=2)+'\n')
    path=DATA/'recipe_book/order.json';order=json.loads(path.read_text())
    groups=[g for g in order['groups'] if any(s.startswith(P+'brewing/infuse_') or s==P+'brewing/ultimate' for s in g['recipes'])];assert len(groups)==1
    if check:assert groups[0]['recipes']==ids
    else:groups[0]['name']='herbal_infusions';groups[0]['recipes']=ids;path.write_text(json.dumps(order,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    for lang,name in [('ko_kr','담금주'),('en_us','Herbal Infusion')]:
        path=ROOT/f'src/main/resources/assets/primitive_survival/lang/{lang}.json';data=json.loads(path.read_text(encoding='utf-8'))
        for key in ('item.primitive_survival.stimulant_liquor','item.primitive_survival.restorative_liquor'):
            if check:assert data[key]==name
            else:data[key]=name
        if not check:path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print('INFUSIONS2838_OK 63 direct raw-herb infusions + one six-herb ultimate; finished medicine never an input')
if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--check',action='store_true');build(p.parse_args().check)
