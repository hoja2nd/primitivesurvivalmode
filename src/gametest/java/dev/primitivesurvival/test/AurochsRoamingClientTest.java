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
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Native random stroll goals and real physics; no player threat, simulated yaw, or teleport recovery. */
public final class AurochsRoamingClientTest implements FabricClientGameTest {
    private record Sample(Vec3 pos,float yaw){}
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static double stationaryTurn(List<Sample> samples){
        double max=0;
        for(int end=1;end<samples.size();end++){
            double turn=0,radius=0;
            for(int start=end-1;start>=Math.max(0,end-80);start--){
                turn+=Mth.wrapDegrees(samples.get(start+1).yaw-samples.get(start).yaw);
                radius=Math.max(radius,samples.get(start).pos.distanceToSqr(samples.get(end).pos));
                if(radius<1)max=Math.max(max,Math.abs(turn));
            }
        }return max;
    }
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        boolean audit=Boolean.getBoolean("primitive.roamingAudit");
        var csv=new StringBuilder("case,tick,x,y,z,yaw,bodyYaw,nodeIndex,nodeX,nodeY,nodeZ,wantedX,wantedY,wantedZ,navDone,collision,state\n");
        var animals=new ArrayList<WildAnimal>();var samples=new ArrayList<List<Sample>>();
        var clientSamples=new ArrayList<List<Sample>>();var ids=new ArrayList<UUID>();TestWorldSave save=null;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Aurochs natural roaming regression");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.PEACEFUL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{
                p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(24,310,18);
                p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");
                for(int k=0;k<6;k++){
                    int ox=k%3*32,oz=k/3*32;
                    p.level().setChunkForced(ox>>4,oz>>4,true);
                    for(int x=-14;x<=14;x++)for(int z=-14;z<=14;z++){
                        p.level().setBlock(new BlockPos(ox+x,300,oz+z),Blocks.GRASS_BLOCK.defaultBlockState(),2);
                        for(int y=301;y<=306;y++)p.level().setBlock(new BlockPos(ox+x,y,oz+z),Blocks.AIR.defaultBlockState(),2);
                        if(k>=2&&k<=3&&z<0)p.level().setBlock(new BlockPos(ox+x,301,oz+z),Blocks.STONE.defaultBlockState(),2);
                        if(k>=4&&Math.abs(x)==4&&z>=-3&&z<=3)for(int y=301;y<=304;y++)p.level().setBlock(new BlockPos(ox+x,y,oz+z),Blocks.OAK_LOG.defaultBlockState(),2);
                    }
                    var m=Wildlife.TYPES.get("aurochs").create(p.level(),EntitySpawnReason.COMMAND);
                    m.setPos(ox+.5,k==2?302:301,oz+(k==2?-2.5:2.5));m.setYRot(k*73);m.setYHeadRot(k*73);m.setPersistenceRequired();m.getRandom().setSeed(100+k);p.level().addFreshEntity(m);
                    AnimalBrain.attach(m);animals.add(m);ids.add(m.getUUID());samples.add(new ArrayList<>());clientSamples.add(new ArrayList<>());
                }
            });world.getConnection().waitForChunksRender();c.waitTicks(25);
            for(int tick=0;tick<1200;tick++){
                int t=tick;server.accept(p->{
                    for(int k=0;k<animals.size();k++){
                        var m=animals.get(k);var path=m.getNavigation().getPath();
                        if(t%120==0&&m.getNavigation().isDone())((AnimalBrainAccess)(Object)m).primitive$goals().getAvailableGoals().stream().map(w->w.getGoal()).filter(g->g instanceof RandomStrollGoal).forEach(g->((RandomStrollGoal)g).trigger());
                        var node=path==null||path.isDone()?null:path.getNextNode();
                        samples.get(k).add(new Sample(m.position(),m.getYRot()));
                        csv.append(String.format(Locale.ROOT,"%d,%d,%.5f,%.5f,%.5f,%.3f,%.3f,%d,%d,%d,%d,%.5f,%.5f,%.5f,%s,%s,%s%n",k,t,m.getX(),m.getY(),m.getZ(),m.getYRot(),m.yBodyRot,path==null?-1:path.getNextNodeIndex(),node==null?0:node.x,node==null?0:node.y,node==null?0:node.z,m.getMoveControl().getWantedX(),m.getMoveControl().getWantedY(),m.getMoveControl().getWantedZ(),m.getNavigation().isDone(),m.horizontalCollision,AnimalBrain.get(m).state()));
                        check(AnimalBrain.get(m).state()==AnimalBrain.State.ROAM&&m.getTarget()==null,"Only ordinary autonomous roaming is measured");
                    }
                });c.waitTicks(1);
                c.runOnClient(mc->{for(int k=0;k<animals.size();k++){var m=mc.level.getEntity(animals.get(k).getId());if(m instanceof LivingEntity living)clientSamples.get(k).add(new Sample(m.position(),living.yBodyRot));}});
                if(t%200==199)try{Files.writeString(Path.of("aurochs-roaming.csv"),csv);}catch(java.io.IOException e){throw new RuntimeException(e);}
            }
            for(int k=0;k<animals.size();k++){
                double turn=stationaryTurn(samples.get(k)),distance=0;var list=samples.get(k);
                for(int i=1;i<list.size();i++)distance+=list.get(i).pos.distanceTo(list.get(i-1).pos);
                double clientTurn=stationaryTurn(clientSamples.get(k));
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_ROAM_AUDIT case={} maxStationaryTurn={} maxClientBodyTurn={} totalDistance={} audit={}",k,turn,clientTurn,distance,audit);
                if(!audit)check(turn<300&&clientTurn<360&&distance>8,"Natural roaming must move without a stationary full turn: case="+k+" turn="+turn+" client="+clientTurn+" distance="+distance);
            }
            c.takeScreenshot("native-autonomous-roaming");
            save=world.getWorldSave();
        }finally{try{Files.writeString(Path.of("aurochs-roaming.csv"),csv);}catch(java.io.IOException e){throw new RuntimeException(e);}}
        if(!audit)try(var world=save.open()){
            c.waitTicks(20);var reopened=new ArrayList<WildAnimal>();var after=new ArrayList<List<Sample>>();
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();for(var id:ids){var m=(WildAnimal)p.level().getEntity(id);check(m!=null&&AnimalBrain.get(m).state()==AnimalBrain.State.ROAM,"Same saved aurochs UUID and ROAM state restore");reopened.add(m);after.add(new ArrayList<>());((AnimalBrainAccess)(Object)m).primitive$goals().getAvailableGoals().stream().map(g->g.getGoal()).filter(g->g instanceof RandomStrollGoal).forEach(g->((RandomStrollGoal)g).trigger());}});
            for(int t=0;t<200;t++){world.getServer().runOnServer(s->{for(int k=0;k<reopened.size();k++){var m=reopened.get(k);after.get(k).add(new Sample(m.position(),m.getYRot()));check(m.getTarget()==null&&AnimalBrain.get(m).state()==AnimalBrain.State.ROAM,"Saved animal keeps ordinary roaming");}});c.waitTicks(1);}
            for(var list:after)check(stationaryTurn(list)<300,"Reopened native stroll never completes a stationary rotation");
            c.takeScreenshot("autonomous-roaming-after-disk-reopen");
            PrimitiveSurvival.LOGGER.info("PRIMITIVE_ROAM_REOPEN_OK sameUUIDs=6 nativeRoamTicks=200");
        }
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_ROAM_CLIENT_OK audit={}",audit);
    }
}
