"""Render existing vanilla IDs and new mod deposits against the approved older rocks."""
from pathlib import Path
import json
from pixel_art.ore_revision import HOSTS,NATIVE,ROCKS

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
def write(relative,data):
    path=RES/relative;path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')

for name,hosts in HOSTS.items():
    models={host:name if i==0 else name+'_'+host for i,host in enumerate(hosts)}
    for model in models.values():
        write(f'assets/primitive_survival/models/block/{model}.json',{'parent':'minecraft:block/cube_all','textures':{'all':'primitive_survival:block/'+model}})
    write(f'assets/primitive_survival/blockstates/{name}.json',{'variants':{f'host={i}':{'model':'primitive_survival:block/'+models.get(rock,name)} for i,rock in enumerate(ROCKS)}})

for name in NATIVE:
    # Native IDs, ore grains, drops, XP and item behavior all stay vanilla.
    write(f'assets/minecraft/models/block/{name}.json',{'parent':'minecraft:block/cube_all','textures':{'all':'primitive_survival:block/vanilla_'+name}})

path='data/primitive_survival/geology/default.json'
data=json.loads((RES/path).read_text());data['veins']=[v for v in data['veins'] if v['block']!='minecraft:redstone_ore'];write(path,data)
print(f'ORE_REVISION_RESOURCES_OK: {len(HOSTS)} hosted deposits, {len(NATIVE)} unchanged native ore IDs; redstone vein retired')
