package dev.primitivesurvival.client;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.fire.Lanterns;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
public final class StoneLampRenderer implements BlockEntityRenderer<Lanterns.LanternEntity,StoneLampRenderer.State> {
    private final HeldCandleFlame flame=new HeldCandleFlame(false,StoneLampFlame.root(),StoneLampFlame.WIDTH,StoneLampFlame.HEIGHT);
    private final HeldCandleFlame bronze=new HeldCandleFlame(false,BronzeLanternFlame.root(),BronzeLanternFlame.WIDTH,BronzeLanternFlame.HEIGHT);
    public StoneLampRenderer(BlockEntityRendererProvider.Context context){}
    public static final class State extends BlockEntityRenderState {public boolean lit,stone,hanging;public float time;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Lanterns.LanternEntity be,State state,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay breaking){BlockEntityRenderer.super.extractRenderState(be,state,partial,camera,breaking);state.stone=be.getBlockState().is(Lanterns.STONE_BLOCK);state.hanging=be.getBlockState().getValue(BlockStateProperties.HANGING);state.lit=be.getBlockState().getValue(Lanterns.LIT)&&!be.getBlockState().getValue(BlockStateProperties.WATERLOGGED);state.time=be.getLevel()==null?0:be.getLevel().getGameTime()%1000+partial;}
    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){if(!state.lit)return;pose.pushPose();if(!state.stone&&state.hanging)pose.translate(0,1/16F,0);(state.stone?flame:bronze).submit(state.time,pose,collector,15728880,OverlayTexture.NO_OVERLAY,false,0);pose.popPose();}
}
