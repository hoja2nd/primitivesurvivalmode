package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.llamalad7.mixinextras.sugar.Local;
import dev.primitivesurvival.entities.PolarBearBounds;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileUtil.class)
public abstract class PolarBearProjectileMixin {
    private static final String ONE="getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;";
    private static final String MANY="getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;";
    @WrapOperation(method={ONE,MANY},at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private static List<Entity> primitive$headCandidates(Level level,Entity source,AABB search,Predicate<Entity> matching,Operation<List<Entity>> original){
        var found=original.call(level,source,search,matching);if(!(source instanceof Projectile))return found;
        var bears=level.getEntitiesOfClass(PolarBear.class,search.inflate(3),e->e!=source&&matching.test(e));if(bears.isEmpty())return found;
        var result=new ArrayList<>(found);for(var bear:bears)if(!result.contains(bear))result.add(bear);return result;
    }
    @WrapOperation(method={ONE,MANY},at=@At(value="INVOKE",target="Lnet/minecraft/world/phys/AABB;clip(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Ljava/util/Optional;"))
    private static Optional<Vec3> primitive$headHit(AABB box,Vec3 from,Vec3 to,Operation<Optional<Vec3>> original,@Local(name="entity") Entity target,@Local(argsOnly=true) Entity source){
        var body=original.call(box,from,to);if(!(source instanceof Projectile)||!(target instanceof PolarBear bear))return body;
        double margin=Math.max(0,bear.getBoundingBox().minX-box.minX);var head=PolarBearBounds.clipHead(bear,from,to,margin);
        return head.isPresent()&&(body.isEmpty()||from.distanceToSqr(head.get())<from.distanceToSqr(body.get()))?head:body;
    }
}
