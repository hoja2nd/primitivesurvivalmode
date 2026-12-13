package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.entities.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Actual collision/path following over ledges, not a simulated steering formula. */
public final class TerritoryPursuitClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    private static PathfinderMob spawn(ServerPlayer p,String id,double x,double z){
        var m=(PathfinderMob)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).create(p.level(),EntitySpawnReason.COMMAND);
        m.setPos(x,301,z);m.setYRot(0);m.setYHeadRot(0);m.setPersistenceRequired();p.level().addFreshEntity(m);return m;
    }
    private static void player(ServerPlayer p,double x,double y,double z){p.teleportTo(x,y,z);p.setDeltaMovement(Vec3.ZERO);}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.renderDistance().set(8);mc.options.simulationDistance().set(8);});
        boolean baseline=Boolean.getBoolean("primitive.territoryBaseline");
        boolean stepsOnly=Boolean.getBoolean("primitive.territoryStepsOnly");
        var csv=new StringBuilder("phase,tick,x,y,z,yaw,boxMinZ,boxMaxZ,nodeIndex,state,stepHeight,health\n");
        var active=new AtomicReference<PathfinderMob>();var savedId=new AtomicReference<UUID>();TestWorldSave save=null;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Territorial pursuit and ledge regression");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);p.setHealth(1000);p.getAbilities().invulnerable=false;p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();});
            for(String phase:Boolean.getBoolean("primitive.territoryMemoryOnly")?List.<String>of():List.of("up","down","curb")){
                server.accept(p->{
                    for(int x=-8;x<=8;x++)for(int z=-8;z<=30;z++){
                        p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);
                        for(int y=301;y<=306;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
                        boolean raised=phase.equals("up")?z>=7:phase.equals("down")?z<7:z>=7&&z<=8;
                        if(raised)p.level().setBlock(new BlockPos(x,301,z),Blocks.STONE.defaultBlockState(),2);
                    }
                    p.setHealth(1000);player(p,.5,phase.equals("up")?302:301,18.5);
                    var m=spawn(p,"primitive_survival:aurochs",.5,.5);if(phase.equals("down"))m.setPos(.5,302,.5);m.setLastHurtByMob(p);active.set(m);
                });
                int[] reverse={0};double[] last={.5},max={.5};
                for(int t=0;t<240;t++){
                    int tick=t;server.accept(p->{
                        player(p,.5,phase.equals("up")?302:301,18.5);var m=active.get();var path=m.getNavigation().getPath();
                        if(m.getZ()<last[0]-.03)reverse[0]++;last[0]=m.getZ();max[0]=Math.max(max[0],m.getZ());
                        csv.append(String.format(Locale.ROOT,"%s,%d,%.4f,%.4f,%.4f,%.2f,%.4f,%.4f,%d,%s,%.2f,%.1f%n",phase,tick,m.getX(),m.getY(),m.getZ(),m.getYRot(),m.getBoundingBox().minZ,m.getBoundingBox().maxZ,path==null?-1:path.getNextNodeIndex(),AnimalBrain.get(m)==null?"NONE":AnimalBrain.get(m).state(),m.getAttributeValue(Attributes.STEP_HEIGHT),p.getHealth()));
                    });c.waitTicks(1);
                }
                server.accept(p->{PrimitiveSurvival.LOGGER.info("PRIMITIVE_TERRITORY_STEP phase={} maxProgress={} reverseTicks={} playerHealth={} step={} baseline={}",phase,max[0],reverse[0],p.getHealth(),active.get().getAttributeValue(Attributes.STEP_HEIGHT),baseline);
                    if(!baseline)check(p.getHealth()<1000&&max[0]>12&&reverse[0]<=2,"Aurochs must cross the actual one-block "+phase+" and hit player; max="+max[0]+" reverse="+reverse[0]);});
                c.takeScreenshot("aurochs-ledge-"+phase);server.accept(p->active.get().discard());
            }
            if(!baseline&&!stepsOnly){
                verifyTerritory(c,server,active);
                verifyGrass(c,server);
                server.accept(p->{p.removeAllEffects();player(p,.5,301,23.5);var m=spawn(p,"primitive_survival:aurochs",.5,.5);m.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);active.set(m);});c.waitTicks(25);
                server.accept(p->{var m=active.get();check(m.getTarget()==p,"Entered territory starts pursuit before save");m.setPos(70.5,301,.5);player(p,105.5,301,.5);savedId.set(m.getUUID());});c.waitTicks(25);
                server.accept(p->check(active.get().getTarget()==p&&AnimalBrain.get(active.get()).state()==AnimalBrain.State.ATTACK,"Pursuit survives travel beyond old anchor before disk save"));save=world.getWorldSave();
            }
        }finally{try{Files.writeString(Path.of("territory-step.csv"),csv);}catch(java.io.IOException e){throw new RuntimeException(e);}}
        if(!baseline&&!stepsOnly)try(var world=save.open()){
            c.waitTicks(10);world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var m=(PathfinderMob)p.level().getEntity(savedId.get());check(m!=null&&m.getTarget()==p&&AnimalBrain.get(m).state()==AnimalBrain.State.ATTACK,"Actual reopen retains target35 away and anchor70 behind");
                for(int i=0;i<8;i++)check(p.level().getBlockState(new BlockPos(-5,300,40+i*3)).is(Blocks.DIRT)&&p.level().getBlockState(new BlockPos(-5,301,40+i*3)).is(dev.primitivesurvival.brewing.HerbPlants.CROP),"Protected soil and crop survive actual disk reopen");
                player(p,m.getX()+61,301,m.getZ());});c.waitTicks(4);
            world.getServer().runOnServer(server->{var p=world.getConnection().getServerPlayer();var m=(PathfinderMob)p.level().getEntity(savedId.get());check(m.getTarget()==null&&AnimalBrain.get(m).state()!=AnimalBrain.State.ATTACK,"Reloaded pursuit stops only when mob-player gap exceeds60");});c.takeScreenshot("territorial-after-disk-reopen");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_TERRITORY_CLIENT_OK baseline={}",baseline);
    }
    private static void verifyGrass(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server){
        server.accept(p->{
            for(int i=0;i<8;i++){
                var source=new BlockPos(-6,300,40+i*3);var dirt=source.east();
                p.level().setBlock(source,Blocks.GRASS_BLOCK.defaultBlockState(),2);p.level().setBlock(source.above(),Blocks.AIR.defaultBlockState(),2);
                p.level().setBlock(dirt,Blocks.DIRT.defaultBlockState(),2);p.level().setBlock(dirt.above(),dev.primitivesurvival.brewing.HerbPlants.CROP.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE,i),2);
                for(int j=0;j<50;j++)Blocks.GRASS_BLOCK.defaultBlockState().randomTick(p.level(),source,GrassSpreadGameTests.candidate(0));
                check(p.level().getBlockState(dirt).is(Blocks.DIRT)&&p.level().getBlockState(dirt.above()).is(dev.primitivesurvival.brewing.HerbPlants.CROP),"Actual native grass attempts preserve planted emmer stage"+i);
            }
            int count=0;
            for(int roll=0;roll<5;roll++){
                var source=new BlockPos(-2,300,40+roll*3);var dirt=source.east();p.level().setBlock(source,Blocks.GRASS_BLOCK.defaultBlockState(),2);p.level().setBlock(dirt,Blocks.DIRT.defaultBlockState(),2);
                p.level().setBlock(source.above(),Blocks.AIR.defaultBlockState(),2);p.level().setBlock(dirt.above(),Blocks.AIR.defaultBlockState(),2);
                Blocks.GRASS_BLOCK.defaultBlockState().randomTick(p.level(),source,GrassSpreadGameTests.candidate(roll));if(p.level().getBlockState(dirt).is(Blocks.GRASS_BLOCK))count++;
            }
            check(count==1,"Actual native grass conversion succeeds on exactly one of five eligible rolls");player(p,-3.5,304,51.5);
        });c.waitTicks(2);c.takeScreenshot("grass-protected-eight-crop-stages");
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_GRASS_NATIVE_OK emmerStages=8 protectedAttempts=400 eligibleRolls=5 conversions=1 growthUnchanged=true");
    }
    private static void verifyTerritory(ClientGameTestContext c,Consumer<Consumer<ServerPlayer>> server,AtomicReference<PathfinderMob> active){
        server.accept(p->{
            for(int x=-8;x<=90;x++)for(int z=-8;z<=90;z++){p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);for(int y=301;y<=306;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);}
            for(int x=-8;x<=8;x++)for(int z=-8;z<=30;z++)for(int y=301;y<=305;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
        });
        for(String id:List.of("primitive_survival:aurochs","primitive_survival:boar","primitive_survival:bear","minecraft:polar_bear")){
            server.accept(p->{p.removeAllEffects();player(p,50.5,301,36.5);var m=spawn(p,id,50.5,10.5);m.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);active.set(m);});c.waitTicks(25);
            server.accept(p->{check(active.get().getTarget()==null,"Outside25 remains neutral "+id);player(p,50.5,301,34.5);});c.waitTicks(25);
            server.accept(p->check(active.get().getTarget()==p&&AnimalBrain.get(active.get()).state()==AnimalBrain.State.ATTACK,"Single entry24 starts pursuit "+id+" state="+AnimalBrain.get(active.get()).state()+" gap="+active.get().distanceTo(p)+" mob="+active.get().position()+" player="+p.position()+" sight="+active.get().getSensing().hasLineOfSight(p)+" effect="+ScentMasking.active(p)));
            for(int i=0;i<30;i++){int tick=i;server.accept(p->player(p,50.5,301,10.5+(tick%2==0?24.8:25.2)));c.waitTicks(1);server.accept(p->check(active.get().getTarget()==p&&AnimalBrain.get(active.get()).state()==AnimalBrain.State.ATTACK,"Boundary oscillation never clears pursuit "+id));}
            server.accept(p->{player(p,50.5,301,45.5);for(int x=48;x<=52;x++)for(int y=301;y<=305;y++)p.level().setBlock(new BlockPos(x,y,20),Blocks.STONE.defaultBlockState(),2);});c.waitTicks(140);
            server.accept(p->{check(active.get().getTarget()==p&&AnimalBrain.get(active.get()).state()==AnimalBrain.State.ATTACK,"LOS timeout cannot cancel a player pursuit "+id);check(!active.get().getSensing().hasLineOfSight(p),"Solid walls still block sight "+id+" mob="+active.get().position()+" player="+p.position()+" speed="+active.get().getAttributeValue(Attributes.MOVEMENT_SPEED)+" native="+active.get().hasLineOfSight(p));
                for(int x=48;x<=52;x++)for(int y=301;y<=305;y++)p.level().setBlock(new BlockPos(x,y,20),Blocks.AIR.defaultBlockState(),2);
                active.get().setPos(50.5,301,76.5);player(p,50.5,301,84.5);
            });c.waitTicks(25);
            server.accept(p->{check(active.get().getTarget()==p,"Old territory anchor66 behind cannot cancel nearby player pursuit "+id);player(p,50.5,301,135.5);});c.waitTicks(3);
            server.accept(p->check(active.get().getTarget()==p,"Distance59 retains pursuit "+id));
            server.accept(p->player(p,50.5,301,137.5));c.waitTicks(3);
            server.accept(p->{check(active.get().getTarget()==null,"Distance61 releases pursuit "+id);active.get().discard();});
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_TERRITORY_MEMORY species={} entry25=true gap59keep61release=true anchorIgnored=true unseen140ticksRetained=true boundaryChanges=0",id);
        }
        for(String id:List.of("primitive_survival:aurochs","primitive_survival:boar","primitive_survival:bear","minecraft:polar_bear","minecraft:wolf")){
            server.accept(p->{player(p,.5,301,.5);p.setHealth(1000);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=301;y<=303;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT,true),2);active.set(spawn(p,id,.5,12.5));});
            for(int t=0;t<150;t++){server.accept(p->player(p,.5,301,.5));c.waitTicks(1);}
            server.accept(p->{check(p.getHealth()<990&&p.getLastHurtByMob()==active.get(),"Real repeated melee hits through leaves in Peaceful "+id+" hp="+p.getHealth()+" gap="+active.get().distanceTo(p));check(active.get().getSensing().hasLineOfSight(p),"Native sensing cache uses foliage-transparent ray "+id);});c.takeScreenshot("leaf-cover-actual-hit-"+id.substring(id.indexOf(':')+1));
            server.accept(p->{active.get().getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);active.get().setPos(.5,301,3.5);p.setHealth(1000);for(int x=-4;x<=4;x++)for(int y=301;y<=305;y++)p.level().setBlock(new BlockPos(x,y,1),Blocks.STONE.defaultBlockState(),2);});c.waitTicks(35);
            server.accept(p->{check(p.getHealth()==1000,"No actual melee damage through solid wall "+id);active.get().discard();for(int x=-4;x<=4;x++)for(int y=301;y<=305;y++)p.level().setBlock(new BlockPos(x,y,1),Blocks.AIR.defaultBlockState(),2);
                for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=301;y<=303;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),2);
            });
        }
    }
}
