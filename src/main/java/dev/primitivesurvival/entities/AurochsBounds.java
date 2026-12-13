package dev.primitivesurvival.entities;
import net.minecraft.world.phys.*;

/** Model-space nose -22px, rump +11px at renderer scale2; native forward is local +Z. */
public final class AurochsBounds {
    public static final double HALF_WIDTH=.9,FRONT=2.75,REAR=1.4,HEIGHT=2.8;
    public static AABB at(Vec3 position,float yaw,double scale){
        return at(position,yaw,yaw,scale);
    }
    public static AABB at(Vec3 position,float yaw,float headYaw,double scale){
        double angle=Math.toRadians(yaw),sin=Math.sin(angle),cos=Math.cos(angle);
        double middle=(FRONT-REAR)*.5*scale,halfLength=(FRONT+REAR)*.5*scale,width=HALF_WIDTH*scale;
        double x=position.x-sin*middle,z=position.z+cos*middle;
        double dx=Math.abs(cos)*width+Math.abs(sin)*halfLength,dz=Math.abs(sin)*width+Math.abs(cos)*halfLength;
        var body=new AABB(x-dx,position.y,z-dz,x+dx,position.y+HEIGHT*scale,z+dz);
        // The native look controller can turn the long muzzle outside the torso's lateral bounds.
        double headAngle=Math.toRadians(headYaw),hs=Math.sin(headAngle),hc=Math.cos(headAngle);
        double hx=position.x-sin*1.5*scale-hs*.5625*scale,hz=position.z+cos*1.5*scale+hc*.5625*scale;
        double hdx=(Math.abs(hc)*.6+Math.abs(hs)*.6875)*scale,hdz=(Math.abs(hs)*.6+Math.abs(hc)*.6875)*scale;
        return body.minmax(new AABB(hx-hdx,position.y,hz-hdz,hx+hdx,position.y+HEIGHT*scale,hz+hdz));
    }
}
