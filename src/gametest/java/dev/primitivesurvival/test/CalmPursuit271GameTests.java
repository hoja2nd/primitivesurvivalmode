package dev.primitivesurvival.test;

import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.behavior.AnimalPanic;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.*;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.phys.Vec3;

public final class CalmPursuit271GameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    // Remote fixtures cannot cast a roof over unrelated crop/light tests in the shared test level.
    private static Vec3 origin(GameTestHelper h){return h.absoluteVec(new Vec3(2002.5,150,2002.5));}
    private static void floor(GameTestHelper h,Vec3 at){for(int x=-2;x<=12;x++)for(int z=-2;z<=6;z++)h.getLevel().setBlock(BlockPos.containing(at).offset(x,-1,z),Blocks.STONE.defaultBlockState(),2);}
    @GameTest public void ownershipStopsFearWhileWildPreyStillFleeAndTameWolfStillDefends(GameTestHelper h){
        var at=origin(h);var threat=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);threat.setPos(at.add(0,0,3));
        for(var type:List.of(EntityTypes.COW,EntityTypes.SHEEP,EntityTypes.RABBIT,EntityTypes.HORSE)){
            var wild=type.create(h.getLevel(),EntitySpawnReason.COMMAND);wild.setPos(at);wild.setLastHurtByMob(threat);AnimalBrain.tick(wild);check(h,AnimalBrain.get(wild).state()==AnimalBrain.State.FLEE,"Wild prey still flee: "+type);
            CampLivestock.assign(wild,UUID.randomUUID(),BlockPos.containing(at));AnimalBrain.tick(wild);check(h,AnimalBrain.get(wild).state()!=AnimalBrain.State.FLEE&&AnimalBrain.get(wild).focus()==null,"Ownership immediately ends running fear: "+type);
            var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());wild.saveWithoutId(out);var tag=out.buildResult();tag.putString("PrimitiveAIState","FLEE");var restored=type.create(h.getLevel(),EntitySpawnReason.LOAD);restored.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),tag));AnimalBrain.tick(restored);check(h,CalmLivestock.applies(restored)&&AnimalBrain.get(restored).state()!=AnimalBrain.State.FLEE,"Saved camp ownership also clears an old fleeing state: "+type);
        }
        var owner=h.makeMockServerPlayer(GameType.SURVIVAL);var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);wolf.setOwner(owner);wolf.setTame(true,true);wolf.setPos(at);wolf.setLastHurtByMob(threat);AnimalBrain.tick(wolf);check(h,CalmLivestock.applies(wolf)&&wolf.getTarget()==threat,"Taming does not remove actual wolf retaliation");h.succeed();
    }
    @GameTest public void wildCamelIsNotMistakenForATamedHorseAndNativePanicHonorsOwnership(GameTestHelper h){
        var at=origin(h);floor(h,at);var wild=EntityTypes.CAMEL.create(h.getLevel(),EntitySpawnReason.COMMAND);wild.setPos(at);check(h,wild.isTamed()&&!CalmLivestock.applies(wild),"Native always-tamed camel remains wild without actual ownership or equipment");
        var horse=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setPos(at);horse.setTamed(true);check(h,CalmLivestock.applies(horse),"Actual horse taming is sufficient");var goal=new PanicGoal(horse,1.2);horse.hurtServer(h.getLevel(),horse.damageSources().onFire(),1);check(h,!goal.canUse(),"Native goal cannot start from real panic-causing damage on a tame horse");goal.start();check(h,!goal.canContinueToUse()&&horse.getNavigation().isDone(),"Already running native panic ends after taming");
        CampLivestock.assign(wild,UUID.randomUUID(),BlockPos.containing(at));var panic=new AnimalPanic<net.minecraft.world.entity.animal.camel.Camel>(1.2F);wild.getBrain().setMemory(MemoryModuleType.IS_PANICKING,true);wild.getBrain().setMemory(MemoryModuleType.HURT_BY,wild.damageSources().onFire());check(h,!panic.tryStart(h.getLevel(),wild,h.getLevel().getGameTime())&&!wild.getBrain().hasMemoryValue(MemoryModuleType.IS_PANICKING)&&wild.getBrain().hasMemoryValue(MemoryModuleType.HURT_BY),"Brain panic is suppressed while real hurt memory stays intact");
        var avoid=new AvoidEntityGoal<>(horse,net.minecraft.world.entity.player.Player.class,8,1,1.2);check(h,!avoid.canUse()&&!avoid.canContinueToUse(),"Native avoidance also honors actual taming");h.succeed();
    }
    private static TribeNpc npc(GameTestHelper h,String type,Vec3 at,BlockPos home){var n=Tribes.TYPES.get(type).create(h.getLevel(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),type.equals("neanderthal")?"neanderthal":"woodland",home,false);n.job(type.equals("neanderthal")?"warrior":"guard");n.setPos(at);n.setOnGround(true);n.setNoAi(true);h.getLevel().addFreshEntity(n);CampLedger.get(h.getLevel()).register(n);CampLedger.get(h.getLevel()).sites(n.campId(),new CampSites(4,22,5,Map.of(),Map.of(),CampSites.Raid.EMPTY));return n;}
    @GameTest public void crossingTheSleepBoundaryStartsReturnInsteadOfFreezing(GameTestHelper h){
        var at=origin(h);var n=npc(h,"tribesman",at.add(10,0,0),BlockPos.containing(at));var target=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);target.setPos(n.position().add(97,0,0));n.setTarget(target);check(h,n.activeCampAi()&&n.returningFromCombat&&n.getTarget()==null&&n.destination.equals(n.getHomePosition()),"The sleep gate must start the return even when it runs before target retention");CampLedger.get(h.getLevel()).destroy(n.campId());n.discard();h.succeed();
    }
    @GameTest public void combatReturnUsesFastNativeMovementAndPersistsUntilHome(GameTestHelper h){
        var at=origin(h);floor(h,at);var n=npc(h,"tribesman",at.add(10,0,0),BlockPos.containing(at));n.beginCombatReturn();check(h,n.activeCampAi(),"Return remains active after an escaping player crosses the96block sleep boundary");var move=((AnimalBrainAccess)(Object)n).primitive$goals().getAvailableGoals().stream().filter(g->g.getPriority()==3).findFirst().orElseThrow().getGoal();check(h,move.canUse(),"Existing native movement goal accepts the return destination");move.start();move.tick();n.getNavigation().tick();check(h,!n.getNavigation().isDone()&&n.getMoveControl().getSpeedModifier()==1.25,"Actual return path uses1.25 rather than ordinary0.9 walking; path="+n.getNavigation().getPath()+" speed="+n.getMoveControl().getSpeedModifier());var out=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,h.getLevel().registryAccess());n.saveWithoutId(out);var copy=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.LOAD);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),out.buildResult()));check(h,copy.returningFromCombat&&copy.destination.equals(n.getHomePosition())&&copy.activeCampAi(),"Real native NBT preserves an interrupted fast return");n.setPos(at);CampLife.update(n,h.getLevel());check(h,!n.returningFromCombat,"Arrival ends fast return and allows the usual job");n.beginCombatReturn();var enemy=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);enemy.setPos(at.add(4,0,0));n.setTarget(enemy);CampLife.update(n,h.getLevel());check(h,n.getTarget()==enemy&&!n.returningFromCombat,"A new valid fight interrupts the return");CampLedger.get(h.getLevel()).destroy(n.campId());n.discard();h.succeed();
    }
    @GameTest public void tribalArcherSharesTheCombatLimit(GameTestHelper h){
        var at=origin(h);var n=npc(h,"tribesman",at,BlockPos.containing(at));n.archer(true);n.stock().setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW,3));var target=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);target.setPos(at.add(70,0,0));n.setTarget(target);var bow=new TribalBowGoal(n);check(h,bow.canUse()&&bow.canContinueToUse(),"Archer pursuit also continues past60blocks");target.setPos(at.add(97,0,0));check(h,!bow.canUse()&&!bow.canContinueToUse(),"Archer does not use an unbounded independent pursuit");CampLedger.get(h.getLevel()).destroy(n.campId());n.discard();h.succeed();
    }
    @GameTest public void bothCulturesRetainTargetsPastCampBoundaryAndStopAtCombatLimit(GameTestHelper h){
        var at=origin(h);floor(h,at);var target=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);target.setPos(at.add(70,0,0));
        for(String type:List.of("tribesman","neanderthal")){
            var n=npc(h,type,at,BlockPos.containing(at));n.setTarget(target);CampLife.update(n,h.getLevel());check(h,n.getTarget()==target&&n.canPursue(target),"Combat survives both old60block and camp54block boundaries: "+type);
            n.setPos(at.add(140,0,0));target.setPos(n.position().add(4,0,0));CampLife.update(n,h.getLevel());var goal=((AnimalBrainAccess)(Object)n).primitive$goals().getAvailableGoals().stream().map(WrappedGoal::getGoal).filter(MeleeAttackGoal.class::isInstance).map(MeleeAttackGoal.class::cast).findFirst().orElseThrow();check(h,!n.isWithinHome(target.blockPosition())&&goal.canContinueToUse(),"Native melee retains the nearby target even140blocks from the camp: "+type);
            target.setPos(n.position().add(96,0,0));check(h,n.canPursue(target),"Exact96block boundary remains valid");target.setPos(n.position().add(96.1,0,0));CampLife.update(n,h.getLevel());check(h,n.getTarget()==null&&!goal.canContinueToUse()&&n.destination.equals(n.getHomePosition())&&n.behavior.equals("return"),"Out-of-range pursuit ends and returns instead of following forever: "+type);CampLedger.get(h.getLevel()).destroy(n.campId());n.discard();target.setPos(at.add(70,0,0));
        }check(h,TribeData.get().chase()==60&&TribeData.get().combatChase()==96&&TribeData.get().detect()==32,"Detection, hunts and traders retain previous range; only tribal combat is longer");h.succeed();
    }
    @GameTest public void huntLeashAndInvalidPlayersRemainExcluded(GameTestHelper h){var at=origin(h);var n=npc(h,"tribesman",at,BlockPos.containing(at));var target=EntityTypes.COW.create(h.getLevel(),EntitySpawnReason.COMMAND);target.setPos(at.add(55,0,0));n.huntVictim=target.getUUID();n.setTarget(target);CampLife.update(n,h.getLevel());check(h,n.getTarget()==null,"Food hunting keeps its original camp boundary");var p=h.makeMockServerPlayer(GameType.CREATIVE);p.setPos(at.add(4,0,0));check(h,!n.canPursue(p),"Creative players are never pursued");var spectator=h.makeMockServerPlayer(GameType.SPECTATOR);spectator.setPos(at.add(4,0,0));check(h,!n.canPursue(spectator),"Spectators remain excluded");var survival=h.makeMockServerPlayer(GameType.SURVIVAL);survival.setPos(at.add(4,0,0));check(h,n.canPursue(survival),"Real survival combat remains possible");CampLedger.get(h.getLevel()).destroy(n.campId());n.discard();h.succeed();}
}
