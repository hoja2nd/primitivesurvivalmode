package dev.primitivesurvival.client;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
/** A lower-body rope loop and two weights, scaled to the actual entity bounds. */
public final class BolaBindingVisual {
    private static final ModelPart ROPE=mesh();
    private static ModelPart mesh(){var mesh=new MeshDefinition();mesh.getRoot().addOrReplaceChild("binding",CubeListBuilder.create().texOffs(0,0).addBox(-8,0,-8,16,.6F,.5F).texOffs(0,0).addBox(-8,0,7.5F,16,.6F,.5F).texOffs(0,0).addBox(-8,0,-7.5F,.5F,.6F,15).texOffs(0,0).addBox(7.5F,0,-7.5F,.5F,.6F,15).texOffs(0,0).addBox(-8,1,-8,16,.6F,.5F).texOffs(0,10).addBox(-3,-1,-9,2,2,2).texOffs(0,10).addBox(2,-2,-9,2,2,2),PartPose.ZERO);return LayerDefinition.create(mesh,16,16).bakeRoot();}
    public static void submit(EntityRenderState state,PoseStack pose,SubmitNodeCollector collector){if(!((BolaVisualState)state).primitive$bolaBound()||state.isInvisible)return;pose.pushPose();pose.translate(0,Math.max(.12,state.boundingBoxHeight*.18),0);float width=Math.max(.25F,state.boundingBoxWidth*1.05F);pose.scale(width,1,width);collector.submitModelPart(ROPE,pose,RenderTypes.entityCutout(CapturedBolaLayer.TEXTURE),state.lightCoords,OverlayTexture.NO_OVERLAY,null,-1,state.outlineColor);pose.popPose();}
}
