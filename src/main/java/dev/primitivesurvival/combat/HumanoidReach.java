package dev.primitivesurvival.combat;

import dev.primitivesurvival.tribes.TribeNpc;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.item.ItemStack;

/** Survival reach starts at the eyes. Only the target contributes its hitbox. */
public final class HumanoidReach {
    private static final double BARBARIAN_REACH_PENALTY = 0.30;

    private HumanoidReach() {}

    public static boolean applies(Entity entity) {
        return entity instanceof TribeNpc || entity instanceof AbstractPiglin || entity instanceof WanderingTrader;
    }

    public static double maximum(ItemStack weapon) {
        var range = weapon.get(DataComponents.ATTACK_RANGE);
        return range == null ? 3 : range.maxReach() + range.hitboxMargin();
    }

    public static double minimum(ItemStack weapon) {
        var range = weapon.get(DataComponents.ATTACK_RANGE);
        return range == null ? 0 : Math.max(0, range.minReach() - range.hitboxMargin());
    }

    public static boolean reaches(LivingEntity attacker, Entity target) {
        var weapon = attacker.getMainHandItem();
        var box = target.getBoundingBox();
        if (target.getVehicle() != null) {
            double seat = target.getVehicle().getPassengerRidingPosition(target).y;
            box = box.setMinY(Math.clamp(seat, box.minY, box.maxY));
        }
        double distance = box.distanceToSqr(attacker.getEyePosition());
        double min = minimum(weapon), max = maximum(weapon);
        if (attacker instanceof TribeNpc npc && npc.barbarian()) {
            max = Math.max(0, max - BARBARIAN_REACH_PENALTY);
        }
        return distance >= min * min && distance <= max * max;
    }
}
