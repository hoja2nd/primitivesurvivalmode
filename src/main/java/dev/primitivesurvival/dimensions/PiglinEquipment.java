package dev.primitivesurvival.dimensions;

import com.google.gson.JsonObject;
import dev.primitivesurvival.combat.MetalWeapons;
import dev.primitivesurvival.equipment.PlateArmor;
import java.util.Random;
import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.piglin.*;
import net.minecraft.world.item.*;

public final class PiglinEquipment {
    public record Roll(boolean gold,boolean sword,boolean chest,boolean legs) {}
    private record Chances(double gold,double sword,double chest,double legs) {}
    private static Chances chances;

    private static double probability(JsonObject config,String name){
        double value=config.get(name).getAsDouble();
        if(!(value>=0 && value<=1))throw new IllegalArgumentException("Invalid piglin equipment probability: "+name);
        return value;
    }
    static void configure(JsonObject config){
        chances=new Chances(probability(config,"gold_greaves"),probability(config,"netherite_longsword"),
            probability(config,"netherite_chestplate"),probability(config,"netherite_greaves"));
    }
    public static Roll roll(UUID id){
        // Separate stream from trades, arrows, the vanilla armor rolls and structure loot.
        var r=new Random(id.getMostSignificantBits()^Long.rotateLeft(id.getLeastSignificantBits(),23)^0x71B316824F03L);
        return new Roll(r.nextDouble()<chances.gold,r.nextDouble()<chances.sword,
            r.nextDouble()<chances.chest,r.nextDouble()<chances.legs);
    }
    public static void finishSpawn(AbstractPiglin mob){
        if(mob.level().isClientSide())return;
        var state=((PiglinMarket.Partner)mob).primitive$inventory();
        if(state.equipmentRolled)return;
        state.equipmentRolled=true;
        if(!mob.isAdult())return;
        var r=roll(mob.getUUID());
        if(r.sword)mob.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(MetalWeapons.ITEMS.get("netherite_longsword")));
        if(r.chest)mob.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.NETHERITE_CHESTPLATE));
        if(r.legs)mob.setItemSlot(EquipmentSlot.LEGS,new ItemStack(Items.NETHERITE_LEGGINGS));
        else if(r.gold && mob.getItemBySlot(EquipmentSlot.LEGS).isEmpty())
            mob.setItemSlot(EquipmentSlot.LEGS,new ItemStack(PlateArmor.ITEMS.get("gold_greaves")));
        if(mob instanceof Piglin pig)PiglinArchery.equip(pig);
    }
    private PiglinEquipment(){}
}
