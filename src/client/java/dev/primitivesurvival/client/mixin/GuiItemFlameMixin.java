package dev.primitivesurvival.client.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.GuiFlameFrame;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.*;
@Mixin(ItemStackRenderState.class)
public abstract class GuiItemFlameMixin {
    @Shadow ItemDisplayContext displayContext;
    @WrapMethod(method="submit")
    private void primitive$iconUp(PoseStack pose,SubmitNodeCollector collector,int light,int overlay,int outline,Operation<Void> original){
        if(displayContext!=ItemDisplayContext.GUI){original.call(pose,collector,light,overlay,outline);return;}
        var previous=GuiFlameFrame.push(pose.last().pose());try{original.call(pose,collector,light,overlay,outline);}finally{GuiFlameFrame.restore(previous);}
    }
}
