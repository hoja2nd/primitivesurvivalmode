package dev.primitivesurvival.mixin;
import dev.primitivesurvival.carcass.Carcasses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gamerules.GameRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(LivingEntity.class)
public abstract class CarcassDropsMixin {
    // Only bypass the native age gate here. Keep mob drops, XP and other death paths independent.
    @ModifyExpressionValue(method="dropAllDeathLoot",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;shouldDropLoot(Lnet/minecraft/server/level/ServerLevel;)Z"))
    private boolean primitive$young(boolean allowed,ServerLevel world,DamageSource source){
        LivingEntity mob=(LivingEntity)(Object)this;
        return allowed || (mob.isBaby() && (Carcasses.supported(mob) || mob instanceof dev.primitivesurvival.dimensions.PiglinMarket.Partner)
            && world.getGameRules().get(GameRules.MOB_DROPS));
    }
    @Shadow protected abstract void dropFromLootTable(ServerLevel world,DamageSource source,boolean killedByPlayer);
    @Shadow protected abstract void dropCustomDeathLoot(ServerLevel world,DamageSource source,boolean killedByPlayer);
    @Redirect(method="dropAllDeathLoot",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;dropFromLootTable(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V"))
    private void primitive$body(LivingEntity animal,ServerLevel world,DamageSource source,boolean playerKilled){if(animal instanceof dev.primitivesurvival.dimensions.PiglinMarket.Partner pig) pig.corpse(world);else if(Carcasses.supported(animal))Carcasses.create(world,animal,source);else dropFromLootTable(world,source,playerKilled);}
    @Redirect(method="dropAllDeathLoot",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;dropCustomDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;Z)V"))
    private void primitive$storedResources(LivingEntity animal,ServerLevel world,DamageSource source,boolean playerKilled){if(!Carcasses.supported(animal))dropCustomDeathLoot(world,source,playerKilled);}
}
