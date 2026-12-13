package dev.primitivesurvival.mixin;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import dev.primitivesurvival.tribes.TribeNpc;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Apply the same visible NPC silhouette to native arrow/javelin and throwable collisions. */
@Mixin(ProjectileUtil.class)
public abstract class NpcProjectileHitboxMixin {
    @WrapOperation(method="getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",at=@At(value="INVOKE",target="Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;"))
    private static AABB primitive$throwableBox(AABB box,double margin,Operation<AABB> original,@Local(name="entity") Entity target,@Local(argsOnly=true) Entity source){return original.call(box,source instanceof Projectile&&target instanceof TribeNpc?Math.max(margin,target.getPickRadius()):margin);}
    @ModifyExpressionValue(method="getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private static AABB primitive$arrowBox(AABB box,@Local(name="entity") Entity target,@Local(argsOnly=true) Entity source){return source instanceof Projectile&&target instanceof TribeNpc?box.inflate(target.getPickRadius()):box;}
    @WrapOperation(method="getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;",at=@At(value="INVOKE",target="Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;"))
    private static AABB primitive$noDoubleMargin(AABB box,double margin,Operation<AABB> original,@Local(name="entity") Entity target,@Local(argsOnly=true) Entity source){return original.call(box,source instanceof Projectile&&target instanceof TribeNpc?Math.max(0,margin-target.getPickRadius()):margin);}
}
