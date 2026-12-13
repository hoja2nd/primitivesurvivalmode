package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

public final class LogLeashVisual {
    private static final RenderStateDataKey<Integer> PIXEL_STEPS=RenderStateDataKey.create();
    private static final double HALF_ROPE_WIDTH=.025;
    private static final double EDGE=17.0/32;
    private static final Vec3[] CORNERS={
        new Vec3(-EDGE,-HALF_ROPE_WIDTH,-EDGE),new Vec3(EDGE,-HALF_ROPE_WIDTH,-EDGE),
        new Vec3(EDGE,-HALF_ROPE_WIDTH,EDGE),new Vec3(-EDGE,-HALF_ROPE_WIDTH,EDGE)
    };

    public static final class State extends EntityRenderState {
        public Vec3 wrapOffset;
        private final LeashState[] sides={new LeashState(),new LeashState(),new LeashState(),new LeashState()};
    }

    public static Vec3 attachmentOnWrap(Vec3 center,Vec3 animal){
        double dx=animal.x-center.x,dz=animal.z-center.z;
        double extent=Math.max(Math.abs(dx),Math.abs(dz));
        double scale=extent==0?0:EDGE/extent;
        return center.add(dx*scale,-HALF_ROPE_WIDTH,dz*scale);
    }

    public static void useWorldPixels(EntityRenderState.LeashState line,boolean enabled){
        line.setData(PIXEL_STEPS,enabled?Math.max(1,(int)Math.round(line.start.distanceTo(line.end)*16)):null);
    }

    public static int steps(EntityRenderState.LeashState line,int fallback){
        Integer steps=line.getData(PIXEL_STEPS);
        return steps==null?fallback:steps;
    }

    public static void submit(State state,PoseStack pose,SubmitNodeCollector collector){
        if(state.isInvisible)return;
        int blockLight=LightCoordsUtil.block(state.lightCoords);
        int skyLight=LightCoordsUtil.sky(state.lightCoords);
        // Draw straight segments with the same width, colors and twist as the live lead.
        for(int i=0;i<CORNERS.length;i++){
            var line=state.sides[i];
            line.start=CORNERS[i];
            line.end=CORNERS[(i+1)%CORNERS.length];
            line.offset=state.wrapOffset.add(line.start);
            line.startBlockLight=line.endBlockLight=blockLight;
            line.startSkyLight=line.endSkyLight=skyLight;
            line.slack=false;
            useWorldPixels(line,true);
            collector.submitLeash(pose,line);
        }
    }

    private LogLeashVisual(){}
}
