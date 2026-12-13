package dev.primitivesurvival.carcass;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.primitivesurvival.entities.FurVariants;
import net.minecraft.core.component.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;

/** Preserve native visual variants without copying AI, health, equipment or inventories. */
public final class CarcassAppearance {
    public static String capture(dev.primitivesurvival.tribes.TribeNpc npc){var j=new com.google.gson.JsonObject();j.addProperty("tribe_culture",npc.culture());if(npc.pale())j.addProperty("pale_uuid",npc.getUUID().toString());j.add("tribe_profile",dev.primitivesurvival.appearance.AppearanceProfile.CODEC.encodeStart(JsonOps.INSTANCE,npc.appearance()).getOrThrow());return j.toString();}
    private static final DataComponentType<?>[] VISUAL={
        DataComponents.COW_VARIANT,DataComponents.PIG_VARIANT,DataComponents.CHICKEN_VARIANT,
        DataComponents.WOLF_VARIANT,DataComponents.FROG_VARIANT,DataComponents.FOX_VARIANT,
        DataComponents.RABBIT_VARIANT,DataComponents.CAT_VARIANT,DataComponents.MOOSHROOM_VARIANT,
        DataComponents.PARROT_VARIANT,DataComponents.HORSE_VARIANT,DataComponents.LLAMA_VARIANT,
        DataComponents.AXOLOTL_VARIANT
    };
    private static <T> void capture(DataComponentMap.Builder builder,Entity animal,DataComponentType<T> type){
        T value=animal.get(type);if(value!=null)builder.set(type,value);
    }
    public static String capture(Entity animal){
        if(animal instanceof dev.primitivesurvival.tribes.TribeNpc npc)return capture(npc);
        if(animal instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader trader){var j=new com.google.gson.JsonObject();j.addProperty("tribe_culture",trader.getAttachedOrElse(dev.primitivesurvival.tribes.RoamingTraders.CULTURE,"woodland"));j.add("tribe_profile",dev.primitivesurvival.appearance.AppearanceProfile.CODEC.encodeStart(JsonOps.INSTANCE,trader.getAttachedOrElse(dev.primitivesurvival.tribes.RoamingTraders.LOOK,dev.primitivesurvival.appearance.AppearanceProfile.DEFAULT)).getOrThrow());return j.toString();}
        var builder=DataComponentMap.builder();for(var type:VISUAL)capture(builder,animal,type);
        var data=builder.build();
        String coat=FurVariants.coat(animal);
        if(data.keySet().isEmpty()&&coat.isEmpty())return "";
        var encoded=DataComponentMap.CODEC.encodeStart(animal.registryAccess().createSerializationContext(JsonOps.INSTANCE),data).getOrThrow();
        if(coat.isEmpty())return encoded.toString();
        var appearance=new JsonObject();
        appearance.add("components",encoded);
        appearance.addProperty("coat",coat);
        return appearance.toString();
    }
    public static String capture(Animal animal){return capture((Entity)animal);}
    private static <T> void apply(Entity visual,TypedDataComponent<T> component){visual.setComponent(component.type(),component.value());}
    public static void apply(Entity visual,String json){
        if(json.isEmpty())return;
        try{
            var j=JsonParser.parseString(json);
            if(visual instanceof dev.primitivesurvival.tribes.TribeNpc npc&&j.isJsonObject()&&j.getAsJsonObject().has("tribe_profile")){if(npc.pale()&&j.getAsJsonObject().has("pale_uuid"))npc.setUUID(java.util.UUID.fromString(j.getAsJsonObject().get("pale_uuid").getAsString()));npc.visualAppearance(dev.primitivesurvival.appearance.AppearanceProfile.CODEC.parse(JsonOps.INSTANCE,j.getAsJsonObject().get("tribe_profile")).getOrThrow(),j.getAsJsonObject().get("tribe_culture").getAsString());return;}
            if(visual instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader trader&&j.isJsonObject()&&j.getAsJsonObject().has("tribe_profile")){trader.setAttached(dev.primitivesurvival.tribes.RoamingTraders.LOOK,dev.primitivesurvival.appearance.AppearanceProfile.CODEC.parse(JsonOps.INSTANCE,j.getAsJsonObject().get("tribe_profile")).getOrThrow());trader.setAttached(dev.primitivesurvival.tribes.RoamingTraders.CULTURE,j.getAsJsonObject().get("tribe_culture").getAsString());return;}
            var coat = j.isJsonObject() && j.getAsJsonObject().has("coat") ? j.getAsJsonObject() : null;
            var data=DataComponentMap.CODEC.parse(visual.registryAccess().createSerializationContext(JsonOps.INSTANCE),coat==null?j:coat.get("components")).getOrThrow();
            for(var component:data)apply(visual,component);
            if(coat!=null)FurVariants.setCoat(visual,coat.get("coat").getAsString());
        }catch(RuntimeException e){dev.primitivesurvival.PrimitiveSurvival.LOGGER.warn("Cannot restore carcass appearance: {}",e.getMessage());}
    }
}
