package dev.primitivesurvival.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.LogLeashVisual;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LeashKnotRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LeashKnotRenderer.class)
public abstract class LogLeashRendererMixin extends EntityRenderer<LeashFenceKnotEntity,EntityRenderState> {
    protected LogLeashRendererMixin(EntityRendererProvider.Context context){super(context);}

    @Inject(method="createRenderState",at=@At("HEAD"),cancellable=true)
    private void primitive$wrapState(CallbackInfoReturnable<EntityRenderState> result){
        result.setReturnValue(new LogLeashVisual.State());
    }

    @Override public void extractRenderState(LeashFenceKnotEntity knot,EntityRenderState state,float partial){
        super.extractRenderState(knot,state,partial);
        var wrap=(LogLeashVisual.State)state;
        var pos=knot.getPos();
        var world=knot.level();
        wrap.wrapOffset=null;
        if(!world.getBlockState(pos).is(BlockTags.LOGS))return;
        wrap.wrapOffset=Vec3.atCenterOf(pos).subtract(state.x,state.y,state.z);
        int block=0,sky=0;
        for(Direction direction:Direction.Plane.HORIZONTAL){
            var face=pos.relative(direction);
            block=Math.max(block,world.getBrightness(LightLayer.BLOCK,face));
            sky=Math.max(sky,world.getBrightness(LightLayer.SKY,face));
        }
        state.lightCoords=LightCoordsUtil.pack(block,sky);
    }

    @Override protected AABB getBoundingBoxForCulling(LeashFenceKnotEntity knot,float partial){
        return knot.level().getBlockState(knot.getPos()).is(BlockTags.LOGS)
            ? new AABB(knot.getPos()).minmax(knot.getBoundingBox())
            : super.getBoundingBoxForCulling(knot,partial);
    }

    @Inject(method="submit",at=@At("HEAD"),cancellable=true)
    private void primitive$submitWrap(EntityRenderState state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera,CallbackInfo callback){
        var wrap=(LogLeashVisual.State)state;
        if(wrap.wrapOffset==null)return;
        LogLeashVisual.submit(wrap,pose,collector);
        super.submit(state,pose,collector,camera);
        callback.cancel();
    }
}
