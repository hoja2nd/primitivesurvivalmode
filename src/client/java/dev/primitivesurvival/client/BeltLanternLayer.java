package dev.primitivesurvival.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.fire.Lanterns;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
/** Beltborne Lanterns Apache-2.0 placement, adapted for the bronze lamp's taller handle and native26.3 submissions. */
public final class BeltLanternLayer extends RenderLayer<AvatarRenderState,PlayerModel> {
    private final net.minecraft.client.renderer.block.BlockModelRenderState body=new net.minecraft.client.renderer.block.BlockModelRenderState();
    private static final net.minecraft.client.renderer.block.model.BlockDisplayContext CONTEXT=net.minecraft.client.renderer.block.model.BlockDisplayContext.create();
    private final HeldCandleFlame flame=new HeldCandleFlame(false,BronzeLanternFlame.root(),BronzeLanternFlame.WIDTH,BronzeLanternFlame.HEIGHT);
    public BeltLanternLayer(RenderLayerParent<AvatarRenderState,PlayerModel> parent){super(parent);}
    public static void attach(PoseStack pose,float x,float z){
        // Upstream defaults: offset(-.25,-.05,-.6), pivot(.5,.6,.5), scale.5, modelYaw180.
        pose.translate(.25,.55,-.1);pose.rotateDegrees(Axis.YP,180);pose.scale(.5F,.5F,.5F);
        pose.rotateDegrees(Axis.XP,x);pose.rotateDegrees(Axis.ZP,z);
        // Same hip hook; this lamp's top handle is15/16 rather than the reference pivot's.6.
        pose.translate(-.5,-15/16D,-.5);
    }
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,AvatarRenderState state,float yaw,float pitch){
        var visual=(BeltLanternVisualState)state;if(!visual.primitive$beltLit()||state.isInvisible)return;
        pose.pushPose();getParentModel().body.translateAndRotate(pose);attach(pose,visual.primitive$beltX(),visual.primitive$beltZ());
        var block=Lanterns.BLOCK.defaultBlockState().setValue(Lanterns.LIT,true);body.clear();net.minecraft.client.Minecraft.getInstance().getModelManager().getBlockModelSet().get(block).update(body,block,CONTEXT,0);
        body.submit(pose,collector,light,OverlayTexture.NO_OVERLAY,state.outlineColor);
        flame.submit(state.ageInTicks,pose,collector,15728880,OverlayTexture.NO_OVERLAY,false,state.outlineColor);pose.popPose();
    }
}
