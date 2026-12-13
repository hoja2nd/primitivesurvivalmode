package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Native emissive eyes pass, with only the original iris texels present in the mask. */
public final class WolfEyesLayer extends RenderLayer<WolfRenderState,WolfModel> {
    public static final Identifier ADULT=Identifier.parse("primitive_survival:textures/entity/wolf_eyes.png"),BABY=Identifier.parse("primitive_survival:textures/entity/wolf_eyes_baby.png");
    private static final RenderType ADULT_PASS=RenderTypes.eyes(ADULT),BABY_PASS=RenderTypes.eyes(BABY);
    public WolfEyesLayer(RenderLayerParent<WolfRenderState,WolfModel> parent){super(parent);}
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,WolfRenderState state,float yaw,float pitch){
        if(state.isInvisible||state.deathTime>0)return;
        collector.order(1).submitModel(getParentModel(),state,pose,state.isBaby?BABY_PASS:ADULT_PASS,0xF000F0,OverlayTexture.NO_OVERLAY,state.outlineColor);
    }
}
