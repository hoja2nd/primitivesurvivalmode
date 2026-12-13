package dev.primitivesurvival.mixin;

import dev.primitivesurvival.mounts.*;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Mixin(AbstractHorse.class)
public abstract class MountHorseMixin extends net.minecraft.world.entity.animal.Animal implements MountAccess {
    protected MountHorseMixin(net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.animal.Animal> type,net.minecraft.world.level.Level level){super(type,level);}
    @Inject(method="getRiddenSpeed",at=@At("RETURN"),cancellable=true)
    private void primitive$walkUnlessSprint(Player controller,CallbackInfoReturnable<Float> ci){var h=(AbstractHorse)(Object)this;if(Mounts.requiresBola(h)&&h.isTamed()&&!controller.isSprinting())ci.setReturnValue(ci.getReturnValue()*.45F);}
    @Inject(method="mobInteract",at=@At("HEAD"),cancellable=true)
    private void primitive$wildHorseNoInteraction(Player p,net.minecraft.world.InteractionHand hand,CallbackInfoReturnable<net.minecraft.world.InteractionResult> ci){if(dev.primitivesurvival.combat.WeaponInteractions.untiedWildHorse((net.minecraft.world.entity.Entity)(Object)this))ci.setReturnValue(dev.primitivesurvival.combat.WeaponInteractions.held(p)?net.minecraft.world.InteractionResult.PASS:net.minecraft.world.InteractionResult.CONSUME);}
    @Inject(method="setEating",at=@At("HEAD"),cancellable=true)
    private void primitive$noGrazingDuringEscape(boolean eating,CallbackInfo ci){if(eating&&dev.primitivesurvival.entities.EquineFlee.active((AbstractHorse)(Object)this))ci.cancel();}
    @Inject(method="playStepSound",at=@At("HEAD"),cancellable=true)
    private void primitive$playerWalkingSteps(net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state,CallbackInfo ci){
        if(!Mounts.riddenWalk((AbstractHorse)(Object)this))return;
        // Use the player's native surface selection and footstep primitives, at Entity's normal distance cadence.
        if(isInWater()){waterSwimSound();playMuffledStepSound(state);}
        else{
            var primary=getPrimaryStepSoundBlockPos(pos);var surface=level().getBlockState(primary);
            if(!pos.equals(primary)&&surface.is(net.minecraft.tags.BlockTags.COMBINATION_STEP_SOUND_BLOCKS))playCombinationStepSounds(surface,state);
            else super.playStepSound(primary,pos.equals(primary)?state:surface);
        }
        ci.cancel();
    }
    @Shadow protected net.minecraft.world.SimpleContainer inventory;
    @Override public net.minecraft.world.SimpleContainer primitive$cargo(){return inventory;}
    @Unique private static final EntityDataAccessor<Integer> PRIMITIVE_PHASE=SynchedEntityData.defineId(AbstractHorse.class,EntityDataSerializers.INT);
    @Unique private static final EntityDataAccessor<Boolean> PRIMITIVE_REINS=SynchedEntityData.defineId(AbstractHorse.class,EntityDataSerializers.BOOLEAN);
    @Unique private MountState primitive$state;
    @Override public MountState primitive$mount(){if(primitive$state==null)primitive$state=new MountState((AbstractHorse)(Object)this);return primitive$state;}
    @Override public int primitive$mountPhase(){return ((AbstractHorse)(Object)this).getEntityData().get(PRIMITIVE_PHASE);}
    @Override public boolean primitive$hasReins(){return ((AbstractHorse)(Object)this).getEntityData().get(PRIMITIVE_REINS);}
    @Override public void primitive$mountVisual(int phase,boolean reins){var h=(AbstractHorse)(Object)this;h.getEntityData().set(PRIMITIVE_PHASE,phase);h.getEntityData().set(PRIMITIVE_REINS,reins);}
    @Inject(method="defineSynchedData",at=@At("TAIL"))
    private void primitive$define(SynchedEntityData.Builder builder,CallbackInfo ci){builder.define(PRIMITIVE_PHASE,0);builder.define(PRIMITIVE_REINS,false);}
    @Inject(method="registerGoals",at=@At("TAIL"))
    private void primitive$goals(CallbackInfo ci){var h=(AbstractHorse)(Object)this;if(Mounts.supports(h))primitive$mount().install(((dev.primitivesurvival.entities.AnimalBrainAccess)h).primitive$goals());}
    @Inject(method="getInventoryColumns",at=@At("HEAD"),cancellable=true)
    private void primitive$saddleBags(CallbackInfoReturnable<Integer> ci){var h=(AbstractHorse)(Object)this;if(Mounts.supports(h))ci.setReturnValue(Mounts.cargoColumns(h));}
    @Inject(method="tick",at=@At("HEAD"))
    private void primitive$tameTick(CallbackInfo ci){var h=(AbstractHorse)(Object)this;if(!h.level().isClientSide()&&Mounts.supports(h))primitive$mount().tick();}
    @Inject(method="hurtServer",at=@At("HEAD"),cancellable=true)
    private void primitive$noRiderMelee(net.minecraft.server.level.ServerLevel world,net.minecraft.world.damagesource.DamageSource source,float amount,CallbackInfoReturnable<Boolean> ci){var h=(AbstractHorse)(Object)this;if(Mounts.supports(h)&&source.getDirectEntity() instanceof Player rider&&rider.getVehicle()==h&&source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK))ci.setReturnValue(false);}
    @Inject(method="doPlayerRide",at=@At("HEAD"),cancellable=true)
    private void primitive$needCapture(Player player,CallbackInfo ci){var h=(AbstractHorse)(Object)this;if(Mounts.supports(h)&&!h.isTamed())ci.cancel();}
    @ModifyExpressionValue(method={"canJump","onPlayerJump","isImmobile","getControllingPassenger"},at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/animal/equine/AbstractHorse;isSaddled()Z"))
    private boolean primitive$reinsControl(boolean saddle){var h=(AbstractHorse)(Object)this;return Mounts.supports(h)?h.isTamed()&&(saddle||primitive$hasReins()):saddle;}
    @Inject(method="isImmobile",at=@At("RETURN"),cancellable=true)
    private void primitive$rearKeepsRunning(CallbackInfoReturnable<Boolean> ci){var h=(AbstractHorse)(Object)this;if(Mounts.supports(h)&&h.isAlive()&&!h.isEating()&&h.isStanding()&&primitive$mountPhase()==2)ci.setReturnValue(false);}
    @Inject(method="getControllingPassenger",at=@At("HEAD"),cancellable=true)
    private void primitive$noWildControl(CallbackInfoReturnable<net.minecraft.world.entity.LivingEntity> ci){var h=(AbstractHorse)(Object)this;if(Mounts.supports(h)&&!h.isTamed())ci.setReturnValue(null);}
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void primitive$save(ValueOutput out,CallbackInfo ci){if(Mounts.supports((AbstractHorse)(Object)this))primitive$mount().save(out);}
    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void primitive$load(ValueInput in,CallbackInfo ci){if(Mounts.supports((AbstractHorse)(Object)this))primitive$mount().load(in);}
    @Inject(method="dropEquipment",at=@At("TAIL"))
    private void primitive$dropReins(net.minecraft.server.level.ServerLevel world,CallbackInfo ci){var h=(AbstractHorse)(Object)this;if(Mounts.supports(h)){primitive$mount().releaseBinding();var s=primitive$mount().reins.removeItemNoUpdate(0);if(!s.isEmpty())h.spawnAtLocation(world,s);}}
}
