package dev.primitivesurvival.brewing;

import com.google.gson.*;
import java.util.*;
import dev.primitivesurvival.crafting.RecipeCatalog;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;

public final class BrewingData {
    public static final List<String> ULTIMATE_HERBS=List.of("chili","tea","coca","ginseng","willow","reishi","nether_wart");
    private static volatile JsonObject data;
    public static List<String> ultimateHerbs(boolean realistic){return realistic?ULTIMATE_HERBS.subList(0,6):ULTIMATE_HERBS;}
    public static JsonObject data(){if(data==null)throw new IllegalStateException("Brewing data not loaded");return data;}
    public static void initialize(){
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:herbalism"),new SimpleReloadListener<JsonObject>(){
            @Override protected JsonObject prepare(PreparableReloadListener.SharedState state){
                try(var reader=state.resourceManager().getResourceOrThrow(Identifier.parse("primitive_survival:brewing/herbalism.json")).openAsReader()){
                    var loaded=JsonParser.parseReader(reader).getAsJsonObject();validate(loaded);return loaded;
                }catch(Exception e){throw new IllegalArgumentException("Invalid herbalism data",e);}
            }
            @Override protected void apply(JsonObject loaded,PreparableReloadListener.SharedState state){data=loaded;}
        });
    }
    private static void validate(JsonObject loaded){
        int chance=loaded.getAsJsonObject("ginseng_growth").get("random_tick_chance").getAsInt();if(chance<1||chance>120000)throw new IllegalArgumentException("Ginseng growth chance");
        int droop=loaded.getAsJsonObject("trees").getAsJsonObject("willow").get("droop_depth").getAsInt();if(droop<1||droop>8)throw new IllegalArgumentException("Willow droop");
        for(String kind:List.of("tea","coca","willow")){var t=loaded.getAsJsonObject("trees").getAsJsonObject(kind);if(t.get("min_height").getAsInt()<3||t.get("min_height").getAsInt()+t.get("height_variation").getAsInt()>24||t.get("radius").getAsInt()<2||t.get("radius").getAsInt()>8)throw new IllegalArgumentException("Tree dimensions "+kind);}
        var pot=loaded.getAsJsonObject("pot_brewing");for(String key:List.of("mash_ticks","ferment_ticks","distill_ticks","bottles_per_pot")){int n=pot.get(key).getAsInt();if(n<1||n>(key.equals("bottles_per_pot")?64:30000))throw new IllegalArgumentException("Pot brewing setting: "+key);}
        int vinegar=pot.get("vinegar_time_multiplier").getAsInt();if(vinegar<1||vinegar>10)throw new IllegalArgumentException("Vinegar fermentation multiplier must be1..10");
        for(var entry:loaded.getAsJsonObject("herbs").entrySet()){
            var herb=entry.getValue().getAsJsonObject();RecipeCatalog.item(herb.get("item").getAsString());
            if(!Set.of("stimulant","restorative").contains(herb.get("family").getAsString()))throw new IllegalArgumentException("Herb family");
            for(var e:herb.getAsJsonArray("effects")){
                var effect=HerbalDose.Effect.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,e).getOrThrow();
                if(!BrewingEffects.exists(effect.id()))throw new IllegalArgumentException("Unknown effect "+effect.id());
                if(!loaded.getAsJsonObject("caps").has(effect.id()))throw new IllegalArgumentException("Missing cap for "+effect.id());
            }
        }
        for(var entry:loaded.getAsJsonObject("caps").entrySet())if(entry.getValue().getAsInt()<0||entry.getValue().getAsInt()>3)throw new IllegalArgumentException("Effect cap");
        if(loaded.get("damage_delay_ticks").getAsInt()<1||loaded.get("damage_delay_ticks").getAsInt()>1200)throw new IllegalArgumentException("Damage delay");
        for(var entry:loaded.getAsJsonObject("habitats").entrySet()){
            var rule=entry.getValue().getAsJsonObject();int rarity=rule.get("rarity").getAsInt();
            if(rarity<1||rarity>10000||rule.get("min_y").getAsInt()>rule.get("max_y").getAsInt())throw new IllegalArgumentException("Habitat "+entry.getKey());
            if(rule.has("water_radius")&&(rule.get("water_radius").getAsInt()<1||rule.get("water_radius").getAsInt()>4))throw new IllegalArgumentException("Water radius must remain inside the decoration region");
            for(var biome:rule.getAsJsonArray("biomes"))Identifier.parse(biome.getAsString());
        }
    }
    /** Use max per effect, never sum matching attributes or extend durations on repeated drinks. */
    public static HerbalDose dose(List<String> herbs){
        return dose(data(),herbs);
    }
    public static HerbalDose dose(JsonObject source,List<String> herbs){
        var effects=new TreeMap<String,HerbalDose.Effect>();
        for(String key:herbs){
            var herb=source.getAsJsonObject("herbs").getAsJsonObject(key);
            if(herb==null)throw new IllegalArgumentException("Unknown herb "+key);
            for(var value:herb.getAsJsonArray("effects")){
                var e=HerbalDose.Effect.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,value).getOrThrow();
                int cap=source.getAsJsonObject("caps").get(e.id()).getAsInt();
                var next=new HerbalDose.Effect(e.id(),e.ticks(),Math.min(cap,e.amplifier()));
                effects.merge(e.id(),next,(a,b)->new HerbalDose.Effect(a.id(),Math.max(a.ticks(),b.ticks()),Math.max(a.amplifier(),b.amplifier())));
            }
        }
        return new HerbalDose(herbs.stream().distinct().sorted(Comparator.comparingInt(BrewingData::order)).toList(),List.copyOf(effects.values()));
    }
    private static int order(String id){return ULTIMATE_HERBS.indexOf(id);}
    public static List<String> herbs(JsonObject row){return row.has("herbs")?row.getAsJsonArray("herbs").asList().stream().map(JsonElement::getAsString).toList():List.of();}
}
