package dev.primitivesurvival.mixin;
import dev.primitivesurvival.tribes.Tribes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(SpawnPlacements.class)
public abstract class NaturalSpawnMixin {
    @Inject(method="checkSpawnRules",at=@At("RETURN"),cancellable=true)
    private static <T extends Entity> void primitive$spacing(EntityType<T> type,ServerLevelAccessor world,EntitySpawnReason reason,BlockPos pos,RandomSource random,CallbackInfoReturnable<Boolean> cir){
        if (cir.getReturnValue() && !dev.primitivesurvival.dimensions.NetherPopulation.hasRoom(world.getLevel(),type,reason,pos,random))
            cir.setReturnValue(false);
    }
    @Inject(method="checkSpawnRules",at=@At("HEAD"),cancellable=true)
    private static <T extends Entity> void primitive$fantasy(EntityType<T> type,ServerLevelAccessor world,EntitySpawnReason reason,BlockPos pos,RandomSource random,CallbackInfoReturnable<Boolean> cir){
        boolean natural=reason==EntitySpawnReason.NATURAL||reason==EntitySpawnReason.CHUNK_GENERATION;
        var profile=dev.primitivesurvival.entities.AnimalAIConfig.get(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        if(natural&&profile!=null&&profile.has("territorial")&&world.getLevel().getServer().isSameThread()&&!dev.primitivesurvival.tribes.CampTerritories.clear(world.getLevel(),net.minecraft.world.phys.Vec3.atBottomCenterOf(pos),profile.warn()+type.getDimensions().width()/2+2)){cir.setReturnValue(false);return;}
        if(dev.primitivesurvival.dimensions.DimensionRules.deny(world.getLevel(),type,reason)){cir.setReturnValue(false);return;}
        if(dev.primitivesurvival.dimensions.DimensionRules.allowed(world.getLevel(),type)){
            if(natural && type==EntityTypes.ENDERMAN && world.getLevel().dimension()==net.minecraft.world.level.Level.NETHER
                && !world.getBiome(pos).is(net.minecraft.world.level.biome.Biomes.WARPED_FOREST))cir.setReturnValue(false);
            return;
        }
        if(type.getCategory()==MobCategory.MONSTER&&dev.primitivesurvival.difficulty.PrimitiveDifficulty.active(world.getLevel())){cir.setReturnValue(false);return;}
        if(!Tribes.fantasySpawnAllowed(type,reason)||!dev.primitivesurvival.entities.Wildlife.naturalSpawnAllowed(type,reason)||natural&&type==EntityTypes.GLOW_SQUID)cir.setReturnValue(false);
    }
}
