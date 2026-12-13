package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.camel.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.CamelRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public final class CamelRopeBridleLayer extends RenderLayer<CamelRenderState,CamelModel> {
    public static final Identifier TEXTURE=Identifier.parse("primitive_survival:textures/entity/camel_rope_bridle.png");
    public static final class Model extends CamelSaddleModel {
        public Model(ModelPart root){super(root);}
        @Override public void setupAnim(CamelRenderState state){super.setupAnim(state);root().getAllParts().forEach(part->part.skipDraw=true);var head=root().getChild("body").getChild("head");head.getChild("bridle").skipDraw=false;head.getChild("reins").skipDraw=false;}
    }
    private final Model model=new Model(CamelSaddleModel.createSaddleLayer().bakeRoot());
    public CamelRopeBridleLayer(RenderLayerParent<CamelRenderState,CamelModel> parent){super(parent);}
    public static void nativeBridle(CamelSaddleModel model,CamelRenderState state){
        if(model instanceof Model)return;boolean rope=state instanceof MountVisualState visual&&visual.primitive$ropeBridle();var head=model.root().getChild("body").getChild("head");head.getChild("bridle").visible=!rope;head.getChild("reins").visible=!rope&&state.isRidden;
    }
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,CamelRenderState state,float yaw,float pitch){
        if(!((MountVisualState)state).primitive$ropeBridle()||state.isBaby)return;
        collector.submitModel(model,state,pose,RenderTypes.entityCutout(TEXTURE),light,OverlayTexture.NO_OVERLAY,state.outlineColor);
    }
}
