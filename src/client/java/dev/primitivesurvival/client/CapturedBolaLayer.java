package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Ties follow the two real hind-leg bones and disappear on release, expiration or taming. */
public final class CapturedBolaLayer extends RenderLayer<EquineRenderState,EntityModel<EquineRenderState>> {
    public static final Identifier TEXTURE=Identifier.parse("primitive_survival:textures/entity/bola_binding.png");
    private final ModelPart loop,bridge;
    public CapturedBolaLayer(RenderLayerParent<EquineRenderState,EntityModel<EquineRenderState>> parent){
        super(parent);var mesh=new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("rope",CubeListBuilder.create().texOffs(0,0).addBox(-2.3F,5,-2.3F,4.6F,.65F,.5F).texOffs(0,0).addBox(-2.3F,5,1.8F,4.6F,.65F,.5F).texOffs(0,0).addBox(-2.3F,5,-1.8F,.5F,.65F,3.6F).texOffs(0,0).addBox(1.8F,5,-1.8F,.5F,.65F,3.6F).texOffs(0,0).addBox(-.6F,4.5F,-2.7F,1.2F,1.4F,.8F).texOffs(0,10).addBox(-.65F,5.8F,-2.6F,1.3F,1.8F,1.3F),PartPose.ZERO);loop=LayerDefinition.create(mesh,16,16).bakeRoot();
        var connecting=new MeshDefinition();connecting.getRoot().addOrReplaceChild("cord",CubeListBuilder.create().texOffs(0,0).addBox(-3,19.2F,7.7F,6,.5F,.5F).texOffs(0,10).addBox(-.75F,19.7F,7.3F,1.5F,1.8F,1.5F),PartPose.ZERO);bridge=LayerDefinition.create(connecting,16,16).bakeRoot();
    }
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,EquineRenderState state,float yaw,float pitch){
        if(((MountVisualState)state).primitive$capturePhase()!=1)return;
        for(String name:new String[]{"right_hind_leg","left_hind_leg"}){
            pose.pushPose();getParentModel().root().getChild(name).translateAndRotate(pose);pose.translate((name.startsWith("right")?1.0:-1.0)/16,0,1.0/16);
            collector.submitModelPart(loop,pose,RenderTypes.entityCutout(TEXTURE),light,OverlayTexture.NO_OVERLAY,null,-1,state.outlineColor);pose.popPose();
        }
        collector.submitModelPart(bridge,pose,RenderTypes.entityCutout(TEXTURE),light,OverlayTexture.NO_OVERLAY,null,-1,state.outlineColor);
    }
}
