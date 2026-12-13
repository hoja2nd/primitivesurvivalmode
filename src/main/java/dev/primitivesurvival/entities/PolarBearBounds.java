package dev.primitivesurvival.entities;

import java.util.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.phys.*;
import org.joml.Matrix4d;
import org.joml.Matrix4dc;
import org.joml.Vector3d;

/** Native adult/cub head cubes, including the muzzle and ears, in their animated pose.
 * This adds projectile targets outside the scaled body collision box. */
public final class PolarBearBounds {
    public interface StandingState {float primitive$projectileStand();}
    private static final List<AABB> ADULT=List.of(new AABB(-3.5,-3,-3,3.5,4,4),new AABB(-2.5,1,-6,2.5,4,-3),new AABB(-4.5,-4,-1,-2.5,-2,0),new AABB(2.5,-4,-1,4.5,-2,0));
    private static final List<AABB> CUB=List.of(new AABB(-3,-2.625,-4.25,3,2.375,-.25),new AABB(-2,.375,-6.25,2,2.375,-4.25),new AABB(-4,-3.625,-2.75,-2,-1.625,-1.75),new AABB(2,-3.625,-2.75,4,-1.625,-1.75));
    public static List<AABB> cubes(PolarBear bear){return bear.isBaby()?CUB:ADULT;}
    public static Matrix4d headTransform(PolarBear bear){
        boolean baby=bear.isBaby();double factor=baby?1:1.2,stand=bear.level().isClientSide()?bear.getStandingAnimationScale(1):((StandingState)bear).primitive$projectileStand();stand*=stand;
        // The adult's1.2 transform belongs to the root, so it also scales the
        // animated head translation. The cub uses its own unscaled native mesh.
        double y=((baby?18.625:10)-stand*24)*factor+24.016*(1-factor),z=((baby?-5.75:-16)+stand*13)*factor;
        return new Matrix4d().translation(bear.getX(),bear.getY(),bear.getZ()).scale(bear.getScale()).rotateY(Math.toRadians(180-bear.yBodyRot)).scale(-1,-1,1).translate(0,-1.501,0).translate(0,y/16,z/16).rotateY(Math.toRadians(Mth.wrapDegrees(bear.yHeadRot-bear.yBodyRot))).rotateX(Math.toRadians(bear.getXRot())+stand*Math.PI*.15).scale(factor/16);
    }
    public static Vec3 transform(Matrix4dc matrix,Vec3 at){var p=matrix.transformPosition(new Vector3d(at.x,at.y,at.z));return new Vec3(p.x,p.y,p.z);}
    public static Optional<Vec3> clipHead(PolarBear bear,Vec3 from,Vec3 to,double margin){
        var transform=headTransform(bear);var inverse=new Matrix4d(transform).invert();var a=transform(inverse,from);var b=transform(inverse,to);
        double localMargin=margin*16/(bear.getScale()*(bear.isBaby()?1:1.2));Optional<Vec3> nearest=Optional.empty();
        for(var cube:cubes(bear)){var box=cube.inflate(localMargin);var hit=box.contains(a)?Optional.of(a):box.clip(a,b);if(hit.isPresent()){var world=transform(transform,hit.get());if(nearest.isEmpty()||from.distanceToSqr(world)<from.distanceToSqr(nearest.get()))nearest=Optional.of(world);}}
        return nearest;
    }
}
