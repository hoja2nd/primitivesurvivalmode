package dev.primitivesurvival.equipment;

import com.google.gson.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.TagKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.equipment.*;

/** Registration-time material properties; crafting quantities and tool gates remain recipe data. */
public final class PlateArmor {
    public static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    private static Item add(String name,Item.Properties properties){
        var id=Identifier.parse("primitive_survival:"+name);
        var item=Registry.register(BuiltInRegistries.ITEM,id,new Item(properties.setId(ResourceKey.create(Registries.ITEM,id))));
        ITEMS.put(name,item);return item;
    }
    public static void initialize(){
        try(var stream=PlateArmor.class.getResourceAsStream("/data/primitive_survival/equipment/plate_materials.json");
            var reader=new java.io.InputStreamReader(Objects.requireNonNull(stream),StandardCharsets.UTF_8)){
            var data=JsonParser.parseReader(reader).getAsJsonObject();
            for(var entry:data.getAsJsonObject("metals").entrySet()){
                String metal=entry.getKey();var row=entry.getValue().getAsJsonObject();
                boolean fireproof=row.has("fire_resistant")&&row.get("fire_resistant").getAsBoolean();
                add(metal+"_plate",fireproof?new Item.Properties().fireResistant():new Item.Properties());
                if(row.has("new_nugget"))add(metal+"_nugget",fireproof?new Item.Properties().fireResistant():new Item.Properties());
            }
            for(var entry:data.getAsJsonObject("armor").entrySet()){
                String metal=entry.getKey();var row=entry.getValue().getAsJsonObject();
                var material=new ArmorMaterial(row.get("durability_factor").getAsInt(),
                    Map.of(ArmorType.HELMET,row.get("helmet_defense").getAsInt(),ArmorType.CHESTPLATE,row.get("chest_defense").getAsInt()),
                    row.get("enchantability").getAsInt(),SoundEvents.ARMOR_EQUIP_IRON,row.get("toughness").getAsFloat(),row.get("knockback_resistance").getAsFloat(),
                    TagKey.create(Registries.ITEM,Identifier.parse("primitive_survival:repairs_"+metal+"_armor")),
                    ResourceKey.create(EquipmentAssets.ROOT_ID,Identifier.parse("primitive_survival:"+metal)));
                add(metal+"_greaves",greaves(metal,material,row));
                add(metal+"_helmet",new Item.Properties().humanoidArmor(material,ArmorType.HELMET));
                add(metal+"_chestplate",new Item.Properties().humanoidArmor(material,ArmorType.CHESTPLATE));
            }
            var nativeStats=data.getAsJsonObject("native_upper_armor_defense");
            add("iron_greaves",greaves("iron",ArmorMaterials.IRON,nativeStats.getAsJsonObject("iron")));
            add("gold_greaves",greaves("gold",ArmorMaterials.GOLD,nativeStats.getAsJsonObject("gold")));
        }catch(java.io.IOException e){throw new IllegalStateException("Cannot load plate armor material data",e);}
    }
    public static boolean isGreaves(ItemStack stack) {
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("primitive_survival") && id.getPath().endsWith("_greaves");
    }

    public static Item.Properties greaves(String metal, ArmorMaterial base, JsonObject stats) {
        int helmet=stats.get(stats.has("helmet_defense")?"helmet_defense":"helmet").getAsInt();
        var material=new ArmorMaterial(base.durability(),Map.of(ArmorType.LEGGINGS,Math.max(1,helmet-1)),
            base.enchantmentValue(),base.equipSound(),stats.get("toughness").getAsFloat(),
            stats.get("knockback_resistance").getAsFloat(),base.repairIngredient(),
            ResourceKey.create(EquipmentAssets.ROOT_ID,Identifier.parse("primitive_survival:"+metal+"_greaves")));
        var properties=new Item.Properties().humanoidArmor(material,ArmorType.LEGGINGS);
        if (helmet==1) {
            var attrs=material.createAttributes(ArmorType.LEGGINGS);
            var armor=attrs.modifiers().stream().filter(e->e.attribute().equals(Attributes.ARMOR)).findFirst().orElseThrow();
            properties.attributes(attrs.withModifierAdded(Attributes.ARMOR,
                new AttributeModifier(armor.modifier().id(),.5,AttributeModifier.Operation.ADD_VALUE),armor.slot()));
        }
        return properties;
    }
    private PlateArmor(){}
}
