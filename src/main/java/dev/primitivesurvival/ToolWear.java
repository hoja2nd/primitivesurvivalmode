package dev.primitivesurvival;

import net.minecraft.world.item.ItemStack;

/** A stone stack has one active stone; exhausting it exposes a fresh next stone. */
public final class ToolWear {
    /** Material identity is data, not the fact that an item happens to have durability. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> WOODEN_REMAINS = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.parse("primitive_survival:wooden_tool_remains"));
    public static boolean leavesKindling(ItemStack stack) { return !stack.isEmpty() && stack.is(WOODEN_REMAINS); }
    public static boolean stone(ItemStack stack) { return stack.getItem() instanceof StoneItem; }
    public static int maximum(ItemStack stack) { return stack.getItem() instanceof StoneItem stone?stone.stoneDurability:stack.getMaxDamage(); }
    public static int damage(ItemStack stack) { return stone(stack) ? stack.getOrDefault(ModComponents.STONE_WEAR, stack.getOrDefault(net.minecraft.core.component.DataComponents.DAMAGE, 0)) : stack.getDamageValue(); }
    public static void set(ItemStack stack, int damage) {
        if (stone(stack)) {
            stack.remove(net.minecraft.core.component.DataComponents.DAMAGE);
            if (damage == 0) stack.remove(ModComponents.STONE_WEAR); else stack.set(ModComponents.STONE_WEAR, damage);
        } else if(stack.getMaxDamage()>0)stack.setDamageValue(damage);
        else stack.remove(net.minecraft.core.component.DataComponents.DAMAGE);
    }
    /** Remove legacy zero-wear metadata accidentally written onto ordinary crafted materials. */
    public static boolean normalize(ItemStack stack){
        if(!stone(stack)&&stack.getMaxDamage()==0&&stack.has(net.minecraft.core.component.DataComponents.DAMAGE)&&stack.getDamageValue()==0){
            stack.remove(net.minecraft.core.component.DataComponents.DAMAGE);return true;
        }
        return false;
    }
}
