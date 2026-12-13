package dev.primitivesurvival.tribes;
import dev.primitivesurvival.entities.*;
import java.util.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** The animal's warning disk stays outside a camp's physical footprint, including corners. */
public final class CampTerritories {
    public static boolean overlaps(CampLedger.Camp camp,Vec3 at,double animalRadius){
        double r=camp.sites().radius()+4,dx=Math.max(0,Math.abs(at.x-camp.home().getX()-.5)-r),dz=Math.max(0,Math.abs(at.z-camp.home().getZ()-.5)-r);
        return dx*dx+dz*dz<animalRadius*animalRadius;
    }
    public static boolean clear(ServerLevel world,Vec3 at,double animalRadius){return CampLedger.get(world).territoriesNear(world,at,animalRadius).stream().noneMatch(c->overlaps(c,at,animalRadius));}
    public static boolean wild(PathfinderMob mob){return CampLivestock.owner(mob)==null&&!(mob instanceof OwnableEntity own&&own.getOwnerReference()!=null)&&!mob.isLeashed()&&!mob.isVehicle();}
    /** Per-controller derived cache. No new saved territory, world ticker or chunk tickets. */
    public static final class Guard {
        private final PathfinderMob mob;private List<CampLedger.Camp> camps=List.of();private long nextScan,nextPath;private double radius;private Vec3 exit;
        public Guard(PathfinderMob mob){this.mob=mob;}
        public boolean leaving(){return exit!=null;}
        public boolean clear(Vec3 at){return camps.stream().noneMatch(c->overlaps(c,at,radius));}
        public boolean update(AnimalAIConfig.Profile profile,long now){
            // Bees must retain native trips to a remembered nest/flower, even inside a camp.
            boolean foraging=mob instanceof net.minecraft.world.entity.animal.bee.Bee bee&&(bee.getHivePos()!=null||bee.hasSavedFlowerPos());
            if(!profile.has("territorial")||!wild(mob)||foraging){camps=List.of();exit=null;return false;}
            radius=profile.warn()+mob.getBbWidth()/2+2;
            if(now>=nextScan){nextScan=now+profile.scanTicks();camps=CampLedger.get((ServerLevel)mob.level()).territoriesNear((ServerLevel)mob.level(),mob.position(),radius+80);}
            if(clear(mob.position())){
                exit=null;var path=mob.getNavigation().getPath();if(path!=null&&!path.isDone()&&!clear(path.getNextEntityPos(mob))){mob.getNavigation().stop();mob.getMoveControl().setWait();mob.setZza(0);mob.setXxa(0);}return false;
            }
            var candidates=new ArrayList<Vec3>();
            for(var camp:camps)if(overlaps(camp,mob.position(),radius)){double reach=camp.sites().radius()+4+radius+4,cx=camp.home().getX()+.5,cz=camp.home().getZ()+.5;candidates.add(new Vec3(cx-reach,mob.getY(),mob.getZ()));candidates.add(new Vec3(cx+reach,mob.getY(),mob.getZ()));candidates.add(new Vec3(mob.getX(),mob.getY(),cz-reach));candidates.add(new Vec3(mob.getX(),mob.getY(),cz+reach));}
            exit=candidates.stream().filter(this::clear).min(Comparator.comparingDouble(mob::distanceToSqr)).orElseGet(()->mob.position().add(96,0,96));return true;
        }
        public void move(long now){
            if(exit==null||now<nextPath)return;nextPath=now+10;
            if(mob.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.FlyingPathNavigation){
                if(!mob.getNavigation().isDone())return;
                var direction=exit.subtract(mob.position());
                var toward=net.minecraft.world.entity.ai.util.AirAndWaterRandomPos.getPos(mob,16,6,0,direction.x,direction.z,Math.PI/3);
                if(toward!=null&&toward.distanceToSqr(exit)<mob.position().distanceToSqr(exit))mob.getNavigation().moveTo(toward.x,toward.y,toward.z,1.1);
                return;
            }
            for(int vertical:new int[]{0,4,7}){var toward=DefaultRandomPos.getPosTowards(mob,16,vertical,exit,Math.PI/3);if(toward!=null&&toward.distanceToSqr(exit)<mob.position().distanceToSqr(exit)&&mob.getNavigation().moveTo(toward.x,toward.y,toward.z,1.1))return;}
        }
    }
}
