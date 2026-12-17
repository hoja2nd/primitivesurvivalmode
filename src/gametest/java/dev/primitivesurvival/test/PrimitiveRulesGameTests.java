package dev.primitivesurvival.test;

import dev.primitivesurvival.*;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty.Choice;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.world.PebbleBlock;
import dev.primitivesurvival.world.SurfaceResources;
import dev.primitivesurvival.world.YewBranchBlock;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

public final class PrimitiveRulesGameTests {
    private static void check(GameTestHelper h,boolean yes,String why){h.assertTrue(yes,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());p.doTick();p.setInvulnerableTime(0);return p;}
    @GameTest public void newDedicatedDefaultsAndExplicitVanillaDifficultiesRemainDistinct(GameTestHelper h){
        check(h,PrimitiveDifficulty.RULE.defaultValue()&&new DedicatedServerProperties(new Properties()).difficulty.get()==Difficulty.NORMAL,"Fresh dedicated properties default to Ancient on Normal");
        for(var choice:Choice.values()){
            var props=new Properties();
            String name=choice.name().toLowerCase(java.util.Locale.ROOT);
            props.setProperty("difficulty",name);
            var settings=new DedicatedServerProperties(props);
            check(h,settings.difficulty.get()==choice.base&&((PrimitiveDifficulty.InitialChoice)settings).primitive$initial()==choice
                &&name.equals(props.getProperty("difficulty")),"Dedicated founding profile "+name);
        }
        var explicit=new Properties();explicit.setProperty("difficulty","hard");check(h,new DedicatedServerProperties(explicit).difficulty.get()==Difficulty.HARD,"Explicit existing dedicated difficulty is preserved");
        check(h,Choice.of(Difficulty.NORMAL,true)==Choice.ANCIENT&&Choice.of(Difficulty.NORMAL,false)==Choice.NORMAL,"Primitive and ordinary Normal are separate saved choices");h.succeed();
    }
    @GameTest public void primitiveUsesNormalHungerAndStarvationWithoutPeacefulRegeneration(GameTestHelper h){
        var s=h.getLevel().getServer();var old=PrimitiveDifficulty.choice(s);
        check(h,old==Choice.ANCIENT&&PrimitiveDifficulty.active(h.getLevel())&&h.getLevel().getDifficulty()==Difficulty.NORMAL,"Ancient uses the same native Normal base as Primitive");
        var p=player(h);p.setHealth(10);p.getFoodData().setFoodLevel(12);p.getFoodData().setSaturation(0);p.causeFoodExhaustion(4.1F);p.getFoodData().tick(p);
        check(h,p.getFoodData().getFoodLevel()==11,"Actual native exhaustion spends one food");for(int i=0;i<100;i++)p.getFoodData().tick(p);check(h,p.getHealth()==10,"Low food does not receive Peaceful automatic healing");
        p.getFoodData().setFoodLevel(0);p.setHealth(1);for(int i=0;i<200;i++)p.getFoodData().tick(p);check(h,p.getHealth()==1&&p.isAlive(),"Native Normal starvation stops at half a heart");
        h.succeed();
    }
    @GameTest public void primitiveRetainsCurrentAnimalDamageAndPeacefulMonsterRules(GameTestHelper h){
        var s=h.getLevel().getServer();var old=PrimitiveDifficulty.choice(s);
        var wolf=h.spawn(EntityTypes.WOLF,new BlockPos(1,2,1));float prior=0;
        for(var choice:List.of(Choice.PEACEFUL,Choice.PRIMITIVE)) {s.setDifficulty(choice.base,true);check(h,PrimitiveDifficulty.choice(s)==old&&s.getWorldData().getDifficulty()==Difficulty.NORMAL,"Live difficulty stays locked");var p=player(h);p.setHealth(20);p.hurtServer(h.getLevel(),h.getLevel().damageSources().mobAttack(wolf),6);
            if(choice==Choice.PEACEFUL)prior=20-p.getHealth();else check(h,prior==6&&20-p.getHealth()==prior,"Wolf damage remains six across blocked difficulty changes");}
        for(var reason:List.of(EntitySpawnReason.NATURAL,EntitySpawnReason.SPAWNER,EntitySpawnReason.SPAWN_ITEM_USE))check(h,!SpawnPlacements.checkSpawnRules(EntityTypes.ZOMBIE,h.getLevel(),reason,h.absolutePos(new BlockPos(1,2,1)),h.getLevel().getRandom()),"Monster creation is denied for each ordinary spawn path: "+reason);
        var zombie=h.spawn(EntityTypes.ZOMBIE,new BlockPos(1,2,1));zombie.checkDespawn();check(h,zombie.isRemoved(),"An already existing monster uses its native Peaceful despawn predicate");wolf.checkDespawn();check(h,!wolf.isRemoved(),"Animals remain alive in Primitive");
        h.succeed();
    }
    @GameTest public void armadilloKeepsNativeBrainAndRolledState(GameTestHelper h){
        var a=h.spawn(EntityTypes.ARMADILLO,new BlockPos(1,2,1));a.rollUp();var state=a.getState();
        for(int i=0;i<40;i++)AnimalBrain.tick(a);
        check(h,AnimalAIConfig.get("minecraft:armadillo")==null&&AnimalBrain.get(a)==null&&AnimalBrain.runNativeBrain(a),"Armadillo never installs ecology movement or suppresses its native Brain");
        check(h,a.getState()==state&&a.isScared(),"Ecology ticks never unroll or flee with a rolled armadillo");a.rollOut();check(h,!a.isScared(),"Native unroll action is retained");h.succeed();
    }
    @GameTest public void surfaceRotationsAreDistributedAndOldPaletteDefaultsRemainCompatible(GameTestHelper h){
        var counts=new int[8];for(int x=0;x<1024;x++)counts[dev.primitivesurvival.world.SurfaceResources.oriented(dev.primitivesurvival.world.SurfaceResources.MEDIUM_BRANCH,new BlockPos(x,70,x*13),42).getValue(dev.primitivesurvival.world.PebbleBlock.ROTATION)]++;
        for(int count:counts)check(h,count>80&&count<180,"All eight directions occur without a preferred quadrant");
        var old=com.google.gson.JsonParser.parseString("{\"id\":\"primitive_survival:medium_branches\"}");
        var state=net.minecraft.world.level.block.state.BlockState.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,old).getOrThrow();check(h,state.getValue(dev.primitivesurvival.world.PebbleBlock.ROTATION)==0,"An old chunk palette without the new property decodes at the original angle");
        for(int n=0;n<8;n++){var turned=state.setValue(dev.primitivesurvival.world.PebbleBlock.ROTATION,n);var saved=net.minecraft.world.level.block.state.BlockState.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,turned).getOrThrow();check(h,net.minecraft.world.level.block.state.BlockState.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,saved).getOrThrow()==turned,"Native block-state codec preserves every orientation");}
        h.succeed();
    }

    @GameTest public void fallingBranchesKeepClearOfTwoBlockLimbs(GameTestHelper h) {
        var world = h.getLevel();
        var generator = world.getChunkSource().getGenerator();
        var feature = new SurfaceResources.BranchFeature();
        var center = h.absolutePos(new BlockPos(2, 12, 2));
        while (SurfaceResources.oriented(SurfaceResources.LARGE_BRANCH, center, world.getSeed()).getValue(PebbleBlock.ROTATION) % 2 != 0) {
            center = center.east();
        }
        for (var at : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 0, 2))) {
            world.setBlockAndUpdate(at.below(), Blocks.GRASS_BLOCK.defaultBlockState());
            world.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        }
        var large = SurfaceResources.LARGE_BRANCH.defaultBlockState().setValue(PebbleBlock.ROTATION, 0);
        world.setBlockAndUpdate(center, large);
        long smallSeed = 0;
        while (RandomSource.create(smallSeed).nextInt(6) < 3) smallSeed++;
        check(h, !feature.place(world, generator, RandomSource.create(smallSeed), center.east()),
            "A small branch cannot generate across the tip of an existing large branch");
        check(h, feature.place(world, generator, RandomSource.create(smallSeed), center.south())
            && world.getBlockState(center.south()).is(SurfaceResources.SMALL_BRANCH),
            "Close but disjoint branches still generate normally");
        var yewFoot = center.east().north();
        check(h, !YewBranchBlock.place(world, yewFoot, Direction.SOUTH) && world.isEmptyBlock(yewFoot)
            && world.isEmptyBlock(center.east()), "A blocked yew head does not leave half a branch");

        world.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
        world.setBlockAndUpdate(center.south(), Blocks.AIR.defaultBlockState());
        var preferred = SurfaceResources.oriented(SurfaceResources.LARGE_BRANCH, center, world.getSeed());
        int rotation = preferred.getValue(PebbleBlock.ROTATION);
        var offset = center.offset((int) Math.round(Math.cos(rotation * Math.PI / 4)), 0,
            (int) Math.round(Math.sin(rotation * Math.PI / 4)));
        world.setBlockAndUpdate(offset, SurfaceResources.SMALL_BRANCH.defaultBlockState()
            .setValue(PebbleBlock.ROTATION, rotation));
        long largeSeed = 0;
        while (RandomSource.create(largeSeed).nextInt(6) != 0) largeSeed++;
        check(h, feature.place(world, generator, RandomSource.create(largeSeed), center),
            "An existing small branch leaves other orientations available for a new large branch");
        var placed = world.getBlockState(center);
        check(h, placed.is(SurfaceResources.LARGE_BRANCH) && placed != preferred,
            "A large branch chooses a clear direction when its preferred angle crosses an existing branch");
        for (var obstacle : List.of(Blocks.OAK_LOG.defaultBlockState(), SurfaceResources.GRANITE.defaultBlockState()
            .setValue(PebbleBlock.ROTATION, rotation))) {
            world.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
            world.setBlockAndUpdate(offset, obstacle);
            check(h, feature.place(world, generator, RandomSource.create(largeSeed), center)
                && world.getBlockState(center) != preferred && world.getBlockState(offset) == obstacle,
                "New large branches keep their full length and turn away from obstacles without replacing them");
        }
        h.succeed();
    }
}
