package dev.primitivesurvival.mixin;

import dev.primitivesurvival.tutorial.TutorialRooms;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Native armor, damage and hurt animations remain; the authored combat room clamps actual health. */
@Mixin(LivingEntity.class)
public abstract class TutorialHealthMixin {
    @ModifyVariable(method="setHealth",at=@At("HEAD"),argsOnly=true)
    private float primitive$tutorialHealth(float value){return (Object)this instanceof ServerPlayer player&&TutorialRooms.modern(player.level())?Math.max(1,value):value;}
}
