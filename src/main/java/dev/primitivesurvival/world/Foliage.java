package dev.primitivesurvival.world;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;

/** Leaves retain their outline, drops and decay, but never support an entity's weight. */
public final class Foliage {
    public static boolean leaves(BlockState state) {
        // This also runs while vanilla builds its collision cache, before tags are bound.
        return state.getBlock() instanceof LeavesBlock;
    }
    public static boolean touching(Entity entity) {
        var box=entity.getBoundingBox().deflate(1.0E-5);
        var cursor=new BlockPos.MutableBlockPos();
        for(int x=(int)Math.floor(box.minX);x<=Math.floor(box.maxX);x++)
            for(int y=(int)Math.floor(box.minY);y<=Math.floor(box.maxY);y++)
                for(int z=(int)Math.floor(box.minZ);z<=Math.floor(box.maxZ);z++)
                    if(leaves(entity.level().getBlockState(cursor.set(x,y,z))))return true;
        return false;
    }
}
