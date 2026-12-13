package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.equine.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Exact native saddle head parts and animation; only their native pixels are recolored hemp. */
public final class RopeBridleLayer extends RenderLayer<EquineRenderState,EntityModel<EquineRenderState>> {
    public static final Identifier TEXTURE=Identifier.parse("primitive_survival:textures/entity/horse_rope_bridle.png");
    public static final String[] PARTS={"left_saddle_mouth","right_saddle_mouth","left_saddle_line","right_saddle_line","head_saddle","mouth_saddle_wrap"};
    public static final class Model extends EquineSaddleModel {
        public Model(ModelPart root){super(root);}
        @Override public void setupAnim(EquineRenderState state){super.setupAnim(state);root().getAllParts().forEach(part->part.skipDraw=true);var head=root().getChild("head_parts");for(var name:PARTS)head.getChild(name).skipDraw=false;}
    }
    private final Model[] models={new Model(EquineSaddleModel.createSaddleLayer().apply(MeshTransformer.scaling(1.1F)).bakeRoot()),new Model(DonkeyModel.createSaddleLayer(DonkeyModel.DONKEY_SCALE).bakeRoot()),new Model(DonkeyModel.createSaddleLayer(DonkeyModel.MULE_SCALE).bakeRoot())};
    public RopeBridleLayer(RenderLayerParent<EquineRenderState,EntityModel<EquineRenderState>> parent){super(parent);}
    public static void nativeBridle(EquineSaddleModel model,EquineRenderState state){
        if(model instanceof Model)return;boolean rope=state instanceof MountVisualState visual&&visual.primitive$ropeBridle();
        for(var name:PARTS)model.root().getChild("head_parts").getChild(name).visible=!rope&&(!name.endsWith("line")||state.isRidden);
    }
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,EquineRenderState state,float yaw,float pitch){
        if(!((MountVisualState)state).primitive$ropeBridle()||state.isBaby)return;var model=models[Math.clamp(((MountVisualState)state).primitive$ropeModel(),0,2)];
        collector.submitModel(model,state,pose,RenderTypes.entityCutout(TEXTURE),light,OverlayTexture.NO_OVERLAY,state.outlineColor);
    }
}
