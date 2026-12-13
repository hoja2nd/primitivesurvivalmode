package dev.primitivesurvival.tutorial;

import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.world.Pines;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/** Move only still-present authored resources. Harvested material is never recreated. */
public final class TutorialEntranceRepair {
    private static final List<BlockPos> OLD=List.of(new BlockPos(32,-60,2),new BlockPos(37,-60,-3),new BlockPos(30,-60,4),new BlockPos(34,-60,-4),new BlockPos(39,-60,3),new BlockPos(42,-60,-3),new BlockPos(35,-60,-5));
    public static boolean repair(ServerLevel world){
        var destinations=new ArrayList<>(TutorialNature.SECOND.stream().map(TutorialNature.Resource::pos).toList());destinations.add(TutorialNature.DARK_RESIN);
        if(!world.hasChunkAt(TutorialNature.DARK_LIGHT)||OLD.stream().anyMatch(p->!world.hasChunkAt(p)))return false;
        var moves=new LinkedHashMap<BlockPos,BlockState>();
        for(int i=0;i<OLD.size();i++){
            var state=world.getBlockState(OLD.get(i));var expected=i<6?TutorialNature.SECOND.get(i).block():Pines.LOG;
            if(!state.is(expected))continue;
            if(!world.isEmptyBlock(destinations.get(i)))return false;
            moves.put(OLD.get(i),state);
        }
        var light=world.getBlockState(TutorialNature.DARK_LIGHT);
        if(!light.is(Blocks.DARK_OAK_PLANKS)&&!light.is(Blocks.GLOWSTONE))return false;
        if(moves.isEmpty()&&light.is(Blocks.GLOWSTONE))return true;
        try{
            var folder=world.getServer().getWorldPath(LevelResource.ROOT).resolve("primitive-tutorial-backups/0.28.32");Files.createDirectories(folder);var backup=folder.resolve("dark-entrance.dat");
            if(!Files.exists(backup)){
                var positions=new LinkedHashSet<>(OLD);positions.addAll(destinations);positions.add(TutorialNature.DARK_LIGHT);
                var blocks=new ListTag();for(var at:positions){var saved=new CompoundTag();saved.putInt("X",at.getX());saved.putInt("Y",at.getY());saved.putInt("Z",at.getZ());saved.put("State",NbtUtils.writeBlockState(world.getBlockState(at)));blocks.add(saved);}
                var saved=new CompoundTag();saved.put("Blocks",blocks);NbtIo.writeCompressed(saved,backup);
            }
        }catch(Exception e){PrimitiveSurvival.LOGGER.error("Could not back up tutorial entrance; update deferred",e);return false;}
        for(int i=0;i<OLD.size();i++){var state=moves.get(OLD.get(i));if(state!=null){world.setBlock(OLD.get(i),Blocks.AIR.defaultBlockState(),3);world.setBlock(destinations.get(i),state,3);}}
        world.setBlock(TutorialNature.DARK_LIGHT,Blocks.GLOWSTONE.defaultBlockState(),3);return true;
    }
}
