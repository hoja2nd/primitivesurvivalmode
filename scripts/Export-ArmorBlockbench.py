"""Portable armor painting projects: exact current texture, native worn UVs and mannequin.

Editor files only. Does not change runtime resources or import future user edits.
"""
from pathlib import Path
from zipfile import ZipFile
import base64, hashlib, importlib.util, json, uuid

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'art/blockbench/armor-0.15.3'
METALS={'bronze':'청동','brass':'황동','iron':'철','gold':'금'}
NS=uuid.UUID('21c3d1ae-b001-4ecf-9642-5448bd73b4f3')
def uid(name):return str(uuid.uuid5(NS,name))
def embedded(name,raw,index,height):
    return dict(name=name,id=str(index),uuid=uid(name),mode='bitmap',particle=False,
        render_mode='default',visible=True,use_as_default=index==0,
        width=64,height=height,uv_width=64,uv_height=height,
        source='data:image/png;base64,'+base64.b64encode(raw).decode())

def main():
    spec=importlib.util.spec_from_file_location('wildlife_export',ROOT/'scripts/Export-WildlifeBlockbench.py')
    ex=importlib.util.module_from_spec(spec);spec.loader.exec_module(ex)
    jar=next((ROOT/'.gradle/loom-cache/minecraftMaven/net/minecraft').glob('minecraft-clientOnly-*/26.3/*-26.3.jar'))
    with ZipFile(jar) as z:skin=z.read('assets/minecraft/textures/entity/player/wide/steve.png')
    # Coordinates/UVs from pinned 26.3 HumanoidModel.createMesh and outer armor deformation=1.
    parts=[('head',[-4,-8,-4],[8,8,8],[0,0,0],[0,0],False),
        ('body',[-4,0,-2],[8,12,4],[0,0,0],[16,16],False),
        ('right_arm',[-3,-2,-2],[4,12,4],[-5,2,0],[40,16],False),
        ('left_arm',[-1,-2,-2],[4,12,4],[5,2,0],[40,16],True),
        ('right_leg',[-2,0,-2],[4,12,4],[-1.9,12,0],[0,16],False),
        ('left_leg',[-2,0,-2],[4,12,4],[1.9,12,0],[0,16],True)]
    OUT.mkdir(parents=True,exist_ok=True);manifest={}
    for metal,label in METALS.items():
        texture=ROOT/f'src/main/resources/assets/primitive_survival/textures/entity/equipment/humanoid/{metal}.png'
        raw=texture.read_bytes();elements=[];armor=[];mannequin=[]
        def cube(name,xyz,size,offset,uv,mirror,inflate,index,group):
            origin=[-offset[0],24-offset[1],offset[2]];x,y,z=xyz;w,h,d=size
            faces=ex.box_uv(*uv,w,h,d,mirror)
            for face in faces.values():face['texture']=index
            item=dict(name=name,type='cube',box_uv=False,
                **{'from':[origin[0]-x-w,origin[1]-y-h,origin[2]+z],
                   'to':[origin[0]-x,origin[1]-y,origin[2]+z+d]},
                origin=origin,rotation=[0,0,0],inflate=inflate,
                autouv=0,color=0,faces=faces,uuid=uid(metal+'/'+name),locked=index==1,
                render_order='in_front' if index==0 else 'default')
            elements.append(item);group.append(item['uuid'])
        for name,xyz,size,offset,uv,mirror in parts:
            if name in ['head','body','right_arm','left_arm']:
                cube(('투구_' if name=='head' else '흉갑_')+name,xyz,size,offset,uv,mirror,1,0,armor)
            # Base player skin uses separate left-arm/leg UVs in its 64px atlas.
            skinuv={'left_arm':[32,48],'left_leg':[16,48]}.get(name,uv)
            cube('착용_참고용_'+name,xyz,size,offset,skinuv,False if name.startswith('left') else mirror,0,1,mannequin)
        cube('투구_hat',[-4,-8,-4],[8,8,8],[0,0,0],[32,0],False,1.5,0,armor)
        model=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),
            name=label+' — 투구와 흉갑 픽셀 편집',model_identifier=metal+'_worn_armor',
            resolution=dict(width=64,height=32),elements=elements,
            outliner=[dict(name=label+' 갑옷 — 이 그룹에 칠하기',origin=[0,24,0],uuid=uid(metal+'/armor'),export=True,isOpen=True,visibility=True,children=armor),
                      dict(name='착용 참고 인체 — 수정하지 않기',origin=[0,24,0],uuid=uid(metal+'/mannequin'),export=False,isOpen=False,visibility=True,locked=True,children=mannequin)],
            textures=[embedded(metal+'_armor.png',raw,0,32),embedded('mannequin_reference.png',skin,1,64)],
            primitive_survival=dict(minecraft='26.3',source_version='0.15.3',metal=metal,
                texture_path=str(texture.relative_to(ROOT)).replace('\\','/'),texture_sha256=hashlib.sha256(raw).hexdigest(),
                note='Paint the first armor texture. Keep 64x32 UVs. Return this .bbmodel or the armor PNG. Mannequin is reference only.'))
        target=OUT/(metal+'_armor.bbmodel');target.write_text(json.dumps(model,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
        (OUT/(metal+'_armor.png')).write_bytes(raw)
        # Embedded baseline is byte-for-byte the exact current worn texture.
        saved=json.loads(target.read_text(encoding='utf-8'))
        assert base64.b64decode(saved['textures'][0]['source'].split(',')[1])==raw
        assert len(saved['elements'])==11 and len(saved['outliner'][0]['children'])==5
        assert all(c['render_order']=='in_front' for c in saved['elements'] if not c['locked'])
        manifest[metal]=dict(project=target.name,texture_sha256=hashlib.sha256(raw).hexdigest(),armor_cubes=5,reference_cubes=6,native_armor_inflate=1.0,texture_size=[64,32])
    (OUT/'manifest.json').write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print('ARMOR_BLOCKBENCH_OK four worn native-UV projects; exact embedded 64x32 textures; separate locked mannequin; runtime unchanged')

if __name__=='__main__':main()
