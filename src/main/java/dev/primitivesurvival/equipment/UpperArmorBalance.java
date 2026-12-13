package dev.primitivesurvival.equipment;

import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Recognize only the old canonical upper-armor modifiers; preserve independent custom attributes. */
public final class UpperArmorBalance {
    private static final Map<String,Set<Double>> OLD=Map.ofEntries(
        Map.entry("minecraft:iron_helmet",Set.of(4d)),Map.entry("minecraft:iron_chestplate",Set.of(12d)),
        Map.entry("primitive_survival:bronze_helmet",Set.of(3d)),Map.entry("primitive_survival:bronze_chestplate",Set.of(7d)),
        Map.entry("primitive_survival:brass_helmet",Set.of(3d)),Map.entry("primitive_survival:brass_chestplate",Set.of(7d)),
        Map.entry("primitive_survival:meteoric_iron_helmet",Set.of(4d,5d)),Map.entry("primitive_survival:meteoric_iron_chestplate",Set.of(12d,13d)));
    public static boolean migrate(ItemStack stack,ItemAttributeModifiers attrs){
        var old=OLD.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());if(old==null)return false;
        var defaults=stack.getItem().components().get(DataComponents.ATTRIBUTE_MODIFIERS);if(defaults==null)return true;
        var base=defaults.modifiers().stream().filter(e->e.attribute().equals(Attributes.ARMOR)).findFirst();if(base.isEmpty())return true;
        var canonical=base.get();
        boolean known=attrs.modifiers().stream().anyMatch(e->e.attribute().equals(Attributes.ARMOR)&&e.slot().equals(canonical.slot())&&e.modifier().id().equals(canonical.modifier().id())&&e.modifier().operation()==AttributeModifier.Operation.ADD_VALUE&&(old.contains(e.modifier().amount())||e.modifier().amount()==canonical.modifier().amount()));
        if(!known)return true;
        var result=attrs;
        for(var expected:defaults.modifiers()){
            if(!expected.attribute().equals(Attributes.ARMOR)&&!expected.attribute().equals(Attributes.ARMOR_TOUGHNESS)&&!expected.attribute().equals(Attributes.KNOCKBACK_RESISTANCE))continue;
            var existing=attrs.modifiers().stream().filter(e->e.attribute().equals(expected.attribute())&&e.slot().equals(expected.slot())&&e.modifier().id().equals(expected.modifier().id())).findFirst();
            if(existing.isPresent()&&existing.get().modifier().equals(expected.modifier()))continue;
            if(existing.isPresent()&&existing.get().modifier().operation()!=AttributeModifier.Operation.ADD_VALUE)continue;
            if(existing.isPresent()&&!expected.attribute().equals(Attributes.ARMOR)&&existing.get().modifier().amount()!=0)continue;
            result=result.withModifierAdded(expected.attribute(),expected.modifier(),expected.slot());
        }
        if(!result.equals(attrs))stack.set(DataComponents.ATTRIBUTE_MODIFIERS,result);return true;
    }
    private UpperArmorBalance(){}
}
