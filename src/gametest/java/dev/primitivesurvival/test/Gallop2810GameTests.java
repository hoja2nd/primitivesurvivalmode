package dev.primitivesurvival.test;
import dev.primitivesurvival.mounts.*;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.storage.*;
import net.minecraft.util.ProblemReporter;
public final class Gallop2810GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static ServerPlayer player(GameTestHelper h){var p=(ServerPlayer)h.makeMockServerPlayer(GameType.SURVIVAL);new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(),false));return p;}
    @GameTest public void allHorseTypesContinuouslySprintThroughRepeatedRearsWithoutAnyPath(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,100,2));Gallop2810Cases.terrain(h.getLevel(),at,0);
        for(var type:List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
            var n=Gallop2810Cases.horse(p,type,Vec3.atBottomCenterOf(at.above()));double travelled=0;int slow=0,rearMoved=0;var last=n.position();
            for(int tick=0;tick<185;tick++){n.tick();n.positionRider(p);double step=n.position().subtract(last).horizontalDistance();travelled+=step;if(tick>8&&step<.15)slow++;if(n.isStanding()&&step>.15)rearMoved++;check(h,n.getNavigation().getPath()==null&&n.getMoveControl().getSpeedModifier()==MountRules.get().buck()&&n.isSprinting()&&!n.isImmobile(),"Every tick retains forward sprint intent without a path, including rearing");last=n.position();}
            check(h,travelled>70&&slow==0&&rearMoved>=20,"Actual native physics keep galloping through initial and later rears: type="+type+" distance="+travelled+" slow="+slow+" rearMoved="+rearMoved);p.stopRiding();Mounts.state(n).tick();check(h,!Mounts.state(n).riding()&&!n.isSprinting()&&Math.abs(n.getAttribute(Attributes.MOVEMENT_SPEED).getValue()-.225*(type==EntityTypes.HORSE?MountRules.get().horse():type==EntityTypes.DONKEY?MountRules.get().donkey():MountRules.get().mule()))<1e-9,"Dismount removes temporary sprint and leaves normal configured movement attributes");n.discard();
        }h.succeed();
    }
    @GameTest public void nativePhysicsCrossStepsLeavesAndTurnFromAnUnreachableWall(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,90,2));
        for(int kind=1;kind<=3;kind++){Gallop2810Cases.terrain(h.getLevel(),at,kind);var n=Gallop2810Cases.horse(p,EntityTypes.HORSE,Vec3.atBottomCenterOf(at.above()));double travel=0;var last=n.position();int moving=0;
            for(int t=0;t<115;t++){n.tick();n.positionRider(p);double step=n.position().subtract(last).horizontalDistance();travel+=step;if(step>.1)moving++;check(h,!n.noPhysics&&n.getNavigation().getPath()==null&&n.isSprinting(),"No collision bypass or route wait while driving terrain");last=n.position();}
            check(h,travel>30&&moving>75,"Native direct sprint crosses steps/leaves or turns around a tall wall: kind="+kind+" distance="+travel+" moving="+moving);if(kind==1)check(h,n.getY()>=at.getY()+4,"Horse actually climbs stepped ground");p.stopRiding();Mounts.state(n).tick();n.discard();
        }h.succeed();
    }
    @GameTest public void saveReloadContinuesSameRiddenHeadingAndTamedMountsRemainNormal(GameTestHelper h){
        var p=player(h);var at=h.absolutePos(new BlockPos(2,80,2));Gallop2810Cases.terrain(h.getLevel(),at,0);var n=Gallop2810Cases.horse(p,EntityTypes.HORSE,Vec3.atBottomCenterOf(at.above()));for(int i=0;i<35;i++){n.tick();n.positionRider(p);}var state=Mounts.state(n);int elapsed=state.elapsed(),required=state.required();var o=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,n.registryAccess());n.saveWithoutId(o);var data=o.buildResult();double heading=data.getDouble("PrimitiveRunHeading").orElseThrow();var copy=EntityTypes.HORSE.create(h.getLevel(),EntitySpawnReason.LOAD);copy.load(TagValueInput.create(ProblemReporter.DISCARDING,h.getLevel().registryAccess(),data));p.stopRiding();n.discard();h.getLevel().addFreshEntity(copy);check(h,p.startRiding(copy,true,true),"Authorized saved rider can restore the in-progress taming session");var before=copy.position();for(int i=0;i<20;i++){copy.tick();copy.positionRider(p);}check(h,copy.position().subtract(before).horizontalDistance()>7&&Mounts.state(copy).elapsed()==elapsed+20&&Mounts.state(copy).required()==required&&copy.isSprinting(),"Real native save resumes immediate movement and unchanged progress/deadline");var saved=TagValueOutput.createWithContext(ProblemReporter.DISCARDING,copy.registryAccess());copy.saveWithoutId(saved);check(h,Math.abs(saved.buildResult().getDouble("PrimitiveRunHeading").orElseThrow()-heading)<.2,"Reload retains forward direction with only gentle curvature");p.stopRiding();Mounts.state(copy).tick();copy.tameWithName(p);copy.clearStanding();copy.setEating(false);Mounts.state(copy).tick();check(h,!Mounts.state(copy).busy()&&!copy.isSprinting(),"Tamed mounts receive no forced autopilot or sprint");copy.discard();h.succeed();
    }
}
