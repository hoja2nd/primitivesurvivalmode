package dev.primitivesurvival.test.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.*;
import org.joml.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Test-only observation of the actual native GUI submission, excluded from the distribution. */
@Mixin(HeldCandleFlame.class)
public abstract class GuiFlameProbeMixin {
    @Inject(method="placeAt",at=@At("HEAD"))
    private static void before(PoseStack p,float phase,boolean first,Matrix4fc active,Matrix4fc camera,Vector3fc root,float width,float height,CallbackInfo ci){dev.primitivesurvival.test.InventoryFlameClientTest.probeBefore(p,root);}
    @Inject(method="placeAt",at=@At("TAIL"))
    private static void after(PoseStack p,float phase,boolean first,Matrix4fc active,Matrix4fc camera,Vector3fc root,float width,float height,CallbackInfo ci){dev.primitivesurvival.test.InventoryFlameClientTest.probeAfter(p,root);}
}
