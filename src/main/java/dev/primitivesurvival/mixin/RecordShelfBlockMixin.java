package dev.primitivesurvival.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import dev.primitivesurvival.records.*;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(ChiseledBookShelfBlock.class)
public abstract class RecordShelfBlockMixin {
    @WrapOperation(method="useItemOn",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean primitive$tablet(ItemStack stack,TagKey<Item> tag,Operation<Boolean> original,ItemStack held,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){return state.getBlock() instanceof RecordShelves.Shelf?ClayTablets.locked(stack,level):original.call(stack,tag);}
}
