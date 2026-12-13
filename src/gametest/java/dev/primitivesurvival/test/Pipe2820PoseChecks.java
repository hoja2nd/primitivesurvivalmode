package dev.primitivesurvival.test;
import java.util.*;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
public final class Pipe2820PoseChecks {
    public static volatile boolean enabled;
    private static Matrix4f before;
    public record Frame(Matrix4f incoming,Matrix4f steady){}
    public static final List<Frame> frames=Collections.synchronizedList(new ArrayList<>());
    public static void before(Matrix4fc view,Matrix4fc pose,boolean steady){if(enabled&&steady)before=new Matrix4f(Smoking2821ScreenChecks.projection).mul(view).mul(pose);}
    public static void after(Matrix4fc view,Matrix4fc pose,boolean steady){if(enabled&&steady&&before!=null&&frames.size()<1000)frames.add(new Frame(before,new Matrix4f(Smoking2821ScreenChecks.projection).mul(view).mul(pose)));}
    public static void verify(){
        if(frames.size()<5)throw new AssertionError("No actual smoking hand-pass samples");var first=frames.getFirst();float sway=0,remaining=0;
        for(var f:frames)for(int c=0;c<4;c++)for(int r=0;r<4;r++){sway=Math.max(sway,Math.abs(f.incoming.get(c,r)-first.incoming.get(c,r)));remaining=Math.max(remaining,Math.abs(f.steady.get(c,r)-first.steady.get(c,r)));}
        if((sway<.0001&&!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris"))||remaining>.0001)throw new AssertionError("Actual walking hand matrices: incoming="+sway+" remaining="+remaining+" frames="+frames.size());
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PIPE2820_STEADY_HAND_OK frames={} incomingSway={} remainingSway={}",frames.size(),sway,remaining);
    }
}
