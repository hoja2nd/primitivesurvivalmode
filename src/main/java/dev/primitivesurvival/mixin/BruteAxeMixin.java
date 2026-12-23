package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.combat.MetalWeapons;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PiglinBrute.class)
public abstract class BruteAxeMixin {
    @org.spongepowered.asm.mixin.injection.Inject(method="finalizeSpawn",at=@At("RETURN"))
    private void primitive$kit(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.entity.SpawnGroupData> cir) {
        dev.primitivesurvival.dimensions.PiglinEquipment.finishSpawn((PiglinBrute)(Object)this);
    }
    @ModifyExpressionValue(method={"populateDefaultEquipmentSlots","wantsToPickUp"},at=@At(value="FIELD",target="Lnet/minecraft/world/item/Items;GOLDEN_AXE:Lnet/minecraft/world/item/Item;"),require=2)
    private Item primitive$axe(Item original){return MetalWeapons.goldAxe();}
}
