package dev.primitivesurvival.brewing;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumables;

/** Native food components preserve the original planting/placement items and consumption. */
public final class EdibleHerbs {
    public static void initialize(){
        for(String id:List.of("primitive_survival:chili","primitive_survival:tea_leaves","primitive_survival:coca_leaves","primitive_survival:ginseng","primitive_survival:willow_bark","minecraft:nether_wart","minecraft:shelf_mushroom","minecraft:kelp")){
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(ResourceKey.create(Registries.ITEM,Identifier.parse(id)),(components,context,key)->{
                components.set(DataComponents.FOOD,new FoodProperties(1,.2F,!id.equals("minecraft:kelp")));
                components.set(DataComponents.CONSUMABLE,Consumables.DEFAULT_FOOD);
            });
        }
    }
    public static void consume(LivingEntity eater,ItemStack stack){
        if(eater.level().isClientSide())return;
        String id=dev.primitivesurvival.food.FoodRules.rawKey(stack);
        for(var entry:BrewingData.data().getAsJsonObject("herbs").entrySet()){
            if(!entry.getValue().getAsJsonObject().get("item").getAsString().equals(id))continue;
            for(var effect:BrewingData.dose(List.of(entry.getKey())).effects())
                eater.addEffect(new MobEffectInstance(BrewingEffects.effect(effect.id()),100,effect.amplifier()));
            return;
        }
    }
    private EdibleHerbs(){}
}
