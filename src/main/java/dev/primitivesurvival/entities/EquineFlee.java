package dev.primitivesurvival.entities;
import dev.primitivesurvival.mounts.Mounts;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
/** Wild horse-family panic: coherent path progress and a controlled gallop, separate from ridden/taming runs. */
public final class EquineFlee {
    public static final float SPEED_LIMIT=1.1F,TURN_PER_TICK=6;
    public static double pace(Mob mob){
        var attribute=mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if(mob.getType()!=net.minecraft.world.entity.EntityTypes.HORSE)return attribute.getValue()*SPEED_LIMIT;
        double base=attribute.getBaseValue(),added=base;
        var modifiers=attribute.getModifiers().stream().filter(m->!m.id().equals(net.minecraft.resources.Identifier.parse("primitive_survival:mount_specialty"))).toList();
        for(var m:modifiers)if(m.operation()==net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE)added+=m.amount();
        double adjusted=added;for(var m:modifiers)if(m.operation()==net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE)adjusted+=added*m.amount();
        for(var m:modifiers)if(m.operation()==net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)adjusted*=1+m.amount();
        return WildlifeConfig.get("deer").speed()*AnimalAIConfig.get("primitive_survival:deer").fleeSpeed()*Math.max(0,adjusted)/Math.max(.001,base);
    }
    public static double navigationSpeed(Mob mob,double normal){return !active(mob)?normal:mob.getType()==net.minecraft.world.entity.EntityTypes.HORSE?pace(mob)/Math.max(.001,mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)):Math.min(normal,SPEED_LIMIT);}
    public static boolean active(Mob mob){
        if(!(mob instanceof AbstractHorse horse)||!Mounts.requiresBola(horse)||horse.isTamed()||horse.isVehicle())return false;
        var brain=AnimalBrain.get(mob);return brain!=null&&brain.state()==AnimalBrain.State.FLEE;
    }
    public static void tick(Mob mob){
        if(!active(mob))return;((AbstractHorse)mob).setEating(false);
        var path=mob.getNavigation().getPath();if(path==null||path.isDone())return;
        double reach=Math.max(.8,mob.getBbWidth()*.65),reachSq=reach*reach;
        for(int i=0;i<3&&!path.isDone();i++){
            var at=path.getNextEntityPos(mob);double dx=mob.getX()-at.x,dz=mob.getZ()-at.z;
            if(Math.abs(mob.getY()-at.y)>1.25)break;
            boolean passed=false;
            if(path.getNextNodeIndex()+1<path.getNodeCount()){
                var next=path.getEntityPosAtNode(mob,path.getNextNodeIndex()+1);double nx=next.x-at.x,nz=next.z-at.z,len=nx*nx+nz*nz;
                double along=dx*nx+dz*nz,lateral=len>0?(dx*nz-dz*nx)*(dx*nz-dz*nx)/len:Double.MAX_VALUE;
                passed=len>0&&along>=0&&along<=len&&lateral<=reachSq;
            }
            if(dx*dx+dz*dz>reachSq&&!passed)break;path.advance();
        }
        if(path.isDone()){mob.getMoveControl().setWait();mob.setZza(0);mob.setXxa(0);}
    }
}
