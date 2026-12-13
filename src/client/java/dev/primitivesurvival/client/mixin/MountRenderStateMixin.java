package dev.primitivesurvival.client.mixin;
import dev.primitivesurvival.client.MountVisualState;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import org.spongepowered.asm.mixin.*;
@Mixin({EquineRenderState.class,net.minecraft.client.renderer.entity.state.CamelRenderState.class})
public abstract class MountRenderStateMixin implements MountVisualState {
    @Unique private boolean primitive$walkingHead;
    @Override public boolean primitive$slowWalkHead(){return primitive$walkingHead;}
    @Override public void primitive$slowWalkHead(boolean value){primitive$walkingHead=value;}
    @Unique private boolean primitive$rope;
    @Unique private int primitive$kind;
    @Override public boolean primitive$ropeBridle(){return primitive$rope;}
    @Override public void primitive$ropeBridle(boolean value){primitive$rope=value;}
    @Override public int primitive$ropeModel(){return primitive$kind;}
    @Override public void primitive$ropeModel(int value){primitive$kind=value;}
    @Unique private int primitive$capture;
    @Unique private boolean primitive$bags;
    @Override public int primitive$capturePhase(){return primitive$capture;}
    @Override public void primitive$capturePhase(int phase){primitive$capture=phase;}
    @Override public boolean primitive$saddleBags(){return primitive$bags;}
    @Override public void primitive$saddleBags(boolean value){primitive$bags=value;}
}
