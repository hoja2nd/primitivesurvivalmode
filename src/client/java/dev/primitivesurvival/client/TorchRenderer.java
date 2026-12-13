package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.fire.Torches;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class TorchRenderer implements BlockEntityRenderer<Torches.TorchEntity,TorchRenderer.State>{
    private final HeldCandleFlame standing=new HeldCandleFlame(false,new Vector3f(.5F,.7F,.5F),.24F,.28F);
    private final java.util.Map<net.minecraft.core.Direction,HeldCandleFlame> walls=new java.util.EnumMap<>(net.minecraft.core.Direction.class);
    public TorchRenderer(BlockEntityRendererProvider.Context context){for(var d:net.minecraft.core.Direction.Plane.HORIZONTAL)walls.put(d,new HeldCandleFlame(false,new Vector3f(.5F+d.getStepX()*.27F,.92F,.5F+d.getStepZ()*.27F),.24F,.28F));}
    public static final class State extends BlockEntityRenderState {public float phase,amount;public boolean fading;public net.minecraft.core.Direction direction;public final Vector3f root=new Vector3f();}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Torches.TorchEntity be,State state,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay breaking){
        BlockEntityRenderer.super.extractRenderState(be,state,partial,camera,breaking);long now=dev.primitivesurvival.fire.LightingClock.now();state.fading=be.getBlockState().getValue(Torches.STAGE)>0;state.amount=Torches.flame(be.deadline,now);state.phase=be.getLevel()==null?0:be.getLevel().getGameTime()%1000+partial;state.root.set(.5F,.7F,.5F);
        state.direction=null;if(be.getBlockState().is(Torches.WALL)){state.direction=be.getBlockState().getValue(WallTorchBlock.FACING).getOpposite();state.root.add(state.direction.getStepX()*.27F,.22F,state.direction.getStepZ()*.27F);}
    }
    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        if(!state.fading)return;
        var anchor=new Vector3f(state.root).add(0,-.075F*(1-state.amount),0);
        (state.direction==null?standing:walls.get(state.direction)).submitScaledAt(state.phase,state.amount,anchor,pose,collector,15728880,OverlayTexture.NO_OVERLAY,false,0);
    }
}
