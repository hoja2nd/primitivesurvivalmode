package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.primitivesurvival.client.MeteoricArmorGlint;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.spongepowered.asm.mixin.Mixin;

/** Scope the optional Iris binding override to etched gear and gems. */
@Mixin(PreparedRenderType.class)
public abstract class MeteoricGlintDrawMixin {
    @WrapMethod(method="draw")
    private void primitive$foilScope(StagedVertexBuffer.ExecuteInfo info,RenderPass pass,RenderPipeline pipeline,Operation<Void> original){
        var sampler=MeteoricArmorGlint.samplerFor(((PreparedRenderType)(Object)this).name());
        if(sampler==null){original.call(info,pass,pipeline);return;}
        var previous=MeteoricArmorGlint.drawing();MeteoricArmorGlint.drawing(sampler);
        try{original.call(info,pass,pipeline);}finally{MeteoricArmorGlint.drawing(previous);}
    }
}
