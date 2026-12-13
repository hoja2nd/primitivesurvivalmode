package dev.primitivesurvival.test;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;

/** Observe actual pre-lighting feature calls; never place plants or alter light. */
public final class Tobacco2848Probe {
    public static volatile boolean active;
    public static final AtomicInteger calls=new AtomicInteger(),unlit=new AtomicInteger(),unlitAccepted=new AtomicInteger(),accepted=new AtomicInteger();
    public static void reset(){calls.set(0);unlit.set(0);unlitAccepted.set(0);accepted.set(0);active=true;}
    public static void observed(WorldGenLevel world,BlockPos origin,boolean placed){
        if(!active||!(world instanceof WorldGenRegion))return;calls.incrementAndGet();int light=world.getRawBrightness(origin,0);
        if(light<8){unlit.incrementAndGet();if(placed)unlitAccepted.incrementAndGet();}if(placed)accepted.incrementAndGet();
    }
}
