package dev.primitivesurvival.test;

import java.util.concurrent.atomic.LongAdder;
import net.minecraft.world.level.block.state.BlockState;

/** Test-only audit of every actual world-generation write, before native later decoration. */
public final class GeologyPlacementAudit {
    public static final boolean ENABLED=Boolean.getBoolean("primitive.oreMaskAudit");
    public static final LongAdder WRITES=new LongAdder();
    public static void check(BlockState before,BlockState after){
        if(before.isAir()!=after.isAir()||!before.getFluidState().equals(after.getFluidState())||before.isSolid()!=after.isSolid())
            throw new AssertionError("Geology changed native terrain space/fluid: "+before+" -> "+after);
        WRITES.increment();
    }
}
