package dev.primitivesurvival.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.primitivesurvival.equipment.FishingTackle;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingHook.class)
abstract class FishingHookTackleMixin implements FishingTackle.Cast {
    @Unique private static final EntityDataAccessor<Integer> PRIMITIVE_TACKLE =
        SynchedEntityData.defineId(FishingHook.class, EntityDataSerializers.INT);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void primitive$defineTackle(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(PRIMITIVE_TACKLE, 0);
    }

    @Override
    public int primitive$tackle() {
        return ((FishingHook) (Object) this).getEntityData().get(PRIMITIVE_TACKLE);
    }

    @Override
    public void primitive$tackle(int tackle) {
        ((FishingHook) (Object) this).getEntityData().set(PRIMITIVE_TACKLE, tackle);
    }

    @ModifyExpressionValue(method = "retrieve", at = @At(value = "FIELD",
        target = "Lnet/minecraft/world/level/storage/loot/BuiltInLootTables;FISHING:Lnet/minecraft/resources/ResourceKey;"))
    private ResourceKey<LootTable> primitive$equippedCatch(ResourceKey<LootTable> original) {
        return FishingTackle.loot(primitive$tackle());
    }
}
