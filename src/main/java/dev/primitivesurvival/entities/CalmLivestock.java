package dev.primitivesurvival.entities;

import dev.primitivesurvival.mounts.MountAccess;
import dev.primitivesurvival.tribes.CampLivestock;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;

/** Ownership/taming changes fear only; never freezes locomotion or disables retaliation. */
public final class CalmLivestock {
    public static boolean applies(Mob mob){
        if(!(mob instanceof Animal))return false;
        if(CampLivestock.owner(mob)!=null)return true;
        if(mob instanceof TamableAnimal pet)return pet.isTame();
        if(mob instanceof AbstractHorse horse){
            // Native camels report isTamed even before anybody has domesticated/equipped them.
            if(horse.getType()==EntityTypes.CAMEL)return horse.getOwnerReference()!=null||horse.isSaddled()||((MountAccess)horse).primitive$hasReins();
            return horse.isTamed();
        }
        return false;
    }
}
