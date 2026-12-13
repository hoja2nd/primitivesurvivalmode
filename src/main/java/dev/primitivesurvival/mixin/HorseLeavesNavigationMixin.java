package dev.primitivesurvival.mixin;

import dev.primitivesurvival.mounts.Mounts;
import dev.primitivesurvival.world.Foliage;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** Native leaf nodes already pass through; resolve their destination to the real ground too. */
@Mixin(GroundPathNavigation.class)
public abstract class HorseLeavesNavigationMixin extends PathNavigation {
    protected HorseLeavesNavigationMixin(Mob mob,Level level){super(mob,level);}
    private boolean primitive$mountLeaves(BlockState state){return mob instanceof AbstractHorse horse&&Mounts.supports(horse)&&Foliage.leaves(state);}
    @Redirect(method="findSurfacePosition",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/state/BlockState;isAir()Z"))
    private boolean primitive$skipLeafDestination(BlockState state){return primitive$mountLeaves(state)||state.isAir();}
    @Redirect(method="findSurfacePosition",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/state/BlockState;isSolid()Z"))
    private boolean primitive$stopBelowCanopy(BlockState state){return !primitive$mountLeaves(state)&&state.isSolid();}
}
