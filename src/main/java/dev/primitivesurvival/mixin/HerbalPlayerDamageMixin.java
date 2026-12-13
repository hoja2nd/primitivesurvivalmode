package dev.primitivesurvival.mixin;

import dev.primitivesurvival.brewing.DelayedDamage;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Player.class)
public abstract class HerbalPlayerDamageMixin {
    @ModifyArg(method="actuallyHurt",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;setHealth(F)V"),index=0)
    private float primitive$deferHealth(float health){return DelayedDamage.healthAfterHit((Player)(Object)this,health);}
}
