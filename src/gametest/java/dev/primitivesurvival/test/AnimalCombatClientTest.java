package dev.primitivesurvival.test;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.entities.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;

/** Test actual player health loss, not merely the controller's ATTACK label. */
public final class AnimalCombatClientTest implements FabricClientGameTest {
    private static final List<String> SPECIES=List.of("primitive_survival:bear","minecraft:wolf","primitive_survival:boar","primitive_survival:aurochs");
    private static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    private static void difficulty(ServerPlayer p,Difficulty d){p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"difficulty "+d.name().toLowerCase(Locale.ROOT));check(p.level().getDifficulty()==d,"Actual difficulty changed only in isolated fixture");}
    private static void reset(ServerPlayer p,double x,double z){p.setGameMode(GameType.SURVIVAL);p.getAbilities().mayfly=false;p.getAbilities().flying=false;p.getAbilities().invulnerable=false;p.onUpdateAbilities();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setHealth(100);p.setInvulnerableTime(0);p.damageCooldownTime=0;p.setDeltaMovement(Vec3.ZERO);p.setAbsorptionAmount(0);p.teleportTo(x,301,z);}
    private static PathfinderMob spawn(ServerPlayer p,String id,double x,double z){var mob=(PathfinderMob)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).create(p.level(),EntitySpawnReason.COMMAND);mob.setPos(x,301,z);mob.setPersistenceRequired();p.level().addFreshEntity(mob);return mob;}
    private static void aim(ClientGameTestContext c,Vec3 at){float[] angles=new float[2];c.runOnClient(mc->{var d=at.subtract(mc.player.getEyePosition());angles[0]=(float)Math.toDegrees(Math.atan2(-d.x,d.z));angles[1]=(float)-Math.toDegrees(Math.atan2(d.y,Math.sqrt(d.x*d.x+d.z*d.z)));});c.getInput().lookAt(angles[0],angles[1]);c.waitTicks(4);}
    @Override public void runTest(ClientGameTestContext c){
        TestWorldSave save;var active=new AtomicReference<PathfinderMob>();var savedId=new AtomicReference<UUID>();var balancedIds=new LinkedHashMap<String,UUID>();
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Actual animal attacks 0.12.1");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            save=world.getWorldSave();Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);reset(p,.5,.5);for(int x=-35;x<=35;x++)for(int z=-20;z<=45;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});c.waitTicks(10);
            for(var d:Difficulty.values())for(String id:SPECIES){
                server.accept(p->{difficulty(p,d);reset(p,.5,.5);var mob=spawn(p,id,.5,3.5);mob.setNoAi(true);float base=(float)mob.getAttributeValue(Attributes.ATTACK_DAMAGE);float expected=d==Difficulty.EASY?Math.min(base/2+1,base):d==Difficulty.HARD?base*1.5F:base;
                    if(id.equals("minecraft:wolf"))check(mob.getMaxHealth()==20&&base==6,"Balanced native wolf has20 health and6 actual base damage");
                    if(id.equals("primitive_survival:boar"))check(mob.getMaxHealth()==32&&base==7,"Balanced boar has32 health and7 actual base damage");
                    check(mob.canAttack(p),"Native target accepts survival player in "+d+" for "+id);boolean hurt=mob.doHurtTarget(p.level(),p);check(hurt&&Math.abs(100-p.getHealth()-expected)<.001,"Real native damage/scaling "+id+" "+d+" expected="+expected+" actual="+(100-p.getHealth()));mob.discard();});
            }
            for(var d:List.of(Difficulty.PEACEFUL,Difficulty.NORMAL))for(String id:SPECIES){
                server.accept(p->{difficulty(p,d);reset(p,.5,.5);active.set(spawn(p,id,.5,12.5));});c.waitTicks(120);
                server.accept(p->{var mob=active.get();check(p.getHealth()<100&&p.getLastHurtByMob()==mob,"Autonomous chase lands real player hit "+id+" "+d+" health="+p.getHealth()+" state="+AnimalBrain.get(mob).state()+" target="+mob.getTarget()+" gap="+mob.distanceTo(p));check(mob.getZ()<10,"Native navigation physically closes twelve-block gap");});c.takeScreenshot("actual-player-hit-"+id.substring(id.indexOf(':')+1)+"-"+d.name().toLowerCase(Locale.ROOT));
                var firstHealth=new AtomicReference<Float>();server.accept(p->firstHealth.set(p.getHealth()));c.waitTicks(30);server.accept(p->{check(p.getHealth()<firstHealth.get(),"Native attack cooldown permits repeated real player damage");active.get().discard();});
            }
            server.accept(p->{difficulty(p,Difficulty.PEACEFUL);reset(p,.5,.5);var wolf=(Wolf)spawn(p,"minecraft:wolf",.5,3.5);wolf.setOwner(p);wolf.setTame(true,true);wolf.hurtServer(p.level(),wolf.damageSources().playerAttack(p),1);active.set(wolf);});c.waitTicks(45);server.accept(p->{check(p.getHealth()==100&&active.get().getTarget()==null,"Peaceful exception never allows owner retaliation");active.get().discard();});
            for(var mode:List.of(GameType.CREATIVE,GameType.SPECTATOR)){
                server.accept(p->{reset(p,.5,.5);p.setGameMode(mode);active.set(spawn(p,"minecraft:wolf",.5,3.5));});c.waitTicks(30);server.accept(p->{check(p.getHealth()==100&&active.get().getTarget()==null,"Creative/spectator still ignored");active.get().discard();});
            }
            server.accept(p->{reset(p,.5,.5);var a=(WildAnimal)spawn(p,"primitive_survival:aurochs",8,8);a.setNoAi(true);active.set(a);});
            for(int yaw:new int[]{0,90,180,270}){
                var head=new AtomicReference<Vec3>();var health=new AtomicReference<Float>();server.accept(p->{var a=active.get();a.setYRot(yaw);a.setYBodyRot(yaw);a.setYHeadRot(yaw);double angle=Math.toRadians(yaw),dx=-Math.sin(angle),dz=Math.cos(angle);reset(p,8+dx*4.75,8+dz*4.75);head.set(new Vec3(8+dx*2.65,302.6,8+dz*2.65));health.set(a.getHealth());});c.waitTicks(7);aim(c,head.get());
                c.runOnClient(mc->check(mc.hitResult instanceof EntityHitResult hit&&hit.getEntity().getId()==active.get().getId(),"Actual crosshair can target rendered head outside old center box at yaw="+yaw));c.getInput().holdMouse(1);c.waitTicks(2);c.getInput().releaseMouse(1);c.waitTicks(5);
                server.accept(p->check(active.get().getHealth()<health.get(),"Real mouse attack damages front of aurochs head at yaw="+yaw));c.takeScreenshot("aurochs-front-hit-"+yaw);
            }
            server.accept(p->{var a=active.get();a.setNoAi(false);a.setPos(.5,301,12.5);a.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);reset(p,.5,.5);a.hurtServer(p.level(),a.damageSources().playerAttack(p),1);savedId.set(a.getUUID());});c.waitTicks(25);server.accept(p->check(active.get().getTarget()==p,"Provoked aurochs targets real player before actual save"));
            server.accept(p->{for(String id:List.of("minecraft:wolf","primitive_survival:boar")){
                var a=spawn(p,id,24,24+balancedIds.size()*5);a.setNoAi(true);a.setPersistenceRequired();
                a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(id.equals("minecraft:wolf")?8:26);a.setHealth(a.getMaxHealth()/2);
                a.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(id.equals("minecraft:wolf")?4:5);balancedIds.put(id,a.getUUID());
            }});
        }
        try(var world=save.open()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));server.accept(p->{check(p.level().getDifficulty()==Difficulty.PEACEFUL,"Saved difficulty remains Peaceful");reset(p,.5,.5);var a=(PathfinderMob)p.level().getEntity(savedId.get());check(a!=null,"Same aurochs UUID survives actual reopen");active.set(a);a.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.25);});c.waitTicks(120);
            server.accept(p->{check(p.getHealth()<100&&p.getLastHurtByMob()==active.get(),"Reloaded aurochs actually reaches and damages player in Peaceful");});c.takeScreenshot("peaceful-aurochs-retaliation-after-real-reopen");
            server.accept(p->{for(var entry:balancedIds.entrySet()){
                var a=(PathfinderMob)p.level().getEntity(entry.getValue());boolean wolf=entry.getKey().equals("minecraft:wolf");
                check(a!=null&&a.getMaxHealth()==(wolf?20:32)&&a.getHealth()==(wolf?10:16)&&a.getAttributeValue(Attributes.ATTACK_DAMAGE)==(wolf?6:7),"Same saved UUID migrates old health/damage and preserves half-health for "+entry.getKey());
            }});
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_ANIMAL_COMBAT_CLIENT_OK damageCases=16 autonomousPlayerAttackCases=8 repeatedHits=true ownersCreativeSpectatorSafe=true actualHeadClicks=4 actualPeacefulReopen=true balancedWolfBoar=true oldHealthRatiosPreserved=true");
    }
}
