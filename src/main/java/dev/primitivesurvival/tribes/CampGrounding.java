package dev.primitivesurvival.tribes;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** One-time local repair of original unsupported furnishings, preserving their complete block data. */
public final class CampGrounding {
    static boolean fixture(BlockState state){
        var b=state.getBlock();return b==Blocks.DECORATED_POT||b==Blocks.BARREL||b==Blocks.OAK_LOG||b==Blocks.OAK_SLAB||b==Blocks.COBBLESTONE_SLAB||b==Blocks.OAK_FENCE||b==Blocks.OAK_FENCE_GATE||b==Blocks.HAY_BLOCK||b==Blocks.WATER_CAULDRON;
    }
    public static CampSites repair(ServerLevel world,CampLedger.Camp camp){
        var sites=camp.sites();if(sites.places().containsKey("grounded_fixtures"))return sites;
        var candidates=new LinkedHashSet<>(sites.places().getOrDefault("ground_fixtures",List.of()));
        candidates.addAll(sites.places().getOrDefault("property",List.of()));candidates.addAll(sites.places().getOrDefault("stock",List.of()));
        if(!sites.places().containsKey("ground_fixtures")){
            var fire=sites.first("fire",camp.home());var out=Direction.getApproximateNearest(camp.home().getX()-fire.getX(),0,camp.home().getZ()-fire.getZ());var right=out.getCounterClockWise();
            var columns=new ArrayList<BlockPos>();columns.add(camp.home().relative(right,-6));columns.add(camp.home().relative(right,-6).relative(out));
            for(int x:new int[]{-5,-4,-3,4,5,6})columns.add(camp.home().relative(right,x).relative(out,-7));
            var pen=PenNavigation.pen(null,camp);if(pen!=null){for(int x=-4;x<=4;x++)for(int z=-5;z<=5;z++)if(Math.abs(x)==4||Math.abs(z)==5)columns.add(pen.centre().relative(right,x).relative(out,z));}
            for(var column:columns){if(!loaded(world,column))return null;for(int y=column.getY()-8;y<=column.getY()+8;y++){var at=new BlockPos(column.getX(),y,column.getZ());if(fixture(world.getBlockState(at)))candidates.add(at);}}
        }
        var moves=new LinkedHashMap<BlockPos,BlockPos>();
        for(var at:candidates){
            if(!loaded(world,at))return null;var state=world.getBlockState(at);if(!fixture(state)||supported(world,at))continue;
            var be=world.getBlockEntity(at);
            if(be instanceof Container container&&world.getServer().getPlayerList().getPlayers().stream().anyMatch(p->p.containerMenu.slots.stream().anyMatch(slot->slot.container==container)))return null;
            var target=at;boolean found=false;
            for(int depth=0;depth<32&&target.getY()>world.getMinY()+1;depth++){
                var below=target.below();if(!world.getFluidState(below).isEmpty())break;
                if(supported(world,target)){found=true;break;}
                if(!world.getBlockState(below).canBeReplaced()&&!world.getBlockState(below).isAir())break;target=below;
            }
            if(!found)return null;if(!target.equals(at))moves.put(at,target);
        }
        for(var entry:moves.entrySet()){
            var from=entry.getKey();var to=entry.getValue();var state=world.getBlockState(from);var old=world.getBlockEntity(from);var data=old==null?null:old.saveWithFullMetadata(world.registryAccess());
            if(old!=null)world.removeBlockEntity(from);world.setBlock(from,Blocks.AIR.defaultBlockState(),2);world.setBlock(to,state,3);
            var next=world.getBlockEntity(to);if(data!=null&&next!=null){next.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,world.registryAccess(),data));next.setChanged();}
        }
        var places=new LinkedHashMap<String,List<BlockPos>>();sites.places().forEach((kind,positions)->places.put(kind,positions.stream().map(p->moves.getOrDefault(p,p)).toList()));places.put("grounded_fixtures",List.of());
        return new CampSites(sites.version(),sites.radius(),sites.buildings(),places,sites.livestock(),sites.raid());
    }
    private static boolean loaded(ServerLevel world,BlockPos at){return world.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)!=null;}
    private static boolean supported(ServerLevel world,BlockPos at){return world.getBlockState(at.below()).isFaceSturdy(world,at.below(),Direction.UP);}
}
