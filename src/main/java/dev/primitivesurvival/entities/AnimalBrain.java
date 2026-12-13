package dev.primitivesurvival.entities;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.*;
import net.minecraft.world.phys.Vec3;

/** One controller on each participating mob, no global entity table or unloaded-chunk searches. */
public final class AnimalBrain {
    public enum State { ROAM,FLEE,WARN,ATTACK,HUNT,RETURN }
    private final PathfinderMob mob;
    private AnimalAIConfig.Profile profile;
    private State state=State.ROAM;
    private LivingEntity focus;
    private UUID savedFocus;
    private Vec3 anchor;
    private long restUntil,nextScan,nextPath,nextWarning;
    private int unseen,lastHurtStamp=Integer.MIN_VALUE,scans;
    private final Movement movement=new Movement();
    private MeleeAttackGoal melee;
    private dev.primitivesurvival.tribes.CampTerritories.Guard campTerritory;
    private AnimalBrain(PathfinderMob mob,AnimalAIConfig.Profile profile){this.mob=mob;this.profile=profile;install();nextScan=mob.level().getGameTime()+Math.floorMod(mob.getId(),profile.scanTicks());}
    public static String id(Entity entity){return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();}
    public static AnimalBrain get(Mob mob){return ((AnimalBrainAccess)mob).primitive$brain();}
    public static AnimalBrain attach(PathfinderMob mob){
        var access=(AnimalBrainAccess)mob;var existing=access.primitive$brain();if(existing!=null)return existing;
        var p=AnimalAIConfig.get(id(mob));if(p==null||mob.level().isClientSide())return null;
        var brain=new AnimalBrain(mob,p);access.primitive$brain(brain);return brain;
    }
    public static void tick(PathfinderMob mob){var brain=attach(mob);if(brain!=null)brain.update();}
    public State state(){return state;}
    public LivingEntity focus(){return focus;}
    public long restUntil(){return restUntil;}
    public int scans(){return scans;}
    public AnimalAIConfig.Profile profile(){return profile;}
    public static boolean attacksInPeaceful(PathfinderMob mob){var p=AnimalAIConfig.get(id(mob));return p!=null&&p.attacksInPeaceful()&&(p.has("territorial")||p.has("predator"));}
    public static boolean permitsPlayerAttack(PathfinderMob mob,LivingEntity target){
        var p=AnimalAIConfig.get(id(mob));if(p==null||!p.players().equals("retaliate"))return true;
        var b=get(mob);return b!=null&&b.state==State.ATTACK&&b.focus==target||mob instanceof NeutralMob n&&n.getPersistentAngerTarget()!=null&&n.getPersistentAngerTarget().getUUID().equals(target.getUUID());
    }
    private void install(){
        var access=(AnimalBrainAccess)mob;
        // Keep float, breeding, food temptation, parent following, owner defence and ordinary roaming.
        access.primitive$goals().removeAllGoals(g->profile.has("prey")&&g instanceof AvoidEntityGoal<?>||g instanceof MeleeAttackGoal);
        access.primitive$targets().removeAllGoals(g->g instanceof NearestAttackableTargetGoal<?>||g instanceof HurtByTargetGoal);
        access.primitive$goals().addGoal(profile.has("prey")?0:1,movement);installMelee();
    }
    private void installMelee(){
        var goals=((AnimalBrainAccess)mob).primitive$goals();if(melee!=null)goals.removeGoal(melee);
        // Retain the native llama's ranged spit goal and its native projectile/one-hit rules.
        if(mob instanceof net.minecraft.world.entity.animal.equine.Llama)return;
        melee=new MeleeAttackGoal(mob,profile.chaseSpeed(),true){
            private boolean holdingReach;
            private Vec3 turnOrigin;
            private float lastTurnYaw,turnBearing,stationaryTurn;
            private long nextRecovery;
            @Override public boolean canUse(){return attacking()&&super.canUse();}
            @Override public boolean canContinueToUse(){return attacking()&&super.canContinueToUse();}
            @Override public void tick(){
                var target=mob.getTarget();
                boolean inReach=target==focus&&valid(target)&&mob.isWithinMeleeAttackRange(target)&&mob.getSensing().hasLineOfSight(target);
                // The long, rotating aurochs hitbox makes outer-edge reach an unstable stopping point.
                // Approach inside it; a small release margin avoids chattering as the head turns.
                boolean aurochs=mob.getType()==Wildlife.TYPES.get("aurochs");
                boolean holdPosition=inReach&&(!aurochs||mob.getBoundingBox().inflate(holdingReach?.45:.25,0,holdingReach?.45:.25).intersects(target.getBoundingBox()));
                // Resume immediately when prey moves away, even during the native repath cooldown.
                if(holdingReach&&!holdPosition&&target==focus&&valid(target))mob.getNavigation().moveTo(target,0,profile.chaseSpeed());
                super.tick(); // Retain native attack timing, line of sight, damage and head tracking.
                holdingReach=holdPosition;
                if(holdPosition){
                    // A path to the target's block center can steer around/through an already reachable body.
                    mob.getNavigation().stop();mob.getMoveControl().setWait();mob.setZza(0);mob.setXxa(0);
                    turnOrigin=null;
                }else if(target==focus&&valid(target)){
                    // A wide mob's last path node may finish before its muzzle is stably close.
                    // Use only short native collision-checked steering within existing melee reach.
                    if(aurochs&&inReach&&mob.getNavigation().isDone())mob.getMoveControl().setWantedPosition(target.getX(),target.getY(),target.getZ(),profile.chaseSpeed());
                    recoverCircling(target);
                }
            }
            private void recoverCircling(LivingEntity target){
                var at=mob.position();
                float bearing=(float)(Math.atan2(target.getZ()-at.z,target.getX()-at.x)*180/Math.PI)-90;
                // Real progress or a target moving around us permits ordinary turns and obstacle detours.
                if(turnOrigin==null||at.distanceToSqr(turnOrigin)>1||Math.abs(at.y-turnOrigin.y)>.5||Math.abs(Mth.wrapDegrees(bearing-turnBearing))>45){
                    turnOrigin=at;turnBearing=bearing;stationaryTurn=0;
                }else stationaryTurn+=Mth.wrapDegrees(mob.getYRot()-lastTurnYaw);
                lastTurnYaw=mob.getYRot();
                long now=mob.level().getGameTime();
                if(Math.abs(stationaryTurn)>210&&now>=nextRecovery){
                    // Discard an overshot/stale waypoint before it can lead a complete stationary circle.
                    mob.getNavigation().stop();mob.getMoveControl().setWait();
                    mob.getNavigation().moveTo(target,1,profile.chaseSpeed());nextRecovery=now+20;
                    turnOrigin=null;
                }
            }
            @Override public void stop(){holdingReach=false;turnOrigin=null;super.stop();}
            @Override protected void checkAndPerformAttack(LivingEntity target){if(target==focus&&valid(target)&&attacking())super.checkAndPerformAttack(target);}
        };goals.addGoal(2,melee);
        var step=mob.getAttribute(Attributes.STEP_HEIGHT);if(step!=null&&profile.stepHeight()>0)step.setBaseValue(profile.stepHeight());
        var range=mob.getAttribute(Attributes.FOLLOW_RANGE);if(range!=null)range.setBaseValue(Math.max(range.getBaseValue(),profile.safe()));
    }
    private void advanceDescendingAurochsNode(){
        if(mob.getType()!=Wildlife.TYPES.get("aurochs")||!mob.onGround())return;
        var path=mob.getNavigation().getPath();
        if(path==null||path.isDone())return;
        int i=path.getNextNodeIndex();var node=path.getNode(i);
        double drop=mob.getY()-node.y;
        if(drop<.5||drop>1.5)return;
        var at=path.getEntityPosAtNode(mob,i);
        double dx=mob.getX()-at.x,dz=mob.getZ()-at.z,tolerance=Math.max(.75,mob.getBbWidth());
        if(i+1==path.getNodeCount()){
            // A stroll can end directly over a lower ledge while the long body still rests above it.
            double arrival=Math.max(.75,mob.getBbWidth()*.5);
            if(dx*dx+dz*dz<=arrival*arrival){path.advance();mob.getMoveControl().setWait();mob.setZza(0);mob.setXxa(0);}
            return;
        }
        // A one-node dip can lead back onto the same upper shelf; that node is also
        // horizontally passed without requiring the whole long body to descend first.
        var following=path.getNode(i+1);if(following.y>mob.getY()+.01)return;
        var next=path.getEntityPosAtNode(mob,i+1);
        // Its long rear can still rest on the upper block after the origin passes
        // a lower waypoint. Native vertical tolerance would steer back to it.
        if(dx*dx+dz*dz<=tolerance*tolerance&&dx*(next.x-at.x)+dz*(next.z-at.z)>=0)path.advance();
    }
    public static boolean friendly(PathfinderMob mob,LivingEntity other){
        if(dev.primitivesurvival.tribes.CampLivestock.friendly(mob,other))return true;
        if(mob==other||mob.isAlliedTo(other))return true;
        if(mob instanceof OwnableEntity own&&own.getOwnerReference()!=null){
            var owner=own.getOwnerReference().getUUID();
            if(owner.equals(other.getUUID()))return true;
            if(other instanceof OwnableEntity pet&&pet.getOwnerReference()!=null&&owner.equals(pet.getOwnerReference().getUUID()))return true;
        }
        return mob.isVehicle()&&mob.getPassengers().contains(other);
    }
    private boolean valid(LivingEntity other){return other!=null&&other.isAlive()&&!other.isRemoved()&&other.level()==mob.level()&&!friendly(mob,other)&&(campTerritory==null||campTerritory.clear(other.position()))
        &&!(other instanceof Player p&&(p.isSpectator()||p.hasInfiniteMaterials()));}
    private boolean controlled(){return mob.isVehicle()||dev.primitivesurvival.mounts.Mounts.busy(mob)||mob instanceof TamableAnimal pet&&pet.isOrderedToSit()||mob instanceof net.minecraft.world.entity.animal.bee.Bee bee&&bee.hasStung();}
    private boolean attacking(){return (state==State.ATTACK||state==State.HUNT)&&valid(focus)&&!controlled();}
    /** Brain-driven species must not overwrite ecology navigation with a simultaneous native WALK_TARGET. */
    public boolean controlsNativeBrain(){return !controlled()&&(state!=State.ROAM||campTerritory!=null&&campTerritory.leaving())&&(mob instanceof net.minecraft.world.entity.animal.camel.Camel||mob instanceof net.minecraft.world.entity.animal.goat.Goat||mob instanceof net.minecraft.world.entity.animal.sniffer.Sniffer);}
    public static boolean runNativeBrain(Mob mob){var b=get(mob);return b==null||!b.controlsNativeBrain();}
    private double perception(double base,LivingEntity target){return base*ScentMasking.multiplier(target,profile.has("prey"));}
    private LivingEntity visibleMount(LivingEntity target){return mob.getType()==Wildlife.TYPES.get("aurochs")&&target instanceof Player&&target.getVehicle() instanceof net.minecraft.world.entity.animal.equine.AbstractHorse horse?horse:null;}
    private double perceptionDistanceSquared(LivingEntity target){var mount=visibleMount(target);return mount==null?mob.distanceToSqr(target):Math.min(mob.distanceToSqr(target),mob.distanceToSqr(mount));}
    private boolean seesIntruder(LivingEntity target){var mount=visibleMount(target);return mob.getSensing().hasLineOfSight(target)||mount!=null&&mob.getSensing().hasLineOfSight(mount);}
    private boolean perceived(LivingEntity target,double distance,double base){double r=perception(base,target);return distance<=r*r;}
    private boolean territorialPlayer(LivingEntity target){return target instanceof Player&&profile.has("territorial")&&profile.players().equals("territorial");}
    private boolean retainedPlayerPursuit(){return state==State.ATTACK&&focus instanceof Player&&profile.has("territorial")&&(profile.players().equals("territorial")||profile.players().equals("retaliate"));}
    public boolean retainsPlayerTarget(){return retainedPlayerPursuit()&&valid(focus)&&!controlled()&&mob.distanceToSqr(focus)<profile.safe()*profile.safe();}
    private double warningRelease(){return Math.min(profile.safe(),profile.warn()+Math.max(1,profile.warn()-profile.attack()));}
    private void transition(State next,LivingEntity target){
        if(next==State.FLEE&&CalmLivestock.applies(mob)){if(state==State.FLEE)transition(State.ROAM,null);return;}
        if(state!=next||focus!=target){
            mob.getNavigation().stop();mob.getMoveControl().setWait();mob.setZza(0);mob.setXxa(0);nextPath=0;unseen=0;if((next==State.ATTACK||next==State.HUNT)&&anchor==null)anchor=mob.position();
            if(next!=State.ROAM){
                if(mob instanceof net.minecraft.world.entity.animal.camel.Camel c)c.standUpInstantly();
                if(mob instanceof net.minecraft.world.entity.animal.fox.Fox f){((dev.primitivesurvival.mixin.FoxBehaviorAccessor)f).primitive$wakeUp();f.setSitting(false);f.setIsCrouching(false);}
                if(mob instanceof net.minecraft.world.entity.animal.panda.Panda p){p.sit(false);p.setOnBack(false);}
            }
        }
        state=next;focus=target;savedFocus=target==null?null:target.getUUID();
        if(controlsNativeBrain()){
            stopNativeBrain();
            mob.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.WALK_TARGET);
            mob.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.LOOK_TARGET);
            mob.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.PATH);
        }
        mob.setTarget(next==State.ATTACK||next==State.HUNT?target:null);
        if(next==State.ROAM||next==State.FLEE||next==State.WARN)anchor=null;
        if(mob instanceof WildAnimal wild)wild.behavior(next.name().toLowerCase(Locale.ROOT));
        confrontTerritorialTarget();
    }
    private void confrontTerritorialTarget(){
        if(state!=State.ATTACK||!profile.has("territorial")||!valid(focus)||controlled()||!(focus instanceof PathfinderMob opponent))return;
        var defender=attach(opponent);
        if(defender==null||!defender.profile.has("predator")||defender.controlled()||!defender.valid(mob)
            ||opponent.distanceToSqr(mob)>=defender.profile.safe()*defender.profile.safe()
            ||defender.state==State.ATTACK&&defender.focus==mob)return;
        // An announced territorial attack interrupts hunting before the first hit, even during hunt rest.
        // Start this fight here rather than retaining a distant hunt's old pursuit anchor.
        defender.anchor=opponent.position();
        defender.transition(State.ATTACK,mob);
    }
    private boolean territorialAttacker(LivingEntity other){
        if(!profile.has("predator")||!(other instanceof PathfinderMob attacker))return false;
        var brain=get(attacker);
        return brain!=null&&brain.profile.has("territorial")&&brain.state==State.ATTACK&&brain.focus==mob;
    }
    @SuppressWarnings({"rawtypes","unchecked"}) private void stopNativeBrain(){((net.minecraft.world.entity.ai.Brain)mob.getBrain()).stopAll((ServerLevel)mob.level(),mob);}
    private void abandon(){transition(anchor!=null&&mob.position().distanceToSqr(anchor)>16?State.RETURN:State.ROAM,null);}
    private void update(){
        var current=AnimalAIConfig.get(id(mob));
        if(current!=null&&current!=profile){profile=current;installMelee();}
        long now=mob.level().getGameTime();
        if(state==State.FLEE&&CalmLivestock.applies(mob))transition(State.ROAM,null);
        if(mob instanceof TamableAnimal pet&&pet.isTame()&&pet.getOwnerReference()!=null&&mob instanceof NeutralMob neutral&&neutral.getPersistentAngerTarget()!=null
            &&pet.getOwnerReference().getUUID().equals(neutral.getPersistentAngerTarget().getUUID())){
            neutral.setPersistentAngerTarget(null);neutral.setPersistentAngerEndTime(0);
        }
        if(controlled()){transition(State.ROAM,null);return;}
        if(profile.has("territorial")){
            if(campTerritory==null)campTerritory=new dev.primitivesurvival.tribes.CampTerritories.Guard(mob);
            if(campTerritory.update(profile,now)){transition(State.ROAM,null);if(controlsNativeBrain())stopNativeBrain();return;}
            if(focus!=null&&!campTerritory.clear(focus.position()))transition(State.ROAM,null);
        }else campTerritory=null;
        if(state==State.HUNT&&mob instanceof TamableAnimal pet&&pet.isTame()){transition(State.ROAM,null);}
        if(savedFocus!=null&&focus==null){var loaded=((ServerLevel)mob.level()).getEntity(savedFocus);if(loaded instanceof LivingEntity living){focus=living;confrontTerritorialTarget();}else abandon();}
        var hurt=mob.getLastHurtByMob();int stamp=mob.getLastHurtByMobTimestamp();
        if(stamp!=lastHurtStamp&&hurt!=null){lastHurtStamp=stamp;
            if(valid(hurt)&&mob.distanceToSqr(hurt)<profile.safe()*profile.safe())transition(profile.has("prey")&&!territorialAttacker(hurt)?State.FLEE:State.ATTACK,hurt);
        }
        // Native owner-defence goals remain usable, but can never make an owner a hostile target.
        var nativeTarget=mob.getTarget();
        if(valid(nativeTarget)&&focus==null&&!profile.has("prey"))transition(State.ATTACK,nativeTarget);
        if(nativeTarget!=null&&!valid(nativeTarget))mob.setTarget(null);
        if(focus!=null){
            // WARN already records an earlier entry, including in old saved worlds.
            if(state==State.WARN&&territorialPlayer(focus)&&valid(focus))transition(State.ATTACK,focus);
            if(state==State.HUNT&&!focus.isAlive())restUntil=now+profile.restTicks();
            if(!valid(focus)||mob.distanceToSqr(focus)>=profile.safe()*profile.safe()
                ||!retainedPlayerPursuit()&&anchor!=null&&(mob.position().distanceToSqr(anchor)>profile.safe()*profile.safe()||focus.position().distanceToSqr(anchor)>profile.safe()*profile.safe()))abandon();
            else {
                // LOS is checked only at the configured scan cadence, not once per entity per tick.
                if(now>=nextScan&&!retainedPlayerPursuit()){unseen=mob.getSensing().hasLineOfSight(focus)?0:unseen+profile.scanTicks();if(unseen>=profile.unseenTicks())abandon();}
                if(focus!=null&&state==State.WARN){double d=mob.distanceToSqr(focus);if(perceived(focus,d,profile.attack()))transition(State.ATTACK,focus);else if(!perceived(focus,d,warningRelease()))transition(State.ROAM,null);}
            }
        }
        if(state==State.RETURN&&anchor!=null&&mob.position().distanceToSqr(anchor)<=9){anchor=null;transition(State.ROAM,null);}
        if(now>=nextScan){nextScan=now+profile.scanTicks();scans++;
            if(state!=State.FLEE&&state!=State.ATTACK&&(state!=State.RETURN||profile.has("territorial")))search(now);
        }
        if(attacking())mob.setTarget(focus);
        // Random strolling, breeding and returning home use the same native path follower.
        advanceDescendingAurochsNode();
        if(mob instanceof WildAnimal wild)wild.behavior(state.name().toLowerCase(Locale.ROOT));
    }
    private boolean predatorThreat(LivingEntity other){var p=AnimalAIConfig.get(id(other));return p!=null&&p.has("predator")&&(p.prey().contains(id(mob))||p.players().equals("hostile"));}
    private void search(long now){
        double radius=profile.search();
        var nearby=new LinkedHashSet<>(mob.level().getEntitiesOfClass(LivingEntity.class,mob.getBoundingBox().inflate(radius)));
        if(mob.getType()==Wildlife.TYPES.get("aurochs"))for(var other:List.copyOf(nearby))if(other instanceof net.minecraft.world.entity.animal.equine.AbstractHorse)for(var passenger:other.getPassengers())if(passenger instanceof Player player)nearby.add(player);
        LivingEntity threat=null,prey=null;double threatDistance=Double.MAX_VALUE,preyDistance=Double.MAX_VALUE;
        for(var other:nearby){double d=perceptionDistanceSquared(other);if(!valid(other)||d>radius*radius||campTerritory!=null&&!campTerritory.clear(other.position()))continue;
            var otherAI=AnimalAIConfig.get(id(other));
            boolean intrudingPredator=profile.has("territorial")&&other.getType()!=mob.getType()&&otherAI!=null&&otherAI.has("predator")&&perceived(other,d,profile.warn());
            boolean human=other instanceof Player||other instanceof dev.primitivesurvival.tribes.TribeNpc||other instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
            boolean danger=profile.has("prey")&&(human||predatorThreat(other))&&perceived(other,d,profile.flee())
                ||intrudingPredator||human&&!(mob instanceof TamableAnimal pet&&pet.isTame())&&(profile.players().equals("hostile")&&perceived(other,d,profile.hunt())||profile.players().equals("territorial")&&perceived(other,d,profile.warn()));
            boolean food=profile.has("predator")&&profile.prey().contains(id(other))&&perceived(other,d,profile.hunt())
                &&!(other instanceof OwnableEntity pet&&pet.getOwnerReference()!=null)&&!(mob instanceof TamableAnimal pet&&pet.isTame());
            if((danger&&d<threatDistance||food&&d<preyDistance)&&seesIntruder(other)){
                if(danger){threat=other;threatDistance=d;}else if(food){prey=other;preyDistance=d;}
            }
        }
        if(threat!=null){
            boolean urgent=territorialPlayer(threat)||profile.players().equals("hostile")||perceived(threat,threatDistance,profile.attack());
            // Keep a valid warning focus instead of swinging between equally distant intruders.
            if(state==State.WARN&&valid(focus)&&!urgent&&perceived(focus,mob.distanceToSqr(focus),warningRelease()))return;
            transition(profile.has("prey")?State.FLEE:urgent?State.ATTACK:State.WARN,threat);return;
        }
        if(state==State.WARN){if(valid(focus)&&perceived(focus,mob.distanceToSqr(focus),warningRelease()))return;transition(State.ROAM,null);}
        if(state!=State.HUNT&&prey!=null&&now>=restUntil)transition(State.HUNT,prey);
    }
    public void save(ValueOutput out){
        out.putString("PrimitiveAIState",state.name());if(savedFocus!=null)out.putString("PrimitiveAITarget",savedFocus.toString());out.putLong("PrimitiveAIRest",restUntil);
        if(anchor!=null){out.putDouble("PrimitiveAIHomeX",anchor.x);out.putDouble("PrimitiveAIHomeY",anchor.y);out.putDouble("PrimitiveAIHomeZ",anchor.z);}
    }
    public void load(ValueInput in){
        try{state=State.valueOf(in.getStringOr("PrimitiveAIState","ROAM"));String uuid=in.getStringOr("PrimitiveAITarget","");savedFocus=uuid.isEmpty()?null:UUID.fromString(uuid);}catch(IllegalArgumentException e){state=State.ROAM;savedFocus=null;}
        restUntil=Math.max(0,in.getLongOr("PrimitiveAIRest",0));
        double x=in.getDoubleOr("PrimitiveAIHomeX",Double.NaN),y=in.getDoubleOr("PrimitiveAIHomeY",Double.NaN),z=in.getDoubleOr("PrimitiveAIHomeZ",Double.NaN);
        if(Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z))anchor=new Vec3(x,y,z);
        // Old custom wildlife used a permanent 32/40-block native home; the new pursuit anchor is transient.
        if(mob instanceof WildAnimal)mob.clearHome();
    }
    private double fleeSpeed(){return EquineFlee.navigationSpeed(mob,profile.fleeSpeed());}
    private final class Movement extends Goal {
        Movement(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public boolean canUse(){return !controlled()&&(campTerritory!=null&&campTerritory.leaving()||state==State.FLEE||state==State.WARN||state==State.RETURN);}
        @Override public boolean canContinueToUse(){return canUse();}
        @Override public void stop(){mob.getNavigation().stop();}
        @Override public void tick(){
            long now=mob.level().getGameTime();
            if(campTerritory!=null&&campTerritory.leaving()){campTerritory.move(now);return;}
            if(state==State.WARN&&focus!=null)mob.getLookControl().setLookAt(focus,30,30);
            if(state==State.FLEE){
                EquineFlee.tick(mob);
                // RabbitMoveControl zeros navigation speed on landing; native AvoidEntityGoal restores it each tick.
                if(mob instanceof net.minecraft.world.entity.animal.rabbit.Rabbit)mob.getNavigation().setSpeedModifier(profile.fleeSpeed());
                var path=mob.getNavigation().getPath();if(path!=null&&!path.isDone()){var at=path.getNextEntityPos(mob);mob.getLookControl().setLookAt(at.x,mob.getEyeY(),at.z,EquineFlee.active(mob)?10:30,30);}
            }
            if(state==State.WARN){mob.getNavigation().stop();mob.getMoveControl().setWait();mob.setZza(0);mob.setXxa(0);
                if (now >= nextWarning) {
                    nextWarning = now + 80;
                    if (mob instanceof WildAnimal wild && wild.species().equals("tiger")) wild.playTigerWarning();
                    else mob.playSound(id(mob).endsWith("bear") ? SoundEvents.POLAR_BEAR_WARNING
                        : WildAnimal.sound(id(mob).endsWith("boar") ? "pig" : "cow", "ambient"), 1, .65F);
                }
                return;
            }
            if(now<nextPath)return;nextPath=now+10;
            if(state==State.FLEE&&focus!=null){
                if(!mob.getNavigation().isDone())return;
                if(mob.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.FlyingPathNavigation){
                    var direction=mob.position().subtract(focus.position());
                    var away=net.minecraft.world.entity.ai.util.AirAndWaterRandomPos.getPos(mob,16,6,2,direction.x,direction.z,Math.PI/4);
                    if(away!=null)mob.getNavigation().moveTo(away.x,away.y,away.z,fleeSpeed());return;
                }
                // Try level ground first; a wide vertical random range often finds no stable point on plains.
                var direction=mob.position().add(mob.position().subtract(focus.position()));
                search:for(double angle:new double[]{Math.PI/4,Math.PI/2})for(int vertical:new int[]{0,4,7}){var away=DefaultRandomPos.getPosTowards(mob,16,vertical,direction,angle);if(away!=null&&mob.getNavigation().moveTo(away.x,away.y,away.z,fleeSpeed()))break search;}
            }
            else if(state==State.RETURN&&anchor!=null){
                if(mob.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.FlyingPathNavigation){
                    // Release aerial return to native hive/flower AI if its old anchor has no route.
                    if(mob.getNavigation().isDone()&&!mob.getNavigation().moveTo(anchor.x,anchor.y,anchor.z,1)){anchor=null;transition(State.ROAM,null);}
                }else mob.getNavigation().moveTo(anchor.x,anchor.y,anchor.z,1);
            }
        }
    }
}
