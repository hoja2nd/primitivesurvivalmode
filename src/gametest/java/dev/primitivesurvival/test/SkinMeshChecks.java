package dev.primitivesurvival.test;

import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import java.nio.ByteOrder;
import java.util.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;

/** Check the actual entity vertex buffer: constructor UV caches must not replace clipped skin UVs. */
final class SkinMeshChecks {
    private static String key(float x,float y,float z,float u,float v){
        return Math.round(x*1e6)+":"+Math.round(y*1e6)+":"+Math.round(z*1e6)+":"+Math.round(u*1e6)+":"+Math.round(v*1e6);
    }
    static void verify(){
        int vertices=0;
        for(boolean slim:new boolean[]{false,true})for(var side:HumanoidArm.values()){
            var first=FirstPersonGripArm.get(slim,side).root();
            vertices+=check(first);vertices+=check(first.getChild("sleeve"));
            for(float growth:new float[]{0,.5F}){
                var player=new PlayerModel(PlayerModel.createMesh(new CubeDeformation(growth),slim).getRoot().bake(64,64),slim);
                var rig=((AtlatlElbowModel)player).primitive$armRig(side);
                for(var part:List.of(rig.upper,rig.elbow,rig.upperSleeve,rig.lowerSleeve))vertices+=check(part);
            }
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_SKIN_BUFFER vertices={} actualEntityBuffer=true nativeSkinUV=true opaqueVertexAlpha=true firstThirdBothHandsSlimWideArmor=true",vertices);
    }
    private static int check(ModelPart part){
        int count=0;
        for(var cube:((ArmPartAccessor)(Object)part).primitive$cubes()){
            var expected=new ArrayList<String>();
            for(var face:cube.polygons)for(var v:face.vertices())expected.add(key(v.worldX(),v.worldY(),v.worldZ(),v.u(),v.v()));
            try(var memory=new ByteBufferBuilder(4096)){
                var builder=new BufferBuilder(memory,PrimitiveTopology.QUADS,DefaultVertexFormat.ENTITY);
                cube.compile(new PoseStack().last(),builder,15728880,655360,-1);
                try(var mesh=builder.buildOrThrow()){
                    var bytes=mesh.vertexBuffer().order(ByteOrder.nativeOrder());var format=mesh.drawState().format();
                    var actual=new ArrayList<String>();
                    int stride=format.getVertexSize(),pos=format.getElement("Position").offset(),uv=format.getElement("UV0").offset(),color=format.getElement("Color").offset();
                    for(int i=0;i<mesh.drawState().vertexCount();i++){
                        int offset=i*stride;
                        actual.add(key(bytes.getFloat(offset+pos),bytes.getFloat(offset+pos+4),bytes.getFloat(offset+pos+8),bytes.getFloat(offset+uv),bytes.getFloat(offset+uv+4)));
                        if(Byte.toUnsignedInt(bytes.get(offset+color+3))!=255)throw new AssertionError("Custom arm vertex became translucent");
                    }
                    Collections.sort(expected);Collections.sort(actual);
                    if(!expected.equals(actual))throw new AssertionError("Renderer replaced native clipped arm vertices/UVs with constructor cuboid data");
                    count+=actual.size();
                }
            }
        }
        return count;
    }
}
