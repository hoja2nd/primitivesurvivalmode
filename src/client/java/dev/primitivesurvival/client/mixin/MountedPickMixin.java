package dev.primitivesurvival.client.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import dev.primitivesurvival.mounts.Mounts;
import java.util.function.Predicate;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.phys.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(LocalPlayer.class)
public abstract class MountedPickMixin {
    @WrapOperation(method="raycastHitResult",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/component/AttackRange;getClosesetHit(Lnet/minecraft/world/entity/Entity;FLjava/util/function/Predicate;)Lnet/minecraft/world/phys/HitResult;"))
    private HitResult primitive$weaponRangeSkipsOwnMount(AttackRange attack,Entity camera,float tick,Predicate<Entity> matching,Operation<HitResult> original){return original.call(attack,camera,tick,matching.and(e->e!=camera.getVehicle()||!Mounts.supports(e)));}
    @WrapOperation(method="pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
    private static EntityHitResult primitive$ignoreOwnMount(Entity camera,Vec3 from,Vec3 to,AABB box,Predicate<Entity> matching,double range,Operation<EntityHitResult> original){return original.call(camera,from,to,box,matching.and(e->e!=camera.getVehicle()||!Mounts.supports(e)),range);}
}
