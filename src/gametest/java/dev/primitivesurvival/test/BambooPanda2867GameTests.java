package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.entities.Wildlife;
import dev.primitivesurvival.tribes.Tribes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.biome.Biomes;

public final class BambooPanda2867GameTests {
    @GameTest
    public void bambooJungleRetainsPandasAndReportsAdultBounds(GameTestHelper h) {
        var world = h.getLevel();
        var biome = world.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.BAMBOO_JUNGLE).value();
        var attr = EnvironmentAttributes.NATURAL_MOB_SPAWNS;
        var spawns = biome.getAttributes().get(attr).applyModifier(attr.defaultValue());
        var panda = spawns.getMobsInCategory(MobCategory.CREATURE).unwrap().stream()
            .filter(spawn -> spawn.value().type()==EntityTypes.PANDA).findFirst().orElseThrow();
        h.assertTrue(panda.weight()==80 && panda.value().count().minInclusive()==1 && panda.value().count().maxInclusive()==2,
            Component.literal("Bamboo jungle retains the native panda group and weight"));
        for(var reason : new EntitySpawnReason[]{EntitySpawnReason.NATURAL,EntitySpawnReason.CHUNK_GENERATION})
            h.assertTrue(Wildlife.naturalSpawnAllowed(EntityTypes.PANDA,reason)&&Tribes.fantasySpawnAllowed(EntityTypes.PANDA,reason),
                Component.literal("Both mod spawn restrictions permit pandas for "+reason));
        report("grizzly",Wildlife.TYPES.get("bear").create(world,EntitySpawnReason.COMMAND));
        report("polar",EntityTypes.POLAR_BEAR.create(world,EntitySpawnReason.COMMAND));
        report("panda",EntityTypes.PANDA.create(world,EntitySpawnReason.COMMAND));
        report("player",Molar2812GameTests.player(h));
        h.succeed();
    }

    private static void report(String name, LivingEntity entity) {
        var box = entity.getBoundingBox();
        PrimitiveSurvival.LOGGER.info("REVISION2867_BOUNDS {} W={} D={} H={} health={} attack={} speed={} follow={}",
            name,box.getXsize(),box.getZsize(),box.getYsize(),entity.getMaxHealth(),entity.getAttributeValue(Attributes.ATTACK_DAMAGE),
            entity.getAttributeBaseValue(Attributes.MOVEMENT_SPEED),entity.getAttributes().hasAttribute(Attributes.FOLLOW_RANGE)?
                entity.getAttributeBaseValue(Attributes.FOLLOW_RANGE):"-");
    }
}
