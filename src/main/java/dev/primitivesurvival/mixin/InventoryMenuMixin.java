package dev.primitivesurvival.mixin;

import dev.primitivesurvival.crafting.*;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractCraftingMenu implements SelectedRecipe {
    @Shadow @Final private Player owner;
    @Unique private String primitive$recipe = "";
    @Unique private int primitive$amount;
    @Override public int primitive$batch() { return primitive$amount; }
    @Override public void primitive$batch(int count) { primitive$amount = count; }
    protected InventoryMenuMixin(MenuType<?> type, int id, int w, int h) { super(type, id, w, h); }
    @Override public String primitive$selected() { return primitive$recipe; }
    @Override public void primitive$select(String recipe) { primitive$recipe = recipe; if(recipe.isEmpty())primitive$bookChoice=false; }
    @ModifyArgs(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/AbstractCraftingMenu;<init>(Lnet/minecraft/world/inventory/MenuType;III)V"))
    private static void primitive$threeByThree(Args args) { args.set(2, 3); args.set(3, 3); }
    @ModifyArgs(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/ArmorSlot;<init>(Lnet/minecraft/world/Container;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;IIILnet/minecraft/resources/Identifier;)V"))
    private void primitive$braceletIcon(Args args) {
        if (args.get(2) == net.minecraft.world.entity.EquipmentSlot.FEET)
            args.set(6, net.minecraft.resources.Identifier.parse("primitive_survival:slot_hints/bracelet"));
    }
    @Override protected Slot addResultSlot(Player player, int x, int y) {
        // Preview cannot be transferred by vanilla clicks, number keys, pick-all or shift.
        return addSlot(new Slot(resultSlots, 0, 164, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
    }
    @Override protected void addCraftingGridSlots(int x, int y) {
        // Keep vanilla equipment/hotbar indices; append the five extra crafting slots.
        for (int i = 0; i < 4; i++) addSlot(new Slot(craftSlots, i, 98 + i % 3 * 18, 16 + i / 3 * 18));
    }
    @Inject(method = "<init>", at = @At("TAIL"))
    private void primitive$extraGridSlots(Inventory inventory, boolean active, Player player, CallbackInfo ci) {
        for (int i = 4; i < 9; i++) addSlot(new Slot(craftSlots, i, 98 + i % 3 * 18, 16 + i / 3 * 18));
    }
    @Inject(method = "getInputGridSlots", at = @At("HEAD"), cancellable = true)
    private void primitive$allGridSlots(CallbackInfoReturnable<List<Slot>> cir) {
        cir.setReturnValue(slots.stream().filter(slot -> slot.container == craftSlots).toList());
    }
    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void primitive$selectedPreview(Container container, CallbackInfo ci) {
        if (owner instanceof ServerPlayer player) HandCrafting.refresh(player);
        ci.cancel();
    }
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void primitive$denyPreviewTransfer(Player player, int slot, CallbackInfoReturnable<ItemStack> cir) {
        if (slot == 0) cir.setReturnValue(ItemStack.EMPTY);
        else if (slot >= 46 && slot < 51) {
            var source = slots.get(slot); var stack = source.getItem(); var previous = stack.copy();
            if (stack.isEmpty() || !moveItemStackTo(stack, 9, 45, false)) { cir.setReturnValue(ItemStack.EMPTY); return; }
            if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY, previous); else source.setChanged();
            source.onTake(player, stack); cir.setReturnValue(previous);
        }
    }
    @Inject(method = "removed", at = @At("HEAD"))
    private void primitive$clearSelection(Player player, CallbackInfo ci) { primitive$recipe = ""; primitive$amount = 0; primitive$bookChoice=false; if(player instanceof ServerPlayer server)CraftingGridReturns.forget(server); }
    @Unique private boolean primitive$bookChoice;
    @Override public boolean primitive$bookChoice(){return primitive$bookChoice;}
    @Override public void primitive$bookChoice(boolean value){primitive$bookChoice=value;}
}
