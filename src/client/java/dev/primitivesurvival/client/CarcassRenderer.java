package dev.primitivesurvival.client;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.carcass.CarcassEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
public final class CarcassRenderer extends EntityRenderer<CarcassEntity,CarcassRenderer.State> {
    private static final float FIRE_SCALE=.45F;
    public CarcassRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=.6F;}
    public static final class State extends EntityRenderState { EntityRenderer renderer;EntityRenderState body;float floorOffset,fireX,fireZ;boolean burning,supine;float corpseYaw; }
    @Override public State createRenderState(){return new State();}
    @Override @SuppressWarnings("unchecked") public void extractRenderState(CarcassEntity entity,State state,float tick){
        super.extractRenderState(entity,state,tick);
        // The dispatcher sizes flames from the length of a reclining body. Submit just
        // the fire at a smaller scale, keeping the body, bounds and shadow untouched.
        state.burning=state.displayFireAnimation;
        state.displayFireAnimation=false;
        if(state.burning){
            var centre=entity.getBoundingBox().getCenter();
            state.fireX=(float)(centre.x-entity.getX());
            state.fireZ=(float)(centre.z-entity.getZ());
        }
        var visual=entity.clientVisual();
        if(visual==null){state.body=null;return;}state.renderer=entityRenderDispatcher.getRenderer(visual);
        if(state.renderer==null){state.body=null;return;}
        state.supine=entity.supineBat();state.corpseYaw=entity.getYRot();state.floorOffset=state.supine?.085F:entity.upright()?.02F:visual.getBbWidth()/2+.02F;state.body=state.renderer.createRenderState(visual,0);state.body.lightCoords=state.lightCoords;state.body.nameTag=null;state.body.displayFireAnimation=false;
        if(state.body instanceof LivingEntityRenderState body){body.deathTime=entity.upright()?0:20;body.walkAnimationSpeed=0;body.bodyRot=entity.getYRot();}
        if(state.body instanceof TurtleRenderState turtle)turtle.isOnLand=!entity.isInWater();
        // Native squid eyes occupy the model's NORTH face (-Z). X90 lifts that face;
        // adding a Y roll here would put the eyes back on a vertical side.
        if(state.body instanceof SquidRenderState squid){squid.deathTime=0;squid.xBodyRot=90;squid.zBodyRot=0;squid.tentacleAngle=0;state.floorOffset=.02F-(squid.isBaby?.0625F:.125F)*squid.scale;}
        if(state.body instanceof BatRenderState bat){bat.deathTime=0;bat.bodyRot=0;bat.yRot=0;bat.xRot=0;bat.isResting=false;bat.flyAnimationState.stop();bat.restAnimationState.stop();}
        if(state.body instanceof LivingEntityRenderState body)LodgedProjectiles.extract(entity,body,state.floorOffset,state.supine,tick);
    }
    @Override @SuppressWarnings("unchecked") public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        if(state.body!=null){pose.pushPose();pose.translate(0,state.floorOffset,0);if(state.supine){pose.rotateDegrees(com.mojang.math.Axis.YP,-state.corpseYaw);pose.rotateDegrees(com.mojang.math.Axis.XP,-90);pose.translate(0,-.45,0);}state.renderer.submit(state.body,pose,collector,camera);pose.popPose();}
        if(state.burning){
            pose.pushPose();
            pose.translate(state.fireX,0,state.fireZ);
            pose.scale(FIRE_SCALE,FIRE_SCALE,FIRE_SCALE);
            collector.submitFlame(pose,state,net.minecraft.util.Mth.rotationAroundAxis(
                net.minecraft.util.Mth.Y_AXIS,camera.orientation,new org.joml.Quaternionf()));
            pose.popPose();
        }
    }
}
