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

/** Opaque pockets on the actual body bone, joined to the native saddle by continuous leather straps. */
public final class SaddleBagLayer extends RenderLayer<EquineRenderState,EntityModel<EquineRenderState>> {
    public static final Identifier TEXTURE=Identifier.parse("primitive_survival:textures/entity/saddle_bags.png");
    private final ModelPart bags;
    public SaddleBagLayer(RenderLayerParent<EquineRenderState,EntityModel<EquineRenderState>> parent){super(parent);bags=mesh().bakeRoot();}
    public static LayerDefinition mesh(){
        var mesh=new MeshDefinition();
        for(int side:new int[]{-1,1}){
            float x=side<0?-9:5.2F;
            mesh.getRoot().addOrReplaceChild("bag_"+side,CubeListBuilder.create().texOffs(0,0).addBox(x,-5.5F,-7,3.8F,7,6).texOffs(0,15).addBox(x-.15F,-5.8F,-7.2F,4.1F,1.8F,6.4F).texOffs(28,0).addBox(side<0?x-.3F:x+3.8F,-3.8F,-4.5F,.3F,2,1.2F),PartPose.ZERO);
            mesh.getRoot().addOrReplaceChild("strap_"+side,CubeListBuilder.create().texOffs(0,0).addBox(side<0?-5.6F:5F,-8.6F,-6.8F,.6F,3.8F,1.6F),PartPose.ZERO);
        }
        mesh.getRoot().addOrReplaceChild("saddle_bridge",CubeListBuilder.create().texOffs(0,0).addBox(-5.5F,-8.9F,-7,11,.5F,2),PartPose.ZERO);
        return LayerDefinition.create(mesh,32,32);
    }
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,EquineRenderState state,float yaw,float pitch){
        if(!((MountVisualState)state).primitive$saddleBags()||state.saddle.isEmpty())return;
        pose.pushPose();getParentModel().root().translateAndRotate(pose);getParentModel().root().getChild("body").translateAndRotate(pose);
        collector.submitModelPart(bags,pose,RenderTypes.entityCutout(TEXTURE),light,OverlayTexture.NO_OVERLAY,null,-1,state.outlineColor);pose.popPose();
    }
}
