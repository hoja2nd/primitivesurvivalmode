package dev.primitivesurvival.tribes;
import com.google.gson.*;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Recipe-derived fragment counts, independent of display names and old finished-item prices. */
public final class MetalEquipmentValue {
    // Hiring uses the pre-rebalance price per fragment, independent of barter prices.
    private static final Map<Identifier,Double> HIRE_RATES = Map.of(
        Identifier.parse("minecraft:iron_nugget"), 4D/9,
        Identifier.parse("minecraft:copper_nugget"), 2D/9,
        Identifier.parse("minecraft:gold_nugget"), 1D,
        Identifier.parse("primitive_survival:tin_nugget"), 2D/9,
        Identifier.parse("primitive_survival:zinc_nugget"), 2D/9,
        Identifier.parse("primitive_survival:lead_nugget"), 2D/9,
        Identifier.parse("primitive_survival:bronze_nugget"), 4D/9,
        Identifier.parse("primitive_survival:brass_nugget"), 3D/9,
        Identifier.parse("primitive_survival:meteoric_iron_chunk"), 100D);
    private static final Map<String,Map<Identifier,Double>> CONTENTS=read();
    private static Map<String,Map<Identifier,Double>> read(){
        try(var input=MetalEquipmentValue.class.getResourceAsStream("/data/primitive_survival/settlements/metal_content.json");var reader=new java.io.InputStreamReader(Objects.requireNonNull(input),java.nio.charset.StandardCharsets.UTF_8)){
            var result=new HashMap<String,Map<Identifier,Double>>();
            for(var e:JsonParser.parseReader(reader).getAsJsonObject().entrySet()){
                var parts=new HashMap<Identifier,Double>();for(var p:e.getValue().getAsJsonObject().entrySet()){var fraction=p.getValue().getAsJsonObject();double count=fraction.get("numerator").getAsDouble()/fraction.get("denominator").getAsDouble();if(!Double.isFinite(count)||count<=0)throw new IllegalArgumentException("Invalid metal content "+e.getKey());parts.put(Identifier.parse(p.getKey()),count);}result.put(e.getKey(),Map.copyOf(parts));
            }return Map.copyOf(result);
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    public static boolean weapon(ItemStack stack){return !stack.isEmpty()&&CONTENTS.containsKey(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())&&dev.primitivesurvival.CombatRules.damage(stack)>1;}
    public static boolean gear(ItemStack stack){var equip=stack.get(DataComponents.EQUIPPABLE);return weapon(stack)||equip!=null&&Set.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET).contains(equip.slot());}
    public static double value(ItemStack stack){
        if(stack.isEmpty()||!gear(stack))return 0;var parts=CONTENTS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());if(parts==null)return 0;
        double result=0;
        for (var e : parts.entrySet()) result += HIRE_RATES.get(e.getKey()) * e.getValue();
        if(dev.primitivesurvival.metallurgy.MeteoricFinish.gear(stack)&&dev.primitivesurvival.metallurgy.MeteoricFinish.etched(stack))result+=50;
        return result*(stack.isDamageableItem()?Math.max(.02,1-stack.getDamageValue()/(double)stack.getMaxDamage()):1);
    }
}
