package dev.primitivesurvival.test;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.entities.AnimalBrain;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Record real native path following, physics and rotations instead of simulating a steering formula. */
public final class PursuitClientTest implements FabricClientGameTest {
    private record Sample(Vec3 position,float yaw) {}
    private static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    private static double stationaryTurn(List<Sample> samples){
        double max=0;
        for(int end=1;end<samples.size();end++)for(int start=Math.max(0,end-80);start<end;start++){
            double turn=0,radius=0;
            for(int i=start+1;i<=end;i++){turn+=Mth.wrapDegrees(samples.get(i).yaw-samples.get(i-1).yaw);radius=Math.max(radius,samples.get(i).position.distanceToSqr(samples.get(start).position));}
            if(radius<1.0)max=Math.max(max,Math.abs(turn));
        }return max;
    }
    private static void player(ServerPlayer p,double x,double z){p.teleportTo(x,301,z);p.setDeltaMovement(Vec3.ZERO);p.setHealth(1000);}
    @Override public void runTest(ClientGameTestContext c){
        c.runOnClient(mc->{mc.options.renderDistance().set(5);mc.options.simulationDistance().set(5);});
        var csv=new StringBuilder("species,phase,tick,x,z,yaw,bodyYaw,targetGap,navDone,nodeIndex,wantedX,wantedZ,state,inReach\n");
        var clientCsv=new StringBuilder("species,phase,tick,x,z,yaw,bodyYaw,previousBodyYaw,renderBodyYaw\n");
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setWorldType(ui.getNormalPresetList().getFirst());ui.setSeed("42");ui.setName("Pursuit rotation reproduction");ui.setAllowCommands(true);ui.setDifficulty(Difficulty.NORMAL);}).create()){
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.SURVIVAL);p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);player(p,.5,16.5);for(int x=-25;x<=35;x++)for(int z=-20;z<=35;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);});c.waitTicks(5);
            for(String id:List.of("minecraft:wolf","primitive_survival:bear","primitive_survival:boar","primitive_survival:aurochs"))for(String phase:List.of("straight","fractional","moving","obstacle","steps")){
                var active=new AtomicReference<PathfinderMob>();var samples=new ArrayList<Sample>();var clientSamples=new ArrayList<Sample>();int[] hits={0},steering={0},reachTicks={0},stableSteering={0};
                server.accept(p->{
                    p.setGameMode(GameType.SURVIVAL);p.getAbilities().mayfly=false;p.getAbilities().flying=false;p.getAbilities().invulnerable=false;p.onUpdateAbilities();
                    player(p,phase.equals("fractional")?.05:.5,phase.equals("fractional")?3.95:16.5);
                    for(int x=-2;x<=2;x++)for(int z=6;z<=8;z++)for(int y=301;y<=304;y++)p.level().setBlock(new BlockPos(x,y,z),phase.equals("obstacle")?Blocks.OAK_LOG.defaultBlockState():Blocks.AIR.defaultBlockState(),2);
                    for(int x=-10;x<=10;x++)for(int z=9;z<=25;z++)p.level().setBlock(new BlockPos(x,301,z),phase.equals("steps")?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState(),2);
                    if(phase.equals("steps"))p.teleportTo(.05,302,16.95);
                    var mob=(PathfinderMob)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).create(p.level(),EntitySpawnReason.COMMAND);
                    mob.setPos(phase.equals("fractional")?2.15:.5,301,phase.equals("fractional")?2.95:.5);mob.setYRot(179);mob.setPersistenceRequired();p.level().addFreshEntity(mob);mob.setLastHurtByMob(p);active.set(mob);
                });
                int duration=phase.equals("straight")||phase.equals("fractional")?180:120;
                for(int tick=0;tick<duration;tick++){
                    int t=tick;
                    server.accept(p->{
                        if(p.getHealth()<1000&&p.getLastHurtByMob()==active.get())hits[0]++;
                        if(phase.equals("moving"))player(p,Math.sin(t*.045)*8,14+Math.cos(t*.045)*2);
                        else if(phase.equals("steps")){p.teleportTo(.05,302,16.95);p.setDeltaMovement(Vec3.ZERO);p.setHealth(1000);}
                        else player(p,phase.equals("fractional")?.05:.5,phase.equals("fractional")?3.95:16.5);
                        var m=active.get();var path=m.getNavigation().getPath();
                        boolean reachable=m.isWithinMeleeAttackRange(p)&&m.getSensing().hasLineOfSight(p);
                        if(reachable){reachTicks[0]++;if(!m.getNavigation().isDone()){steering[0]++;if(reachTicks[0]>3)stableSteering[0]++;}}else reachTicks[0]=0;
                        csv.append(String.format(Locale.ROOT,"%s,%s,%d,%.5f,%.5f,%.3f,%.3f,%.4f,%s,%d,%.4f,%.4f,%s,%s%n",id,phase,t,m.getX(),m.getZ(),m.getYRot(),m.yBodyRot,m.distanceTo(p),m.getNavigation().isDone(),path==null?-1:path.getNextNodeIndex(),m.getMoveControl().getWantedX(),m.getMoveControl().getWantedZ(),AnimalBrain.get(m)==null?"NONE":AnimalBrain.get(m).state(),m.isWithinMeleeAttackRange(p)&&m.getSensing().hasLineOfSight(p)));
                        samples.add(new Sample(m.position(),m.getYRot()));
                    });c.waitTicks(1);
                    c.runOnClient(mc->{var e=mc.level.getEntity(active.get().getId());if(e instanceof LivingEntity m){clientSamples.add(new Sample(m.position(),m.yBodyRot));clientCsv.append(String.format(Locale.ROOT,"%s,%s,%d,%.5f,%.5f,%.3f,%.3f,%.3f,%.3f%n",id,phase,t,m.getX(),m.getZ(),m.getYRot(),m.yBodyRot,m.yBodyRotO,m.getPreciseBodyRotation(.5F)));}});
                }
                double maxStationaryTurn=stationaryTurn(samples),maxClientTurn=stationaryTurn(clientSamples);
                PrimitiveSurvival.LOGGER.info("PRIMITIVE_PURSUIT_AUDIT species={} phase={} maxStationaryTurn={} maxClientBodyTurn={} steeringInReach={} stableReachSteering={} actualHitTicks={}",id,phase,maxStationaryTurn,maxClientTurn,steering[0],stableSteering[0],hits[0]);
                if(!Boolean.getBoolean("primitive.pursuitAudit")){
                    check(maxStationaryTurn<300&&maxClientTurn<300,"No near-stationary full rotation for "+id+" "+phase);
                    check(stableSteering[0]==0,"No continued steering through a reachable target "+id+" "+phase);
                    if(phase.equals("straight")||phase.equals("fractional"))check(hits[0]>=2,"Native repeated damage is preserved "+id+" "+phase);
                }
                var view=new AtomicReference<Vec3>();server.accept(p->{var m=active.get();m.setNoAi(true);view.set(m.position().add(0,m.getBbHeight()*.65,0));p.setGameMode(GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();p.teleportTo(m.getX()+6,m.getY()+4,m.getZ()+8);});c.waitTicks(4);c.getInput().lookAt(BlockPos.containing(view.get()));c.waitTicks(2);
                c.takeScreenshot("pursuit-"+id.substring(id.indexOf(':')+1)+"-"+phase);
                server.accept(p->active.get().discard());
            }
        }finally{try{Files.writeString(Path.of("pursuit-audit.csv"),csv);Files.writeString(Path.of("pursuit-client-audit.csv"),clientCsv);}catch(java.io.IOException e){throw new RuntimeException(e);}}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_PURSUIT_CLIENT_OK cases=20 actualServerObservations={} auditOnly={}",csv.chars().filter(ch->ch=='\n').count()-1,Boolean.getBoolean("primitive.pursuitAudit"));
    }
}
