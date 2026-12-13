package dev.primitivesurvival.tribes;

import dev.primitivesurvival.fire.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;

/** One-time repair of registered original entrances/lights, preserving containers and player edits. */
public final class CampArchitecture {
    /** Remove only the two original workshop fixtures once, without loading remote chunks. */
    public static CampSites removeWorkstations(ServerLevel world,CampLedger.Camp camp){
        var old=camp.sites();if(old.places().containsKey("workstations_removed"))return old;
        var fire=old.first("fire",camp.home());var out=Direction.getApproximateNearest(camp.home().getX()-fire.getX(),0,camp.home().getZ()-fire.getZ());var right=out.getCounterClockWise();
        var targets=new LinkedHashMap<BlockPos,Block>();
        for(var centre:old.places().getOrDefault("workshop",List.of())){
            targets.put(centre.relative(right,-1).relative(out,-1),Blocks.CRAFTING_TABLE);
            targets.put(centre.relative(right).relative(out,-1),Blocks.GRINDSTONE);
        }
        if(targets.keySet().stream().anyMatch(at->!loaded(world,at)))return null;
        targets.forEach((at,block)->{if(world.getBlockState(at).is(block))world.setBlock(at,Blocks.AIR.defaultBlockState(),3);});
        var places=new LinkedHashMap<>(old.places());places.put("workstations_removed",List.of());
        return new CampSites(old.version(),old.radius(),old.buildings(),places,old.livestock(),old.raid());
    }
    /** Compare the complete changed shell before writing; keep edited/occupied storage intact. */
    public static CampSites center(ServerLevel w,CampLedger.Camp camp){
        var old=camp.sites();var fire=old.first("fire",camp.home());var out=Direction.getApproximateNearest(camp.home().getX()-fire.getX(),0,camp.home().getZ()-fire.getZ());var right=out.getCounterClockWise();
        var before=new CampPlan(BlockPos.ZERO,camp.culture(),42,false,Map.of(),false);var after=new CampPlan(BlockPos.ZERO,camp.culture(),42,false,Map.of(),true);var b=before.buildings.getFirst();var a=after.buildings.getFirst();boolean complete=true;
        var centres=new LinkedHashSet<BlockPos>();for(var kind:List.of("home","warehouse","workshop","barn"))centres.addAll(old.places().getOrDefault(kind,List.of()));
        for(var centre:centres){var changes=new LinkedHashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();boolean intact=true,ready=true;
            for(int x=-3;x<=4;x++)for(int z=-3;z<=3;z++)for(int y=-1;y<=7;y++){
                var from=before.blocks().getOrDefault(before.flatAt(b.x()+x,y,b.z()+z),Blocks.AIR.defaultBlockState()).rotate(before.turns==0?Rotation.NONE:before.turns==1?Rotation.COUNTERCLOCKWISE_90:before.turns==2?Rotation.CLOCKWISE_180:Rotation.CLOCKWISE_90);
                var to=after.blocks().getOrDefault(after.flatAt(a.x()+x,y,a.z()+z),Blocks.AIR.defaultBlockState()).rotate(after.turns==0?Rotation.NONE:after.turns==1?Rotation.COUNTERCLOCKWISE_90:after.turns==2?Rotation.CLOCKWISE_180:Rotation.CLOCKWISE_90);
                var rotation=out==Direction.SOUTH?Rotation.NONE:out==Direction.WEST?Rotation.CLOCKWISE_90:out==Direction.NORTH?Rotation.CLOCKWISE_180:Rotation.COUNTERCLOCKWISE_90;from=from.rotate(rotation);to=to.rotate(rotation);if(from.equals(to))continue;
                var at=centre.relative(right,x).relative(out,z).above(y);if(!loaded(w,at)){ready=false;continue;}var actual=w.getBlockState(at);boolean naturalFloor=y==-1&&from.isAir()&&(actual.is(BlockTags.DIRT)||actual.is(BlockTags.BASE_STONE_OVERWORLD));if(!actual.equals(from)&&!actual.equals(to)&&!naturalFloor||w.getBlockEntity(at)!=null)intact=false;changes.put(at,to);
            }
            if(!ready){complete=false;continue;}if(intact)changes.forEach((at,s)->w.setBlock(at,s,2));
        }
        return complete?new CampSites(6,old.radius(),old.buildings(),old.places(),old.livestock(),old.raid()):null;
    }
    private static boolean loaded(ServerLevel w,BlockPos p){return w.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4)!=null;}
    public static CampSites upgrade(ServerLevel w,CampLedger.Camp camp){
        var old=camp.sites();var places=new LinkedHashMap<>(old.places());var doors=new LinkedHashSet<BlockPos>();var lamps=new LinkedHashSet<BlockPos>();var property=new LinkedHashSet<>(old.places().getOrDefault("stock",List.of()));
        var fire=old.first("fire",camp.home());var out=Direction.getApproximateNearest(camp.home().getX()-fire.getX(),0,camp.home().getZ()-fire.getZ());var right=out.getCounterClockWise();
        var centres=new LinkedHashSet<BlockPos>();for(var kind:List.of("home","warehouse","workshop","barn"))centres.addAll(old.places().getOrDefault(kind,List.of()));
        boolean complete=true;Block wall=switch(camp.culture()){case "river"->Blocks.MUD_BRICKS;case "arid"->Blocks.COBBLESTONE;case "steppe"->Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.BROWN);default->Blocks.SPRUCE_PLANKS;};
        for(var centre:centres){var lower=centre.relative(out,3);if(!loaded(w,lower)||!loaded(w,lower.relative(right))||!loaded(w,lower.relative(out,2))){complete=false;continue;}var s=w.getBlockState(lower);
            if(s.getBlock() instanceof DoorBlock&&s.getValue(DoorBlock.HALF)==DoubleBlockHalf.LOWER){
                if(w.isEmptyBlock(lower.above()))w.setBlock(lower.above(),s.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
                var second=lower.relative(right);if(w.getBlockState(second).is(Blocks.OAK_DOOR)&&w.getBlockState(second).getValue(DoorBlock.HALF)==DoubleBlockHalf.LOWER)doors.add(second);if(w.getBlockState(second).is(wall)&&w.getBlockState(second.above()).is(wall)){
                    var first=s.setValue(DoorBlock.HINGE,DoorHingeSide.RIGHT);var next=first.setValue(DoorBlock.HINGE,DoorHingeSide.LEFT);w.setBlock(lower,first,2);w.setBlock(lower.above(),first.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);w.setBlock(second,next,2);w.setBlock(second.above(),next.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);doors.add(second);
                }
                doors.add(lower);for(var at:List.of(lower.above(2),second.above(2)))if(w.isEmptyBlock(at))w.setBlock(at,wall.defaultBlockState(),3);
                clearFront(w,lower,out,right);
            }else if(camp.culture().equals("steppe")&&w.isEmptyBlock(lower)&&w.isEmptyBlock(lower.above())&&w.getBlockState(lower.relative(right)).is(wall)&&w.getBlockState(lower.relative(right).above()).is(wall)){
                w.setBlock(lower.relative(right),Blocks.AIR.defaultBlockState(),3);w.setBlock(lower.relative(right).above(),Blocks.AIR.defaultBlockState(),3);if(w.isEmptyBlock(lower.above(2)))w.setBlock(lower.above(2),wall.defaultBlockState(),3);clearFront(w,lower,out,right);
            }
        }
        for(var centre:old.places().getOrDefault("home",List.of())){var pot=centre.relative(right).relative(out,-2);if(!loaded(w,pot)){complete=false;continue;}if(w.getBlockState(pot).is(Blocks.DECORATED_POT))property.add(pot);}
        var yardPot=camp.home().relative(right,-4);if(!loaded(w,yardPot))complete=false;else if(w.getBlockState(yardPot).is(Blocks.DECORATED_POT))property.add(yardPot);
        for(var stock:old.places().getOrDefault("stock",List.of())){var at=stock.above();if(!loaded(w,at)){complete=false;continue;}var state=w.getBlockState(at);if(state.is(Blocks.TORCH)||state.is(Torches.STANDING)){w.setBlock(at,Lanterns.STONE_BLOCK.defaultBlockState().setValue(Lanterns.LIT,true),3);if(w.getBlockEntity(at) instanceof Lanterns.LanternEntity lamp){lamp.fuel=LightingRules.lanternLifetime();lamp.deadline=dev.primitivesurvival.fire.LightingClock.now()+lamp.fuel;lamp.setChanged();}lamps.add(at);}else if(state.is(Lanterns.STONE_BLOCK))lamps.add(at);}
        if(!complete)return null;places.put("door",List.copyOf(doors));places.put("lamp",List.copyOf(lamps));places.put("property",List.copyOf(property));return new CampSites(5,old.radius(),old.buildings(),places,old.livestock(),old.raid());
    }
    private static void clearFront(ServerLevel w,BlockPos lower,Direction out,Direction right){
        for(int step=1;step<=2;step++)for(int x=0;x<=1;x++){var at=lower.relative(out,step).relative(right,x);
            for(int y=0;y<2;y++){var p=at.above(y);var s=w.getBlockState(p);if(w.getBlockEntity(p)==null&&(s.is(BlockTags.DIRT)||s.is(Blocks.GRASS_BLOCK)||s.is(Blocks.PODZOL)||s.is(Blocks.MYCELIUM)||s.is(Blocks.SNOW_BLOCK)||s.is(BlockTags.BASE_STONE_OVERWORLD)||s.is(BlockTags.LOGS)||s.is(BlockTags.LEAVES)||s.canBeReplaced()))w.setBlock(p,Blocks.AIR.defaultBlockState(),3);}
            if(w.isEmptyBlock(at.below()))w.setBlock(at.below(),Blocks.OAK_PLANKS.defaultBlockState(),3);
        }
    }
}
