package dev.primitivesurvival.tutorial;

import dev.primitivesurvival.*;
import dev.primitivesurvival.metallurgy.*;
import java.nio.file.*;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.LevelResource;

/** A backed-up, one-time correction of only the four authored hearths in existing course saves. */
public final class TutorialHearthRepair {
    // Called only on the first tick of pre-v3 block data at an authored tutorial hearth.
    public static void removeOldBlooms(FacilityBlockEntity be){
        if(!be.getBlockPos().equals(TutorialFinale.HEARTHS.get(2))||!be.selected.equals("primitive_survival:refine_bloom")
            ||!be.large()||be.progress!=0||be.batch!=1)return;
        var bloom=new ItemStack(ModItems.IRON_BLOOM);
        for(int slot=0;slot<9;slot++){
            if(!be.getItem(FacilityBlockEntity.outputSlot(slot)).isEmpty())return;
            var stack=be.getItem(slot);
            if(slot==0||slot==1||slot==3){
                if(stack.getCount()!=1||!ItemStack.isSameItemSameComponents(stack,bloom))return;
            }else if(!stack.isEmpty())return;
        }
        for(int slot:new int[]{0,1,3})be.setItem(slot,ItemStack.EMPTY);
        be.batch=0;
        be.setChanged();
    }

    public static boolean repair(ServerLevel world,int index){
        var at=TutorialFinale.HEARTHS.get(index);if(!world.hasChunkAt(at))return false;
        if(!(world.getBlockEntity(at) instanceof FacilityBlockEntity be)||!world.getBlockState(at).is(Facilities.BLOCKS[Facilities.LARGE]))return false;
        var state=world.getBlockState(at);boolean direction=state.getValue(BlockStateProperties.HORIZONTAL_FACING)!=Direction.SOUTH;
        int empty=-1;for(int i=10;i<be.fuelEnd();i++)if(be.getItem(i).isEmpty()){empty=i;break;}
        if(be.emberSlot()<0&&empty<0)return false;
        boolean ember=be.emberSlot()<0&&empty>=0;if(!direction&&!ember)return true;
        try{
            var folder=world.getServer().getWorldPath(LevelResource.ROOT).resolve("primitive-tutorial-backups/0.28.31");Files.createDirectories(folder);var backup=folder.resolve("hearth-"+index+".dat");
            if(!Files.exists(backup)){var saved=be.saveWithFullMetadata(world.registryAccess());saved.put("OriginalBlockState",NbtUtils.writeBlockState(state));NbtIo.writeCompressed(saved,backup);}
        }catch(Exception e){PrimitiveSurvival.LOGGER.error("Could not back up tutorial hearth; repair deferred",e);return false;}
        if(direction)world.setBlock(at,state.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH),3);
        if(ember){var fire=new ItemStack(ModItems.EMBER);if(be.burn>0)Embers.maintain(fire);else Embers.resume(fire,world);be.setItem(empty,fire);}
        be.setChanged();return true;
    }
}
