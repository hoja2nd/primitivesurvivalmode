package dev.primitivesurvival.entities;
import java.util.*;
import net.fabricmc.fabric.api.biome.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.levelgen.Heightmap;
public final class Wildlife {
    public static final double WOLF_SCALE=1.6;
    public static final double GRIZZLY_SCALE=1.2;
    public static final double TIGER_SCALE=1.2;
    public static final double POLAR_BEAR_SCALE=1.35;
    public static final float SQUID_SCALE=.7F;
    public static void balanceSquid(net.minecraft.world.entity.LivingEntity squid){
        var scale=squid.getAttribute(Attributes.SCALE);var id=Identifier.parse("primitive_survival:squid_size");
        if(scale!=null&&!scale.hasModifier(id)){scale.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(id,-.3,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));squid.refreshDimensions();}
    }
    public static void balanceWolf(Wolf wolf){
        var profile=WildlifeConfig.get("wolf");
        float ratio=net.minecraft.util.Mth.clamp(wolf.getHealth()/wolf.getMaxHealth(),0,1);
        wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(wolf.isTame()?40:profile.health());
        wolf.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(profile.damage());
        wolf.setHealth(wolf.getMaxHealth()*ratio);
    }
    public static final Map<String,EntityType<WildAnimal>> TYPES=new LinkedHashMap<>();
    public static final Map<String,net.minecraft.world.item.Item> EGGS=new LinkedHashMap<>();
    public static boolean domestic(EntityType<?> type){return type==EntityTypes.PIG||type==EntityTypes.COW||type==EntityTypes.SHEEP;}
    public static boolean naturalSpawnAllowed(EntityType<?> type,EntitySpawnReason reason){return !domestic(type)||reason!=EntitySpawnReason.NATURAL&&reason!=EntitySpawnReason.CHUNK_GENERATION;}
    public static float modelScale(String species){return switch(species){case "aurochs"->2;case "deer","boar"->1.15F;default->1;};}
    public static EntityDimensions dimensions(String species){return switch(species){
        case "aurochs"->EntityDimensions.scalable(1.8F,2.8F);
        case "bear"->EntityTypes.POLAR_BEAR.getDimensions();
        case "deer"->EntityDimensions.scalable(.92F,1.955F);
        case "boar"->EntityDimensions.scalable(.92F,1.035F);
        case "mouflon"->EntityDimensions.scalable(.9F,1.3F);
        case "tiger"->EntityDimensions.scalable(1.25F,1.48F);
        default->EntityDimensions.scalable(.8F,.9F);
    };}
    public static void initialize(){
        FurVariants.initialize();
        WildlifeConfig.initialize();
        AnimalAIConfig.initialize();
        BiomeModifications.create(Identifier.parse("primitive_survival:no_wild_domestic_livestock"))
            .add(ModificationPhase.REMOVALS,BiomeSelectors.all(),context->{for(var type:List.of(EntityTypes.PIG,EntityTypes.COW,EntityTypes.SHEEP))context.getMobSpawnSettings().removeSpawnsOfEntityType(type);});
        for(String species:new String[]{"deer","boar","bear","wild_wolf","aurochs","mouflon","tiger"}){
            var id=Identifier.parse("primitive_survival:"+species);var p=WildlifeConfig.get(species);
            var type=Registry.register(BuiltInRegistries.ENTITY_TYPE,id,EntityType.Builder.of(WildAnimal::new,MobCategory.CREATURE)
                .sized(dimensions(species).width(),dimensions(species).height()).clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE,id)));
            TYPES.put(species,type);
            var attributes=Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH,p.health()).add(Attributes.MOVEMENT_SPEED,p.speed()).add(Attributes.ATTACK_DAMAGE,p.damage()).add(Attributes.FOLLOW_RANGE,p.detect());
            if(species.equals("bear"))attributes.add(Attributes.SCALE,GRIZZLY_SCALE);
            if(species.equals("tiger"))attributes.add(Attributes.SCALE,TIGER_SCALE);
            FabricDefaultAttributeRegistry.register(type,attributes);
            if(!species.equals("wild_wolf")){
                var egg=Identifier.parse("primitive_survival:"+species+"_spawn_egg");
                EGGS.put(species,Registry.register(BuiltInRegistries.ITEM,egg,new net.minecraft.world.item.SpawnEggItem(new net.minecraft.world.item.Item.Properties().setId(ResourceKey.create(Registries.ITEM,egg)).spawnEgg(type))));
            }
            SpawnPlacements.register(type,SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Animal::checkAnimalSpawnRules);
            if(species.equals("tiger")){
                BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld().and(context ->
                    Set.of("jungle", "bamboo_jungle").contains(context.getBiomeKey().identifier().getPath())),
                    MobCategory.CREATURE, type, 2, 1, 1);
            } else if(!species.equals("wild_wolf"))BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld().and(context->{String biome=context.getBiomeKey().identifier().getPath();return species.equals("mouflon")?Set.of("meadow","windswept_hills","windswept_forest","windswept_gravelly_hills","stony_peaks","savanna_plateau").contains(biome):species.equals("aurochs")?Set.of("plains","sunflower_plains","meadow","forest","birch_forest").contains(biome):biome.contains("forest")||biome.contains("taiga")||biome.equals("plains");}),MobCategory.CREATURE,type,species.equals("mouflon")?9:species.equals("aurochs")?2:species.equals("deer")?12:species.equals("boar")?8:3,species.equals("mouflon")||species.equals("aurochs")?2:1,species.equals("mouflon")?5:species.equals("aurochs")?4:species.equals("bear")?1:3);
        }
        FurVariants.registerSpawnEggs();
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld().and(context->{String biome=context.getBiomeKey().identifier().getPath();return biome.contains("forest")||biome.contains("taiga")||biome.equals("plains");}),MobCategory.CREATURE,EntityTypes.WOLF,3,1,3);
        ServerEntityEvents.ENTITY_LOAD.register((entity,world)->{
            if(entity instanceof net.minecraft.world.entity.animal.squid.Squid squid)balanceSquid(squid);
            if(entity instanceof Wolf wolf){balanceWolf(wolf);wolf.getAttribute(Attributes.SCALE).setBaseValue(WOLF_SCALE);wolf.refreshDimensions();}
            else if(entity instanceof WildAnimal boar&&boar.species().equals("boar"))boar.applyProfile();
            else if(entity instanceof WildAnimal old&&old.species().equals("wild_wolf")){
                float health=old.getHealth()/old.getMaxHealth();old.convertTo(EntityTypes.WOLF,ConversionParams.single(old,true,true),wolf->{wolf.setHealth(wolf.getMaxHealth()*health);wolf.getAttribute(Attributes.SCALE).setBaseValue(WOLF_SCALE);wolf.refreshDimensions();});
            }
        });
    }
}
