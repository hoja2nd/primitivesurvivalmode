package dev.primitivesurvival.carcass;

import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;

/** Counts represent usable crafting material, not the number of anatomical bones in a skeleton. */
public final class CarcassYields {
    public record Rules(double perVolume,int maximum){}
    private static volatile Rules rules=new Rules(3,16);
    public static final TagKey<EntityType<?>> LEATHER=TagKey.create(Registries.ENTITY_TYPE,Identifier.parse("primitive_survival:carcass_leather_sources"));
    public static final TagKey<EntityType<?>> NO_BONES=TagKey.create(Registries.ENTITY_TYPE,Identifier.parse("primitive_survival:carcass_no_usable_bones"));
    public static int bones(LivingEntity animal){if(animal.isBaby()||animal.getType().builtInRegistryHolder().is(NO_BONES))return 0;var size=animal.getDimensions(Pose.STANDING);return (int)Math.clamp(Math.round(size.width()*size.width()*size.height()*rules.perVolume()),1,rules.maximum());}
    public static int fat(LivingEntity animal){
        if(animal.isBaby())return 0;
        String kind=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()).getPath();
        return switch(kind){case "rabbit","bat","parrot","squid","glow_squid","nautilus","turtle"->0;case "chicken"->1;case "pig","boar"->6;case "polar_bear"->12;case "brown_bear","bear"->10;case "cow","mooshroom"->6;case "aurochs"->10;case "sheep","mouflon"->4;case "horse","donkey","mule","camel"->5;case "deer"->3;case "wolf","wild_wolf","fox","cat","ocelot"->1;default->animal instanceof net.minecraft.world.entity.animal.Animal?2:0;};
    }
    public static boolean leather(LivingEntity animal){return animal.getType().builtInRegistryHolder().is(LEATHER);}
    public static void initialize(){ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(Identifier.parse("primitive_survival:carcass_yields"),new SimpleReloadListener<Rules>(){
        @Override protected Rules prepare(PreparableReloadListener.SharedState state){var path=Identifier.parse("primitive_survival:carcass_yields/default.json");try(var reader=state.resourceManager().getResourceOrThrow(path).openAsReader()){var data=JsonParser.parseReader(reader).getAsJsonObject();var result=new Rules(data.get("bones_per_standing_cubic_block").getAsDouble(),data.get("maximum_bones").getAsInt());if(!Double.isFinite(result.perVolume())||result.perVolume()<=0||result.perVolume()>16||result.maximum()<1||result.maximum()>64)throw new IllegalArgumentException("Invalid carcass bone yield");return result;}catch(Exception e){throw new IllegalArgumentException("Carcass yield data",e);}}
        @Override protected void apply(Rules value,PreparableReloadListener.SharedState state){rules=value;}
    });}
    private CarcassYields(){}
}
