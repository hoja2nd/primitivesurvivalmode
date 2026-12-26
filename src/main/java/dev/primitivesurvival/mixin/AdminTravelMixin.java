package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import dev.primitivesurvival.dimensions.EndAccess;
import java.util.Set;
import net.minecraft.server.commands.TeleportCommand;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TeleportCommand.class)
public abstract class AdminTravelMixin {
    @WrapOperation(method="performTeleport",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FFZ)Z"))
    private static boolean primitive$admin(Entity entity,ServerLevel level,double x,double y,double z,Set<Relative> relatives,
            float yaw,float pitch,boolean resetCamera,Operation<Boolean> original){
        if(level.dimension()==Level.END&&entity instanceof ServerPlayer player)
            return EndAccess.command(player,()->original.call(entity,level,x,y,z,relatives,yaw,pitch,resetCamera));
        return original.call(entity,level,x,y,z,relatives,yaw,pitch,resetCamera);
    }
}
