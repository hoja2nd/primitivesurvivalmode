package dev.primitivesurvival.mixin;
import dev.primitivesurvival.entities.EquineFlee;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(MoveControl.class)
public abstract class EquineFleeMoveMixin {
    @Shadow @Final protected Mob mob;
    @Shadow protected double wantedX,wantedZ;
    @ModifyArg(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/ai/control/MoveControl;rotlerp(FFF)F"),index=2)
    private float turn(float original){return EquineFlee.active(mob)?EquineFlee.TURN_PER_TICK:original;}
    @ModifyArg(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Mob;setSpeed(F)V"),index=0)
    private float gallop(float requested){
        if(!EquineFlee.active(mob))return requested;
        float bearing=(float)Math.toDegrees(Math.atan2(wantedZ-mob.getZ(),wantedX-mob.getX()))-90;
        float angle=Math.abs(Mth.wrapDegrees(bearing-mob.getYRot()));
        float corner=(float)Math.max(.15,Math.cos(Math.toRadians(Math.min(90,angle))));
        float capped=(float)Math.min(requested,EquineFlee.pace(mob))*corner;
        return mob.getType()==net.minecraft.world.entity.EntityTypes.HORSE?capped:Math.min(capped,mob.getSpeed()+.025F);
    }
}
