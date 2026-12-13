package dev.primitivesurvival.test;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.client.mixin.ArmPartAccessor;
import dev.primitivesurvival.fire.Torches;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.CameraType;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class TorchPoseClientTest implements FabricClientGameTest {
    private static void check(boolean yes,String text){if(!yes)throw new AssertionError(text);}
    private static Object field(Object object,String name){try{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static void shaders(boolean enabled){try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");var config=api.getMethod("getConfig").invoke(api.getMethod("getInstance").invoke(null));config.getClass().getMethod("setShadersEnabledAndApply",boolean.class).invoke(config,enabled);}catch(ReflectiveOperationException e){throw new AssertionError(e);}}
    private static void flameMath(){
        int count=0;
        for(float yaw:new float[]{0,90,180,270})for(float pitch:new float[]{-80,0,80})for(boolean iris:new boolean[]{false,true}){
            var camera=new Matrix4f().rotateX((float)Math.toRadians(pitch)).rotateY((float)Math.toRadians(yaw));
            var view=iris?new Matrix4f():camera;
            var pose=new PoseStack();if(!iris)pose.mulPose(new Matrix4f(camera).invert());
            pose.translate(.6,-.4,-.7);pose.rotateDegrees(Axis.ZP,63);pose.rotateDegrees(Axis.XP,38);pose.scale(.68F,.68F,.68F);
            var root=pose.last().pose().transformPosition(HeldCandleFlame.ROOT,new Vector3f());
            HeldCandleFlame.place(pose,13,true,view,camera);
            var bottom=pose.last().pose().transformPosition(0,.5F,0,new Vector3f());
            var tip=pose.last().pose().transformPosition(0,0,0,new Vector3f());
            check(root.distance(bottom)<1e-5,"Flame root stays on the wrapping after every first-person item transform");
            var actual=view.transformDirection(tip.sub(bottom)).normalize();var expected=camera.transformDirection(0,1,0,new Vector3f()).normalize();
            check(actual.dot(expected)>.99999F,"Native and Iris flames point world-up at every heading and high/low view");count++;
        }
        var third=new PoseStack();third.rotateDegrees(Axis.ZP,55);third.rotateDegrees(Axis.XP,70);third.scale(.55F,.55F,.55F);
        var thirdRoot=third.last().pose().transformPosition(HeldCandleFlame.ROOT,new Vector3f());HeldCandleFlame.place(third,3,false,new Matrix4f(),new Matrix4f());
        var bottom=third.last().pose().transformPosition(0,.5F,0,new Vector3f());var tip=third.last().pose().transformPosition(0,0,0,new Vector3f());
        check(bottom.distance(thirdRoot)<1e-5&&tip.sub(bottom).normalize().y>.99999F,"Third-person flame stays world-up independently of the arm and body's rotation");
        check(HeldCandleFlame.WIDTH>.8F&&HeldCandleFlame.HEIGHT>.8F,"Both flame dimensions exceed the previous candle enlargement");
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_TORCH_FLAME_MATH cases={} anchored=true worldUp=true nativeAndIris=true larger=true",count);
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    private static void joints(ClientGameTestContext c,HumanoidArm held){c.runOnClient(mc->{
        var renderer=(AvatarRenderer)mc.getEntityRenderDispatcher().getRenderer(mc.player);var state=new AvatarRenderState();renderer.extractRenderState(mc.player,state,0);
        check(((AtlatlVisualState)state).primitive$torchGrip(held)&&!((AtlatlVisualState)state).primitive$atlatlPose(held).enabled(),"Torch grip is separate from the first-person javelin override");
        var item=new ItemStackRenderState();new ItemModelResolver(mc.getModelManager()).updateForLiving(item,new ItemStack(Torches.ITEM),held==HumanoidArm.RIGHT?ItemDisplayContext.THIRD_PERSON_RIGHT_HAND:ItemDisplayContext.THIRD_PERSON_LEFT_HAND,mc.player);
        var transform=(ItemTransform)field(((Object[])field(item,"layers"))[0],"itemTransform");
        for(boolean slim:new boolean[]{false,true}){
            var model=new PlayerModel(PlayerModel.createMesh(CubeDeformation.NONE,slim).getRoot().bake(64,64),slim);model.setupAnim(state);
            var rig=((AtlatlElbowModel)model).primitive$armRig(held);check(rig.active()&&Math.abs(rig.elbow.xRot+(float)Math.PI/2)<1e-6,"Actual wide/slim held elbow is exactly90 degrees");
            var pose=new PoseStack();pose.scale(-1,-1,1);model.translateToHand(state,held,pose);var hand=new Matrix4f(pose.last().pose());
            pose.rotateDegrees(Axis.XP,-90);pose.rotateDegrees(Axis.YP,180);pose.translate((held==HumanoidArm.LEFT?-1:1)/16F,2F/16,-10F/16);transform.apply(held==HumanoidArm.LEFT,pose.last());
            var shaft=pose.last().pose().transformDirection(1,1,0,new Vector3f()).normalize();check(shaft.y>.99999F,"Actual baked torch shaft points vertically up in both hands");
            var grip=pose.last().pose().transformPosition(13.5F/32,12.5F/32,.5F,new Vector3f());new Matrix4f(hand).invert().transformPosition(grip);
            check(grip.y>=8F/16&&grip.y<=12F/16&&Math.abs(grip.z)<=.16,"Real torch handle meets the lower-arm hand volume: "+grip);
            ((AtlatlVisualState)state).primitive$torchGrip(held,false);model.setupAnim(state);check(!rig.active()&&!model.getArm(held).skipDraw,"Switching items restores native player arms");((AtlatlVisualState)state).primitive$torchGrip(held,true);
        }
        var armor=new HumanoidModel(HumanoidModel.createMesh(new CubeDeformation(.5F),0).getRoot().bake(64,32));armor.setupAnim(state);
        var arm=armor.getArm(held);var root=((ArmPartAccessor)(Object)arm).primitive$children().get("primitive_articulated_arm");
        check(arm.skipDraw&&root!=null&&Math.abs(root.getChild("elbow").xRot+(float)Math.PI/2)<1e-6,"Native armor bends at the same elbow");
        ((AtlatlVisualState)state).primitive$torchGrip(held,false);armor.setupAnim(state);check(!arm.skipDraw&&!root.visible,"Native armor restores after switching away");
    });}
    @Override public void runTest(ClientGameTestContext c){
        flameMath();boolean iris=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");
        var reload=new AtomicReference<java.util.concurrent.CompletableFuture<Void>>();
        TestWorldSave save;
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Upright torch and bent elbow");ui.setSeed("42");ui.setAllowCommands(true);}).create()){
            ArmJointChecks.verify(c);
            Consumer<Consumer<ServerPlayer>> server=a->world.getServer().runOnServer(s->a.accept(world.getConnection().getServerPlayer()));
            server.accept(p->{p.setGameMode(GameType.CREATIVE);p.teleportTo(.5,301,.5);for(int x=-12;x<=12;x++)for(int z=-12;z<=12;z++)p.level().setBlock(new BlockPos(x,300,z),Blocks.STONE.defaultBlockState(),2);p.getInventory().clearContent();p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(),"time set noon");});
            for(boolean enabled:iris?new boolean[]{true,false}:new boolean[]{false}){
                if(iris)c.runOnClient(mc->shaders(enabled));c.waitTicks(12);
                for(var hand:InteractionHand.values()){
                    server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(Torches.ITEM));p.inventoryMenu.broadcastChanges();});c.waitTicks(15);
                    joints(c,hand==InteractionHand.MAIN_HAND?HumanoidArm.RIGHT:HumanoidArm.LEFT);
                    c.runOnClient(mc->{mc.options.fov().set(70);mc.options.setCameraType(CameraType.FIRST_PERSON);});c.getInput().lookAt(0,0);c.waitTicks(6);c.takeScreenshot("torch-first-"+hand+"-shader-"+enabled);
                    c.getInput().lookAt(90,-50);c.waitTicks(5);c.takeScreenshot("torch-first-high-"+hand+"-shader-"+enabled);c.getInput().lookAt(0,0);
                    c.runOnClient(mc->{mc.options.fov().set(35);mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);});c.waitTicks(20);c.takeScreenshot("torch-third-front-"+hand+"-shader-"+enabled);ArmJointChecks.profile(c,"torch-third-profile-"+hand+"-shader-"+enabled);
                    c.getInput().holdKey(o->o.keyUp);c.waitTicks(7);c.takeScreenshot("torch-third-walking-"+hand+"-shader-"+enabled);c.getInput().releaseKey(o->o.keyUp);
                    server.accept(p->p.setItemSlot(EquipmentSlot.CHEST,new ItemStack(Items.LEATHER_CHESTPLATE)));c.waitTicks(8);c.takeScreenshot("torch-native-armor-"+hand+"-shader-"+enabled);server.accept(p->p.setItemSlot(EquipmentSlot.CHEST,ItemStack.EMPTY));
                }
            }
            server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.STICK));p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();});c.waitTicks(12);ArmJointChecks.nativeArms(c);c.takeScreenshot("ordinary-stick-restores-native-pose");
            server.accept(p->{p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Torches.ITEM));p.inventoryMenu.broadcastChanges();});c.waitTicks(12);
            c.runOnClient(mc->reload.set(mc.reloadResourcePacks()));c.waitFor(mc->reload.get().isDone()&&mc.gui.overlay()==null);joints(c,HumanoidArm.RIGHT);c.takeScreenshot("torch-after-resource-reload");
            if(iris)c.runOnClient(mc->shaders(true));
            save=world.getWorldSave();
        }
        try(var world=save.open()){c.waitTicks(12);joints(c,HumanoidArm.RIGHT);c.takeScreenshot("torch-after-real-disk-reopen");}
        PrimitiveSurvival.LOGGER.info("PRIMITIVE_TORCH_POSE_CLIENT_OK elbow90=true verticalTorch=true bothHands=true wideSlim=true nativeArmor=true firstPersonNative=true largerFlame=true wrappingRoot=true worldUp=true iris={} reload=true diskReopen=true",iris);
    }
}
