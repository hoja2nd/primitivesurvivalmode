package dev.primitivesurvival.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SoulFireBlock.class)
public abstract class SoulFireLifetimeMixin extends BaseFireBlock {
    private SoulFireLifetimeMixin(Properties properties,float damage) { super(properties,damage); }

    @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moved) {
        super.onPlace(state,level,pos,old,moved);
        if(level instanceof ServerLevel w && !old.is(this) && w.getBlockState(pos).is(this))
            primitive$schedule(w,pos);
    }

    // Fires from older saves and world generation can lack a placement tick.
    @Override protected boolean isRandomlyTicking(BlockState state) { return true; }

    @Override protected void randomTick(BlockState state,ServerLevel w,BlockPos pos,RandomSource random) {
        primitive$schedule(w,pos);
    }

    private void primitive$schedule(ServerLevel w,BlockPos pos) {
        if(w.dimension()!=Level.NETHER && !w.getBlockTicks().hasScheduledTick(pos,this))
            w.scheduleTick(pos,this,20*30);
    }

    @Override protected void tick(BlockState state,ServerLevel w,BlockPos pos,RandomSource random) {
        if(w.dimension()!=Level.NETHER) w.removeBlock(pos,false);
    }
}
