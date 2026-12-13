package dev.primitivesurvival.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.combat.Archery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
public final class StoneArrowRenderer extends EntityRenderer<Archery.StoneArrow,StoneArrowRenderer.State> {
    private final ItemModelResolver items;
    public static final class State extends EntityRenderState {final ItemStackRenderState item=new ItemStackRenderState();float yaw,pitch;}
    public StoneArrowRenderer(EntityRendererProvider.Context c){super(c);items=c.getItemModelResolver();}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(Archery.StoneArrow a,State s,float tick){super.extractRenderState(a,s,tick);s.yaw=a.getYRot(tick);s.pitch=a.getXRot(tick);items.updateForNonLiving(s.item,a.getItem(),ItemDisplayContext.NONE,a);}
    static ItemStackRenderState lodgedItem(Archery.StoneArrow arrow) {
        var item = new ItemStackRenderState();
        var renderer = (StoneArrowRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(arrow);
        renderer.items.updateForNonLiving(item, arrow.getItem(), ItemDisplayContext.NONE, arrow);
        return item;
    }
    @Override public void submit(State s,PoseStack p,SubmitNodeCollector out,CameraRenderState c){p.pushPose();p.rotateDegrees(Axis.YP,s.yaw-90);p.rotateDegrees(Axis.ZP,s.pitch-45);s.item.submit(p,out,s.lightCoords,OverlayTexture.NO_OVERLAY,s.outlineColor);p.popPose();super.submit(s,p,out,c);}
}
