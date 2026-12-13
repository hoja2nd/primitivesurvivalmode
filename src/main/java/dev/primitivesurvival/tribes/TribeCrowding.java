package dev.primitivesurvival.tribes;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A brief, pair-specific release of native pushing after genuinely stalled forward travel. */
public final class TribeCrowding {
    public static final int WAIT_TICKS=40, PASS_TICKS=120;
    private final TribeNpc npc;
    private int blocker=-1,stalled;
    private long until;
    private Vec3 anchor,heading;
    public TribeCrowding(TribeNpc npc){this.npc=npc;}
    private static boolean compatible(TribeNpc a,TribeNpc b){
        return a!=b&&a.isAlive()&&b.isAlive()&&a.level()==b.level()&&!a.isPassenger()&&!b.isPassenger()&&!a.isVehicle()&&!b.isVehicle()&&a.campId().equals(b.campId())&&a.getTarget()!=b&&b.getTarget()!=a;
    }
    public static boolean passing(TribeNpc a,Entity other){
        if(!(other instanceof TribeNpc b)||!a.isAlive()||!b.isAlive()||a.level()!=b.level())return false;
        if(a.crowdPassWith()!=b.getId()&&b.crowdPassWith()!=a.getId())return false;
        return a.level().isClientSide()||compatible(a,b);
    }
    private Vec3 intent(){
        if(!npc.isAlive()||npc.isNoAi()||npc.isPassenger()||npc.isVehicle()||npc.trading()||!npc.activeCampAi()||npc.getMoveControl().getSpeedModifier()<=0||npc.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)<=0)return null;
        var path=npc.getNavigation().getPath();Vec3 goal;
        if(path!=null&&!path.isDone())goal=path.getNextEntityPos(npc);
        else if(npc.getMoveControl().hasWanted())goal=new Vec3(npc.getMoveControl().getWantedX(),npc.getMoveControl().getWantedY(),npc.getMoveControl().getWantedZ());
        else return null;
        var delta=goal.subtract(npc.position()).multiply(1,0,1);return delta.lengthSqr()>.04?delta.normalize():null;
    }
    private boolean ahead(TribeNpc other,Vec3 direction){
        var offset=other.position().subtract(npc.position());
        return compatible(npc,other)&&Math.abs(offset.y)<.6&&offset.dot(direction)>.02&&npc.getBoundingBox().expandTowards(direction.scale(.35)).inflate(.05,0,.05).intersects(other.getBoundingBox());
    }
    private void clearWait(){blocker=-1;stalled=0;anchor=heading=null;}
    public void reset(){npc.crowdPassWith(-1);until=0;clearWait();}
    public void tick(){
        if(!(npc.level() instanceof ServerLevel world))return;
        var direction=intent();long now=world.getGameTime();
        if(npc.crowdPassWith()>=0){
            var other=world.getEntity(npc.crowdPassWith());
            if(direction==null||now>=until||!(other instanceof TribeNpc mate)||!compatible(npc,mate)||!npc.getBoundingBox().inflate(.25,.1,.25).intersects(mate.getBoundingBox()))reset();
            return;
        }
        if(direction==null||!world.noCollision(npc,npc.getBoundingBox().move(direction.scale(.15)))){clearWait();return;}
        TribeNpc other=blocker>=0&&world.getEntity(blocker) instanceof TribeNpc found&&ahead(found,direction)?found:null;
        if(other==null){
            clearWait();other=world.getEntitiesOfClass(TribeNpc.class,npc.getBoundingBox().inflate(.4,.1,.4),n->ahead(n,direction)).stream().min(java.util.Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
            if(other==null)return;blocker=other.getId();anchor=npc.position();heading=direction;
        }
        var moved=npc.position().subtract(anchor);
        if(moved.dot(heading)>.2||Math.abs(moved.y)>.5||moved.horizontalDistanceSqr()>1||heading.dot(direction)<.5){stalled=0;anchor=npc.position();heading=direction;}
        if(++stalled>=WAIT_TICKS){
            npc.crowdPassWith(other.getId());until=now+PASS_TICKS;
            var path=npc.getNavigation().getPath();if(path!=null&&!path.isDone())npc.getNavigation().moveTo(path,npc.getMoveControl().getSpeedModifier());
            clearWait();
        }
    }
}
