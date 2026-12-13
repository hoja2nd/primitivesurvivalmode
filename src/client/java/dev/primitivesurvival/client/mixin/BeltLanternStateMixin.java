package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.BeltLanternVisualState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.*;
@Mixin(AvatarRenderState.class)
public abstract class BeltLanternStateMixin implements BeltLanternVisualState {
    @Unique private boolean primitive$beltLit;
    @Unique private float primitive$beltX=180,primitive$beltZ;
    public boolean primitive$beltLit(){return primitive$beltLit;}public void primitive$beltLit(boolean lit){primitive$beltLit=lit;}
    public float primitive$beltX(){return primitive$beltX;}public float primitive$beltZ(){return primitive$beltZ;}
    public void primitive$beltAngles(float x,float z){primitive$beltX=x;primitive$beltZ=z;}
}
