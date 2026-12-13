package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.entities.*;
import dev.primitivesurvival.mounts.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Natural territorial detection, actual counterattack physics and ridden bucking over terraced ground. */
public final class AnimalMountFixClientTest implements FabricClientGameTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    @Override public void runTest(ClientGameTestContext c){
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Animal combat and mount slope fixes");ui.setSeed("42");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.NORMAL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=action->world.getServer().runOnServer(s->action.accept(world.getConnection().getServerPlayer()));
            var wolf=new AtomicReference<PathfinderMob>();var prey=new AtomicReference<PathfinderMob>();var aurochs=new AtomicReference<WildAnimal>();double[] speed={0};
            server.accept(p->{p.setGameMode(GameType.SPECTATOR);p.teleportTo(10,307,8);
                for(int x=-28;x<=28;x++)for(int z=-28;z<=28;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);
                var food=EntityTypes.COW.create(p.level(),EntitySpawnReason.COMMAND);food.setPos(.5,301,-12.5);food.setNoAi(true);p.level().addFreshEntity(food);prey.set(food);
                var hunter=EntityTypes.WOLF.create(p.level(),EntitySpawnReason.COMMAND);hunter.setPos(.5,301,.5);speed[0]=hunter.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue();hunter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);p.level().addFreshEntity(hunter);wolf.set(hunter);
                var territory=Wildlife.TYPES.get("aurochs").create(p.level(),EntitySpawnReason.COMMAND);territory.setPos(.5,301,24.5);territory.setNoAi(true);territory.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);p.level().addFreshEntity(territory);aurochs.set(territory);
            });c.waitTicks(25);
            server.accept(p->{check(AnimalBrain.get(wolf.get()).state()==AnimalBrain.State.HUNT&&wolf.get().getTarget()==prey.get(),"Wolf naturally starts hunting the cow");aurochs.get().setNoAi(false);});c.waitTicks(25);
            server.accept(p->{check(AnimalBrain.get(aurochs.get()).state()==AnimalBrain.State.WARN&&AnimalBrain.get(wolf.get()).state()==AnimalBrain.State.HUNT,"Warning alone leaves the hunt intact");aurochs.get().setPos(.5,301,12.5);});c.waitTicks(25);
            server.accept(p->{check(aurochs.get().getTarget()==wolf.get()&&wolf.get().getTarget()==aurochs.get()&&AnimalBrain.get(wolf.get()).state()==AnimalBrain.State.ATTACK,"Territory detection immediately replaces the hunt with a mutual fight");
                check(wolf.get().getLastHurtByMob()==null&&wolf.get().getHealth()==wolf.get().getMaxHealth()&&aurochs.get().getHealth()==aurochs.get().getMaxHealth()&&prey.get().getHealth()==prey.get().getMaxHealth(),"Mutual attack starts before either animal lands a hit");wolf.get().getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed[0]);
            });c.getInput().lookAt(new BlockPos(0,302,6));c.takeScreenshot("predator-switches-before-first-hit");c.waitTicks(70);
            server.accept(p->{check(wolf.get().distanceToSqr(aurochs.get())<25&&aurochs.get().getHealth()<aurochs.get().getMaxHealth(),"Predator actually approaches and damages the stationary territorial attacker");check(prey.get().getHealth()==prey.get().getMaxHealth(),"Interrupted prey remains unharmed");wolf.get().discard();prey.get().discard();aurochs.get().discard();});c.takeScreenshot("predator-real-counterattack");
            for(boolean uphill:new boolean[]{true,false}){
                var mount=new AtomicReference<AbstractHorse>();double[] range={uphill?301:307,uphill?301:307};
                server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.teleportTo(.5,310,.5);
                    for(int x=-28;x<=28;x++)for(int z=-28;z<=28;z++){
                        int rise=Math.min(6,Math.max(Math.abs(x),Math.abs(z))/4),top=uphill?300+rise:306-rise;
                        for(int y=300;y<=307;y++)p.level().setBlock(new BlockPos(x,y,z),(y<=top?Blocks.STONE:Blocks.AIR).defaultBlockState(),2);
                    }
                    var horse=EntityTypes.HORSE.create(p.level(),EntitySpawnReason.COMMAND);horse.setPos(.5,range[0],.5);horse.getRandom().setSeed(uphill?263:264);p.level().addFreshEntity(horse);mount.set(horse);
                    check(Mounts.state(horse).capture(new ItemStack(Mounts.BOLA))&&p.startRiding(horse),"Captured wild horse accepts actual server rider on the slope");Mounts.state(horse).begin(p);
                });
                for(int tick=0;tick<160;tick++){c.waitTicks(1);server.accept(p->{var horse=mount.get();range[0]=Math.min(range[0],horse.getY());range[1]=Math.max(range[1],horse.getY());check(p.getVehicle()==horse&&Mounts.state(horse).riding()&&!horse.isTamed()&&horse.getControllingPassenger()==null,"Bucking retains the uncontrolled real rider on sloped ground");});}
                server.accept(p->{check(uphill?range[1]>=302:range[0]<=306,"Actual bucking crosses a full block "+(uphill?"uphill":"downhill")+" y="+Arrays.toString(range));check(Mounts.state(mount.get()).elapsed()>=160,"Only actual continuous riding advances taming");});
                c.takeScreenshot(uphill?"bola-bucking-uphill":"bola-bucking-downhill");
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_BUCKING_SLOPE uphill={} minY={} maxY={}",uphill,range[0],range[1]);
                server.accept(p->{p.stopRiding();mount.get().discard();});
            }
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_ANIMAL_MOUNT_FIX_CLIENT_OK naturalHunt=true warningPreserved=true counterattackBeforeHit=true actualPredatorDamage=true actualRiddenUphill=true actualRiddenDownhill=true");
    }
}
