package dev.primitivesurvival.world;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.AABB;
/** Actual contained water volume, bounded by the hollow timber and the visible water surface. */
public final class TroughWater {
    public record Contact(double height,boolean eyes){}
    public static boolean waterTag(TagKey<Fluid> tag){return Fluids.WATER.builtInRegistryHolder().is(tag);}
    public static AABB volume(net.minecraft.world.level.block.state.BlockState state,BlockPos at){
        if(!(state.getBlock() instanceof LogTroughs.Trough)||state.getValue(LogTroughs.LEVEL)==0)return null;
        var part=state.getValue(LogTroughs.PART);double lo=part==LogTroughs.Part.SINGLE||part==LogTroughs.Part.LEFT?.125:0,hi=part==LogTroughs.Part.SINGLE||part==LogTroughs.Part.RIGHT?.875:1;
        double top=(2+state.getValue(LogTroughs.LEVEL)*4)/16D;
        return (state.getValue(LogTroughs.AXIS)==Direction.Axis.X?new AABB(lo,3/16D,.125,hi,top,.875):new AABB(.125,3/16D,lo,.875,top,hi)).move(at);
    }
    public static Contact contact(Entity entity){
        var box=entity.getFluidInteractionBox();if(box==null)return new Contact(0,false);double height=0;boolean eyes=false;
        for(var at:BlockPos.betweenClosed(Mth.floor(box.minX),Mth.floor(box.minY),Mth.floor(box.minZ),Mth.ceil(box.maxX)-1,Mth.ceil(box.maxY)-1,Mth.ceil(box.maxZ)-1)){
            if(!entity.level().hasChunkAt(at))continue;var water=volume(entity.level().getBlockState(at),at);if(water==null||!water.intersects(box))continue;
            height=Math.max(height,water.maxY-entity.getBoundingBox().minY);eyes|=water.contains(entity.getX(),entity.getEyeY(),entity.getZ());
        }
        return new Contact(height,eyes);
    }
}
