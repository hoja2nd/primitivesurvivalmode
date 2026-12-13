package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import java.util.*;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.HumanoidArm;

/** Independent native skin/UVs, with the hidden upper end below the screen edge. */
public final class FirstPersonGripArm extends Model<FirstPersonGripArm.Pose> {
    public record Pose(boolean sleeve){}
    private static final Map<String,FirstPersonGripArm> MODELS=new HashMap<>();
    private final ModelPart sleeve;
    private final float gripX;
    private FirstPersonGripArm(ModelPart arm,ModelPart sleeve,float gripX){
        super(arm,RenderTypes::entityTranslucent);this.sleeve=sleeve;this.gripX=gripX;
        root.setInitialPose(PartPose.ZERO);root.resetPose();
    }
    public static FirstPersonGripArm get(boolean slim,HumanoidArm side){
        return MODELS.computeIfAbsent(slim+":"+side,key->{
            var source=PlayerModel.createMesh(CubeDeformation.NONE,slim).getRoot().bake(64,64).getChild(side==HumanoidArm.RIGHT?"right_arm":"left_arm");
            var sleeve=source.getChild(side==HumanoidArm.RIGHT?"right_sleeve":"left_sleeve");
            var visibleSleeve=new ModelPart(crop(sleeve),new HashMap<>());
            var visibleArm=new ModelPart(crop(source),Map.of("sleeve",visibleSleeve));
            return new FirstPersonGripArm(visibleArm,visibleSleeve,(side==HumanoidArm.RIGHT?-1:1)*(slim?.5F:1)/16);
        });
    }
    // Keep eight native rows rather than exposing the old six-row elbow cap during windup.
    // Clipping interpolates the original UV edge; neither geometry nor skin pixels are stretched.
    private static List<ModelPart.Cube> crop(ModelPart part){
        var cubes=new ArrayList<ModelPart.Cube>();
        for(var original:((ArmPartAccessor)(Object)part).primitive$cubes()){
            float cut=2;
            var cube=new SkinMeshCube(original.minX,0,original.minZ,original.maxX-original.minX,original.maxY-cut,original.maxZ-original.minZ);
            for(int i=0;i<original.polygons.length;i++){
                var face=original.polygons[i];var vertices=new ModelPart.Vertex[face.vertices().length];
                for(int j=0;j<vertices.length;j++){
                    var v=face.vertices()[j];float y=Math.max(cut,v.y()),u=v.u(),uv=v.v();
                    if(y!=v.y())for(var opposite:face.vertices()){
                        if(opposite.x()==v.x()&&opposite.z()==v.z()&&opposite.y()!=v.y()){
                            float t=(y-v.y())/(opposite.y()-v.y());u+=t*(opposite.u()-u);uv+=t*(opposite.v()-uv);break;
                        }
                    }
                    vertices[j]=new ModelPart.Vertex(v.x(),y-cut,v.z(),u,uv);
                }
                cube.polygons[i]=new ModelPart.Polygon(vertices,face.normal());
            }
            cubes.add(cube);
        }
        return cubes;
    }
    public static void orient(PoseStack pose,HumanoidArm arm){
        float side=arm==HumanoidArm.RIGHT?1:-1;
        pose.rotateDegrees(Axis.YP,side*57);pose.rotateDegrees(Axis.ZP,side*120);
        pose.rotateDegrees(Axis.XP,200);pose.rotateDegrees(Axis.YP,-side*135);
        pose.rotateDegrees(Axis.ZP,side*.1F*180/(float)Math.PI);pose.rotateDegrees(Axis.YP,side*90);
    }
    public void alignWrist(PoseStack pose){pose.translate(-gripX,-8F/16,2F/16);}
    @Override public void setupAnim(Pose pose){root.resetPose();sleeve.visible=pose.sleeve();}
}
