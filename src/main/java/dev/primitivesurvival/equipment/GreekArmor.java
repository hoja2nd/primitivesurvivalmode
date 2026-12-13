package dev.primitivesurvival.equipment;

import java.util.Optional;
import java.nio.charset.StandardCharsets;
import com.google.gson.JsonParser;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.equipment.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.ai.attributes.*;

/** Keep native item IDs, durability and other attributes while applying the upper-armor balance. */
public final class GreekArmor {
    public static void initialize(){
        final com.google.gson.JsonObject defense;
        try(var input=GreekArmor.class.getResourceAsStream("/data/primitive_survival/equipment/plate_materials.json");var reader=new java.io.InputStreamReader(java.util.Objects.requireNonNull(input),StandardCharsets.UTF_8)){
            defense=JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("native_upper_armor_defense");
        }catch(java.io.IOException e){throw new IllegalStateException("Cannot load native upper armor defense",e);}
        for(String metal:new String[]{"iron","gold"})for(String piece:new String[]{"helmet","chestplate"}){
            var item=ResourceKey.create(Registries.ITEM,Identifier.parse("minecraft:"+(metal.equals("gold")?"golden":metal)+"_"+piece));
            var asset=ResourceKey.create(EquipmentAssets.ROOT_ID,Identifier.parse("primitive_survival:greek_"+metal));
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(item,(components,context,key)->{
                var old=components.build().get(DataComponents.EQUIPPABLE);
                components.set(DataComponents.EQUIPPABLE,new Equippable(old.slot(),old.equipSound(),Optional.of(asset),old.cameraOverlay(),old.allowedEntities(),old.dispensable(),old.swappable(),old.damageOnHurt(),old.equipOnInteract(),old.canBeSheared(),old.shearingSound()));
                int points=defense.getAsJsonObject(metal).get(piece).getAsInt();
                var original=components.build().get(DataComponents.ATTRIBUTE_MODIFIERS);
                var row=defense.getAsJsonObject(metal);
                var updated=new ItemAttributeModifiers(original.modifiers().stream().map(entry->{
                    double amount=entry.attribute().equals(Attributes.ARMOR)?points:entry.attribute().equals(Attributes.ARMOR_TOUGHNESS)?row.get("toughness").getAsDouble():entry.modifier().amount();
                    return new ItemAttributeModifiers.Entry(entry.attribute(),new AttributeModifier(entry.modifier().id(),amount,entry.modifier().operation()),entry.slot(),entry.display());
                }).toList());
                var armor=updated.modifiers().stream().filter(e->e.attribute().equals(Attributes.ARMOR)).findFirst().orElseThrow();
                double resistance=row.get("knockback_resistance").getAsDouble();
                if(resistance>0)updated=updated.withModifierAdded(Attributes.KNOCKBACK_RESISTANCE,new AttributeModifier(armor.modifier().id(),resistance,AttributeModifier.Operation.ADD_VALUE),armor.slot());
                components.set(DataComponents.ATTRIBUTE_MODIFIERS,updated);
            });
        }
    }
    private GreekArmor(){}
}
