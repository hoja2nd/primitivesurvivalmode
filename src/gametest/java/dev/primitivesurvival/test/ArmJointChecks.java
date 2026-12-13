package dev.primitivesurvival.test;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import java.util.*;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import dev.primitivesurvival.ModItems;
import dev.primitivesurvival.combat.Javelins;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Vector3f;
final class ArmJointChecks {
    private static void check(boolean value,String text){if(!value)throw new AssertionError(text);}
    static void verify(ClientGameTestContext context){context.runOnClient(c->{
        SkinMeshChecks.verify();
        for(var item:List.of(ModItems.ATLATL,ModItems.STONE_KNIFE,ModItems.OBSIDIAN_KNIFE,ModItems.IRON_KNIFE,Items.IRON_SWORD))check(!AtlatlMotion.launcher(new ItemStack(item)),"Only a javelin item may activate the elbow renderer");
        for(var item:Javelins.ITEMS.values())check(AtlatlMotion.launcher(new ItemStack(item)),"Every supported javelin retains its elbow animation");
        check(Math.abs(new AtlatlMotion.Pose(true,0,0,-1).elbowRadians()-(float)Math.PI/2)<1e-6,"Idle elbow must be exactly 90 degrees");
        for(boolean slim:new boolean[]{false,true})for(var side:HumanoidArm.values()){
            var hand=new PoseStack();FirstPersonGripArm.get(slim,side).alignWrist(hand);
            float x=(side==HumanoidArm.RIGHT?-1:1)*(slim?.5F:1)/16;
            check(hand.last().pose().transformPosition(x,8F/16,-2F/16,new Vector3f()).length()<1e-6,"The first-person hand's real wrist meets the same item grip for wide/slim and both hands");
        }
        FirstPersonAnchorChecks.verify();
        int pieces=0;
        for(boolean slim:new boolean[]{false,true})for(float grow:new float[]{0,.5F}){
            var model=new PlayerModel(PlayerModel.createMesh(new CubeDeformation(grow),slim).getRoot().bake(64,64),slim);
            for(var side:HumanoidArm.values()){
                var arm=side==HumanoidArm.RIGHT?model.rightArm:model.leftArm;
                var sleeve=side==HumanoidArm.RIGHT?model.rightSleeve:model.leftSleeve;
                var originals=((ArmPartAccessor)(Object)arm).primitive$cubes();
                var rig=((AtlatlElbowModel)model).primitive$armRig(side);
                check(!rig.active()&&!arm.skipDraw&&!rig.upper.visible,"Native arms stay intact before atlatl use");
                rig.pose(true,(float)Math.PI/2,true);
                check(arm.skipDraw&&!sleeve.visible&&rig.upper.visible&&rig.upperSleeve.visible&&rig.lowerSleeve.visible,"Replace full skin/sleeve with both articulated segments");
                for(var pair:List.of(new ModelPart[]{arm,rig.upper,rig.elbow},new ModelPart[]{sleeve,rig.upperSleeve,rig.lowerSleeve})){
                    var source=((ArmPartAccessor)(Object)pair[0]).primitive$cubes().getFirst();
                    var upper=((ArmPartAccessor)(Object)pair[1]).primitive$cubes().getFirst();
                    var lower=((ArmPartAccessor)(Object)pair[2]).primitive$cubes().getFirst();
                    for(int i=0;i<source.polygons.length;i++)if(source.polygons[i].normal().y()==0){
                        var seam=new HashSet<String>();var other=new HashSet<String>();
                        for(var v:upper.polygons[i].vertices())if(v.y()==4)seam.add(v.u()+":"+v.v());
                        for(var v:lower.polygons[i].vertices())if(v.y()==0)other.add(v.u()+":"+v.v());
                        check(seam.size()==2&&seam.equals(other),"Native skin UVs meet exactly at elbow without stretching");
                    }
                    pieces+=2;
                }
                var shoulder=new PoseStack();arm.translateAndRotate(shoulder);
                var joint=shoulder.last().pose().transformPosition(0,4F/16,0,new Vector3f());
                rig.handTransform(shoulder);
                check(shoulder.last().pose().transformPosition(0,4F/16,0,new Vector3f()).distance(joint)<1e-6,"The hand and forearm rotate about the same elbow point");
                var upperDirection=new Vector3f(0,1,0);var lowerDirection=new Vector3f(0,1,0).rotateX(rig.elbow.xRot);
                check(Math.abs(upperDirection.dot(lowerDirection))<1e-6,"Actual mesh bones form a right angle");
                rig.pose(false,0,true);
                check(!arm.skipDraw&&sleeve.visible&&!rig.upper.visible&&((ArmPartAccessor)(Object)arm).primitive$cubes()==originals,"Other items restore untouched native skin geometry");
            }
        }
        dev.primitivesurvival.PrimitiveSurvival.LOGGER.info("PRIMITIVE_ELBOW_CLIENT segments={} wideAndSlim=true sleeves=true deformedArmor=true continuousUV=true idleAngle=90 sharedWristPivot=true nativeRestored=true",pieces);
    });}
    @SuppressWarnings({"rawtypes","unchecked"})
    static void nativeArms(ClientGameTestContext context){context.runOnClient(c->{
        var renderer=(AvatarRenderer)c.getEntityRenderDispatcher().getRenderer(c.player);
        var state=new AvatarRenderState();renderer.extractRenderState(c.player,state,0);
        var model=(PlayerModel)renderer.getModel();model.setupAnim(state);
        for(var side:HumanoidArm.values()){
            var arm=side==HumanoidArm.RIGHT?model.rightArm:model.leftArm;
            var rig=((AtlatlElbowModel)model).primitive$armRig(side);
            check(!((AtlatlVisualState)state).primitive$atlatlPose(side).enabled()&&!rig.active()&&!rig.upper.visible&&!arm.skipDraw&&rig.elbow.xRot==0,"Knives and standalone atlatls keep native straight arms, including after a throw");
        }
    });}
    @SuppressWarnings({"rawtypes","unchecked"})
    static void javelinGrip(ClientGameTestContext context,net.minecraft.world.InteractionHand hand){context.runOnClient(c->{
        var stack=c.player.getItemInHand(hand);var side=hand.asArm(c.player.getMainArm());
        var renderer=(AvatarRenderer)c.getEntityRenderDispatcher().getRenderer(c.player);
        var state=new AvatarRenderState();renderer.extractRenderState(c.player,state,0);
        var model=(PlayerModel)renderer.getModel();model.setupAnim(state);
        var rig=((AtlatlElbowModel)model).primitive$armRig(side);
        check(((AtlatlVisualState)state).primitive$atlatlPose(side).enabled()&&rig.active()&&Math.abs(rig.elbow.xRot+(float)Math.PI/2)<1e-6,"Loaded and fired javelins keep the same 90-degree third-person grip in either hand");
        if(!stack.has(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES)){
            var resolver=new net.minecraft.client.renderer.item.ItemModelResolver(c.getModelManager());
            var empty=new net.minecraft.client.renderer.item.ItemStackRenderState();
            var standalone=new net.minecraft.client.renderer.item.ItemStackRenderState();
            var first=side==HumanoidArm.RIGHT?ItemDisplayContext.FIRST_PERSON_RIGHT_HAND:ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            resolver.updateForLiving(empty,stack,first,c.player);resolver.updateForLiving(standalone,new ItemStack(ModItems.ATLATL),first,c.player);
            check(!empty.isEmpty()&&!empty.getModelBoundingBox().equals(standalone.getModelBoundingBox()),"Fired javelins use the illustrated first-person grip; standalone atlatl remains native");
            var third=side==HumanoidArm.RIGHT?ItemDisplayContext.THIRD_PERSON_RIGHT_HAND:ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            resolver.updateForLiving(empty,stack,third,c.player);resolver.updateForLiving(standalone,new ItemStack(ModItems.ATLATL),third,c.player);
            check(!empty.getModelBoundingBox().equals(standalone.getModelBoundingBox()),"The fired javelin must retain its separate third-person model instead of becoming a standalone atlatl");
        }
    });}
    static void profile(ClientGameTestContext context,String name){
        int fov=context.computeOnClient(c->c.options.fov().get());
        context.runOnClient(c->{c.options.fov().set(40);c.player.yBodyRot=c.player.getYRot()+65;c.player.yBodyRotO=c.player.yBodyRot;});
        context.takeScreenshot(name);
        context.runOnClient(c->{c.options.fov().set(fov);c.player.yBodyRot=c.player.getYRot();c.player.yBodyRotO=c.player.yBodyRot;});
    }
}
