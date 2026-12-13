package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.tobacco.Tobacco;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.IsUsingItem;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** Fuel sync replaces a held stack between ticks; the synchronized used hand stays stable. */
@Mixin(IsUsingItem.class)
public abstract class PipeUsingItemMixin {
    @Inject(method="get",at=@At("HEAD"),cancellable=true)
    private void primitive$pipeUse(ItemStack stack,ClientLevel level,LivingEntity owner,int seed,ItemDisplayContext context,CallbackInfoReturnable<Boolean> ci){
        if(!Tobacco.is(stack)||owner==null)return;
        boolean right=context==ItemDisplayContext.FIRST_PERSON_RIGHT_HAND||context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        boolean left=context==ItemDisplayContext.FIRST_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        if(right||left)ci.setReturnValue(Tobacco.inhaling(owner)&&(owner.getUsedItemHand().asArm(owner.getMainArm())==HumanoidArm.RIGHT?right:left));
    }
}
