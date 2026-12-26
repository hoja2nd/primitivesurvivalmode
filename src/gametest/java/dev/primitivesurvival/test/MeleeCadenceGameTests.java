package dev.primitivesurvival.test;

import dev.primitivesurvival.combat.*;
import dev.primitivesurvival.entities.AnimalBrainAccess;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.memory.*;
import net.minecraft.world.entity.monster.piglin.*;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public final class MeleeCadenceGameTests {
    private static final int[] EXPECTED={13,13,23,23,11,11,13,13};
    private static final Identifier BOOST=Identifier.parse("primitive_survival:test_speed");

    private static final class Trial {
        final Mob mob;
        final MeleeWindowGameTests.Probe target;
        long knifeStart;
        float knifeHealth;
        final String name;
        final WeaponMeleeGoal goal;
        final List<Long> hits=new ArrayList<>();

        Trial(ServerLevel level,String name,Vec3 position){
            this.name=name;
            mob=switch(name){
                case "trader" -> EntityTypes.WANDERING_TRADER.create(level,EntitySpawnReason.COMMAND);
                case "piglin" -> EntityTypes.PIGLIN.create(level,EntitySpawnReason.COMMAND);
                case "brute" -> EntityTypes.PIGLIN_BRUTE.create(level,EntitySpawnReason.COMMAND);
                default -> Tribes.TYPES.get(name.equals("mercenary")?"tribesman":name).create(level,EntitySpawnReason.COMMAND);
            };
            mob.setNoAi(true);
            mob.setNoGravity(true);
            mob.setPos(position);
            if(mob instanceof TribeNpc n)n.camp(n.blockPosition());
            if(mob instanceof AbstractPiglin pig){pig.setBaby(false);pig.setImmuneToZombification(true);}
            mob.setPersistenceRequired();
            if(!level.addFreshEntity(mob))throw new AssertionError("Spawn failed "+name);
            if(name.equals("mercenary"))((TribeNpc)mob).employ(UUID.randomUUID(),1);
            // Keep the randomly stocked trader from replacing the test weapon mid-trial.
            if(mob instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader trader){
                Trader2815GameTests.state(trader).stock().clearContent();
                trader.getInventory().clearContent();
            }
            mob.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.goldSword()));
            mob.tick();
            target=new MeleeWindowGameTests.Probe(level);
            target.setPos(position.add(0,0,1.6));
            level.addFreshEntity(target);
            if(mob instanceof AbstractPiglin)goal=null;
            else {
                if(mob instanceof TribeNpc n&&n.hired())n.targetedBy(target);else mob.setTarget(target);
                goal=((AnimalBrainAccess)mob).primitive$goals().getAvailableGoals().stream().map(g->g.getGoal())
                    .filter(WeaponMeleeGoal.class::isInstance).map(WeaponMeleeGoal.class::cast).findFirst().orElseThrow();
                goal.start();
            }
        }

        @SuppressWarnings({"unchecked","rawtypes"})
        void tick(){
            if(knifeStart==0&&hits.size()>EXPECTED.length)return;
            var level=(ServerLevel)mob.level();
            long now=level.getGameTime();
            if(knifeStart!=0&&now>=knifeStart+100)return;
            if(mob.isRemoved()||target.isRemoved())throw new AssertionError("Missing combatant "+name+" "+mob.getRemovalReason()+" "+target.getRemovalReason());
            if(knifeStart!=0){
                target.time=(int)(now-knifeStart);
                if(target.time<0)return;
            }else if(!hits.isEmpty()&&now-hits.getLast()==3){
                switch(hits.size()){
                    case 3 -> mob.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_AXE));
                    case 5 -> mob.getAttribute(Attributes.ATTACK_SPEED).addTransientModifier(
                        new AttributeModifier(BOOST,1,AttributeModifier.Operation.ADD_VALUE));
                    case 7 -> {
                        mob.getAttribute(Attributes.ATTACK_SPEED).removeModifier(BOOST);
                        mob.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(MetalWeapons.goldSword()));
                    }
                }
            }
            target.setPos(mob.position().add(0,0,1.6));
            target.setDeltaMovement(Vec3.ZERO);
            float before=target.getHealth();
            if(goal!=null)goal.tick();
            else {
                // Keep the target stable, then let the real fight activity and memory timers run.
                net.minecraft.world.entity.ai.Brain brain=mob.getBrain();
                brain.setMemory(MemoryModuleType.ANGRY_AT,target.getUUID());
                brain.setMemory(MemoryModuleType.ATTACK_TARGET,target);
                brain.setMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
                    new NearestVisibleLivingEntities(level,mob,List.of(target)));
                brain.setActiveActivityIfPossible(Activity.FIGHT);
                brain.tick(level,mob);
            }
            if(knifeStart==0&&target.getHealth()<before){
                hits.add(now);
                System.out.println("CADENCE_HIT "+name+" "+now+" "+mob.getMainHandItem()+" speed="+mob.getAttributeValue(Attributes.ATTACK_SPEED)+" damage="+(before-target.getHealth()));
            }
        }
        void startKnife(){
            var gaps=new ArrayList<Long>();
            for(int i=1;i<hits.size();i++)gaps.add(hits.get(i)-hits.get(i-1));
            System.out.println("CADENCE_RESULT "+name+" "+gaps);
            if(!gaps.equals(Arrays.stream(EXPECTED).mapToObj(i->(long)i).toList()))throw new AssertionError(name+" hits "+hits+" gaps "+gaps);
            mob.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(dev.primitivesurvival.ModItems.IRON_KNIFE));
            knifeStart=mob.level().getGameTime()+5;
            knifeHealth=target.getHealth();
            target.attempts.clear();
            target.hits.clear();
        }

        void reportKnife(){
            System.out.println("KNIFE_RESULT "+name+" "+mob.getMainHandItem()+" speed="+mob.getAttributeValue(Attributes.ATTACK_SPEED)+" attempts="+target.attempts+" hits="+target.hits+" total="+(knifeHealth-target.getHealth()));
        }
        void verifyKnife(){
            if(!mob.getMainHandItem().is(dev.primitivesurvival.ModItems.IRON_KNIFE))throw new AssertionError(name+" changed weapon");
            if(!target.attempts.equals(List.of(0,8,16,24,32,40,48,56,64,72,80,88,96))
                ||!target.hits.equals(List.of(0,16,32,48,64,80,96)))throw new AssertionError(name+" knife cadence");
        }
    }

    @GameTest(maxTicks=280) public void successiveDamageTicks(GameTestHelper h){
        var trials=new ArrayList<Trial>();
        var level=h.getLevel();
        var center=h.absolutePos(new BlockPos(1,182,1));
        var origin=new Vec3((center.getX()&~15)+8.5,center.getY(),(center.getZ()&~15)+8.5);
        var nether=level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        boolean ticket=nether.setChunkForced(6,6,true);
        nether.getChunk(6,6);
        for(String name:List.of("trader","piglin","brute","tribesman","pale_tribesman","neanderthal","mercenary"))
            if(name.equals("piglin")||name.equals("brute"))
                trials.add(new Trial(nether,name,new Vec3(104.5,165+trials.size()*5,104.5)));
            else trials.add(new Trial(level,name,origin.add(0,trials.size()*5,0)));
        h.onEachTick(()->trials.forEach(Trial::tick));
        h.runAtTickTime(145,()->trials.forEach(Trial::startKnife));
        h.runAtTickTime(252,()->{
            try{trials.forEach(Trial::reportKnife);trials.forEach(Trial::verifyKnife);}
            finally{
                for(var t:trials){t.mob.discard();t.target.discard();}
                if(ticket)nether.setChunkForced(6,6,false);
            }
            h.succeed();
        });
    }
}
