package dev.primitivesurvival.tutorial;

import dev.primitivesurvival.PrimitiveSurvival;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.LevelResource;

/** Back up and update only the authored floor cells and final exit, preserving lesson progress. */
public final class TutorialLayoutRepair {
    private static boolean backup(ServerLevel world,String name,Collection<BlockPos> positions){
        return backup(world,"0.28.33",name,positions);
    }
    private static boolean backup(ServerLevel world,String revision,String name,Collection<BlockPos> positions){
        try{
            var folder=world.getServer().getWorldPath(LevelResource.ROOT).resolve("primitive-tutorial-backups/"+revision);Files.createDirectories(folder);var file=folder.resolve(name+".dat");if(Files.exists(file))return true;
            var blocks=new ListTag();for(var at:positions){var entry=new CompoundTag();entry.putInt("X",at.getX());entry.putInt("Y",at.getY());entry.putInt("Z",at.getZ());entry.put("State",NbtUtils.writeBlockState(world.getBlockState(at)));var be=world.getBlockEntity(at);if(be!=null)entry.put("BlockEntity",be.saveWithFullMetadata(world.registryAccess()));blocks.add(entry);}var saved=new CompoundTag();saved.put("Blocks",blocks);NbtIo.writeCompressed(saved,file);return true;
        }catch(Exception e){PrimitiveSurvival.LOGGER.error("Could not back up tutorial layout; update deferred",e);return false;}
    }
    public static boolean floor(ServerLevel world,int room){
        if(!world.hasChunkAt(new BlockPos(room*24+7,TutorialLessons.Y,0))||!world.hasChunkAt(new BlockPos(room*24+20,TutorialLessons.Y,0)))return false;
        var material=room==4?dev.primitivesurvival.world.Geology.ROCKS.get("sandstone"):Blocks.BRICKS;var changes=new LinkedHashSet<BlockPos>();
        for(var at:TutorialHousing.floors(room)){var state=world.getBlockState(at);if(!state.is(material)&&(state.isAir()||state.is(Blocks.GRAVEL)||state.is(Blocks.OAK_PLANKS)||state.is(Blocks.DIRT_PATH)||room==4&&state.is(Blocks.SANDSTONE)))changes.add(at);}
        if(changes.isEmpty())return true;if(!backup(world,"house-floor-"+(room+1),changes))return false;for(var at:changes)world.setBlock(at,material.defaultBlockState(),3);return true;
    }
    public static boolean exit(ServerLevel world,boolean opened){
        var door=TutorialFinale.EXIT;var old=TutorialLessons.ALL.get(5).door();if(!world.hasChunkAt(door)||!world.hasChunkAt(door.east()))return false;
        var positions=List.of(old,old.above(),door,door.above(),door.east(),door.east().above(),door.east().below());
        boolean current=world.getBlockState(door).is(Blocks.IRON_DOOR)&&world.isEmptyBlock(door.east())&&world.isEmptyBlock(door.east().above())&&world.getBlockState(door.east().below()).is(Blocks.BRICKS)&&!world.getBlockState(old).is(Blocks.IRON_DOOR);
        if(current)return true;if(!backup(world,"final-exit",positions))return false;
        for(var at:List.of(old,old.above()))if(world.getBlockState(at).is(Blocks.IRON_DOOR)||world.isEmptyBlock(at))world.setBlock(at,Blocks.TERRACOTTA.defaultBlockState(),3);
        var state=Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.EAST).setValue(DoorBlock.HINGE,DoorHingeSide.LEFT).setValue(DoorBlock.OPEN,opened);
        world.setBlock(door,state.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER),2);world.setBlock(door.above(),state.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),2);
        world.setBlock(door.east().below(),Blocks.BRICKS.defaultBlockState(),3);world.removeBlock(door.east(),false);world.removeBlock(door.east().above(),false);return true;
    }
    public static boolean combatExit(ServerLevel world,boolean opened){
        var door=TutorialFinale.BARBARIAN_EXIT;if(!world.hasChunkAt(door)||!world.hasChunkAt(TutorialFinale.VILLAGE_ENTRY))return false;
        var old=TutorialLessons.ALL.get(4);int y=TutorialLessons.Y;
        boolean current=world.getBlockState(door).is(Blocks.IRON_DOOR)&&world.getBlockState(TutorialFinale.BARBARIAN_PLATE).is(Blocks.STONE_PRESSURE_PLATE)&&!world.getBlockState(old.door()).is(Blocks.IRON_DOOR)&&world.isEmptyBlock(TutorialFinale.VILLAGE_ENTRY)&&world.isEmptyBlock(door.east());
        if(current)return true;
        var targets=new LinkedHashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
        targets.put(old.plate(),Blocks.AIR.defaultBlockState());targets.put(TutorialFinale.BARBARIAN_PLATE,Blocks.STONE_PRESSURE_PLATE.defaultBlockState());
        for(int dy=0;dy<2;dy++){
            targets.put(old.door().above(dy),Blocks.SMOOTH_SANDSTONE.defaultBlockState());targets.put(new BlockPos(120,y+dy,0),Blocks.TERRACOTTA.defaultBlockState());targets.put(TutorialFinale.VILLAGE_ENTRY.above(dy),Blocks.AIR.defaultBlockState());
        }
        for(int z=-2;z<=7;z++)for(int dy=-1;dy<=6;dy++){
            var state=Blocks.AIR.defaultBlockState();
            if(dy==-1||z>=3&&(dy==6||z==3||z==7))state=Blocks.STONE_BRICKS.defaultBlockState();
            targets.put(new BlockPos(119,y+dy,z),state);
        }
        var state=Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.EAST).setValue(DoorBlock.HINGE,DoorHingeSide.LEFT).setValue(DoorBlock.OPEN,opened);
        targets.put(door,state.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));targets.put(door.above(),state.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        if(!backup(world,"0.28.34","combat-passage",targets.keySet()))return false;
        targets.forEach((at,s)->world.setBlock(at,s,2));return true;
    }
}
