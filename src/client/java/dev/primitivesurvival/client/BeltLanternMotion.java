package dev.primitivesurvival.client;
import dev.primitivesurvival.fire.BeltLanterns;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
/**
 * Adapted from Beltborne Lanterns LanternSwingManager/State, Apache-2.0,
 * Shadscure/0xCoDSnet, commit2fc03138baba245fe241f6f3d6b8f1fde818185d.
 * Changes: native26.3 inventory display, per-world cleanup, initialized yaw,
 * teleport reset, interpolation and bounded angles. See THIRD_PARTY.md.
 */
public final class BeltLanternMotion {
    private static final Map<UUID,Motion> STATES=new HashMap<>();private static Object level;
    public static void initialize(){ClientTickEvents.END_CLIENT_TICK.register(BeltLanternMotion::tick);}
    private static void tick(Minecraft mc){
        if(mc.level!=level){STATES.clear();level=mc.level;}if(mc.level==null)return;var active=new HashSet<UUID>();
        for(var p:mc.level.players())if(!BeltLanterns.display(p).isEmpty()){active.add(p.getUUID());STATES.computeIfAbsent(p.getUUID(),id->new Motion(p)).tick(p);}
        STATES.keySet().retainAll(active);
    }
    public static float[] sample(UUID id,float partial){var m=STATES.get(id);return m==null?new float[]{180,0}:new float[]{Mth.lerp(partial,m.previousBase,m.base)+(float)Math.toDegrees(Mth.lerp(partial,m.previousX,m.x)),(float)Math.toDegrees(Mth.lerp(partial,m.previousZ,m.z))};}
    private static final class Motion {
        Vec3 pos;float yaw,x,z,xDot,zDot,previousX,previousZ,base,previousBase;double forward,right,vertical;boolean grounded,sneaking,moving;
        Motion(Player p){reset(p);}
        void reset(Player p){pos=p.position();yaw=p.getYRot();x=z=xDot=zDot=previousX=previousZ=0;forward=right=vertical=0;grounded=p.onGround();sneaking=p.isShiftKeyDown();moving=false;base=previousBase=sneaking?215:180;}
        void tick(Player p){
            var d=p.position().subtract(pos);if(d.lengthSqr()>64){reset(p);return;}
            float radians=(float)Math.toRadians(p.getYRot()),yawRate=(float)Math.toRadians(Mth.wrapDegrees(p.getYRot()-yaw))/.05F;
            double f=(-Math.sin(radians)*d.x+Math.cos(radians)*d.z)*20,r=(Math.cos(radians)*d.x+Math.sin(radians)*d.z)*20,v=d.y*20;
            float uX=(float)(.15*f+1.25*(f-forward)/.05+.22*(v-vertical)/.05),uZ=(float)(3.2*yawRate+1.4*(r-right)/.05+.25*r);
            boolean nextGround=p.onGround(),nextSneak=p.isShiftKeyDown(),nextMove=d.horizontalDistance()*20>1.6;previousX=x;previousZ=z;previousBase=base;
            if(grounded&&!nextGround&&d.y>.08)xDot-=1.3F;
            if(!grounded&&nextGround&&vertical/20<-.08)xDot+=1.8F;
            if(!sneaking&&nextSneak)xDot+=.6F;else if(sneaking&&!nextSneak)xDot-=.4F;
            if(!moving&&nextMove)xDot-=.55F;else if(moving&&!nextMove)xDot+=.4F;
            base+=((nextSneak?215:180)-base)*(1-(float)Math.exp(-.05/.15));
            // Upstream spring omega7rad/s and damping ratio.42, symplectic20Hz integration.
            xDot+=(uX-2*.42F*7*xDot-49*x)*.05F;zDot+=(uZ-2*.42F*7*zDot-49*z)*.05F;
            x=Mth.clamp(x+xDot*.05F,-.85F,.85F);z=Mth.clamp(z+zDot*.05F,-.85F,.85F);
            xDot=Mth.clamp(xDot,-8,8);zDot=Mth.clamp(zDot,-8,8);
            pos=p.position();yaw=p.getYRot();forward=f;right=r;vertical=v;grounded=nextGround;sneaking=nextSneak;moving=nextMove;
        }
    }
}
