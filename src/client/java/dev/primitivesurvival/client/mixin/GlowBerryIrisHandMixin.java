package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.IdMapUniforms$HeldItemSupplier", remap = false)
public abstract class GlowBerryIrisHandMixin {
    @WrapOperation(method = {"update", "applyOldHandLighting"}, at = @At(value = "INVOKE",
        target = "Lnet/irisshaders/iris/api/v0/item/IrisItemLightProvider;getLightEmission(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)I"),
        require = 0)
    private int primitive$noHeldBerryLight(@Coerce Object provider, Player player, ItemStack stack, Operation<Integer> original) {
        return stack.is(Items.GLOW_BERRIES) ? 0 : original.call(provider, player, stack);
    }
}
