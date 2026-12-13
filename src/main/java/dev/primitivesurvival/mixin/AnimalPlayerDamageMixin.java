package dev.primitivesurvival.mixin;
import dev.primitivesurvival.entities.AnimalBrain;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Keep native mob damage, armor, shields and attribution; bypass only Peaceful's zero multiplier. */
@Mixin(Player.class)
public abstract class AnimalPlayerDamageMixin {
    @Redirect(method="hurtServer",at=@At(value="INVOKE",target="Lnet/minecraft/world/damagesource/DamageSource;scalesWithDifficulty()Z"))
    private boolean primitive$animalDamage(DamageSource source,ServerLevel level,DamageSource original,float damage){
        if(level.getDifficulty()==Difficulty.PEACEFUL&&(source.is(DamageTypes.MOB_ATTACK)||source.is(DamageTypes.MOB_PROJECTILE)||source.is(DamageTypes.SPIT)||source.is(DamageTypes.STING))&&source.getEntity() instanceof PathfinderMob mob&&(AnimalBrain.attacksInPeaceful(mob)||mob instanceof dev.primitivesurvival.tribes.TribeNpc))return false;
        return source.scalesWithDifficulty();
    }
}
