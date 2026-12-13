package dev.primitivesurvival.tribes;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;

/** Lower original generated fence stacks once; preserve holes and other replacement blocks. */
public final class CampPens {
    private static boolean loaded(ServerLevel world,BlockPos p){return world.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;}
    private static BlockPos height(BlockPos at,int y){return new BlockPos(at.getX(),y,at.getZ());}
    public static CampSites upgrade(ServerLevel world,CampLedger.Camp camp){
        var low=lower(world,camp);return low==null?null:new CampSites(4,low.radius(),low.buildings(),low.places(),low.livestock(),low.raid());
    }
    public static CampSites lower(ServerLevel world,CampLedger.Camp camp){
        var old=camp.sites();if(old.places().containsKey("low_pen"))return old;
        var places=new LinkedHashMap<>(old.places());var pen=PenNavigation.pen(null,camp);
        if(pen!=null){
            var columns=new ArrayList<BlockPos>();var right=pen.out().getClockWise();
            for(int x=-4;x<=4;x++)for(int z=-5;z<=5;z++)if(Math.abs(x)==4||Math.abs(z)==5)columns.add(pen.centre().relative(right,x).relative(pen.out(),z));
            for(int sign:new int[]{-1,1})for(int step=1;step<=3;step++)columns.add(pen.gate().relative(pen.out(),sign*step));
            if(columns.stream().anyMatch(at->!loaded(world,at)))return null;
            int top=pen.gate().getY();
            for(var column:columns){
                int y=top;while(y>=top-32&&!world.getBlockState(height(column,y)).is(Blocks.OAK_FENCE))y--;
                if(y<top-32)continue;int bottom=y;while(bottom>top-32&&world.getBlockState(height(column,bottom-1)).is(Blocks.OAK_FENCE))bottom--;
                for(int remove=bottom+1;remove<=y;remove++)world.setBlock(height(column,remove),Blocks.AIR.defaultBlockState(),3);
            }
            var gate=world.getBlockState(pen.gate());
            if(gate.is(Blocks.OAK_FENCE_GATE)){
                int bottom=top;while(bottom>top-16&&world.getBlockState(height(pen.gate(),bottom-1)).is(Blocks.OAK_PLANKS))bottom--;
                int y=Math.min(top,bottom+1);world.setBlock(pen.gate(),Blocks.AIR.defaultBlockState(),3);
                for(int remove=y;remove<top;remove++)if(world.getBlockState(height(pen.gate(),remove)).is(Blocks.OAK_PLANKS))world.setBlock(height(pen.gate(),remove),Blocks.AIR.defaultBlockState(),3);
                var at=height(pen.gate(),y);world.setBlock(at,gate,3);places.put("pen_gate",List.of(at));places.put("pen_watch",List.of(at.relative(pen.out(),2)));
            }
            for(int sign:new int[]{-1,1})for(int step=1;step<=3;step++){
                var at=pen.gate().relative(pen.out(),sign*step);int y=top;while(y>=top-16&&!world.getBlockState(height(at,y)).is(Blocks.OAK_PLANKS))y--;
                if(y<top-16)continue;int bottom=y;while(bottom>top-16&&world.getBlockState(height(at,bottom-1)).is(Blocks.OAK_PLANKS))bottom--;
                for(int remove=bottom+1;remove<=y;remove++)world.setBlock(height(at,remove),Blocks.AIR.defaultBlockState(),3);
            }
        }
        places.put("low_pen",List.of());return new CampSites(old.version(),old.radius(),old.buildings(),places,old.livestock(),old.raid());
    }
}
