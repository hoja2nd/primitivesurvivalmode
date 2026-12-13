package dev.primitivesurvival.entities;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
public final class AurochsBoundsTest {
    @Test void coversHeadTorsoAndRumpAtEightHeadings(){
        for(int yaw=0;yaw<360;yaw+=45){var box=AurochsBounds.at(Vec3.ZERO,yaw,1);double a=Math.toRadians(yaw);
            for(double right:new double[]{-.8,.8})for(double forward:new double[]{-1.35,1.35,2.7}){
                var point=new Vec3(Math.cos(a)*right-Math.sin(a)*forward,2.4,Math.sin(a)*right+Math.cos(a)*forward);
                assertTrue(box.contains(point),"Anatomical sample outside bounds at yaw="+yaw+": "+point);
            }
        }
    }
    @Test void calfBoundsScaleWithoutMovingTheEntityOrigin(){var adult=AurochsBounds.at(new Vec3(12,64,30),0,1);var baby=AurochsBounds.at(new Vec3(12,64,30),0,.5);assertEquals(adult.getXsize()/2,baby.getXsize(),1e-8);assertEquals(adult.getZsize()/2,baby.getZsize(),1e-8);assertEquals(64,baby.minY);assertEquals(1.4,baby.getYsize(),1e-8);}
    @Test void coversMuzzleWhileLookingToEitherSide(){for(int body=0;body<360;body+=45)for(int turn:new int[]{-75,75}){double b=Math.toRadians(body),h=Math.toRadians(body+turn);var nose=new Vec3(-Math.sin(b)*1.5-Math.sin(h)*1.24,2.4,Math.cos(b)*1.5+Math.cos(h)*1.24);assertTrue(AurochsBounds.at(Vec3.ZERO,body,body+turn,1).contains(nose),"Turned muzzle must remain hittable");}}
}
