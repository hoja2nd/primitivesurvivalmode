package dev.primitivesurvival.storage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
public final class LargePots {
    /** Retire only known barbarian stock/work positions; preserve every existing stored item. */
    public static boolean migrateBarbarianCamp(net.minecraft.server.level.ServerLevel world,dev.primitivesurvival.tribes.CampLedger.Camp camp){
        boolean complete=true;
        for(var at:camp.sites().places().getOrDefault("stock",java.util.List.of())){
            if(world.getChunkSource().getChunkNow(at.getX()>>4,at.getZ()>>4)==null){complete=false;continue;}
            var state=world.getBlockState(at);if(!state.is(net.minecraft.world.level.block.Blocks.BARREL)&&!state.is(net.minecraft.world.level.block.Blocks.CHEST))continue;
            if(world.getBlockEntity(at) instanceof Container old){var items=java.util.stream.IntStream.range(0,old.getContainerSize()).mapToObj(i->old.getItem(i).copy()).toList();old.clearContent();world.setBlock(at,net.minecraft.world.level.block.Blocks.DECORATED_POT.defaultBlockState(),3);var target=(Container)world.getBlockEntity(at);for(var stack:items){var moving=stack.copy();MaterialPouch.insert(target,moving);if(!moving.isEmpty())net.minecraft.world.Containers.dropItemStack(world,at.getX()+.5,at.getY()+.5,at.getZ()+.5,moving);}}
        }
        var fire=camp.sites().first("fire",camp.home());var facing=net.minecraft.core.Direction.getApproximateNearest(camp.home().getX()-fire.getX(),0,camp.home().getZ()-fire.getZ());
        for(var at:camp.sites().places().getOrDefault("workshop",java.util.List.of())){var block=at.relative(facing.getOpposite());if(world.getChunkSource().getChunkNow(block.getX()>>4,block.getZ()>>4)==null){complete=false;continue;}if(world.getBlockState(block).is(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE))world.setBlock(block,net.minecraft.world.level.block.Blocks.COBBLESTONE_SLAB.defaultBlockState(),3);}
        return complete;
    }
    public static InteractionResult open(Level world,BlockPos at,net.minecraft.world.entity.player.Player player){
        if(!(world.getBlockEntity(at) instanceof DecoratedPotBlockEntity pot))return InteractionResult.PASS;
        if(player instanceof ServerPlayer p&&p.openMenu(new SimpleMenuProvider((id,inventory,owner)->ChestMenu.threeRows(id,inventory,pot),Component.translatable("block.minecraft.decorated_pot"))).isPresent())world.playSound(null,at,net.minecraft.sounds.SoundEvents.DECORATED_POT_HIT,net.minecraft.sounds.SoundSource.BLOCKS,1,1);
        return InteractionResult.SUCCESS;
    }
}
