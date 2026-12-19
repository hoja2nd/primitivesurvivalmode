"""All raw-herb subsets share one infusion item; no finished-medicine mixing recipe."""
from pathlib import Path
import argparse,itertools,json
ROOT=Path(__file__).resolve().parents[1];DATA=ROOT/'src/main/resources/data/primitive_survival';P='primitive_survival:'
HERBS=['chili','tea','coca','ginseng','willow','reishi']
ITEMS=[P+'chili',P+'tea_leaves',P+'coca_leaves',P+'ginseng',P+'willow_bark','minecraft:shelf_mushroom']
def infusion(herbs, items, ultimate=False):
    ingredients = [P+'neutral_spirit', *items]
    slots = [4,0,1,2,3,5,6,7]
    row = dict(station='hand',category='technology',
               materials=[dict(item=item,count=1) for item in ingredients],tools=[{}],
               result=dict(item=P+('ultimate_potion' if ultimate else 'stimulant_liquor'),count=1),
               layouts=[[dict(slot=slots[i],ingredient=i,count=1) for i in range(len(ingredients))]],
               herbs=herbs,shapeless=True)
    if ultimate:
        row['recipe_label']='item.primitive_survival.ultimate_potion'
    else:
        row.update(duration=600,legacy_station='fermentation_vat')
    return row


def expected():
    for n in range(1,len(HERBS)+1):
        for indices in itertools.combinations(range(len(HERBS)),n):
            herbs=[HERBS[i] for i in indices]
            yield 'infuse_'+'_'.join(herbs),infusion(herbs,[ITEMS[i] for i in indices])
    yield 'nether_wart',infusion(['nether_wart'],['minecraft:nether_wart'])
    yield 'ultimate',infusion([*HERBS,'nether_wart'],[*ITEMS,'minecraft:nether_wart'],ultimate=True)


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
    print('INFUSIONS2838_OK 64 direct raw-herb infusions + one seven-herb ultimate; finished medicine never an input')
if __name__=='__main__':
    p=argparse.ArgumentParser();p.add_argument('--check',action='store_true');build(p.parse_args().check)
