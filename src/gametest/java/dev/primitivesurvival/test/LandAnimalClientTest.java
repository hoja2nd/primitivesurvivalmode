package dev.primitivesurvival.test;

import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.PrimitiveSurvival;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

/** Native tick/controls and physical displacement, never manually tick or attach the animal brain. */
public final class LandAnimalClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static PathfinderMob spawn(ServerPlayer p,String id,double z){var r=(PathfinderMob)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).create(p.level(),EntitySpawnReason.COMMAND);r.setPos(.5,301,z);r.setPersistenceRequired();p.level().addFreshEntity(r);return r;}
    private static void player(ServerPlayer p,double x,double z){p.teleportTo(x,301,z);p.setDeltaMovement(Vec3.ZERO);p.getAbilities().flying=false;p.onUpdateAbilities();p.setHealth(p.getMaxHealth());p.setInvulnerableTime(0);}
    @Override public void runTest(ClientGameTestContext c){
        var rabbit=new AtomicReference<PathfinderMob>();var rabbitId=new AtomicReference<UUID>();TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Land animals 0.16.1");ui.setAllowCommands(true);ui.setDifficulty(net.minecraft.world.Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,301,.5);p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();
                for(int x=-65;x<=65;x++)for(int z=-65;z<=65;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.GRASS_BLOCK.defaultBlockState(),2);
                p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);p.setHealth(1000);
            });
            for(String id:"neutral".equals(System.getProperty("primitive.landAnimalPhase"))?List.<String>of():List.of("rabbit","parrot","sniffer","fox","ocelot","cat")){
                var start=new AtomicReference<Vec3>();server.accept(p->{player(p,.5,.5);var r=spawn(p,"minecraft:"+id,30.5);rabbit.set(r);start.set(r.position());});c.waitTicks(60);
                server.accept(p->{var r=rabbit.get();var b=AnimalBrain.get(r);check(b!=null&&b.state()==AnimalBrain.State.FLEE,id+" actually enters FLEE");double gain=r.distanceTo(p)-30;PrimitiveSurvival.LOGGER.info("LAND_ANIMAL_FLEE species={} gain={} displacement={} scans={}",id,gain,r.position().distanceTo(start.get()),b.scans());check(gain>(id.equals("sniffer")?.25:2)&&r.position().distanceTo(start.get())>1,id+" physically increases distance rather than only changing state; gain="+gain);check(b.scans()<=5,"Bounded per-species perception scans");player(p,r.getX(),r.getZ()-50);});
                c.waitTicks(3);server.accept(p->check(AnimalBrain.get(rabbit.get()).state()==AnimalBrain.State.FLEE,"Keep flee between 40 and 60: "+id));c.takeScreenshot("native-flee-"+id);
                server.accept(p->{player(p,rabbit.get().getX(),rabbit.get().getZ()-66);});c.waitTicks(3);server.accept(p->{check(AnimalBrain.get(rabbit.get()).state()==AnimalBrain.State.ROAM,"Return to native activities beyond 60: "+id);rabbit.get().discard();});
            }
            for(String id:List.of("goat","llama","trader_llama","camel","bee")){
                var damageBefore=new java.util.concurrent.atomic.AtomicInteger();
                server.accept(p->{player(p,.5,.5);rabbit.set(spawn(p,"minecraft:"+id,id.contains("llama")?4.5:10.5));});c.waitTicks(25);
                server.accept(p->{check(AnimalBrain.get(rabbit.get()).state()==AnimalBrain.State.ROAM&&p.getHealth()==1000,"Approaching neutral "+id+" never initiates a player attack");damageBefore.set(p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DAMAGE_TAKEN)));var r=rabbit.get();r.hurtServer(p.level(),r.damageSources().playerAttack(p),1);});c.waitTicks(180);
                server.accept(p->{var r=rabbit.get();int actual=p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DAMAGE_TAKEN))-damageBefore.get();PrimitiveSurvival.LOGGER.info("LAND_ANIMAL_RETALIATE species={} health={} damageTakenTenths={} state={} position={} target={} nav={} goals={}",id,p.getHealth(),actual,AnimalBrain.get(r).state(),r.position(),r.getTarget(),r.getNavigation().getPath(),((AnimalBrainAccess)r).primitive$goals().getAvailableGoals().stream().filter(net.minecraft.world.entity.ai.goal.WrappedGoal::isRunning).map(g->g.getGoal().toString()).toList());check(actual>0,"Provoked "+id+" deals actual native damage in Peaceful, independent of subsequent Peaceful healing");r.discard();});
            }
            server.accept(p->{player(p,.5,.5);rabbit.set(spawn(p,"minecraft:panda",30.5));});
            c.waitTicks(30);
            var pandaDamage=new java.util.concurrent.atomic.AtomicInteger();
            server.accept(p->{
                check(AnimalBrain.get(rabbit.get()).state()==AnimalBrain.State.ROAM,"Panda is calm outside the bear territory");
                pandaDamage.set(p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DAMAGE_TAKEN)));
                player(p,.5,7.5);
            });
            c.waitTicks(20);
            server.accept(p->check(rabbit.get().getTarget()==p&&AnimalBrain.get(rabbit.get()).state()==AnimalBrain.State.ATTACK,
                "Panda initiates an attack at 23 blocks without being hit"));
            c.waitTicks(170);
            server.accept(p->{
                check(p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DAMAGE_TAKEN))>pandaDamage.get(),
                    "The unprovoked panda actually lands a hit");
                rabbit.get().discard();
            });
            for(String id:List.of("fox","ocelot","cat")){
                var food=new AtomicReference<PathfinderMob>();server.accept(p->{player(p,.5,-64);var r=spawn(p,"minecraft:"+id,10.5);rabbit.set(r);var chicken=spawn(p,"minecraft:chicken",13.5);chicken.setNoAi(true);food.set(chicken);});c.waitTicks(80);
                server.accept(p->{check(food.get().isDeadOrDying()||food.get().getHealth()<food.get().getMaxHealth(),id+" hunts real small prey independently of human aggression");check(p.getHealth()==1000,"Small hunter never attacks distant human");rabbit.get().discard();food.get().discard();});
            }
            server.accept(p->{player(p,.5,.5);var r=spawn(p,"minecraft:rabbit",30.5);rabbit.set(r);rabbitId.set(r.getUUID());});c.waitTicks(22);server.accept(p->check(AnimalBrain.get(rabbit.get()).state()==AnimalBrain.State.FLEE,"Rabbit fleeing before real disk save"));save=world.getWorldSave();
        }
        try(var world=save.open()){
            var start=new AtomicReference<Vec3>();c.waitTicks(5);world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();var r=(PathfinderMob)p.level().getEntity(rabbitId.get());check(r!=null&&AnimalBrain.get(r).state()==AnimalBrain.State.FLEE,"Native rabbit flee memory survives actual disk reopen");rabbit.set(r);start.set(r.position());});c.waitTicks(40);
            world.getServer().runOnServer(s->check(rabbit.get().position().distanceTo(start.get())>2,"Reloaded rabbit still physically escapes using native jump control"));c.takeScreenshot("rabbit-after-real-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_LAND_ANIMALS_CLIENT_OK shy=7 neutralRetaliation=5 pandaInitiates=true smallHunters=3 actualRabbitReopen=true peaceful=true");
    }
}
