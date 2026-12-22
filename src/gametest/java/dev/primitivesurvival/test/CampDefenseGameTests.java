package dev.primitivesurvival.test;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;

public final class CampDefenseGameTests {
    private static void check(GameTestHelper h,boolean ok,String why){h.assertTrue(ok,Component.literal(why));}
    private static TribeNpc npc(GameTestHelper h,UUID camp,String job,Vec3 at){var n=Tribes.TYPES.get("tribesman").create(h.getLevel(),EntitySpawnReason.COMMAND);n.configure(camp,"woodland",BlockPos.containing(at),false);n.job(job);n.setPos(at);n.setNoAi(true);h.getLevel().addFreshEntity(n);CampLedger.get(h.getLevel()).register(n);return n;}
    private static void territory(GameTestHelper h,UUID id,BlockPos at){var ledger=CampLedger.get(h.getLevel());ledger.ensure(id,h.getLevel(),at,"woodland");ledger.sites(id,new CampSites(4,22,5,Map.of(),Map.of(),CampSites.Raid.EMPTY));}
    @GameTest public void targetingBeforeAnyHitAlertsEveryRoleBeyondSixCombatants(GameTestHelper h){
        var at=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,3,2)));var id=UUID.randomUUID();var allies=new ArrayList<TribeNpc>();for(String job:List.of("chief","guard","hunter","merchant","craftsman","resident","resident","resident","resident","resident"))allies.add(npc(h,id,job,at));var stranger=npc(h,UUID.randomUUID(),"resident",at);var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);wolf.setPos(at.add(0,0,5));wolf.setNoAi(true);h.getLevel().addFreshEntity(wolf);wolf.setTarget(allies.get(5));
        check(h,allies.size()>6&&allies.stream().allMatch(n->n.getTarget()==wolf&&n.behavior.equals("defend")&&n.getHealth()==n.getMaxHealth()),"All ten members, including civilians and traders, defend before the first damage event");check(h,stranger.getTarget()==null,"Same culture does not propagate the alert to another camp");h.succeed();
    }
    @GameTest public void mutualCampTargetingIsBoundedAndDoesNotLeakItsDispatchGuard(GameTestHelper h){
        var at=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,3,2)));var a=UUID.randomUUID();var b=UUID.randomUUID();var first=List.of(npc(h,a,"resident",at),npc(h,a,"merchant",at));var second=List.of(npc(h,b,"resident",at.add(0,0,3)),npc(h,b,"craftsman",at.add(0,0,3)));first.getFirst().setTarget(second.getFirst());check(h,first.stream().allMatch(n->n.getTarget() instanceof TribeNpc t&&t.campId().equals(b))&&second.stream().allMatch(n->n.getTarget() instanceof TribeNpc t&&t.campId().equals(a)),"Both camps react without recursive retargeting");var wolf=EntityTypes.WOLF.create(h.getLevel(),EntitySpawnReason.COMMAND);wolf.setPos(at.add(0,0,4));h.getLevel().addFreshEntity(wolf);wolf.setTarget(second.getFirst());check(h,second.stream().allMatch(n->n.getTarget()==wolf),"A later independent alert still works");h.succeed();
    }
    @GameTest public void peacefulNormalRolesProactivelyAttackAnUnprovokedNeanderthal(GameTestHelper h){
        var at=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,180,2)));var id=UUID.randomUUID();var resident=npc(h,id,"resident",at);var merchant=npc(h,id,"merchant",at.add(1,0,0));var enemy=Tribes.TYPES.get("neanderthal").create(h.getLevel(),EntitySpawnReason.COMMAND);enemy.setPos(at.add(0,0,6));enemy.setNoAi(true);h.getLevel().addFreshEntity(enemy);check(h,!enemy.job().equals("legacy")&&resident.getTarget()==null&&merchant.getTarget()==null,"Current native NPC types start with active camp roles");CampLife.update(resident,h.getLevel());check(h,resident.getTarget()==enemy&&merchant.getTarget()==enemy&&enemy.getHealth()==enemy.getMaxHealth(),"Residents and merchants initiate hostility before either party deals damage");h.succeed();
    }
    @GameTest public void intactExistingUnevenPenUpgradesWithoutRebuildingTheCamp(GameTestHelper h){
        var pen=h.absolutePos(new BlockPos(5,104,5));var home=pen.west(14).south(4);for(int x=-5;x<=5;x++)for(int z=-6;z<=8;z++){int rise=x==4?1:0;for(int y=pen.getY()-2;y<pen.getY()+rise;y++)h.getLevel().setBlock(new BlockPos(pen.getX()+x,y,pen.getZ()+z),Blocks.STONE.defaultBlockState(),2);if(Math.abs(x)<=4&&Math.abs(z)<=5&&(Math.abs(x)==4||Math.abs(z)==5))h.getLevel().setBlock(pen.offset(x,rise,z),Blocks.OAK_FENCE.defaultBlockState(),2);}var gate=pen.south(5);h.getLevel().setBlock(gate,Blocks.OAK_FENCE_GATE.defaultBlockState(),2);var sites=new CampSites(2,22,5,Map.of("pen",List.of(pen),"pen_gate",List.of(gate),"fire",List.of(home.north(2))),Map.of(),CampSites.Raid.EMPTY);var camp=new CampLedger.Camp(h.getLevel().dimension().identifier().toString(),home,"woodland",false,Map.of(),List.of(),Map.of(),sites);var next=CampPens.upgrade(h.getLevel(),camp);check(h,next!=null&&next.version()==4&&next.first("pen_gate",gate).getY()==pen.getY(),"An intact old gate remains on its local ground and the low-pen migration is recorded");for(int x=-4;x<=4;x++)for(int z=-5;z<=5;z++)if(Math.abs(x)==4||Math.abs(z)==5){int rise=x==4?1:0;var base=pen.offset(x,rise,z);var state=h.getLevel().getBlockState(base);check(h,(state.is(Blocks.OAK_FENCE)||state.is(Blocks.OAK_FENCE_GATE))&&!h.getLevel().getBlockState(base.above()).is(Blocks.OAK_FENCE),"Each existing fence remains one block high on its own terrain");}h.succeed();
    }
    @GameTest public void campTerritoryIncludesAnimalWarningRadiusAndRetiresWithTheCamp(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(2,3,2));var id=UUID.randomUUID();territory(h,id,at);double warn=AnimalAIConfig.get("primitive_survival:boar").warn()+3;var center=Vec3.atBottomCenterOf(at);check(h,!CampTerritories.clear(h.getLevel(),center.add(40,0,0),warn)&&!CampTerritories.clear(h.getLevel(),center.add(35,0,35),warn),"Warning disks cannot overlap camp edges or corners");check(h,CampTerritories.clear(h.getLevel(),center.add(80,0,0),warn),"Distant habitats stay available");var boar=Wildlife.TYPES.get("boar").create(h.getLevel(),EntitySpawnReason.COMMAND);boar.setPos(center);var guard=new CampTerritories.Guard(boar);check(h,guard.update(AnimalAIConfig.get(AnimalBrain.id(boar)),h.getLevel().getGameTime()),"Existing wild territorial animals leave overlaps");CampLivestock.assign(boar,id,at);check(h,!guard.update(AnimalAIConfig.get(AnimalBrain.id(boar)),h.getLevel().getGameTime()),"Owned livestock is exempt");CampLedger.get(h.getLevel()).destroy(id);check(h,CampTerritories.clear(h.getLevel(),center,warn),"Destroyed camps release their indexed territory");h.succeed();
    }
    @GameTest public void everyRotatedPenAddsOnlyOneRailAtLocalOneBlockDrops(GameTestHelper h){
        for(String culture:List.of("woodland","steppe","arid","river"))for(int seed=0;seed<16;seed++){
            var map=new HashMap<String,Integer>();for(int x=-32;x<=32;x++)for(int z=-32;z<=32;z++)map.put(CampPlan.column(x,z),80+Math.floorMod(x+z,3));var plan=new CampPlan(new BlockPos(0,80,0),culture,seed,false,map);var tops=new HashSet<Integer>();boolean stacked=false;
            for(int x=10;x<=18;x++)for(int z=-5;z<=5;z++)if(x==10||x==18||z==-5||z==5){int highest=Integer.MIN_VALUE,count=0;var p=plan.at(x,0,z);for(int y=p.getY();y<90;y++){var s=plan.blocks().get(new BlockPos(p.getX(),y,p.getZ()));if(s!=null&&(s.is(Blocks.OAK_FENCE)||s.is(Blocks.OAK_FENCE_GATE))){highest=y;count++;}}boolean path=plan.blocks().getOrDefault(p.below(),Blocks.AIR.defaultBlockState()).is(Blocks.DIRT_PATH);int expected=p.getY()<82&&!path&&!(x==14&&z==5)?2:1;check(h,count==expected&&highest==p.getY()+expected-1,"Low/middle staircase ground receives a second rail, while paths and the gate remain single");tops.add(highest);stacked|=count>1;}
            check(h,tops.size()>1&&stacked&&plan.sites().places().containsKey("low_pen"),"Local step rails retain uneven terrain and the completed migration marker");
        }h.succeed();
    }
    @GameTest public void neanderthalSpearMeleeHonorsShorterReach(GameTestHelper h){
        var at=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,3,2)));var target=npc(h,UUID.randomUUID(),"resident",at.add(0,0,4.51));var n=Tribes.TYPES.get("neanderthal").create(h.getLevel(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),"neanderthal",BlockPos.containing(at),false);n.job("warrior");n.setPos(at);n.setNoAi(true);n.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(dev.primitivesurvival.ModItems.STONE_SPEAR));h.getLevel().addFreshEntity(n);n.setTarget(target);var goal=((AnimalBrainAccess)(Object)n).primitive$goals().getAvailableGoals().stream().map(g->g.getGoal()).filter(MeleeAttackGoal.class::isInstance).map(MeleeAttackGoal.class::cast).findFirst().orElseThrow();float before=target.getHealth();goal.start();goal.tick();check(h,!n.isWithinMeleeAttackRange(target)&&target.getHealth()==before,"Stone spear misses beyond its reach");target.setPos(at.add(0,0,4.49));goal.tick();check(h,n.isWithinMeleeAttackRange(target)&&target.getHealth()<before,"The existing native melee goal still deals actual close-range damage");h.succeed();
    }
    @GameTest public void neanderthalsNeverThrowAndEveryCombatRoleUsesOnlyStoneAxeOrSpear(GameTestHelper h){
        var at=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,3,2)));var target=npc(h,UUID.randomUUID(),"resident",at.add(0,0,5));var n=Tribes.TYPES.get("neanderthal").create(h.getLevel(),EntitySpawnReason.COMMAND);n.configure(UUID.randomUUID(),"neanderthal",BlockPos.containing(at),true);n.setNoAi(true);n.setPos(at);h.getLevel().addFreshEntity(n);var arms=new HashSet<Item>();for(String role:List.of("leader","warrior","hunter")){n.job(role);arms.add(n.getMainHandItem().getItem());check(h,!n.ranged()&&n.getOffhandItem().isEmpty()&&(n.getMainHandItem().is(dev.primitivesurvival.ModItems.STONE_AXE)||n.getMainHandItem().is(dev.primitivesurvival.ModItems.STONE_SPEAR)),"Every role has melee-only stone equipment");n.performRangedAttack(target,1);}
        check(h,arms.containsAll(List.of(dev.primitivesurvival.ModItems.STONE_AXE,dev.primitivesurvival.ModItems.STONE_SPEAR))&&h.getLevel().getEntitiesOfClass(dev.primitivesurvival.combat.JavelinEntity.class,n.getBoundingBox().inflate(10)).isEmpty(),"Calling the retired ranged entry cannot create a thrown spear");h.succeed();
    }
    @GameTest public void onlyBarbariansLoseThirtyCentimetersOfReach(GameTestHelper h){
        var at=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2,3,2)));
        var normal=npc(h,UUID.randomUUID(),"resident",at);
        var target=npc(h,UUID.randomUUID(),"resident",at);
        var barbarian=Tribes.TYPES.get("neanderthal").create(h.getLevel(),EntitySpawnReason.COMMAND);
        barbarian.setPos(at);
        for(var weapon:List.of(dev.primitivesurvival.ModItems.STONE_AXE,dev.primitivesurvival.ModItems.STONE_SPEAR)){
            double limit=weapon==dev.primitivesurvival.ModItems.STONE_AXE?3.50:4.50;
            for(var mob:List.of(normal,barbarian))mob.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(weapon));
            for(double offset:new double[]{-.01,0,.01,.29,.31}){
                target.setPos(at.add(0,0,limit+offset));
                check(h,normal.isWithinMeleeAttackRange(target)==(offset<.30),"Normal reach "+weapon+" at "+(limit+offset));
                check(h,barbarian.isWithinMeleeAttackRange(target)==(offset<=0),"Barbarian reach "+weapon+" at "+(limit+offset));
            }
        }
        h.succeed();
    }
}
