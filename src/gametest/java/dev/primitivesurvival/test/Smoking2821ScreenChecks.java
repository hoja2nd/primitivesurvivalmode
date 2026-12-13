package dev.primitivesurvival.test;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.FirstPersonGripArm;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import net.minecraft.client.Minecraft;
import java.util.*;
import org.joml.Matrix4f;
import org.joml.Vector3f;
/** Project the actual submitted skin vertices using the matrix uploaded to the hand GPU buffer. */
public final class Smoking2821ScreenChecks {
    public static volatile boolean enabled;
    public static Matrix4f projection=new Matrix4f();
    public static final List<float[]> frames=new ArrayList<>();
    public static void capture(FirstPersonGripArm model,PoseStack pose){
        if(!enabled||frames.size()>=2000)return;
        var clip=new Matrix4f(projection).mul(RenderSystem.getModelViewStack()).mul(pose.last().pose());var coordinates=new ArrayList<Float>();
        for(var cube:((ArmPartAccessor)(Object)model.root()).primitive$cubes())for(var face:cube.polygons)for(var v:face.vertices()){
            var screen=clip.transformProject(new Vector3f(v.x()/16,v.y()/16,v.z()/16));coordinates.add(screen.x);coordinates.add(screen.y);
        }
        var result=new float[coordinates.size()];for(int i=0;i<result.length;i++)result[i]=coordinates.get(i);frames.add(result);
    }
    public static void verify(String description){
        if(frames.size()<10)throw new AssertionError("Missing actual first-person skin submissions");float pixels=0;var initial=frames.getFirst();var mc=Minecraft.getInstance();
        for(var f:frames)for(int i=0;i<f.length;i++)pixels=Math.max(pixels,Math.abs(f[i]-initial[i])*(i%2==0?mc.getWindow().getWidth():mc.getWindow().getHeight())/2F);
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("SMOKING2821_SCREEN_VERTICES {} frames={} maximumScreenDriftPixels={}",description,frames.size(),pixels);
        if(pixels>.1F)throw new AssertionError("Actual first-person walking skin moves "+pixels+" pixels: "+description);
    }
}
