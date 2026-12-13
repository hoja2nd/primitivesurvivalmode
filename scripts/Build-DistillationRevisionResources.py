"""0.14.1 open copper spouts, optional receiving bottles and model-attached held torch fire."""
from pathlib import Path
from zipfile import ZipFile
from copy import deepcopy
import json

ROOT=Path(__file__).resolve().parents[1];ASSETS=ROOT/'src/main/resources/assets/primitive_survival'
def write(path,data):path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
def cube(a,b,texture,**extra):return {'from':a,'to':b,'faces':{d:{'texture':'#'+texture,'uv':[0,0,16,16]} for d in ['up','down','north','south','east','west']},**extra}

for name in ['copper_still','metal_distiller']:
    metal='primitive_survival:block/'+('still_copper' if name=='copper_still' else 'distiller_clay');dark='primitive_survival:block/'+('still_dark' if name=='copper_still' else 'distiller_inner')
    pieces=[cube([1,0,2],[10,9,14],'copper'),cube([.8,1,1.8],[10.2,2,14.2],'copper'),cube([.8,8,1.8],[10.2,9,14.2],'copper'),cube([2,9,3],[9,10.5,13],'copper'),cube([3,10.5,4],[8,12,12],'copper'),cube([4,12,6],[7,14,10],'copper'),
        cube([4.5,14,7],[5,16,9],'copper'),cube([6,14,7],[6.5,16,9],'copper'),cube([5,14,7],[6,16,7.5],'copper'),cube([5,14,8.5],[6,16,9],'copper'),cube([5,14,7.5],[6,14.05,8.5],'dark'),
        cube([6,12,7],[13.5,13.5,9],'copper'),cube([9,11.8,6.8],[9.8,13.7,9.2],'dark'),cube([12.75,10,7.25],[14.25,13.5,8.75],'copper'),cube([12.6,9.5,7.1],[14.4,10.2,8.9],'copper'),cube([13,9.45,7.5],[14,9.5,8.5],'dark')]
    # Rolled hoops, hinge and a small access plate add geometry without connecting the receiver.
    pieces += [cube([.9,3,1.9],[10.1,3.4,2.2],'dark'),cube([.9,6,1.9],[10.1,6.4,2.2],'dark'),cube([3.5,3.5,1.7],[7.5,6,2.05],'copper'),cube([4.5,4.5,1.5],[6.5,5,1.8],'dark')]
    if name=='metal_distiller':
        from equipment_visual_models import metal_retort
        pieces=metal_retort()
        metal=dark='primitive_survival:block/clay_pipe_surface'
    write(ASSETS/f'models/block/{name}.json',{'parent':'minecraft:block/block','textures':{'particle':metal,'copper':metal,'dark':dark},'elements':pieces})
    multipart=[]
    for direction,angle in [('north',0),('east',90),('south',180),('west',270)]:
        multipart.append({'when':{'facing':direction},'apply':{'model':'primitive_survival:block/'+name,'y':angle}})
        multipart.append({'when':{'facing':direction,'bottle':'true'},'apply':{'model':'primitive_survival:block/distillation_bottle','y':angle}})
    write(ASSETS/f'blockstates/{name}.json',{'multipart':multipart})

glass='primitive_survival:block/distillation_glass'
write(ASSETS/'models/block/distillation_bottle.json',{'parent':'minecraft:block/block','ambientocclusion':False,'textures':{'particle':glass,'glass':glass},'elements':[
    cube([11.5,.1,6],[15.5,5.2,10],'glass'),cube([12,5.2,6.5],[15,6,9.5],'glass'),cube([12.5,6,7],[14.5,7.3,9],'glass'),
    cube([12.3,7.3,6.8],[12.7,7.6,9.2],'glass'),cube([14.3,7.3,6.8],[14.7,7.6,9.2],'glass'),cube([12.7,7.3,6.8],[14.3,7.6,7.2],'glass'),cube([12.7,7.3,8.8],[14.3,7.6,9.2],'glass')]})

for jar in (ROOT/'.gradle/loom-cache/minecraftMaven').rglob('minecraft-clientOnly-2d8a273617-26.3.jar'):
    with ZipFile(jar) as z:display=json.loads(z.read('assets/minecraft/models/item/generated.json'))['display'];break
else:raise RuntimeError('Pinned native26.3 assets required')
display={k:deepcopy(display[k.replace('lefthand','righthand')]) for k in ['firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand']}
flame='minecraft:block/fire_0'
write(ASSETS/'models/item/torch_flame.json',{'parent':'minecraft:block/block','gui_light':'front','display':display,'textures':{'fire':flame,'particle':flame},'elements':[
    {'from':[10,10,8.6],'to':[15,17.2,8.6],'shade':False,'light_emission':15,'faces':{d:{'texture':'#fire','uv':[0,0,16,16]} for d in ['north','south']}},
    {'from':[12.5,10,5.5],'to':[12.5,17.2,10.5],'shade':False,'light_emission':15,'faces':{d:{'texture':'#fire','uv':[0,0,16,16]} for d in ['east','west']}}]})
base={'type':'minecraft:model','model':'primitive_survival:item/torch'}
write(ASSETS/'items/torch.json',{'model':{'type':'minecraft:select','property':'minecraft:display_context','cases':[{'when':['firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand'],'model':{'type':'minecraft:composite','models':[base,{'type':'minecraft:model','model':'primitive_survival:item/torch_flame'}]}}],'fallback':base}})
print('DISTILLATION_MODELS_OK open spouts/no receivers, eight facing/bottle cases each, native display transforms attach held fire to unchanged torch icon')
