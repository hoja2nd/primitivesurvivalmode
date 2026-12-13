"""Native amethyst block models/loot/tags, with only crystal IDs and colours substituted."""
from pathlib import Path
from zipfile import ZipFile
import argparse,json
from pixel_art.quartz_geodes_2855 import NAMES
ROOT=Path(__file__).resolve().parents[1];RES=ROOT/'src/main/resources'
parser=argparse.ArgumentParser();parser.add_argument('--check',action='store_true');args=parser.parse_args()
client=next(p for p in (ROOT/'.gradle/loom-cache/minecraftMaven').rglob('*.jar') if 'clientOnly' in p.name and 'sources' not in p.name)
common=next(p for p in (ROOT/'.gradle/loom-cache/minecraftMaven').rglob('*.jar') if 'common' in p.name and 'sources' not in p.name)
ids={'minecraft:'+k:'primitive_survival:'+v for k,v in NAMES.items()}
def remap(v):
    if isinstance(v,dict):return {k:remap(x) for k,x in v.items()}
    if isinstance(v,list):return [remap(x) for x in v]
    if isinstance(v,str):
        if v=='minecraft:amethyst_shard':return 'minecraft:quartz'
        for old,new in NAMES.items():
            for prefix in ['', 'block/','item/','blocks/']:
                if v=='minecraft:'+prefix+old:return 'primitive_survival:'+prefix+new
    return v
def write(name,data):
    p=RES/name;raw=json.dumps(data,ensure_ascii=False,indent=2)+'\n'
    if args.check:assert json.loads(p.read_text())==data,name
    else:p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(raw.encode('utf8'))
with ZipFile(client) as c,ZipFile(common) as d:
    for old,new in NAMES.items():
        assert (ROOT/f'art/references/quartz-geode-0.28.55/native/{old}.png').read_bytes()==c.read(f'assets/minecraft/textures/block/{old}.png')
        for prefix in ['blockstates/','models/block/','models/item/','items/']:
            name=f'assets/minecraft/{prefix}{old}.json'
            if name not in c.namelist():continue
            write(f'assets/primitive_survival/{prefix}{new}.json',remap(json.loads(c.read(name))))
        write(f'data/primitive_survival/loot_table/blocks/{new}.json',remap(json.loads(d.read(f'data/minecraft/loot_table/blocks/{old}.json'))))
    changed_tags=0
    for name in d.namelist():
        if not name.startswith('data/minecraft/tags/block/') or not name.endswith('.json'):continue
        native=json.loads(d.read(name));extra=[ids[v] for v in native['values'] if isinstance(v,str) and v in ids]
        if not extra:continue
        p=RES/name;tag=json.loads(p.read_text()) if p.exists() else {'replace':False,'values':[]}
        for v in extra:
            if v not in tag['values']:tag['values'].append(v)
        write(name,tag);changed_tags+=1
labels={'quartz_geode_block':('석영 결정 블록','Quartz Crystal Block'),'budding_quartz':('싹트는 석영','Budding Quartz'),'small_quartz_bud':('작은 석영 봉오리','Small Quartz Bud'),'medium_quartz_bud':('중간 크기 석영 봉오리','Medium Quartz Bud'),'large_quartz_bud':('큰 석영 봉오리','Large Quartz Bud'),'quartz_cluster':('석영 군집','Quartz Cluster')}
for lang,index in [('ko_kr',0),('en_us',1)]:
    name=f'assets/primitive_survival/lang/{lang}.json';data=json.loads((RES/name).read_text())
    for block,label in labels.items():data['block.primitive_survival.'+block]=label[index]
    write(name,data)
print('QUARTZ2855_NATIVE_RESOURCES_OK blocks=6 nativeShapesAndStages=true sameLootExceptQuartz=true inheritedTags='+str(changed_tags))
