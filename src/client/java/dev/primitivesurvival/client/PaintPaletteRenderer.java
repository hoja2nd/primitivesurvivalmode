package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.painting.*;
import java.util.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/** One opaque patch inside each occupied clay well; empty wells keep the original block texture. */
public final class PaintPaletteRenderer implements BlockEntityRenderer<PaintBoxes.Entity,PaintPaletteRenderer.State> {
    public PaintPaletteRenderer(BlockEntityRendererProvider.Context context){}
    public static final class State extends BlockEntityRenderState {public List<Integer> colours=List.of();}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(PaintBoxes.Entity box,State state,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay breaking){
        BlockEntityRenderer.super.extractRenderState(box,state,partial,camera,breaking);
        var colours=new ArrayList<Integer>();for(int i=0;i<PaintBoxes.SIZE;i++){var paint=Paints.colour(box.getItem(i));colours.add(paint==null?-1:paint.rgb());}state.colours=List.copyOf(colours);
        if(box.getLevel()!=null)state.lightCoords=net.minecraft.util.LightCoordsUtil.getLightCoords(box.getLevel(),box.getBlockPos().above());
    }
    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        var colours=state.colours;int light=state.lightCoords;if(colours.stream().allMatch(rgb->rgb<0))return;
        collector.submitCustomGeometry(pose,RenderTypes.entityCutout(PaintBoxes.id("textures/misc/paint_pixel.png")),(matrix,buffer)->{
            for(int i=0;i<colours.size();i++){int rgb=colours.get(i);if(rgb<0)continue;
                float x0=(1+(2+i%3*5)*14/16F)/16F,z0=(1+(2+i/3*5)*14/16F)/16F,size=3*14/256F,y=2/16F+.0005F;
                for(float[] v:new float[][]{{x0,z0},{x0,z0+size},{x0+size,z0+size},{x0+size,z0}})
                    buffer.addVertex(matrix,v[0],y,v[1]).setColor(0xff000000|rgb).setUv(0,0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0,1,0);
            }
        });
    }
}
