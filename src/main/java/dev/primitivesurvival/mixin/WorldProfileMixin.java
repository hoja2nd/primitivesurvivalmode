package dev.primitivesurvival.mixin;

import com.mojang.serialization.Dynamic;
import com.mojang.serialization.Lifecycle;
import dev.primitivesurvival.difficulty.PrimitiveDifficulty.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(PrimaryLevelData.class)
public abstract class WorldProfileMixin implements WorldProfile {
    @Unique private volatile Profile primitive$profile;
    @Override public Profile primitive$profile(){return primitive$profile;}
    @Override public void primitive$initialize(Profile profile){
        if(primitive$profile!=null)return;
        var data=(PrimaryLevelData)(Object)this;
        data.setDifficulty(profile.choice().base);
        data.setDifficultyLocked(true);
        primitive$profile=profile;
    }

    @Inject(method="parse",at=@At("RETURN"))
    private static void primitive$read(Dynamic<?> input, LevelSettings settings, PrimaryLevelData.SpecialWorldProperty type,
            Lifecycle lifecycle, CallbackInfoReturnable<PrimaryLevelData> cir){
        var profile=input.get("primitive_survival:profile");
        var choice=profile.get("difficulty").asString().result();
        if(choice.isPresent()) ((WorldProfile)cir.getReturnValue()).primitive$initialize(
            new Profile(Era.valueOf(profile.get("era").asString("ANCIENT")),Choice.valueOf(choice.get())));
    }
    @Inject(method="createTag",at=@At("RETURN"))
    private void primitive$save(CallbackInfoReturnable<CompoundTag> cir){
        if(primitive$profile==null)return;
        var profile=new CompoundTag();
        profile.putString("era",primitive$profile.era().name());
        profile.putString("difficulty",primitive$profile.choice().name());
        cir.getReturnValue().put("primitive_survival:profile",profile);
    }
    @Inject(method={"setDifficulty","setDifficultyLocked"},at=@At("HEAD"),cancellable=true)
    private void primitive$immutable(CallbackInfo ci){if(primitive$profile!=null)ci.cancel();}
}
