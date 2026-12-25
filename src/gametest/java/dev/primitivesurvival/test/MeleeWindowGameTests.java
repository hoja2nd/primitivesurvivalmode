package dev.primitivesurvival.test;

import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.combat.MetalWeapons;
import dev.primitivesurvival.tribes.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;

public final class MeleeWindowGameTests {
    private enum Mode { NORMAL, DIRECT, BOOST, SHIELD, IMMUNE, RANGE }
    private static final int WINDOW=100;
    static final class Probe extends IronGolem {
        final List<Integer> attempts=new ArrayList<>(),hits=new ArrayList<>();
        int time,blocks;
        final List<String> cooldowns=new ArrayList<>();
        boolean reject;
        @Override public boolean isInvulnerableTo(ServerLevel level,DamageSource source){
            return reject||super.isInvulnerableTo(level,source);
        }
        Probe(ServerLevel w){
            super(EntityTypes.IRON_GOLEM,w);
            setNoAi(true);
            setNoGravity(true);
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
            setHealth(500);
        }
        @Override public boolean hurtServer(ServerLevel w,DamageSource source,float amount){
            attempts.add(time);
            float hp=getHealth();
            int before=damageCooldownTime;
            boolean result=super.hurtServer(w,source,amount);
            cooldowns.add(before+">"+damageCooldownTime);
            if(getHealth()<hp)hits.add(time);
            else if(isBlocking())blocks++;
            return result;
        }
    }

    // Stationary pair. Tick the actual goal or issue a direct strike on a fixed clock for comparison.
    private static final class Trial {
        final TribeNpc attacker;
        final Probe victim;
        final TribalMeleeGoal goal;
        final ServerLevel level;
        final Mode mode;
        final Item item;
        final Vec3 pos;
        int step;
        Trial(ServerLevel w,Item weapon,Mode mode,Vec3 pos){
            level=w;this.mode=mode;this.pos=pos;this.item=weapon;
            attacker=Mercenary288Cases.npc(w,false,pos.x,pos.y,pos.z);
            attacker.setNoGravity(true);
            attacker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(weapon));
            if(mode==Mode.BOOST)attacker.getAttribute(Attributes.ATTACK_SPEED).addTransientModifier(
                new AttributeModifier(Identifier.parse("primitive_survival:window_boost"),1,AttributeModifier.Operation.ADD_VALUE));
            victim=new Probe(w);
            victim.setPos(pos.add(0,0,1.6));
            victim.setYRot(180);
            if(mode==Mode.SHIELD){
                victim.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.SHIELD));
                victim.startUsingItem(InteractionHand.OFF_HAND);
            }
            attacker.setTarget(victim);
            goal=new TribalMeleeGoal(attacker);
            goal.start();
        }
        void tick(int time){
            if(time>=WINDOW)return;
            attacker.setPos(pos);
            attacker.setDeltaMovement(Vec3.ZERO);
            victim.setPos(pos.add(0,0,mode==Mode.RANGE&&time>=5&&time<20?9:1.6));
            victim.setDeltaMovement(Vec3.ZERO);
            victim.setYRot(180);
            victim.tick();
            if(time<0)return;
            victim.time=time;
            if(time==0)step=(int)Math.ceil(20/attacker.getAttributeValue(Attributes.ATTACK_SPEED));
            if(mode==Mode.IMMUNE)victim.reject=time<20;
            if(mode==Mode.SHIELD&&time==20)victim.stopUsingItem();
            if(mode==Mode.DIRECT){
                if(time%step==0)attacker.doHurtTarget(level,victim);
            }else goal.tick();
        }
        void verify(){
            var expected=new ArrayList<Integer>();
            for(int i=0;i<WINDOW;i+=step){
                if(mode==Mode.RANGE&&i>=5&&i<20)i=20;
                expected.add(i);
            }
            var damage=new ArrayList<Integer>();
            for(int i:expected){
                if((mode==Mode.SHIELD||mode==Mode.IMMUNE)&&i<20)continue;
                if(damage.isEmpty()||i-damage.getLast()>=10)damage.add(i);
            }
            // A full block can start the native damage clock at zero damage. The next
            // stronger hit applies the difference without starting a fresh cooldown.
            if(mode==Mode.SHIELD){
                damage=new ArrayList<>(List.of(24,32,48,64,80,96));
                if(!victim.cooldowns.get(3).equals("12>12")||victim.blocks!=3)
                    throw new AssertionError("Shield cooldown "+victim.cooldowns);
            }
            if(!expected.equals(victim.attempts)||!damage.equals(victim.hits))
                throw new AssertionError(item+" "+mode+" expected "+expected+"/"+damage);
        }
        void report(){
            System.out.println("WINDOW_RESULT "+item+" "+mode+" speed="+attacker.getAttributeValue(Attributes.ATTACK_SPEED)
                +" attempts="+victim.attempts+" hits="+victim.hits+" clocks="+victim.cooldowns+" blocked="+victim.blocks+" total="+(500-victim.getHealth()));
        }
    }

    @GameTest(maxTicks=135) public void attemptAndDamageWindows(GameTestHelper h){
        var tests=new ArrayList<Trial>();
        var w=h.getLevel();
        var at=h.absolutePos(new net.minecraft.core.BlockPos(1,140,1));
        var pos=new Vec3((at.getX()&~15)+5.5,at.getY(),(at.getZ()&~15)+5.5);
        for(var item:List.of(ModItems.IRON_KNIFE,ModItems.OBSIDIAN_KNIFE,ModItems.NETHERITE_KNIFE,
                MetalWeapons.ITEMS.get("iron_longsword"),MetalWeapons.ITEMS.get("netherite_longsword"),
                Items.IRON_AXE,ModItems.OBSIDIAN_AXE,Items.NETHERITE_AXE)){
            for(var mode:Mode.values()){
                if(mode.ordinal()>Mode.DIRECT.ordinal()&&item!=ModItems.IRON_KNIFE)continue;
                tests.add(new Trial(w,item,mode,pos.add(0,tests.size()*5,0)));
            }
        }
        long start=w.getGameTime()+10;
        h.onEachTick(()->tests.forEach(test->test.tick((int)(w.getGameTime()-start))));
        h.runAtTickTime(115,()->{
            try{
                tests.forEach(Trial::report);
                tests.forEach(Trial::verify);
                for(var t:tests)if(t.mode==Mode.NORMAL){
                    var control=tests.stream().filter(s->s.mode==Mode.DIRECT&&s.item==t.item).findFirst().orElseThrow();
                    if(control.victim.getHealth()!=t.victim.getHealth())throw new AssertionError("Direct damage mismatch "+t.item);
                }
            }finally{tests.forEach(t->t.attacker.discard());}
            h.succeed();
        });
    }
}
