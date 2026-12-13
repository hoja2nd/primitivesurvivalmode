package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tribes.CampProperty;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ChestMenu.class)
public abstract class CampStorageMenuMixin {
    @Inject(method="<init>(Lnet/minecraft/world/inventory/MenuType;ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/Container;I)V",at=@At("TAIL"))
    private void primitive$inspect(MenuType<?> type,int id,Inventory inventory,Container contents,int rows,CallbackInfo ci){CampProperty.opened((ChestMenu)(Object)this,inventory,contents);}
}
