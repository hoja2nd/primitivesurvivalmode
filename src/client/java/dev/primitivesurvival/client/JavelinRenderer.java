package dev.primitivesurvival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.combat.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;

public final class JavelinRenderer extends EntityRenderer<JavelinEntity,JavelinRenderer.State> {
    private final ItemModelResolver items;
    public static final class State extends EntityRenderState {final ItemStackRenderState item=new ItemStackRenderState();float yaw,pitch;}
    public JavelinRenderer(EntityRendererProvider.Context context){super(context);items=context.getItemModelResolver();}
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(JavelinEntity entity,State state,float tick){
        super.extractRenderState(entity,state,tick);state.yaw=entity.getYRot(tick);state.pitch=entity.getXRot(tick);
        prepareItem(items, entity, state.item);
    }
    static ItemStackRenderState lodgedItem(JavelinEntity entity) {
        var item = new ItemStackRenderState();
        var renderer = (JavelinRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        prepareItem(renderer.items, entity, item);
        return item;
    }
    private static void prepareItem(ItemModelResolver items,JavelinEntity entity,ItemStackRenderState item) {
        var stack=entity.getItem().copy();
        for(var entry:Javelins.ITEMS.entrySet())if(stack.is(entry.getValue().spear())){
            stack.set(DataComponents.ITEM_MODEL,Identifier.parse("primitive_survival:"+entry.getKey()+"_dart"));break;
        }
        items.updateForNonLiving(item,stack,ItemDisplayContext.NONE,entity);
    }
    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        pose.pushPose();pose.rotateDegrees(Axis.YP,state.yaw-90);pose.rotateDegrees(Axis.ZP,state.pitch-45);
        pose.scale(2,2,2);state.item.submit(pose,collector,state.lightCoords,OverlayTexture.NO_OVERLAY,state.outlineColor);pose.popPose();
        super.submit(state,pose,collector,camera);
    }
}
