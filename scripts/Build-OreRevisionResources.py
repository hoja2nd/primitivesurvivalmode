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
    # Nether gold and quartz use the active pack's native netherrack matrix.
    texture='minecraft:block/'+name if name in ('nether_quartz_ore','nether_gold_ore') else 'primitive_survival:block/vanilla_'+name
    write(f'assets/minecraft/models/block/{name}.json',{'parent':'minecraft:block/cube_all','textures':{'all':texture}})

# Deposit rules, including redstone, live in geology/default.json and are independent of models.
print(f'ORE_REVISION_RESOURCES_OK: {len(HOSTS)} hosted deposits, {len(NATIVE)} unchanged native ore IDs')
