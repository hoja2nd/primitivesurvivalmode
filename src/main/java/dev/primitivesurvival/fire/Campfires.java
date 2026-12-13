package dev.primitivesurvival.fire;
import dev.primitivesurvival.Embers;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
/** Native campfire body/BE/cooking/water behavior with deliberate unlit placement. */
public final class Campfires {
    public static Item ITEM;
    public static void initialize(){var id=Identifier.parse("primitive_survival:campfire");ITEM=Registry.register(BuiltInRegistries.ITEM,id,new BlockItem(Blocks.CAMPFIRE,new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).useBlockDescriptionPrefix()){
        @Override protected BlockState getPlacementState(BlockPlaceContext context){var s=super.getPlacementState(context);return s==null?null:s.setValue(CampfireBlock.LIT,false);}
    });}
    public static boolean ignition(ItemStack s){long now=dev.primitivesurvival.fire.LightingClock.now();return Embers.is(s)||Lanterns.is(s)&&Lanterns.burning(s,now)||Torches.ignition(s,now)||s.is(Items.TORCH);}
    public static InteractionResult ignite(ItemStack source,BlockState state,Level w,BlockPos at,Player p){
        if(!state.is(Blocks.CAMPFIRE)||state.getValue(CampfireBlock.LIT)||state.getValue(CampfireBlock.WATERLOGGED)||!ignition(source))return InteractionResult.PASS;
        if(!w.isClientSide()&&!w.getBlockState(at).getValue(CampfireBlock.LIT)){w.setBlock(at,state.setValue(CampfireBlock.LIT,true),3);w.playSound(null,at,SoundEvents.FIRECHARGE_USE,SoundSource.BLOCKS,1,1);w.gameEvent(p,net.minecraft.world.level.gameevent.GameEvent.BLOCK_CHANGE,at);if(Embers.is(source))source.consume(1,p);}
        return InteractionResult.SUCCESS;
    }
}
