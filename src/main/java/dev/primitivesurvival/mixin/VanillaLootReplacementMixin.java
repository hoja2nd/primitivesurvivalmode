package dev.primitivesurvival.mixin;
import java.util.function.Consumer;
import dev.primitivesurvival.world.VanillaReplacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(LootTable.class)
public abstract class VanillaLootReplacementMixin {
    @ModifyVariable(method="getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",at=@At("HEAD"),argsOnly=true)
    private Consumer<ItemStack> primitive$oneItemVersion(Consumer<ItemStack> output){return VanillaReplacements.loot(output);}
}
