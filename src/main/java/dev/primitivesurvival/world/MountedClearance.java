package dev.primitivesurvival.world;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Resolve the rider's real occupied space as well as the horse, on both logical sides. */
public final class MountedClearance {
    private MountedClearance(){}
    public static Vec3 clip(Entity vehicle,Vec3 movement){
        if(!(vehicle instanceof AbstractHorse)||!vehicle.isVehicle()||movement.lengthSqr()==0)return movement;
        Vec3 allowed=movement;
        for(var passenger:vehicle.getPassengers())if(passenger instanceof Player&&!passenger.noPhysics){
            // The passenger has not necessarily been repositioned yet during this movement tick.
            var position=vehicle.getPassengerRidingPosition(passenger).subtract(passenger.getVehicleAttachmentPoint(vehicle));
            var box=passenger.getBoundingBox().move(position.subtract(passenger.position()));
            allowed=Entity.collideBoundingBox(passenger,allowed,box,vehicle.level(),List.of());
        }
        // Clipping a stepped/diagonal path may change its clearance against the horse's own body.
        return allowed.equals(movement)?movement:Entity.collideBoundingBox(vehicle,allowed,vehicle.getBoundingBox(),vehicle.level(),vehicle.level().getEntityCollisions(vehicle,vehicle.getBoundingBox().expandTowards(allowed)));
    }
}
