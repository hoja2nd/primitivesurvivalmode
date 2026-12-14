package dev.primitivesurvival.dimensions;

import dev.primitivesurvival.combat.Archery;
import dev.primitivesurvival.combat.MetalWeapons;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ChargedProjectiles;
import java.util.List;

/** The native inventory persists loose arrows and the spare weapon. The charged arrow lives in the crossbow. */
public final class PiglinArchery {
    private PiglinArchery() {}

    public static void equip(Piglin pig) {
        if(!pig.isAdult() || !pig.getMainHandItem().is(Items.CROSSBOW)) return;
        var bag=pig.getInventory();
        if(!bag.hasAnyMatching(s->s.is(Archery.ARROW)))
            bag.addItem(new ItemStack(Archery.ARROW,6+Math.floorMod(pig.getUUID().hashCode(),11)));
        if(!bag.hasAnyMatching(s->s.is(MetalWeapons.goldSword())))
            bag.addItem(new ItemStack(MetalWeapons.goldSword()));
    }

    public static boolean load(Piglin pig,ItemStack bow) {
        if(CrossbowItem.isCharged(bow)) return true;
        var bag=pig.getInventory();
        for(int i=0;i<bag.getContainerSize();i++) {
            if(!bag.getItem(i).is(Archery.ARROW)) continue;
            var arrow=bag.removeItem(i,1);
            bow.set(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.ofNonEmpty(List.of(arrow)));
            return true;
        }
        return false;
    }

    public static void checkWeapon(Piglin pig) {
        var bow=pig.getMainHandItem();
        if(!bow.is(Items.CROSSBOW) && !bow.isEmpty()) return;
        if(CrossbowItem.isCharged(bow)) {
            var charge=bow.get(DataComponents.CHARGED_PROJECTILES);
            // Convert a legacy loaded shot once, without creating extra loose ammunition.
            if(charge.size()!=1 || !charge.contains(Archery.ARROW))
                bow.set(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Archery.ARROW))));
            return;
        }
        var bag=pig.getInventory();
        if(!bow.isEmpty() && bag.hasAnyMatching(s->s.is(Archery.ARROW))) return;
        for(int i=0;i<bag.getContainerSize();i++) {
            if(!bag.getItem(i).is(MetalWeapons.goldSword())) continue;
            var sword=bag.removeItemNoUpdate(i);
            pig.setChargingCrossbow(false);
            pig.setItemSlot(EquipmentSlot.MAINHAND,sword);
            bag.setItem(i,bow);
            return;
        }
    }
}
