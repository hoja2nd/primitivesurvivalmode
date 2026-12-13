"""Export the installed Minecraft 26.3 adult wolf and its native angry coat variants.

Read the local, unmodified Minecraft jars; distribute editable files only to this user.
No Minecraft model source, client bytecode or runtime resource override is added.
"""
from pathlib import Path
import hashlib,importlib.util,json,os,zipfile
from PIL import Image

ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'art/blockbench/wolf-26.3'

def main():
    spec=importlib.util.spec_from_file_location('wildlife_export',ROOT/'scripts/Export-WildlifeBlockbench.py')
    ex=importlib.util.module_from_spec(spec);spec.loader.exec_module(ex)
    jars=ROOT/'.gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-clientOnly-7e9a32a5b8/26.3'
    sources=jars/'minecraft-clientOnly-7e9a32a5b8-26.3-sources.jar'
    assets=jars/'minecraft-clientOnly-7e9a32a5b8-26.3.jar'
    with zipfile.ZipFile(sources) as z:
        raw=z.read('net/minecraft/client/model/animal/wolf/AdultWolfModel.java').decode()
    start=raw.index('public static MeshDefinition createBodyLayer(');begin=raw.index('{',start);depth=1;end=begin+1
    while depth:
        depth+=int(raw[end]=='{')-int(raw[end]=='}');end+=1
    method=raw[start:end]
    ex.JAVA['wolf/WolfDefinition.java']='''package wolf;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
public final class WolfDefinition {
'''+method+'''
 public static LayerDefinition layer(){
  var mesh=createBodyLayer(new CubeDeformation(0,0,0));
  var tail=mesh.getRoot().children.get("tail");var p=tail.pose;
  // The mod's NativeWolfPoseMixin sets this live angry tail angle in every frame.
  tail.pose=PartPose.offsetAndRotation(p.x(),p.y(),p.z(),1.5393804F,0,0);
  return LayerDefinition.create(mesh,64,32);
 }
}'''
    ex.JAVA['Export.java']=ex.JAVA['Export.java'].replace('System.out.print(json(result));','System.out.print(json(Map.of("wolf",wolf.WolfDefinition.layer().record())));')
    data=ex.record_models(Path(os.environ['JAVA_HOME']))['wolf']
    ex.SPECIES['wolf']='늑대';OUT.mkdir(parents=True,exist_ok=True)
    records={}
    with zipfile.ZipFile(assets) as z:
        for name in ['pale','ashen','black','chestnut','rusty','snowy','spotted','striped','woods']:
            native='assets/minecraft/textures/entity/wolf/wolf'+('' if name=='pale' else '_'+name)+'_angry.png'
            texture=OUT/('wolf-'+name+'.png');texture.write_bytes(z.read(native))
            assert Image.open(texture).size==(64,32)
            model=ex.project('wolf',data,texture=texture)
            model['name']='늑대 ('+name+') — Minecraft 26.3'
            model['textures'][0]['name']=texture.name
            model['primitive_survival'].update(version='0.13.2',render_scale=1.6,minecraft='26.3',native_texture=native,
                nativeSourceSHA256=hashlib.sha256(raw.encode()).hexdigest(),variant=name,
                note='Native base-sized adult rig, live angry tail; game entity scale remains 1.6. Return the .bbmodel to integrate edits.')
            path=OUT/('wolf.bbmodel' if name=='pale' else 'wolf-'+name+'.bbmodel')
            path.write_text(json.dumps(model,ensure_ascii=False,indent=2,sort_keys=True)+'\n',encoding='utf-8')
            records[name]={'file':path.name,'texture':texture.name,'sha256':hashlib.sha256(path.read_bytes()).hexdigest(),
                           'textureSHA256':hashlib.sha256(texture.read_bytes()).hexdigest(),'cubes':len(model['elements'])}
    (OUT/'manifest.json').write_text(json.dumps({'minecraft':'26.3','format':'modded_entity','nativeSize':[64,32],
        'gameScale':1.6,'angryTailRadians':1.5393804,'variants':records},indent=2)+'\n',encoding='utf-8')
    print('WOLF_BLOCKBENCH_OK 9 native angry adult variants; 11 cubes each; embedded original 64x32 PNGs; runtime unchanged')

if __name__=='__main__':main()
