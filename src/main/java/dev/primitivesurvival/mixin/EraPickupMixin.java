package dev.primitivesurvival.mixin;
import dev.primitivesurvival.difficulty.EraContent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class EraPickupMixin {
    @Inject(method="playerTouch",at=@At("HEAD"),cancellable=true)
    private void primitive$pickup(Player player,CallbackInfo ci){
        if(!player.isCreative()&&EraContent.denied(player.level(),((ItemEntity)(Object)this).getItem()))ci.cancel();
    }
}
