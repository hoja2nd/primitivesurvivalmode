package dev.primitivesurvival.test;

import com.mojang.datafixers.util.Pair;
import dev.primitivesurvival.brewing.HerbTrees;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

public final class WorldRestrictionsGameTests {
    static final ResourceKey<Biome> OLD_PALE=ResourceKey.create(Registries.BIOME,Identifier.parse("primitive_survival:test_original_pale"));
    /** Tag the native builder's unmodified input on a fresh instance, bypassing only its output substitution. */
    static Climate.ParameterList<ResourceKey<Biome>> originalBiomes(){
        try{
            var builder=new OverworldBiomeBuilder();
            for(var field:OverworldBiomeBuilder.class.getDeclaredFields())if(field.getType()==ResourceKey[][].class){
                field.setAccessible(true);var grid=(ResourceKey<?>[][])field.get(builder);
                for(var row:grid)for(int i=0;i<row.length;i++)if(Biomes.PALE_GARDEN.equals(row[i]))row[i]=OLD_PALE;
            }
            var rows=new ArrayList<Pair<Climate.ParameterPoint,ResourceKey<Biome>>>();
            var add=OverworldBiomeBuilder.class.getDeclaredMethod("addBiomes",Consumer.class);add.setAccessible(true);
            add.invoke(builder,(Consumer<Pair<Climate.ParameterPoint,ResourceKey<Biome>>>)rows::add);
            return new Climate.ParameterList<>(rows);
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    @GameTest public void nativeClimatePointsKeepOrderAndEveryOtherBiome(GameTestHelper h){
        var before=originalBiomes().values();var after=MultiNoiseBiomeSourceParameterList.knownPresets().get(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD).values();
        check(h,before.size()==after.size(),"Native climate point count is unchanged");int changed=0;
        for(int i=0;i<before.size();i++){
            var a=before.get(i);var b=after.get(i);check(h,a.getFirst().equals(b.getFirst()),"Every native climate point and ordering stays identical");
            if(a.getSecond().equals(OLD_PALE)){check(h,b.getSecond().equals(Biomes.DARK_FOREST),"Only pale garden becomes dark forest");changed++;}
            else check(h,a.getSecond().equals(b.getSecond()),"Other biome identities are unchanged");
            check(h,!b.getSecond().equals(Biomes.PALE_GARDEN),"Pale garden absent from complete native palette");
        }
        check(h,changed>0,"Actual pale garden parameter points were replaced");h.succeed();
    }
    @GameTest public void allBiomesExcludeNaturalGlowSquidAndNativeSpawnRulesRejectIt(GameTestHelper h){
        for(var biome:h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME))for(var category:MobCategory.values())
            check(h,biome.getAttributes().applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS,MobSpawnSettings.EMPTY).getMobsToSpawn(category).unwrap().stream().noneMatch(row->row.value().type()==EntityTypes.GLOW_SQUID),"No glow squid in any biome spawn table");
        for(var reason:List.of(EntitySpawnReason.NATURAL,EntitySpawnReason.CHUNK_GENERATION))
            check(h,!SpawnPlacements.checkSpawnRules(EntityTypes.GLOW_SQUID,h.getLevel(),reason,h.absolutePos(new BlockPos(1,1,1)),RandomSource.create(42)),"Authoritative native spawn predicate rejects glow squid: "+reason);
        h.succeed();
    }
    @GameTest public void riderCollidesWithSolidBranchesInAllDirectionsButLeavesStayPassable(GameTestHelper h){
        var w=h.getLevel();var base=h.absolutePos(new BlockPos(1,30,1));var rider=h.makeMockPlayer(GameType.SURVIVAL);
        var horse=EntityTypes.HORSE.create(w,EntitySpawnReason.COMMAND);horse.setNoAi(true);horse.setPos(Vec3.atBottomCenterOf(base));rider.startRiding(horse,true,true);horse.positionRider(rider);
        for(var d:Direction.Plane.HORIZONTAL){
            horse.setPos(Vec3.atBottomCenterOf(base));horse.positionRider(rider);var target=base.relative(d,2).above(2);
            var axis=d.getAxis();w.setBlock(target,HerbTrees.TEA_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis),2);
            double health=rider.getHealth();horse.move(MoverType.SELF,new Vec3(d.getStepX()*4,0,d.getStepZ()*4));horse.positionRider(rider);
            check(h,!rider.getBoundingBox().intersects(new AABB(target))&&!rider.isInWall()&&rider.getHealth()==health,"Actual mounted movement stops before a solid branch: "+d);
            check(h,horse.position().distanceTo(Vec3.atBottomCenterOf(base))<2,"Horse is blocked, not the rider detached");
            w.setBlock(target,HerbTrees.TEA_LEAVES.defaultBlockState(),2);horse.setPos(Vec3.atBottomCenterOf(base));horse.positionRider(rider);horse.move(MoverType.SELF,new Vec3(d.getStepX()*4,0,d.getStepZ()*4));horse.positionRider(rider);
            check(h,horse.position().distanceTo(Vec3.atBottomCenterOf(base))>3.9,"Leaves retain the user's passable collision rule");w.setBlock(target,Blocks.AIR.defaultBlockState(),2);
        }
        rider.stopRiding();horse.setPos(Vec3.atBottomCenterOf(base));w.setBlock(base.south(2).above(2),HerbTrees.TEA_LOG.defaultBlockState(),2);horse.move(MoverType.SELF,new Vec3(0,0,4));
        check(h,horse.getZ()>base.getZ()+4,"Unridden horse still fits beneath this branch");horse.discard();h.succeed();
    }
}
