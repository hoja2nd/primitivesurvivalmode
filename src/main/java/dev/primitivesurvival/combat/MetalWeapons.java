package dev.primitivesurvival.combat;

import com.google.gson.*;
import java.util.*;
import dev.primitivesurvival.*;
import dev.primitivesurvival.metallurgy.MeteoricIron;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.AttackRange;

/** New IDs only: existing knife stacks, tool functions and appearances remain compatible. */
public final class MetalWeapons {
    public static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    public static Item goldAxe(){return ITEMS.get("gold_axe");}
    public static Item goldSword(){return ITEMS.get("gold_longsword");}
    public static Item goldSpear(){return ITEMS.get("gold_spear");}
    private static JsonObject data;
    public static JsonObject data(){return data;}
    private static void add(String name,Item.Properties properties){var id=Identifier.parse("primitive_survival:"+name);ITEMS.put(name,Registry.register(BuiltInRegistries.ITEM,id,new Item(properties.setId(ResourceKey.create(Registries.ITEM,id)))));}
    public static void initialize(){
        try(var in=MetalWeapons.class.getResourceAsStream("/data/primitive_survival/equipment/metal_weapons.json");var reader=new java.io.InputStreamReader(Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)){data=JsonParser.parseReader(reader).getAsJsonObject();}catch(java.io.IOException e){throw new IllegalStateException(e);}
        for(String metal:List.of("bronze","iron","meteoric_iron")){
            var row=data.getAsJsonObject("materials").getAsJsonObject(metal);
            var repair=metal.equals("meteoric_iron")?MeteoricIron.ITEMS.get("meteoric_iron_chunk"):BuiltInRegistries.ITEM.getValue(Identifier.parse(metal.equals("iron")?"minecraft:iron_ingot":"primitive_survival:bronze_ingot"));
            float damage=row.get("damage").getAsFloat();int durability=row.get("durability").getAsInt();
            var properties=new Item.Properties().sword(ToolMaterial.IRON,2,-2.4F).attributes(CombatRules.attributes(row.has("longsword_damage")?row.get("longsword_damage").getAsFloat():damage,data.get("longsword_speed").getAsFloat()))
                .component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new AttackRange(0,data.get("longsword_reach").getAsFloat(),0,data.get("longsword_reach").getAsFloat()+2,0,1)).durability(durability).repairable(repair);
            if(metal.equals("meteoric_iron"))properties.rarity(Rarity.EPIC);
            add(metal+"_longsword",properties);
            if(metal.equals("bronze"))add("bronze_knife",CombatRules.weapon(damage,2.8F,true).durability(durability).repairable(repair));
        }
        // Piglin loot only. Use bronze handling, one less damage and gold durability.
        float reach=data.get("longsword_reach").getAsFloat();
        add("netherite_longsword",new Item.Properties().sword(ToolMaterial.NETHERITE,2,-2.4F)
            .attributes(CombatRules.attributes(data.getAsJsonObject("materials").getAsJsonObject("iron").get("damage").getAsFloat()
                +ToolMaterial.NETHERITE.attackDamageBonus()-ToolMaterial.IRON.attackDamageBonus(),data.get("longsword_speed").getAsFloat()))
            .component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new AttackRange(0,reach,0,reach+2,0,1)));
        add("gold_longsword",new Item.Properties().sword(ToolMaterial.GOLD,2,-2.4F)
            .attributes(CombatRules.attributes(6,data.get("longsword_speed").getAsFloat()))
            .component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new AttackRange(0,reach,0,reach+2,0,1)));
        add("gold_axe",new Item.Properties().axe(ToolMaterial.GOLD,3,-3.1F)
            .attributes(CombatRules.attributes(7,.9F))
            .component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new AttackRange(0,3.5F,0,5.5F,0,1)));
        add("gold_spear",new Item.Properties().spear(ToolMaterial.GOLD,.95F,.8F,.6F,2.5F,11F,6.75F,5.1F,11.25F,4.6F)
            .attributes(CombatRules.attributes(5,1/.95F))
            .component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new AttackRange(0,4.5F,0,6.5F,0,1)));
        var bronze=BuiltInRegistries.ITEM.getValue(Identifier.parse("primitive_survival:bronze_ingot"));
        add("bronze_spear_head",new Item.Properties());add("bronze_axe_head",new Item.Properties());
        add("bronze_shovel_head",new Item.Properties());
        add("bronze_shovel",new Item.Properties().shovel(ToolMaterial.IRON,1.5F,-3.0F)
            .component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new AttackRange(0,3.5F,0,5.5F,0,1))
            .durability(200).repairable(bronze));
        add("bronze_spear",new Item.Properties().spear(ToolMaterial.IRON,.95F,.9F,.6F,2.5F,11F,6.75F,5.1F,11.25F,4.6F).attributes(CombatRules.attributes(6,1/.95F)).component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new AttackRange(0,4.5F,0,6.5F,0,1)).durability(200).repairable(bronze));
        add("bronze_axe",new Item.Properties().axe(ToolMaterial.IRON,3,-3.1F).attributes(CombatRules.attributes(8,.9F)).component(net.minecraft.core.component.DataComponents.ATTACK_RANGE,new AttackRange(0,3.5F,0,5.5F,0,1)).durability(200).repairable(bronze));
    }
    private MetalWeapons(){}
}
