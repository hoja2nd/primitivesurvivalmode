package dev.primitivesurvival.mixin;

import dev.primitivesurvival.entities.FurVariants;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Fox.class)
public abstract class FoxCoatMixin {
    @Inject(method = "populateDefaultEquipmentSlots", at = @At("RETURN"))
    private void primitive$filterSpawnMouthItem(RandomSource random, DifficultyInstance difficulty, CallbackInfo ci) {
        var fox = (Fox)(Object)this;
        var item = fox.getMainHandItem();
        // Native wheat farming and rabbit foot drops are unavailable in the default survival world.
        if (item.is(Items.WHEAT) || item.is(Items.RABBIT_FOOT)) {
            fox.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    @Inject(method = "applyImplicitComponents", at = @At("TAIL"))
    private void primitive$applySpawnEggComponents(DataComponentGetter components, CallbackInfo ci) {
        FurVariants.fromSpawnEgg((Fox)(Object)this, components);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void primitive$applySpawnEggData(ValueInput input, CallbackInfo ci) {
        FurVariants.fromSpawnEgg((Fox)(Object)this, input);
    }

    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void primitive$chooseCoat(ServerLevelAccessor level, DifficultyInstance difficulty,
                                     EntitySpawnReason reason, SpawnGroupData group,
                                     CallbackInfoReturnable<SpawnGroupData> callback) {
        FurVariants.onSpawn((Fox)(Object)this, reason);
    }
}
