package dev.primitivesurvival.mixin;

import dev.primitivesurvival.dimensions.PiglinMarket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractPiglin.class)
public abstract class PiglinPartnerMixin implements PiglinMarket.Partner {
    @Unique private PiglinMarket.Inventory primitive$goods;
    @Override public PiglinMarket.Inventory primitive$inventory() {
        if (primitive$goods==null) primitive$goods=new PiglinMarket.Inventory((AbstractPiglin)(Object)this);
        return primitive$goods;
    }
    @Inject(method="addAdditionalSaveData",at=@At("TAIL"))
    private void primitive$store(ValueOutput out,CallbackInfo ci){primitive$inventory().save(out);}
    @Inject(method="readAdditionalSaveData",at=@At("TAIL"))
    private void primitive$load(ValueInput in,CallbackInfo ci){primitive$inventory().load(in);}
    @Inject(method="customServerAiStep",at=@At("TAIL"))
    private void primitive$garden(ServerLevel level,CallbackInfo ci) {
        var pig=(AbstractPiglin)(Object)this;
        if ((pig.tickCount+pig.getId())%80==0 && pig.hasHome() && primitive$inventory().trader==null
            && level.dimension()==net.minecraft.world.level.Level.NETHER)
            dev.primitivesurvival.dimensions.NetherPopulation.returnToPost(pig);
        if (pig.isAdult() && (pig.tickCount+pig.getId())%200==0 && pig.getTarget()==null
            && primitive$inventory().trader==null) dev.primitivesurvival.dimensions.DimensionStructures.garden(level,pig);
    }
}
