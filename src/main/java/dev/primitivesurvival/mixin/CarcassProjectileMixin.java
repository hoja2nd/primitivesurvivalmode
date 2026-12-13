package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.primitivesurvival.carcass.CarcassEntity;
import dev.primitivesurvival.carcass.CarcassProjectile;
import dev.primitivesurvival.carcass.ProjectileImpact;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractArrow.class)
public abstract class CarcassProjectileMixin extends Projectile implements CarcassProjectile {
    @Shadow public int shakeTime;
    @Shadow public AbstractArrow.Pickup pickup;
    @Shadow protected abstract void setInGround(boolean lodged);
    @Shadow public abstract void setCritArrow(boolean critical);
    @Shadow protected abstract SoundEvent getHitGroundSoundEvent();
    @Shadow private void setPierceLevel(byte level) { throw new AssertionError(); }
    @Shadow private void resetPiercedEntities() { throw new AssertionError(); }

    @Unique private static final EntityDataAccessor<String> PRIMITIVE_TARGET =
        SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.STRING);
    @Unique private static final EntityDataAccessor<Vector3fc> PRIMITIVE_POINT =
        SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.VECTOR3);
    @Unique private static final EntityDataAccessor<Vector3fc> PRIMITIVE_DIRECTION =
        SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.VECTOR3);
    @Unique private static final EntityDataAccessor<Boolean> PRIMITIVE_CORPSE_HIT =
        SynchedEntityData.defineId(AbstractArrow.class, EntityDataSerializers.BOOLEAN);
    @Unique private UUID primitive$target;
    @Unique private ProjectileImpact primitive$impact;
    @Unique private ProjectileImpact primitive$incoming;
    @Unique private Vec3 primitive$legacyOffset = Vec3.ZERO;
    @Unique private float primitive$legacyYaw;
    @Unique private int primitive$missing;

    protected CarcassProjectileMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void primitive$defineLodgedData(SynchedEntityData.Builder data, CallbackInfo ci) {
        data.define(PRIMITIVE_TARGET, "").define(PRIMITIVE_POINT, new Vector3f())
            .define(PRIMITIVE_DIRECTION, new Vector3f()).define(PRIMITIVE_CORPSE_HIT, false);
    }

    @Override
    public UUID primitive$lodgedTarget() {
        if (!level().isClientSide()) return primitive$target;
        String id = entityData.get(PRIMITIVE_TARGET);
        return id.isEmpty() ? null : UUID.fromString(id);
    }

    @Override
    public ProjectileImpact primitive$impact() {
        if (!level().isClientSide()) return primitive$impact;
        return entityData.get(PRIMITIVE_TARGET).isEmpty() ? null : new ProjectileImpact(
            new Vec3(entityData.get(PRIMITIVE_POINT)), new Vec3(entityData.get(PRIMITIVE_DIRECTION)),
            entityData.get(PRIMITIVE_CORPSE_HIT));
    }

    @Unique
    private void primitive$syncAttachment() {
        if (primitive$target == null || primitive$impact == null) {
            entityData.set(PRIMITIVE_TARGET, "");
            return;
        }
        entityData.set(PRIMITIVE_POINT, primitive$impact.point().toVector3f());
        entityData.set(PRIMITIVE_DIRECTION, primitive$impact.direction().toVector3f());
        entityData.set(PRIMITIVE_CORPSE_HIT, primitive$impact.alreadyCarcass());
        entityData.set(PRIMITIVE_TARGET, primitive$target.toString());
    }

    @Override
    public void primitive$embed(LivingEntity target, ProjectileImpact impact) {
        if (primitive$target != null || !(level() instanceof ServerLevel world)) return;
        primitive$impact = impact;
        var body = target.isAlive() ? null : primitive$findBody(world, target.getUUID(), target.getBoundingBox());
        LivingEntity host = body == null ? target : body;
        primitive$target = host.getUUID();
        primitive$syncAttachment();
        primitive$follow(host);
        setDeltaMovement(Vec3.ZERO);
        setInGround(true);
        setCritArrow(false);
        setPierceLevel((byte) 0);
        resetPiercedEntities();
        shakeTime = 7;
        needsSync = true;
    }

    @Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
    private void primitive$hitCarcass(EntityHitResult hit, CallbackInfo ci) {
        if (primitive$lodgedTarget() != null) {
            ci.cancel();
        } else if (hit.getEntity() instanceof LivingEntity target) {
            var impact = ProjectileImpact.capture(target, hit.getLocation(), getDeltaMovement());
            if (target instanceof CarcassEntity) {
                primitive$embed(target, impact);
                if (!level().isClientSide()) playSound(getHitGroundSoundEvent(), 1, 1);
                ci.cancel();
            } else {
                primitive$incoming = impact;
            }
        }
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/arrow/AbstractArrow;discard()V", ordinal = 1))
    private void primitive$keepSuccessfulArrow(AbstractArrow arrow, Operation<Void> original, @Local(argsOnly = true) EntityHitResult hit) {
        if (hit.getEntity() instanceof LivingEntity target && primitive$incoming != null && !level().isClientSide()) {
            primitive$embed(target, primitive$incoming);
        }
        else original.call(arrow);
    }

    @Inject(method = "onHitEntity", at = @At("RETURN"))
    private void primitive$clearIncoming(EntityHitResult hit, CallbackInfo ci) {
        primitive$incoming = null;
    }

    @WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setArrowCount(I)V"))
    private void primitive$useActualArrow(LivingEntity target, int count, Operation<Void> original) {
        // A lodged arrow is now independently rendered and recoverable.
    }

    @Inject(method = "shouldFall", at = @At("HEAD"), cancellable = true)
    private void primitive$keepLodged(CallbackInfoReturnable<Boolean> ci) {
        if (primitive$lodgedTarget() != null) ci.setReturnValue(false);
    }

    @Inject(method = "tickDespawn", at = @At("HEAD"), cancellable = true)
    private void primitive$keepRecoverableProjectile(CallbackInfo ci) {
        if (primitive$target != null && pickup == AbstractArrow.Pickup.ALLOWED) ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void primitive$followTarget(CallbackInfo ci) {
        if (primitive$target == null || !(level() instanceof ServerLevel world)) return;
        var found = world.getEntity(primitive$target);
        if (found instanceof LivingEntity target && target.isAlive()) {
            if (primitive$impact == null) primitive$migrateImpact(target);
            primitive$follow(target);
            if (pickup != AbstractArrow.Pickup.DISALLOWED && shakeTime <= 0 && world.getNearestPlayer(this, 2.25) instanceof ServerPlayer player
                && player.isAlive() && player.hasLineOfSight(this)) {
                ((AbstractArrow) (Object) this).playerTouch(player);
            }
            return;
        }
        if (primitive$missing % 5 == 0) {
            var body = primitive$findBody(world, primitive$target, found == null ? getBoundingBox() : found.getBoundingBox());
            if (body != null) {
                if (primitive$impact == null) primitive$migrateImpact(body);
                primitive$target = body.getUUID();
                primitive$syncAttachment();
                primitive$follow(body);
                return;
            }
        }
        if (++primitive$missing >= 20) {
            primitive$target = null;
            primitive$impact = null;
            primitive$missing = 0;
            primitive$syncAttachment();
            setInGround(false);
            needsSync = true;
        }
    }

    @Unique
    private void primitive$follow(LivingEntity target) {
        primitive$missing = 0;
        float yaw = (float) Math.toRadians(ProjectileImpact.bodyYaw(target));
        var direction = primitive$impact.direction().yRot(-yaw);
        var newPosition = target instanceof CarcassEntity && !primitive$impact.alreadyCarcass()
            ? target.getBoundingBox().getCenter()
            : target.position().add(primitive$impact.point().yRot(-yaw)).add(direction.scale(.10));
        float newYaw = (float) Math.toDegrees(Math.atan2(direction.x, direction.z));
        float newPitch = (float) Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
        if (!newPosition.equals(position()) || newYaw != getYRot() || newPitch != getXRot()) {
            setPos(newPosition);
            setYRot(newYaw);
            setXRot(newPitch);
            needsSync = true;
        }
    }

    @Unique
    private static CarcassEntity primitive$findBody(ServerLevel world, UUID source, net.minecraft.world.phys.AABB bounds) {
        var bodies = world.getEntitiesOfClass(CarcassEntity.class, bounds.inflate(4),
            body -> source.equals(body.source()) && body.isAlive());
        return bodies.isEmpty() ? null : bodies.getFirst();
    }

    @Unique
    private void primitive$migrateImpact(LivingEntity target) {
        float yaw = (float) Math.toRadians(ProjectileImpact.bodyYaw(target));
        double heading = Math.toRadians(primitive$legacyYaw), pitch = Math.toRadians(getXRot());
        var direction = new Vec3(Math.sin(heading) * Math.cos(pitch), Math.sin(pitch), Math.cos(heading) * Math.cos(pitch));
        primitive$impact = new ProjectileImpact(primitive$legacyOffset.yRot(2 * yaw), direction, target instanceof CarcassEntity);
        primitive$syncAttachment();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void primitive$saveCarcass(ValueOutput output, CallbackInfo ci) {
        if (primitive$target == null) return;
        output.store("PrimitiveLodgedTarget", UUIDUtil.CODEC, primitive$target);
        if (primitive$impact == null) {
            output.store("PrimitiveLodgedOffset", Vec3.CODEC, primitive$legacyOffset);
            output.putFloat("PrimitiveLodgedYaw", primitive$legacyYaw);
            return;
        }
        output.store("PrimitiveImpactPoint", Vec3.CODEC, primitive$impact.point());
        output.store("PrimitiveImpactDirection", Vec3.CODEC, primitive$impact.direction());
        output.putBoolean("PrimitiveImpactCorpse", primitive$impact.alreadyCarcass());
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void primitive$loadCarcass(ValueInput input, CallbackInfo ci) {
        primitive$target = input.read("PrimitiveLodgedTarget", UUIDUtil.CODEC).orElse(null);
        var point = input.read("PrimitiveImpactPoint", Vec3.CODEC);
        primitive$impact = point.isEmpty() ? null : new ProjectileImpact(point.get(),
            input.read("PrimitiveImpactDirection", Vec3.CODEC).orElse(new Vec3(0, 0, 1)),
            input.getBooleanOr("PrimitiveImpactCorpse", false));
        primitive$legacyOffset = input.read("PrimitiveLodgedOffset", Vec3.CODEC).orElse(Vec3.ZERO);
        primitive$legacyYaw = input.getFloatOr("PrimitiveLodgedYaw", 0);
        primitive$missing = 0;
        primitive$syncAttachment();
    }
}
