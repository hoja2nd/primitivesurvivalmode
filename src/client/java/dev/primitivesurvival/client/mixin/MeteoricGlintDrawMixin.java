package dev.primitivesurvival.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.primitivesurvival.client.MeteoricArmorGlint;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.spongepowered.asm.mixin.Mixin;

/** Scope the optional Iris binding override to the actual submitted etched armor draw, never other entities. */
@Mixin(PreparedRenderType.class)
public abstract class MeteoricGlintDrawMixin {
    @WrapMethod(method="draw")
    private void primitive$foilScope(StagedVertexBuffer.ExecuteInfo info,RenderPass pass,RenderPipeline pipeline,Operation<Void> original){
        if(!MeteoricArmorGlint.enhancedName(((PreparedRenderType)(Object)this).name())){original.call(info,pass,pipeline);return;}
        boolean previous=MeteoricArmorGlint.drawing();MeteoricArmorGlint.drawing(true);
        try{original.call(info,pass,pipeline);}finally{MeteoricArmorGlint.drawing(previous);}
    }
}
