package dev.primitivesurvival.brewing;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;

/** Whole emmer kernels can be broadcast directly onto unploughed soil. */
public final class EmmerGrainItem extends BlockItem {
    public EmmerGrainItem(Properties p){super(HerbPlants.CROP,p);}
    @Override protected BlockState getPlacementState(BlockPlaceContext c){return c.getLevel().getBlockState(c.getClickedPos().below()).is(net.minecraft.world.level.block.Blocks.DIRT)?super.getPlacementState(c):null;}
}
