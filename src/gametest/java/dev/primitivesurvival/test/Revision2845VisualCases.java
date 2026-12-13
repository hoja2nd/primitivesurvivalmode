package dev.primitivesurvival.test;
import dev.primitivesurvival.carcass.*;
import dev.primitivesurvival.client.CarcassRenderer;
import dev.primitivesurvival.entities.PolarBearBounds;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Vector3f;

final class Revision2845VisualCases {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    @SuppressWarnings({"rawtypes","unchecked"}) static void squid(Minecraft mc){try{
        int checked=0;for(var entity:mc.level.entitiesForRendering())if(entity instanceof CarcassEntity corpse&&corpse.squid()){
            var renderer=(CarcassRenderer)mc.getEntityRenderDispatcher().getRenderer(corpse);var state=renderer.createRenderState();renderer.extractRenderState(corpse,state,1);var field=CarcassRenderer.State.class.getDeclaredField("body");field.setAccessible(true);var body=(SquidRenderState)field.get(state);
            var visual=corpse.clientVisual();var nativeRenderer=mc.getEntityRenderDispatcher().getRenderer(visual);var setup=SquidRenderer.class.getDeclaredMethod("setupRotations",SquidRenderState.class,PoseStack.class,float.class,float.class);setup.setAccessible(true);var pose=new PoseStack();setup.invoke(nativeRenderer,body,pose,body.bodyRot,body.scale);pose.scale(-1,-1,1);var eyes=pose.last().pose().transformDirection(new Vector3f(0,0,-1)).normalize();check(eyes.y>.9999,"Native squid NORTH eye face actually points up: "+eyes);check(Math.abs(body.scale-.7)<.0001,"Native corpse visual retains70percent scale");checked++;
        }check(checked==4,"Both squid types and age models are checked in their real corpse renderer");
    }catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    @SuppressWarnings({"rawtypes","unchecked"}) static void bear(Minecraft mc,List<UUID> ids){try{
        int corners=0;for(var id:ids){var entity=(PolarBear)Revision2839ClientTest.clientEntity(mc,id);var renderer=(LivingEntityRenderer)mc.getEntityRenderDispatcher().getRenderer(entity);var state=(PolarBearRenderState)renderer.createRenderState();renderer.extractRenderState(entity,state,1);var field=AgeableMobRenderer.class.getDeclaredField(state.isBaby?"babyModel":"adultModel");field.setAccessible(true);var model=(net.minecraft.client.model.EntityModel)field.get(renderer);model.setupAnim(state);var head=model.root().getChild("head");
            var pose=new PoseStack();pose.translate(entity.getX(),entity.getY(),entity.getZ());pose.scale(state.scale,state.scale,state.scale);pose.rotateDegrees(Axis.YP,180-state.bodyRot);pose.scale(-1,-1,1);pose.translate(0,-1.501,0);model.root().translateAndRotate(pose);head.translateAndRotate(pose);
            for(var cube:PolarBearBounds.cubes(entity))for(double x:new double[]{cube.minX,cube.maxX})for(double y:new double[]{cube.minY,cube.maxY})for(double z:new double[]{cube.minZ,cube.maxZ}){var actual=pose.last().pose().transformPosition(new Vector3f((float)x/16,(float)y/16,(float)z/16));var target=PolarBearBounds.transform(PolarBearBounds.headTransform(entity),new Vec3(x,y,z));check(new Vec3(actual.x,actual.y,actual.z).distanceTo(target)<.0001,"Independent native head vertex matches projectile target: "+actual+" "+target);corners++;}
        }check(corners==128,"128 adult/cub head, muzzle and ear corners match actual native models");
    }catch(ReflectiveOperationException e){throw new AssertionError(e);}}
}
