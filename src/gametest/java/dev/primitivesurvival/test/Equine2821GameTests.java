package dev.primitivesurvival.test;
import dev.primitivesurvival.entities.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.pathfinder.*;
import net.minecraft.util.Mth;
public final class Equine2821GameTests {
    private static void check(GameTestHelper h,boolean v,String why){h.assertTrue(v,Component.literal(why));}
    private static AbstractHorse fleeing(GameTestHelper h,EntityType<?> type){var horse=(AbstractHorse)type.create(h.getLevel(),EntitySpawnReason.COMMAND);horse.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2,2,2)));var p=h.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);p.setPos(horse.position().add(0,0,8));horse.setLastHurtByMob(p);AnimalBrain.tick(horse);check(h,EquineFlee.active(horse),"A genuinely provoked wild equine enters FLEE");return horse;}
    @GameTest public void nativeFleeTurnsAndAcceleratesSmoothlyForAllThreeEquines(GameTestHelper h){
        for(var type:java.util.List.of(EntityTypes.HORSE,EntityTypes.DONKEY,EntityTypes.MULE)){
            var horse=fleeing(h,type);horse.setYRot(0);horse.setSpeed(0);
            for(int i=0;i<40;i++){float oldYaw=horse.getYRot(),speed=horse.getSpeed();horse.getMoveControl().setWantedPosition(horse.getX(),horse.getY(),horse.getZ()-10,2.4);horse.getMoveControl().tick();check(h,Math.abs(Mth.wrapDegrees(horse.getYRot()-oldYaw))<=6.001&&(type==EntityTypes.HORSE||horse.getSpeed()<=speed+.0251)&&horse.getSpeed()<=EquineFlee.pace(horse)+.0001,"Native flee control retains smooth turning, uses deer pace for horses and preserves donkey/mule acceleration");}
            horse.setEating(true);check(h,!horse.isEating(),"Flee cannot start grazing");horse.setTamed(true);horse.setEating(true);check(h,horse.isEating(),"A calm tamed horse retains normal grazing");
        }h.succeed();
    }
    @GameTest public void passedWaypointsAdvanceInsteadOfTurningTheHorseBackIntoACircle(GameTestHelper h){
        var horse=fleeing(h,EntityTypes.HORSE);var base=horse.blockPosition();var path=new Path(java.util.List.of(new Node(base.getX(),base.getY(),base.getZ()),new Node(base.getX()+1,base.getY(),base.getZ()),new Node(base.getX()+2,base.getY(),base.getZ())),base.east(2),true);horse.getNavigation().moveTo(path,1.1);var first=path.getEntityPosAtNode(horse,0);horse.setPos(first.add(.7,0,.1));EquineFlee.tick(horse);check(h,path.getNextNodeIndex()>0,"Already reached/passed nodes cannot pull the horse backward");h.succeed();
    }
}
