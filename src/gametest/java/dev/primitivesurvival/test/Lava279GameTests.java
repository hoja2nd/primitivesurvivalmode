package dev.primitivesurvival.test;

import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

public final class Lava279GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static CarcassEntity body(GameTestHelper h,EntityType<?> type,BlockPos at){
        var original=(LivingEntity)type.create(h.getLevel(),EntitySpawnReason.COMMAND);original.setPos(Vec3.atBottomCenterOf(at).add(0,.15,0));
        if(original instanceof TribeNpc npc){npc.configure(UUID.randomUUID(),npc.barbarian()?"neanderthal":"woodland",at,npc.barbarian());npc.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_SWORD));return Carcasses.create(h.getLevel(),npc);}
        return Carcasses.create(h.getLevel(),original);
    }
    private static void pool(GameTestHelper h,BlockPos at,net.minecraft.world.level.block.Block liquid){for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){h.getLevel().setBlock(at.offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);h.getLevel().setBlock(at.offset(x,0,z),(Math.abs(x)==3||Math.abs(z)==3?Blocks.STONE:liquid).defaultBlockState(),2);}}
    @GameTest(maxTicks=230) public void nativeLavaContactBurnsAllCarcassKindsForTwoHundredTicksWithoutDroppingLoot(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(3,180,3));pool(h,at,Blocks.LAVA);var bodies=new ArrayList<CarcassEntity>();
        for(var type:List.of(EntityTypes.COW,EntityTypes.TURTLE,EntityTypes.BAT,EntityTypes.DOLPHIN,Tribes.TYPES.get("tribesman"),Tribes.TYPES.get("neanderthal")))bodies.add(body(h,type,at));
        h.runAfterDelay(5,()->{
            long end=bodies.getFirst().expires;int left=(int)(end-h.getLevel().getGameTime());check(h,left>=194&&left<=200,"Actual native fluid contact starts a ten-second deadline");
            for(var b:bodies)check(h,b.expires==end&&b.isOnFire()&&!b.isRemoved(),"Animal, marine, bat and both NPC bodies burn without immediate damage death");
            h.runAfterDelay(left-1,()->{for(var b:bodies)check(h,!b.isRemoved()&&b.expires==end,"Repeated real lava ticks cannot reset expiry or remove before the last tick");});
            h.runAfterDelay(left+1,()->{for(var b:bodies)check(h,b.isRemoved(),"All bodies are discarded at the ten-second endpoint");check(h,h.getLevel().getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(at).inflate(5)).isEmpty(),"Burning consumes remaining inventory without scattering duplicate loot");h.succeed();});
        });
    }
    @GameTest(maxTicks=60) public void nativeSaveLoadPreservesTheFirstLavaDeadlineAndShorterNaturalLifetime(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,150,2));var b=body(h,EntityTypes.COW,at);b.lavaIgnite();long end=b.expires;var original=b.getItem(0).copy();
        h.runAfterDelay(25,()->{var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());b.saveWithoutId(out);var loaded=Carcasses.TYPE.create(h.getLevel(),EntitySpawnReason.LOAD);loaded.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));loaded.lavaIgnite();
            check(h,loaded.expires==end&&ItemStack.matches(loaded.getItem(0),original)&&loaded.isOnFire(),"Native entity/item codecs retain fire, inventory and first contact deadline");
            loaded.expires=h.getLevel().getGameTime()+3;loaded.lavaIgnite();check(h,loaded.expires==h.getLevel().getGameTime()+3,"Lava cannot extend an already shorter natural lifespan");b.discard();loaded.discard();h.succeed();});
    }
    @GameTest(maxTicks=30) public void ordinaryFireWaterAndAttacksPreserveNaturalCarcassLifetime(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,140,2));var dry=body(h,EntityTypes.COW,at);var wet=body(h,EntityTypes.TURTLE,at.above(6));long end=dry.expires;h.getLevel().setBlock(at.below(),Blocks.STONE.defaultBlockState(),2);h.getLevel().setBlock(at,Blocks.FIRE.defaultBlockState(),2);h.getLevel().setBlock(at.above(6),Blocks.WATER.defaultBlockState(),2);
        check(h,!dry.hurtServer(h.getLevel(),dry.damageSources().onFire(),100)&&!wet.hurtServer(h.getLevel(),wet.damageSources().generic(),100),"The requested lava disposal keeps existing carcass damage immunity");
        h.runAfterDelay(10,()->{check(h,!dry.isRemoved()&&!wet.isRemoved()&&dry.expires==end&&wet.expires==end,"Fire and water do not start lava's shortened countdown");dry.discard();wet.discard();h.succeed();});
    }
}
