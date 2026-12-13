package dev.primitivesurvival.mixin;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keep previously saved progress intact; vanilla criteria no longer grant rewards or announcements. */
@Mixin(PlayerAdvancements.class)
public abstract class VanillaAdvancementMixin {
    @Inject(method="award",at=@At("HEAD"),cancellable=true)
    private void primitive$noVanilla(AdvancementHolder holder,String criterion,CallbackInfoReturnable<Boolean> ci){if(holder.id().getNamespace().equals("minecraft"))ci.setReturnValue(false);}
}
