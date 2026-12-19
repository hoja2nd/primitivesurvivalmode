package dev.primitivesurvival.mixin;

import dev.primitivesurvival.combat.Sharpening;
import dev.primitivesurvival.equipment.FishingTackle;
import dev.primitivesurvival.equipment.HelmetHorns;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemStack.class)
public abstract class SharpenedStackMixin {
    @Inject(method="<init>(Lnet/minecraft/core/Holder;ILnet/minecraft/core/component/PatchedDataComponentMap;)V",at=@At("TAIL"))
    private void primitive$updatedWeaponBase(net.minecraft.core.Holder<net.minecraft.world.item.Item> item,int count,net.minecraft.core.component.PatchedDataComponentMap components,CallbackInfo ci){dev.primitivesurvival.CombatRules.updateLegacyWeapon((ItemStack)(Object)this);}
    @Unique private int primitive$damageBefore;
    @Inject(method="setDamageValue",at=@At("HEAD"))
    private void primitive$rememberWear(int damage,CallbackInfo ci){primitive$damageBefore=((ItemStack)(Object)this).getDamageValue();}
    @Inject(method="setDamageValue",at=@At("RETURN"))
    private void primitive$edgeWear(int damage,CallbackInfo ci){var s=(ItemStack)(Object)this;Sharpening.consume(s,Math.max(0,s.getDamageValue()-primitive$damageBefore));}
    @Inject(method="isBarVisible",at=@At("HEAD"),cancellable=true)
    private void primitive$edgeVisible(CallbackInfoReturnable<Boolean> ci){if(Sharpening.remaining((ItemStack)(Object)this)>0)ci.setReturnValue(true);}
    @Inject(method="getTooltipLines",at=@At("RETURN"),cancellable=true)
    private void primitive$equipmentTooltip(CallbackInfoReturnable<List<Component>> ci) {
        var stack = (ItemStack) (Object) this;
        if (stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT).hideTooltip()) return;
        boolean bread = stack.has(dev.primitivesurvival.ModComponents.BREAD);
        var stones = dev.primitivesurvival.equipment.BraceletGems.stones(stack);
        var horns = HelmetHorns.kind(stack);
        var hide = dev.primitivesurvival.equipment.TrophyFurs.hide(stack);
        int tackle = FishingTackle.on(stack);
        int edge = Sharpening.remaining(stack);
        if (!bread && stones.isEmpty() && horns.isEmpty() && hide.isEmpty() && tackle == 0 && edge == 0) return;
        var lines = new ArrayList<>(ci.getReturnValue());
        if (bread) dev.primitivesurvival.food.Bread.tooltip(stack, lines::add);
        if (!stones.isEmpty()) dev.primitivesurvival.equipment.BraceletGems.tooltip(stones,lines);
        if (!horns.isEmpty()) lines.add(Component.translatable("primitive.helmet_horns." + horns).withColor(0xC8B58A));
        if (!hide.isEmpty()) lines.add(Component.translatable("primitive.helmet_hide." + hide).withColor(0xC8B58A));
        if (FishingTackle.has(tackle, FishingTackle.FLOAT)) lines.add(Component.translatable("item.primitive_survival.fishing_float").withColor(0xC8B58A));
        if (FishingTackle.has(tackle, FishingTackle.SINKER)) lines.add(Component.translatable("primitive.fishing_sinker").withColor(0xC8B58A));
        if (edge > 0) lines.add(Component.translatable("primitive.sharpened", edge).withColor(Sharpening.BLUE & 0xFFFFFF));
        ci.setReturnValue(lines);
    }
}
