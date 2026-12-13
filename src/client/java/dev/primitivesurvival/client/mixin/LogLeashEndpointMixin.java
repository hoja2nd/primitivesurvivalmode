package dev.primitivesurvival.client.mixin;

import dev.primitivesurvival.client.LogLeashVisual;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class LogLeashEndpointMixin {
    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void primitive$connectToWrap(Entity entity,EntityRenderState state,float partial,CallbackInfo callback){
        if(state.leashStates==null||!(entity instanceof Leashable animal))return;
        var world=entity.level();
        if(!(animal.getLeashHolder() instanceof LeashFenceKnotEntity knot)||!world.getBlockState(knot.getPos()).is(BlockTags.LOGS)){
            for(var line:state.leashStates)LogLeashVisual.useWorldPixels(line,false);
            return;
        }
        var center=Vec3.atCenterOf(knot.getPos());
        for(var line:state.leashStates){
            line.end=LogLeashVisual.attachmentOnWrap(center,line.start);
            LogLeashVisual.useWorldPixels(line,true);
            var endpoint=BlockPos.containing(line.end);
            line.endBlockLight=world.getBrightness(LightLayer.BLOCK,endpoint);
            line.endSkyLight=world.getBrightness(LightLayer.SKY,endpoint);
        }
    }
}
