package dev.primitivesurvival.mixin;
import dev.primitivesurvival.furnace.PrimitiveFurnaceMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(FurnaceBlockEntity.class)
public abstract class FurnaceMenuMixin {
    @Inject(method = "createMenu", at = @At("HEAD"), cancellable = true)
    private void primitive$bookMenu(int id, Inventory inventory, CallbackInfoReturnable<AbstractContainerMenu> cir) {
        cir.setReturnValue(new PrimitiveFurnaceMenu(id, inventory, (FurnaceBlockEntity)(Object)this));
    }
}
