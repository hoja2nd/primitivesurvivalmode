package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import java.util.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.core.Direction;

/** Cuts the existing skin/armor geometry and UVs at the elbow; no new texture or stretched skin. */
public final class ArticulatedArm {
    public static final float JOINT_Y=4;
    public final ModelPart upper,elbow,upperSleeve,lowerSleeve;
    private final ModelPart arm,sleeve;
    private boolean active,previousSkipDraw;
    public ArticulatedArm(ModelPart arm){
        this(arm,false);
    }
    public ArticulatedArm(ModelPart arm,boolean miter){
        this.arm=arm;
        sleeve=arm.hasChild("right_sleeve")?arm.getChild("right_sleeve"):arm.hasChild("left_sleeve")?arm.getChild("left_sleeve"):null;
        upper=new ModelPart(cut(arm,false),new HashMap<>());
        elbow=new ModelPart(cut(arm,true),new HashMap<>());elbow.setPos(0,JOINT_Y,0);
        upperSleeve=new ModelPart(sleeve==null?List.of():cut(sleeve,false),new HashMap<>());
        lowerSleeve=new ModelPart(sleeve==null?List.of():cut(sleeve,true),new HashMap<>());
        if(miter){trim(upper,false);trim(elbow,true);trim(upperSleeve,false);trim(lowerSleeve,true);}
        ((ArmPartAccessor)(Object)upper).primitive$children().put("elbow",elbow);
        ((ArmPartAccessor)(Object)upper).primitive$children().put("upper_sleeve",upperSleeve);
        ((ArmPartAccessor)(Object)elbow).primitive$children().put("lower_sleeve",lowerSleeve);
        ((ArmPartAccessor)(Object)arm).primitive$children().put("primitive_articulated_arm",upper);
        upper.visible=false;
    }
    /** Split the overlapping90-degree elbow along its bisector. Player rigs keep their prior mesh. */
    private static void trim(ModelPart part,boolean lower){
        for(var cube:((ArmPartAccessor)(Object)part).primitive$cubes()){
            var faces=new ArrayList<ModelPart.Polygon>();
            for(var face:cube.polygons){
                var polygon=new ArrayList<ModelPart.Vertex>(List.of(face.vertices()));var clipped=new ArrayList<ModelPart.Vertex>();
                for(int i=0;i<polygon.size();i++){
                    var a=polygon.get(i);var b=polygon.get((i+1)%polygon.size());float da=lower?a.y()+a.z():JOINT_Y+a.z()-a.y(),db=lower?b.y()+b.z():JOINT_Y+b.z()-b.y();
                    if(da>=-.00001F)clipped.add(a);
                    if((da<0)!=(db<0)){float t=da/(da-db);clipped.add(new ModelPart.Vertex(a.x()+(b.x()-a.x())*t,a.y()+(b.y()-a.y())*t,a.z()+(b.z()-a.z())*t,a.u()+(b.u()-a.u())*t,a.v()+(b.v()-a.v())*t));}
                }
                if(clipped.size()==4)faces.add(new ModelPart.Polygon(clipped.toArray(ModelPart.Vertex[]::new),face.normal()));
                else if(clipped.size()>=3){
                    // Iris derives tangents per quad. A triangle with a repeated
                    // fourth vertex has a zero-area half and produces black faces.
                    var center=new ModelPart.Vertex(0,0,0,0,0);for(var v:clipped)center=new ModelPart.Vertex(center.x()+v.x()/clipped.size(),center.y()+v.y()/clipped.size(),center.z()+v.z()/clipped.size(),center.u()+v.u()/clipped.size(),center.v()+v.v()/clipped.size());
                    for(int i=0;i<clipped.size();i++){var v=clipped.get(i);var next=clipped.get((i+1)%clipped.size());var previous=clipped.get((i+clipped.size()-1)%clipped.size());faces.add(new ModelPart.Polygon(new ModelPart.Vertex[]{v,mid(v,next),center,mid(previous,v)},face.normal()));}
                }
            }
            ((SkinMeshCube)cube).faces(faces.toArray(ModelPart.Polygon[]::new));
        }
    }
    private static ModelPart.Vertex mid(ModelPart.Vertex a,ModelPart.Vertex b){return new ModelPart.Vertex((a.x()+b.x())/2,(a.y()+b.y())/2,(a.z()+b.z())/2,(a.u()+b.u())/2,(a.v()+b.v())/2);}
    private static List<ModelPart.Cube> cut(ModelPart part,boolean lower){
        var result=new ArrayList<ModelPart.Cube>();
        for(var original:((ArmPartAccessor)(Object)part).primitive$cubes()){
            if(original.minY>=JOINT_Y||original.maxY<=JOINT_Y)continue;
            float y=lower?0:original.minY,height=lower?original.maxY-JOINT_Y:JOINT_Y-original.minY;
            var cube=new SkinMeshCube(original.minX,y,original.minZ,original.maxX-original.minX,height,original.maxZ-original.minZ);
            for(int i=0;i<original.polygons.length;i++){
                var face=original.polygons[i];var vertices=new ModelPart.Vertex[face.vertices().length];
                for(int j=0;j<vertices.length;j++){
                    var v=face.vertices()[j];float clipped=lower?Math.max(JOINT_Y,v.y()):Math.min(JOINT_Y,v.y());
                    float u=v.u(),uv=v.v();
                    if(clipped!=v.y())for(var opposite:face.vertices()){
                        if(opposite.x()==v.x()&&opposite.z()==v.z()&&opposite.y()!=v.y()){
                            float t=(clipped-v.y())/(opposite.y()-v.y());u+=t*(opposite.u()-u);uv+=t*(opposite.v()-uv);break;
                        }
                    }
                    vertices[j]=new ModelPart.Vertex(v.x(),clipped-(lower?JOINT_Y:0),v.z(),u,uv);
                }
                cube.polygons[i]=new ModelPart.Polygon(vertices,face.normal());
            }
            result.add(cube);
        }
        return result;
    }
    public void pose(boolean enabled,float bend,boolean showSleeve){
        if(enabled&&!active)previousSkipDraw=arm.skipDraw;
        if(enabled||active){arm.skipDraw=enabled||previousSkipDraw;if(sleeve!=null)sleeve.visible=!enabled&&showSleeve;}
        active=enabled;upper.visible=enabled;
        elbow.xRot=enabled?-bend:0;elbow.yRot=elbow.zRot=0;
        upperSleeve.visible=lowerSleeve.visible=enabled&&showSleeve;
    }
    public boolean active(){return active;}
    public void handTransform(PoseStack pose){
        if(!active)return;
        pose.translate(0,JOINT_Y/16,0);pose.rotateDegrees(Axis.XP,elbow.xRot*180/(float)Math.PI);pose.translate(0,-JOINT_Y/16,0);
    }
}
