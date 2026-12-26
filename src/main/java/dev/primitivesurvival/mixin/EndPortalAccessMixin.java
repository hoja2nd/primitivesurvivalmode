package dev.primitivesurvival.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndPortalBlock.class)
public abstract class EndPortalAccessMixin extends BaseEntityBlock {
    protected EndPortalAccessMixin(Properties properties){super(properties);}

    // A dormant passage must not drop a player into the lava pit of a pre-0.31.29 stronghold.
    // Use the native portal surface only for blocked players, never for the return trip.
    @Override protected VoxelShape getCollisionShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){
        if(context instanceof EntityCollisionContext entity&&entity.getEntity() instanceof Player p
                &&p.level().dimension()!=Level.END&&!p.isCreative()&&!p.isSpectator())
            return state.getShape(level,pos);
        return super.getCollisionShape(state,level,pos,context);
    }

    // Deny contact before vanilla would rebuild the arrival platform, including saved portals.
    @Inject(method="getPortalDestination",at=@At("HEAD"),cancellable=true)
    private void primitive$entry(ServerLevel level,Entity entity,BlockPos pos,CallbackInfoReturnable<TeleportTransition> cir){
        if(level.dimension()!=Level.END&&entity instanceof ServerPlayer player&&!player.isCreative()&&!player.isSpectator())
            cir.setReturnValue(null);
    }
}
