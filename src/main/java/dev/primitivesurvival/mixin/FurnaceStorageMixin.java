package dev.primitivesurvival.mixin;

import dev.primitivesurvival.furnace.*;
import dev.primitivesurvival.Embers;
import dev.primitivesurvival.ModItems;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceStorageMixin implements FurnaceAccess {
    @Shadow protected NonNullList<ItemStack> items;
    @Shadow @Final protected ContainerData dataAccess;
    @Shadow protected abstract int getBurnDuration(ServerLevel level, ItemStack fuel);
    @Unique private String primitive$selected = "";
    @Override public ContainerData primitive$data() { return dataAccess; }
    @Override public String primitive$recipe() { return primitive$selected; }
    @Override public void primitive$recipe(String recipe) { primitive$selected = recipe; }
    @Override public int primitive$duration(ServerLevel level, ItemStack fuel) { return getBurnDuration(level, fuel); }
    @Inject(method = "<init>", at = @At("TAIL"))
    private void primitive$tenFuelSlots(BlockEntityType<?> type, BlockPos pos, BlockState state, RecipeType<?> recipeType, CallbackInfo ci) {
        if ((Object)this instanceof FurnaceBlockEntity) items = NonNullList.withSize(12, ItemStack.EMPTY);
    }
    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void primitive$loadRecipe(ValueInput input, CallbackInfo ci) { primitive$selected = input.getStringOr("primitive_selected_recipe", ""); }
    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void primitive$saveRecipe(ValueOutput output, CallbackInfo ci) { output.putString("primitive_selected_recipe", primitive$selected); }
    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
    private static void primitive$burn(ServerLevel level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity entity, CallbackInfo ci) {
        if (entity instanceof FurnaceBlockEntity furnace) { PrimitiveFurnaces.tick(level, pos, state, furnace); ci.cancel(); }
    }
    @Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
    private void primitive$fuelOnly(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof FurnaceBlockEntity furnace) cir.setReturnValue(PrimitiveFurnaces.canPlace(furnace, slot, stack));
    }
    @Inject(method = "getSlotsForFace", at = @At("HEAD"), cancellable = true)
    private void primitive$automation(Direction face, CallbackInfoReturnable<int[]> cir) {
        if (!((Object)this instanceof FurnaceBlockEntity)) return;
        if (face == Direction.DOWN && items.getFirst().is(ModItems.FIRED_BOWL)) cir.setReturnValue(new int[]{2, 1, 0});
        else if (face != Direction.UP && face != Direction.DOWN) cir.setReturnValue(PrimitiveFurnaces.FUEL_SLOTS.clone());
    }
    @Inject(method = "canTakeItemThroughFace", at = @At("HEAD"), cancellable = true)
    private void primitive$noHopperCopy(int slot, ItemStack stack, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof FurnaceBlockEntity && Embers.is(stack) && dataAccess.get(0) > 0) cir.setReturnValue(false);
    }
}
