package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.metallurgy.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class Equipment287GameTests {
    private static void check(GameTestHelper h,boolean value,String why){h.assertTrue(value,Component.literal(why));}
    @GameTest public void allCurrentMeteoricWeaponsAndArmorHaveRequestedNativeStats(GameTestHelper h){
        for(var pair:List.of(new Item[]{MeteoricIron.ITEMS.get("meteoric_iron_knife"),ModItems.IRON_KNIFE},new Item[]{MetalWeapons.ITEMS.get("meteoric_iron_longsword"),MetalWeapons.ITEMS.get("iron_longsword")})){
            var source=new ItemStack(pair[0]);var iron=new ItemStack(pair[1]);check(h,source.getMaxDamage()*2==iron.getMaxDamage()*3&&source.getMaxDamage()==MeteoricFinish.finish(source).getMaxDamage(),"Each meteoric weapon has exactly1.5x iron durability");float expected=source.is(MeteoricIron.ITEMS.get("meteoric_iron_knife"))?6:9;check(h,CombatRules.damage(source)==expected&&CombatRules.damage(MeteoricFinish.finish(source))==expected,"Raw and etched damage increase exactly one");check(h,CombatRules.damage(Sharpening.finish(source))==expected+1,"Existing sharpened bonus remains exactly one");
        }
        for(var e:Map.of("meteoric_iron_helmet",5,"meteoric_iron_chestplate",14).entrySet()){
            var source=new ItemStack(MeteoricIron.ITEMS.get(e.getKey()));var slot=e.getKey().endsWith("helmet")?EquipmentSlot.HEAD:EquipmentSlot.CHEST;
            for(var s:List.of(source,MeteoricFinish.finish(source)))check(h,s.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ARMOR,0,slot)==e.getValue(),"Native raw/etched armor gets one extra defense");
        }h.succeed();
    }
    @GameTest public void oldEtchedSharpenedWeaponsRebaseWithoutLosingAnyOtherComponents(GameTestHelper h){
        var context=h.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        for(var item:List.of(MeteoricIron.ITEMS.get("meteoric_iron_knife"),MetalWeapons.ITEMS.get("meteoric_iron_longsword"))){
            boolean knife=item==MeteoricIron.ITEMS.get("meteoric_iron_knife");var old=MeteoricFinish.finish(new ItemStack(item));old.set(DataComponents.CUSTOM_NAME,Component.literal("Old named gear"));old.set(DataComponents.MAX_DAMAGE,400);old.setDamageValue(17);old.set(ModComponents.SHARPENED_EDGE,7);old.set(DataComponents.ATTRIBUTE_MODIFIERS,CombatRules.attributes(knife?5:8,knife?2.8F:1.6F).withModifierAdded(Attributes.ATTACK_DAMAGE,new AttributeModifier(net.minecraft.resources.Identifier.parse("primitive_survival:sharpened_edge"),1,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND));
            var encoded=ItemStack.CODEC.encodeStart(context,old).getOrThrow();encoded.getAsJsonObject().remove("primitive_wear_v2");var loaded=ItemStack.CODEC.parse(context,encoded).getOrThrow();check(h,loaded.getMaxDamage()==(knife?375:750)&&loaded.getDamageValue()==(knife?16:32)&&CombatRules.damage(loaded)==(knife?7:10),"Old max400 and old base migrate exactly once, preserving fractional wear");check(h,Sharpening.remaining(loaded)==7&&MeteoricFinish.etched(loaded)&&loaded.hasFoil()&&loaded.getHoverName().getString().equals("Old named gear"),"Edge/etch/glint/name survive the saved stack upgrade");var twice=ItemStack.CODEC.parse(context,ItemStack.CODEC.encodeStart(context,loaded).getOrThrow()).getOrThrow();check(h,ItemStack.isSameItemSameComponents(loaded,twice),"Migration is idempotent");
        }h.succeed();
    }
    @GameTest public void oldArmorBaseUpdatesWithoutChangingIndependentCustomModifiers(GameTestHelper h){
        var context=h.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        for(String kind:List.of("helmet","chestplate")){
            var item=MeteoricIron.ITEMS.get("meteoric_iron_"+kind);var old=MeteoricFinish.finish(new ItemStack(item));var slot=kind.equals("helmet")?EquipmentSlot.HEAD:EquipmentSlot.CHEST;double value=kind.equals("helmet")?5:14;
            var attrs=old.get(DataComponents.ATTRIBUTE_MODIFIERS);var base=attrs.modifiers().stream().filter(e->e.attribute().equals(Attributes.ARMOR)).findFirst().orElseThrow();var custom=net.minecraft.resources.Identifier.parse("test:independent_bonus");
            old.set(DataComponents.ATTRIBUTE_MODIFIERS,attrs.withModifierAdded(Attributes.ARMOR,new AttributeModifier(base.modifier().id(),value-1,AttributeModifier.Operation.ADD_VALUE),base.slot()).withModifierAdded(Attributes.ARMOR,new AttributeModifier(custom,4,AttributeModifier.Operation.ADD_VALUE),base.slot()));old.setDamageValue(9);
            var loaded=ItemStack.CODEC.parse(context,ItemStack.CODEC.encodeStart(context,old).getOrThrow()).getOrThrow();check(h,loaded.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ARMOR,0,slot)==value+4&&loaded.getDamageValue()==9&&MeteoricFinish.etched(loaded),"Saved armor base gets one; independent+4/wear/etch remain unchanged");check(h,ItemStack.isSameItemSameComponents(loaded,loaded.copy()),"Custom armor modifiers stay unchanged on copying");
        }h.succeed();
    }
}
