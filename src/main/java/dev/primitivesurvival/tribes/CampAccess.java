package dev.primitivesurvival.tribes;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;

/** One-time repair of original storage faces and road blocks over intact wooden porches. */
public final class CampAccess {
    private static List<BlockPos> rooms(CampSites sites){var result=new ArrayList<BlockPos>();for(String kind:List.of("home","warehouse","workshop","barn","archive","laboratory"))result.addAll(sites.places().getOrDefault(kind,List.of()));return result;}
    private static double horizontal(BlockPos a,BlockPos b){return (double)(a.getX()-b.getX())*(a.getX()-b.getX())+(double)(a.getZ()-b.getZ())*(a.getZ()-b.getZ());}
    private static Direction facing(ServerLevel world,CampLedger.Camp camp,BlockPos room){
        var sites=camp.sites();var door=sites.places().getOrDefault("door",List.of()).stream().filter(p->horizontal(p,room)<=36&&world.getBlockState(p).getBlock() instanceof DoorBlock).min(Comparator.comparingDouble(p->horizontal(p,room))).orElse(null);
        if(door!=null)return world.getBlockState(door).getValue(DoorBlock.FACING);
        var fire=sites.first("fire",camp.home());var out=Direction.getApproximateNearest(camp.home().getX()-fire.getX(),0,camp.home().getZ()-fire.getZ());
        if(sites.version()<7)return out;
        var origin=new BlockPos(2*fire.getX()-camp.home().getX(),room.getY(),2*fire.getZ()-camp.home().getZ());var side=out.getCounterClockWise();
        int z=(room.getX()-origin.getX())*out.getStepX()+(room.getZ()-origin.getZ())*out.getStepZ(),x=(room.getX()-origin.getX())*side.getStepX()+(room.getZ()-origin.getZ())*side.getStepZ();
        return sites.version()>=8?(z<0?out:z>0?out.getOpposite():x<0?side:side.getOpposite()):Math.abs(x)>Math.abs(z)?(x<0?side:side.getOpposite()):(z>0?out.getOpposite():out);
    }
    public static CampSites repair(ServerLevel world,CampLedger.Camp camp){
        var sites=camp.sites();if(sites.places().containsKey("storage_access_repaired"))return sites;
        var rooms=rooms(sites);var required=new HashSet<BlockPos>(sites.places().getOrDefault("stock",List.of()));required.addAll(sites.places().getOrDefault("door",List.of()));required.addAll(rooms);
        // Never force chunks in, and finish only after all registered furnishings are available.
        for(var p:List.copyOf(required))for(int x=-6;x<=6;x+=6)for(int z=-6;z<=6;z+=6)if(world.getChunkSource().getChunkNow((p.getX()+x)>>4,(p.getZ()+z)>>4)==null)return null;
        for(var at:sites.places().getOrDefault("stock",List.of())){
            var state=world.getBlockState(at);if(!state.is(Blocks.BARREL)&&!state.is(Blocks.CHEST))continue;
            var room=rooms.stream().filter(p->horizontal(p,at)<=36).min(Comparator.comparingDouble(p->horizontal(p,at))).orElse(null);if(room==null)continue;
            var out=facing(world,camp,room);var property=state.is(Blocks.BARREL)?BarrelBlock.FACING:ChestBlock.FACING;
            if(state.getValue(property)==out.getOpposite())world.setBlock(at,state.setValue(property,out),3);
        }
        if(!camp.culture().equals("neanderthal"))for(var room:rooms){
            var out=facing(world,camp,room);int half=sites.places().getOrDefault("archive",List.of()).contains(room)?5:sites.places().getOrDefault("laboratory",List.of()).contains(room)?4:3;
            var right=out.getCounterClockWise();
            for(int x=0;x<2;x++)for(int step=1;step<=2;step++){
                var front=room.relative(out,half+step).relative(right,x);int standing=room.getY();
                if(step==2){boolean found=false;for(int y=room.getY()-2;y<=room.getY();y++){var base=new BlockPos(front.getX(),y,front.getZ());if(world.getBlockState(base).is(Blocks.OAK_PLANKS)||world.getBlockState(base).is(Blocks.SPRUCE_PLANKS)){standing=y+1;found=true;break;}}if(!found)continue;}
                var base=new BlockPos(front.getX(),standing-1,front.getZ());if(!world.getBlockState(base).is(Blocks.OAK_PLANKS)&&!world.getBlockState(base).is(Blocks.SPRUCE_PLANKS))continue;
                for(int y=standing;y<standing+2;y++){var p=new BlockPos(front.getX(),y,front.getZ());if(world.getBlockState(p).is(Blocks.DIRT_PATH)&&world.getBlockEntity(p)==null)world.setBlock(p,Blocks.AIR.defaultBlockState(),3);}
            }
        }
        var places=new LinkedHashMap<>(sites.places());places.put("storage_access_repaired",List.of());return new CampSites(sites.version(),sites.radius(),sites.buildings(),places,sites.livestock(),sites.raid());
    }
    private CampAccess(){}
}
