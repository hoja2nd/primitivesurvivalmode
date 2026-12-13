"""Held-only axe correction: keep the haft direction, roll the cutting face, grip real wood."""
from pathlib import Path
from zipfile import ZipFile
import copy,json,math

ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'src/main/resources/assets'
with ZipFile(Path.home()/'.gradle/caches/fabric-loom/26.3/minecraft-merged.jar') as jar:
    native=json.loads(jar.read('assets/minecraft/models/item/handheld.json'))['display']

def write(path,data):
    path.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')

for name,size,gx,gy in [('axe_grip',32,7.5,25.5),('native_axe_grip',16,3.5,12.5)]:
    display={k:copy.deepcopy(v) for k,v in native.items() if k.startswith(('firstperson_','thirdperson_'))}
    for key,v in display.items():
        left=key.endswith('lefthand')
        # Same diagonal haft axis as vanilla, with only the cross-section rolled over.
        v['rotation']=([0,-90,-65] if left else [0,90,65]) if key.startswith('firstperson_') else ([0,-90,-35] if left else [0,90,35])
        if key.startswith('firstperson_'):
            v['translation']=[-4,4,1.13]  # Inset the rolled wide head so it stays inside the native view.
            continue
        x=(gx/size-.5)*v['scale'][0];y=(.5-gy/size)*v['scale'][1];z=0
        rx,ry,rz=v['rotation']
        if left:ry=-ry;rz=-rz
        a,b,c=map(math.radians,(rx,ry,rz))
        x,y=x*math.cos(c)-y*math.sin(c),x*math.sin(c)+y*math.cos(c)
        x,z=x*math.cos(b)+z*math.sin(b),-x*math.sin(b)+z*math.cos(b)
        y,z=y*math.cos(a)-z*math.sin(a),y*math.sin(a)+z*math.cos(a)
        v['translation']=[round(16*x if left else -16*x,6),round(-16*y,6),round(-16*z,6)]
    write(A/'primitive_survival/models/item'/f'{name}.json',dict(parent='minecraft:item/handheld',display=display))
for path in (A/'minecraft/models/item').glob('*_axe.json'):
    data=json.loads(path.read_text());data['parent']='primitive_survival:item/'+('axe_grip' if path.name=='iron_axe.json' else 'native_axe_grip');write(path,data)
for name in ['stone_axe','obsidian_axe','iron_axe']:
    path=A/'primitive_survival/models/item'/f'{name}.json';data=json.loads(path.read_text());data['parent']='primitive_survival:item/axe_grip';write(path,data)
print('AXE_GRIPS_OK: natural haft direction; native first-person scale and inset head; wooden third-person pivots; icons inherited')
