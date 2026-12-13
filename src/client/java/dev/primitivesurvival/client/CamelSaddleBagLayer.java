package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.camel.CamelModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.CamelRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Reuse the existing leather pockets on the animated native camel body. */
public final class CamelSaddleBagLayer extends RenderLayer<CamelRenderState,CamelModel> {
    private final ModelPart bags=SaddleBagLayer.mesh().bakeRoot();
    public CamelSaddleBagLayer(RenderLayerParent<CamelRenderState,CamelModel> parent){super(parent);}
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,CamelRenderState state,float yaw,float pitch){
        if(!((MountVisualState)state).primitive$saddleBags()||state.saddle.isEmpty()||state.isBaby)return;
        pose.pushPose();getParentModel().root().translateAndRotate(pose);getParentModel().root().getChild("body").translateAndRotate(pose);
        pose.translate(0,-.2,-.3);pose.scale(1.45F,1,1);
        collector.submitModelPart(bags,pose,RenderTypes.entityCutout(SaddleBagLayer.TEXTURE),light,OverlayTexture.NO_OVERLAY,null,-1,state.outlineColor);pose.popPose();
    }
}
