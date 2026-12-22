package dev.primitivesurvival.tribes;

import dev.primitivesurvival.combat.HumanoidReach;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

final class MercenaryEquipment {
    static final int PACK_SIZE = 12;
    static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private MercenaryEquipment() {}

    static void update(TribeNpc npc) {
        if (!npc.hired() || !npc.isAlive() || npc.drinkingMedicine()) return;
        SimpleContainer bag = npc.mercenaryInventory();
        for (var slot : ARMOR) {
            int best = -1;
            double rating = armor(npc.getItemBySlot(slot), slot);
            for (int i = 0; i < bag.getContainerSize(); i++) {
                var stack = bag.getItem(i);
                double score = armor(stack, slot);
                if (score > rating && canSwap(bag, stack, npc.getItemBySlot(slot))) {
                    rating = score;
                    best = i;
                }
            }
            if (best >= 0) swap(npc, slot, best);
        }
        if (npc.isUsingItem()) return;
        var current = npc.getMainHandItem();
        var target = npc.getTarget();
        double distance = target == null ? 0 : Math.sqrt(target.getBoundingBox().distanceToSqr(npc.getEyePosition()));
        boolean ammo = npc.hasArrows();
        double score = weapon(npc, current, ammo, distance);
        int best = -1;
        for (int i = 0; i < bag.getContainerSize(); i++) {
            var stack = bag.getItem(i);
            double candidate = weapon(npc, stack, ammo, distance);
            if (candidate > score && canSwap(bag, stack, current)) {
                score = candidate;
                best = i;
            }
        }
        if (best >= 0) swap(npc, EquipmentSlot.MAINHAND, best);
        npc.archer(ammo && npc.getMainHandItem().getItem() instanceof BowItem);
    }

    private static double armor(ItemStack stack, EquipmentSlot slot) {
        var equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.slot() != slot) return 0;
        var modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return modifiers.compute(Attributes.ARMOR, 0, slot) + .5 * modifiers.compute(Attributes.ARMOR_TOUGHNESS, 0, slot);
    }

    private static double weapon(TribeNpc npc, ItemStack stack, boolean ammo, double distance) {
        if (stack.isEmpty()) return 0;
        if (stack.getItem() instanceof BowItem) {
            double projectileDamage = stack.is(dev.primitivesurvival.combat.Archery.HORN_BOW) ? 4.32 : 3.2;
            return ammo ? reachScore(projectileDamage * 20 / TribalBowGoal.SHOT_TICKS, 0, TribalBowGoal.RANGE, distance) : 0;
        }
        var modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        double base = npc.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        double damage = modifiers.compute(Attributes.ATTACK_DAMAGE, base, EquipmentSlot.MAINHAND);
        double speed = modifiers.compute(Attributes.ATTACK_SPEED, npc.getAttributeBaseValue(Attributes.ATTACK_SPEED), EquipmentSlot.MAINHAND);
        if (damage <= base || speed <= 0) return 0;
        int interval = Math.max(1, Mth.ceil((float) (20 / speed)));
        return reachScore(damage * 20 / interval, HumanoidReach.minimum(stack), HumanoidReach.maximum(stack), distance);
    }

    private static double reachScore(double dps, double minimum, double reach, double distance) {
        if (distance > 0 && distance < minimum) return dps * .25;
        double gap = Math.max(0, distance - reach);
        // Reward reach in close comparisons, and account for the time spent closing the gap.
        return dps * (.7 + .1 * Math.min(reach, 6)) / (1 + gap);
    }

    private static boolean canSwap(SimpleContainer bag, ItemStack stack, ItemStack equipped) {
        return stack.getCount() == 1 || equipped.isEmpty() || emptySlot(bag) >= 0;
    }

    private static int emptySlot(SimpleContainer bag) {
        for (int i = 0; i < bag.getContainerSize(); i++) if (bag.getItem(i).isEmpty()) return i;
        return -1;
    }

    private static void swap(TribeNpc npc, EquipmentSlot slot, int index) {
        var bag = npc.mercenaryInventory();
        var equipped = npc.getItemBySlot(slot);
        var picked = bag.removeItem(index, 1);
        if (!equipped.isEmpty()) bag.setItem(bag.getItem(index).isEmpty() ? index : emptySlot(bag), equipped);
        npc.setItemSlot(slot, picked);
    }
}
