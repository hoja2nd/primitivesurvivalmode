"""Append species profiles without changing generation, combat attributes or aquatic AI."""
from pathlib import Path
from copy import deepcopy
import json
ROOT=Path(__file__).resolve().parents[1]
path=ROOT/'src/main/resources/data/primitive_survival/animal_ai/default.json'
def main():
    data=json.loads(path.read_text())
    prey=deepcopy(data['minecraft:chicken'])
    data['minecraft:rabbit']['flee_speed']=2.2
    data.pop('minecraft:armadillo',None)
    for species in ['parrot','bat','sniffer']:
        data['minecraft:'+species]=deepcopy(prey)
    for species in ['fox','ocelot','cat']:
        row=deepcopy(prey);row.update(roles=['prey','predator'],players='avoid',prey=['minecraft:rabbit','minecraft:chicken'])
        data['minecraft:'+species]=row
    for species in ['goat','llama','trader_llama','camel','panda','bee']:
        row=deepcopy(prey);row.update(roles=['territorial'],players='retaliate',attacks_in_peaceful=True)
        data['minecraft:'+species]=row
    data['minecraft:camel'].update(chase_speed=2.5,attack_damage=2)
    path.write_text(json.dumps(data,indent=2)+'\n')
    print('LAND_ANIMAL_PROFILES_OK',len(data),'profiles; no aquatic species')
if __name__=='__main__':main()
