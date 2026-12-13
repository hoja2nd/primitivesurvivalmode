package dev.primitivesurvival.brewing;

import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.*;

public final class BrewingEffects {
    // Attribute templates are registry data, read on both logical sides before registration.
    // Datapack-reloadable herb levels, caps and durations live separately in herbalism.json.
    private static final com.google.gson.JsonObject SCALES=loadScales();
    private static com.google.gson.JsonObject loadScales(){
        try(var in=BrewingEffects.class.getResourceAsStream("/data/primitive_survival/brewing/effect_scales.json")){
            if(in==null)throw new IllegalStateException("Missing effect scales");
            var data=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for(var e:data.entrySet()){double amount=e.getValue().getAsDouble();if(!Double.isFinite(amount)||amount<=0||amount>16)throw new IllegalArgumentException("Effect scale "+e.getKey());}return data;
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    public static double amount(String id,int amplifier){return SCALES.get(Identifier.parse(id).getPath()).getAsDouble()*(amplifier+1);}
    public static final Holder<MobEffect> ATTACK_SPEED=add("herbal_attack_speed",new HerbalEffect(0xD75B36).addAttributeModifier(
        Attributes.ATTACK_SPEED,Identifier.parse("primitive_survival:herbal_attack_speed"),amount("primitive_survival:herbal_attack_speed",0),AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final Holder<MobEffect> SPEED=add("herbal_speed",new HerbalEffect(0x5B9C50).addAttributeModifier(
        Attributes.MOVEMENT_SPEED,Identifier.parse("primitive_survival:herbal_speed"),amount("primitive_survival:herbal_speed",0),AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final Holder<MobEffect> STRENGTH=add("herbal_strength",new HerbalEffect(0x996C42).addAttributeModifier(
        Attributes.ATTACK_DAMAGE,Identifier.parse("primitive_survival:herbal_strength"),amount("primitive_survival:herbal_strength",0),AttributeModifier.Operation.ADD_VALUE));
    public static final Holder<MobEffect> DELAY=add("damage_delay",new HerbalEffect(0xBCB184));
    private static class HerbalEffect extends MobEffect { HerbalEffect(int color){super(MobEffectCategory.BENEFICIAL,color);} }
    private static Holder<MobEffect> add(String name,MobEffect effect){return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,Identifier.parse("primitive_survival:"+name),effect);}
    public static boolean exists(String id){return BuiltInRegistries.MOB_EFFECT.getOptional(Identifier.parse(id)).isPresent();}
    public static Holder<MobEffect> effect(String id){return BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(id)).orElseThrow();}
    public static void initialize(){}
}
