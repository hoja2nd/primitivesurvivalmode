package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.brewing.BrewingBlockEntity;
import dev.primitivesurvival.metallurgy.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Liquid rises only at drop arrivals. Native dripstone particles enter the receiving bottle. */
public final class DistillationRenderer<T extends BlockEntity> implements BlockEntityRenderer<T,DistillationRenderer.State>{
    private static final Identifier TEXTURE=Identifier.parse("primitive_survival:textures/block/distillation_liquid.png");
    private final ModelPart liquid;
    public DistillationRenderer(BlockEntityRendererProvider.Context context){liquid=box(3.2F,1,3.2F);}
    private static ModelPart box(float x,float y,float z){var mesh=new MeshDefinition();mesh.getRoot().addOrReplaceChild("cube",CubeListBuilder.create().texOffs(0,0).addBox(-x/2,0,-z/2,x,y,z),PartPose.ZERO);return LayerDefinition.create(mesh,16,16).bakeRoot();}
    public static final class State extends BlockEntityRenderState {public float fill,time;public int color;public boolean bottle,running;public Direction facing=Direction.NORTH;}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(T be,State state,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay breaking){
        BlockEntityRenderer.super.extractRenderState(be,state,partial,camera,breaking);
        var view=be instanceof BrewingBlockEntity brewing?brewing.view:((DistillerBlockEntity)be).view;
        long received=be instanceof BrewingBlockEntity brewing?brewing.receivedAt:((DistillerBlockEntity)be).receivedAt;
        float elapsed=be.getLevel()==null?0:Math.clamp(be.getLevel().getGameTime()-received+partial,0,5);
        state.fill=view.fill(view.progress()+(view.running()?elapsed*view.rate():0));
        DistillationParticles.track(be);
        state.bottle=view.bottle();state.running=view.running();state.color=view.color();state.facing=be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);state.time=be.getLevel()==null?partial:be.getLevel().getGameTime()%20+partial;
    }
    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        if(!state.bottle)return;
        pose.pushPose();pose.translate(.5,0,.5);pose.rotateDegrees(Axis.YP,-90*DistillationView.turns(state.facing));pose.translate(-.5,0,-.5);
        var render=RenderTypes.entityCutout(TEXTURE);
        if(state.fill>0){pose.pushPose();pose.translate(13.5/16,.3/16,8.0/16);pose.scale(1,4.3F*state.fill,1);collector.submitModelPart(liquid,pose,render,state.lightCoords,OverlayTexture.NO_OVERLAY,null,state.color);pose.popPose();}
        pose.popPose();
    }
}
