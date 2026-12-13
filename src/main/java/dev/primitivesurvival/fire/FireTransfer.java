package dev.primitivesurvival.fire;

import dev.primitivesurvival.*;
import dev.primitivesurvival.furnace.FurnaceAccess;
import dev.primitivesurvival.furnace.PrimitiveFurnaces;
import dev.primitivesurvival.metallurgy.FacilityBlockEntity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Existing torch deadlines, ember storage and furnace combustion own transferred fire. */
public final class FireTransfer {
    public static void initialize(){UseBlockCallback.EVENT.register(FireTransfer::use);}
    private static boolean lit(Level world,BlockPos at){
        var state=world.getBlockState(at);
        if(!state.hasProperty(BlockStateProperties.LIT)||!state.getValue(BlockStateProperties.LIT)||state.hasProperty(BlockStateProperties.WATERLOGGED)&&state.getValue(BlockStateProperties.WATERLOGGED))return false;
        if(state.getBlock() instanceof CampfireBlock)return true;
        var be=world.getBlockEntity(at);
        if(world.isClientSide())return be instanceof FacilityBlockEntity||be instanceof FurnaceBlockEntity||be instanceof Lanterns.LanternEntity;
        return be instanceof FacilityBlockEntity hearth&&hearth.burn>0||be instanceof FurnaceBlockEntity furnace&&PrimitiveFurnaces.burning(furnace)||be instanceof Lanterns.LanternEntity lamp&&Lanterns.burning(lamp.stack(),LightingClock.now());
    }
    private static void sound(ServerLevel world,BlockPos at,Player player){world.playSound(null,at,SoundEvents.FIRECHARGE_USE,SoundSource.BLOCKS,1,1);world.gameEvent(player,net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE,at);}
    public static InteractionResult use(Player player,Level world,InteractionHand hand,BlockHitResult hit){
        if(player.isSpectator()||!player.isAlive())return InteractionResult.PASS;
        var source=player.getItemInHand(hand);var at=hit.getBlockPos();var state=world.getBlockState(at);
        if(source.is(dev.primitivesurvival.dimensions.NetherFlask.BOTTLE)&&lit(world,at)){
            if(world instanceof ServerLevel server)dev.primitivesurvival.dimensions.NetherFlask.light(server,player,hand);
            return InteractionResult.SUCCESS;
        }
        if(source.is(ModItems.UNLIT_TORCH)&&lit(world,at)){
            if(world instanceof ServerLevel server){
                var torch=Torches.igniteUnlit(source,LightingClock.now());
                source.shrink(1);if(source.isEmpty())player.setItemInHand(hand,torch);else if(!player.getInventory().add(torch))player.spawnAtLocation(server,torch);
                player.inventoryMenu.broadcastChanges();sound(server,at,player);
            }
            return InteractionResult.SUCCESS;
        }
        var target=world.getBlockEntity(at);
        if(!Torches.ignition(source,LightingClock.now())||!state.hasProperty(BlockStateProperties.LIT)||state.getValue(BlockStateProperties.LIT)||!(target instanceof FacilityBlockEntity||target instanceof FurnaceBlockEntity))return InteractionResult.PASS;
        if(!(world instanceof ServerLevel server))return InteractionResult.SUCCESS;
        Container container=(Container)target;int[] slots=target instanceof FacilityBlockEntity hearth?java.util.stream.IntStream.range(FacilityBlockEntity.EMBER,hearth.fuelEnd()).toArray():PrimitiveFurnaces.FUEL_SLOTS;
        int empty=-1,ember=-1;
        boolean hasFuel=false;
        for(int slot:slots){
            var stack=container.getItem(slot);
            if(stack.isEmpty()){
                if(empty<0)empty=slot;
            }else if(Embers.is(stack)){
                ember=slot;
            }else if(!hasFuel){
                hasFuel=target instanceof FacilityBlockEntity hearth?hearth.fuel(stack):((FurnaceAccess)target).primitive$duration(server,stack)>0;
            }
        }
        if(!hasFuel||empty<0)return InteractionResult.FAIL;
        if(ember<0){ember=empty;container.setItem(ember,new ItemStack(ModItems.EMBER));}
        Embers.resume(container.getItem(ember),server);container.setChanged();
        if(target instanceof FacilityBlockEntity hearth)FacilityBlockEntity.tick(server,at,state,hearth);else PrimitiveFurnaces.tick(server,at,state,(FurnaceBlockEntity)target);
        player.inventoryMenu.broadcastChanges();sound(server,at,player);return InteractionResult.SUCCESS;
    }
}
