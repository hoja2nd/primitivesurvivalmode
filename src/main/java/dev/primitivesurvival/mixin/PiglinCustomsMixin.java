package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.PiglinMarket;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.monster.piglin.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(PiglinAi.class)
public abstract class PiglinCustomsMixin {
    @Inject(method="findNearestValidAttackTarget",at=@At("RETURN"),cancellable=true)
    private static void primitive$tribes(ServerLevel level,Piglin pig,
            CallbackInfoReturnable<java.util.Optional<? extends net.minecraft.world.entity.LivingEntity>> cir) {
        if(cir.getReturnValue().isEmpty()) cir.setReturnValue(PiglinMarket.unarmoredTribesperson(pig));
    }
    @Inject(method="isBarterCurrency",at=@At("HEAD"),cancellable=true)
    private static void primitive$noBarter(ItemStack stack,CallbackInfoReturnable<Boolean> cir){cir.setReturnValue(false);}
    @Inject(method="wantsToPickup",at=@At("HEAD"),cancellable=true)
    private static void primitive$leaveGold(Piglin pig,ItemStack stack,CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(Items.GOLD_INGOT)) cir.setReturnValue(false);
    }
    @Inject(method="maybeRetaliate",at=@At("HEAD"),cancellable=true)
    private static void primitive$coexist(ServerLevel level,AbstractPiglin pig,net.minecraft.world.entity.LivingEntity attacker,CallbackInfo ci) {
        if (attacker.getType()==net.minecraft.world.entity.EntityTypes.BLAZE &&
            level.structureManager().getStructureWithPieceAt(attacker.blockPosition(),
                s->s.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.FORTRESS)).isValid()) ci.cancel();
    }
    @Inject(method="angerNearbyPiglins",at=@At("TAIL"))
    private static void primitive$protect(ServerLevel level,Player player,boolean sight,CallbackInfo ci) {
        if (player instanceof ServerPlayer server) PiglinMarket.anger(level,server,player.getBoundingBox(),sight);
    }
}
