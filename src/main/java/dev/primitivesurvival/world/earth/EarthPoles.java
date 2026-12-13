package dev.primitivesurvival.world.earth;

import java.util.ArrayList;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/** Live-entity pole transitions. Never change temporary entities used by chunk generation. */
public final class EarthPoles {
    public static void initialize(){
        ServerTickEvents.END_SERVER_TICK.register(server->{for(var level:server.getAllLevels())tick(level);});
    }
    private static void tick(ServerLevel level){
            var map=EarthWorld.projection(level.getChunkSource().getGenerator());if(map==null)return;
            var crossings=new ArrayList<Entity>();
            for(var entity:level.getAllEntities())if(!entity.isPassenger()&&(entity.getZ()<-map.height()*.5||entity.getZ()>=map.height()*.5))crossings.add(entity);
            for(var entity:crossings)cross(entity,map);
    }
    public static boolean cross(Entity entity,EarthProjection map){
        if(!(entity.level() instanceof ServerLevel level)||entity.isPassenger()||entity.isRemoved()||entity.getZ()>=-map.height()*.5&&entity.getZ()<map.height()*.5)return false;
        var destination=map.foldPoles(entity.getX(),entity.getZ(),entity.getYRot());var movement=entity.getDeltaMovement();
        double y=entity.getY();
        if(entity.onGround()&&!entity.isInWater())y=Math.max(y,level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(int)Math.floor(destination.x()),(int)Math.floor(destination.z()))+.05);
        var velocity=new Vec3(movement.x,movement.y,destination.reflected()?-movement.z:movement.z);
        entity.teleport(new TeleportTransition(level,new Vec3(destination.x(),y,destination.z()),velocity,destination.yaw(),entity.getXRot(),TeleportTransition.DO_NOTHING));
        return true;
    }
}
