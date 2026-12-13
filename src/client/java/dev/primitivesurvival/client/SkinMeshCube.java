package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

/** Clipped skin faces must render their real vertices/UVs, not a cached ordinary cuboid. */
public final class SkinMeshCube extends ModelPart.Cube {
    private ModelPart.Polygon[] clippedFaces;
    public void faces(ModelPart.Polygon[] faces){clippedFaces=faces;}
    public ModelPart.Polygon[] faces(){return clippedFaces==null?polygons:clippedFaces;}
    public SkinMeshCube(float x,float y,float z,float width,float height,float depth){
        super(0,0,x,y,z,width,height,depth,0,0,0,false,64,64,EnumSet.allOf(Direction.class));
    }
    @Override public void compile(PoseStack.Pose pose,VertexConsumer buffer,int light,int overlay,int color){
        // Sodium caches Cube constructor UVs before our native skin faces are clipped.
        // Only these few custom arm cubes bypass that cache; all normal models stay optimized.
        var scratch=new Vector3f();
        for(var face:faces()){
            var normal=pose.transformNormal(face.normal(),scratch);
            float nx=normal.x,ny=normal.y,nz=normal.z;
            for(var vertex:face.vertices()){
                var position=pose.pose().transformPosition(vertex.worldX(),vertex.worldY(),vertex.worldZ(),scratch);
                buffer.addVertex(position.x,position.y,position.z,color,vertex.u(),vertex.v(),overlay,light,nx,ny,nz);
            }
        }
    }
}
