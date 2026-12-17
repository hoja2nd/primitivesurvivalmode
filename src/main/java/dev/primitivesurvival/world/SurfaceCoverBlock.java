package dev.primitivesurvival.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Keep the actual stone or branch in the burning cell, including orientation and saved ticks. */
public abstract class SurfaceCoverBlock extends Block {
    public static final IntegerProperty FLAME = IntegerProperty.create("flame", 0, 2);
    public static final int BURN_TICKS = 100;

    protected SurfaceCoverBlock(BlockBehaviour.Properties properties) {
        super(properties.lightLevel(s -> switch(s.getValue(FLAME)) {
            case 1 -> 15;
            case 2 -> 10;
            default -> 0;
        }));
    }

    public static boolean burning(BlockState state) {
        return state.getBlock() instanceof SurfaceCoverBlock && state.getValue(FLAME)!=0;
    }

    private static Block fire(BlockState state) {
        return state.getValue(FLAME)==2 ? Blocks.SOUL_FIRE : Blocks.FIRE;
    }

    @Override protected void tick(BlockState state,ServerLevel world,BlockPos pos,RandomSource random) {
        if (!burning(state)) return;
        if (SurfaceBranchSpacing.isBranch(state)) {
            var flame=BaseFireBlock.getState(world,pos);
            world.setBlockAndUpdate(pos,flame.canSurvive(world,pos) ? flame : Blocks.AIR.defaultBlockState());
        } else {
            world.setBlockAndUpdate(pos,state.setValue(FLAME,0));
        }
    }

    @Override protected void entityInside(BlockState state,Level world,BlockPos pos,Entity entity,
                                          InsideBlockEffectApplier effects,boolean precise) {
        if (burning(state)) fire(state).defaultBlockState().entityInside(world,pos,entity,effects,precise);
    }

    @Override public void animateTick(BlockState state,Level world,BlockPos pos,RandomSource random) {
        if (burning(state)) {
            var block=fire(state);
            block.animateTick(block.defaultBlockState(),world,pos,random);
        }
    }
}
