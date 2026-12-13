package dev.primitivesurvival.test;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.primitivesurvival.PrimitiveSurvival;
import dev.primitivesurvival.client.*;
import dev.primitivesurvival.combat.Javelins;
import java.nio.file.*;
import java.util.zip.ZipFile;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.*;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.joml.*;

/** Compare the real first-person item pass to Native's third-person hand attachment. */
public final class Grip2712ClientTest implements FabricClientGameTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static float angle(Matrix4f a,Matrix4f b){var x=a.getUnnormalizedRotation(new Quaternionf());var y=b.getUnnormalizedRotation(new Quaternionf());return (float)java.lang.Math.toDegrees(2*java.lang.Math.acos(java.lang.Math.clamp(java.lang.Math.abs(x.dot(y)),0,1)));}
    private static Matrix4f wrist(){var f=FirstPersonPassChecks.latest;return new Matrix4f(f.view()).mul(f.wrist());}
    private static void baked(Minecraft mc,ItemStack stack,ItemDisplayContext display,PoseStack pose){
        var state=new ItemStackRenderState();new ItemModelResolver(mc.getModelManager()).updateForLiving(state,stack,display,mc.player);
        try{
            var count=ItemStackRenderState.class.getDeclaredField("activeLayerCount");count.setAccessible(true);check(count.getInt(state)==1,"One native generated item layer");
            var layers=ItemStackRenderState.class.getDeclaredField("layers");layers.setAccessible(true);var layer=((Object[])layers.get(state))[0];
            var apply=layer.getClass().getDeclaredMethod("applyTransform",PoseStack.Pose.class);apply.setAccessible(true);apply.invoke(layer,pose.last());
        }catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    static void verifyCurrent(Minecraft mc,InteractionHand hand){
        var f=FirstPersonPassChecks.latest;var side=hand.asArm(mc.player.getMainArm());check(f.arm()==side&&Grip2711ClientTest.side==side,"Actual matching skin and item passes");
        FirstPersonPassChecks.verify(side,0,FirstPersonJavelinPose.followThrough(f.motion())>0);var stack=mc.player.getItemInHand(hand);boolean left=side==HumanoidArm.LEFT;
        var firstSkin=new PoseStack();FirstPersonGripArm.orient(firstSkin,side);FirstPersonGripArm.get(f.slim(),side).alignWrist(firstSkin);
        var skin1=wrist().mul(firstSkin.last().pose());var item1=new PoseStack();item1.last().mulPose(Grip2711ClientTest.item);
        baked(mc,stack,left?ItemDisplayContext.FIRST_PERSON_LEFT_HAND:ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,item1);
        var renderer=(AvatarRenderer)mc.getEntityRenderDispatcher().getRenderer(mc.player);var state=new AvatarRenderState();renderer.extractRenderState(mc.player,state,0);
        var model=(PlayerModel)renderer.getModel();model.setupAnim(state);
        var skin3=new PoseStack();model.root().translateAndRotate(skin3);model.getArm(side).translateAndRotate(skin3);((AtlatlElbowModel)model).primitive$armRig(side).handTransform(skin3);
        var item3=new PoseStack();model.translateToHand(state,side,item3);item3.rotateDegrees(Axis.XP,-90);item3.rotateDegrees(Axis.YP,180);item3.translate((left?-1:1)/16F,2F/16,-10F/16);
        var attachment3=new Matrix4f(item3.last().pose());
        baked(mc,stack,left?ItemDisplayContext.THIRD_PERSON_LEFT_HAND:ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,item3);
        var relative1=skin1.invert(new Matrix4f()).mul(item1.last().pose());var relative3=skin3.last().pose().invert(new Matrix4f()).mul(item3.last().pose());
        // Compare every basis vector, independently of scale and world/camera pose.
        for(var axis:new Vector3f[]{new Vector3f(1,0,0),new Vector3f(0,1,0),new Vector3f(0,0,1)})check(relative1.transformDirection(new Vector3f(axis)).normalize().distance(relative3.transformDirection(new Vector3f(axis)).normalize())<2e-5,"First-person hand-to-item angle equals the actual third-person attachment on all three axes");
        boolean loaded=stack.has(DataComponents.CHARGED_PROJECTILES);var grip=new Vector3f((loaded?20F:23F)/32,1-(loaded?19F:12F)/32,.5F);
        check(item1.last().pose().transformPosition(new Vector3f(grip)).distance(wrist().transformPosition(0,0,0,new Vector3f()))<2e-6,"The actual opaque handle point remains in the first-person hand");
        check(item3.last().pose().transformPosition(new Vector3f(grip)).distance(attachment3.transformPosition(0,0,0,new Vector3f()))<2e-6,"The same opaque handle point follows Native's third-person hand attachment, including slim-arm offset");
    }
    private static void unchangedMotion(){
        String name="dev.primitivesurvival.client.FirstPersonJavelinPose";Path old=Path.of("C:/Projects/PrimitiveSurvival/dist/mods/primitive-survival-0.27.11.jar");if(!Files.exists(old))old=Path.of("C:/Projects/PrimitiveSurvival/dist/previous-mods/primitive-survival-0.27.11.jar");
        try(var zip=new ZipFile(old.toFile())){
            byte[] bytes=zip.getInputStream(zip.getEntry(name.replace('.','/')+".class")).readAllBytes();
            var loader=new ClassLoader(Grip2712ClientTest.class.getClassLoader()){
                @Override protected Class<?> loadClass(String n,boolean resolve)throws ClassNotFoundException{if(!n.equals(name))return super.loadClass(n,resolve);var k=findLoadedClass(n);if(k==null)k=defineClass(n,bytes,0,bytes.length);if(resolve)resolveClass(k);return k;}
            };
            var original=loader.loadClass(name).getMethod("wrist",PoseStack.class,Matrix4fc.class,float.class,float.class,HumanoidArm.class,AtlatlMotion.Pose.class,float.class,float.class);int matrices=0;
            for(var side:HumanoidArm.values())for(float fov:new float[]{40,70,100})for(float aspect:new float[]{1,16F/9,21F/9})for(float draw:new float[]{0,.5F,1})for(float stroke:new float[]{0,.5F,1})for(float equip:new float[]{0,.6F}){
                var a=new PoseStack();var b=new PoseStack();a.rotateDegrees(Axis.YP,27);b.rotateDegrees(Axis.YP,27);var view=new Matrix4f().rotateX(.2F).rotateZ(.06F);var motion=new AtlatlMotion.Pose(true,draw,stroke,stroke>0?3:-1);
                original.invoke(null,a,view,fov,aspect,side,motion,.35F,equip);FirstPersonJavelinPose.wrist(b,view,fov,aspect,side,motion,.35F,equip);
                if(!motion.throwing())check(a.last().pose().equals(b.last().pose()),"Idle/draw/equip wrist is bit-identical to released0.27.11");
                else {check(a.last().pose().get3x3(new Matrix3f()).equals(b.last().pose().get3x3(new Matrix3f())),"Confirmed throw preserves every prior wrist rotation and scale");var oldPoint=new Matrix4f(view).mul(a.last().pose()).transformPosition(0,0,0,new Vector3f());var newPoint=new Matrix4f(view).mul(b.last().pose()).transformPosition(0,0,0,new Vector3f());check(java.lang.Math.abs(oldPoint.x-newPoint.x)<2e-6&&java.lang.Math.abs(oldPoint.z-newPoint.z)<2e-6&&newPoint.y<oldPoint.y,"Only authorized downward hand-camera translation changes confirmed throw");}matrices++;
            }
            PrimitiveSurvival.LOGGER.info("GRIP2712_ROTATION_IDLE_EXACT baseline=0.27.11 authorizedDownwardThrow=true matrices={}",matrices);
        }catch(ReflectiveOperationException|java.io.IOException e){throw new AssertionError(e);}
    }
    @Override public void runTest(ClientGameTestContext c){
        Grip2711ClientTest.tracking=true;FirstPersonPassChecks.enabled=false;c.runOnClient(mc->mc.options.setCameraType(CameraType.FIRST_PERSON));
        try(var world=c.worldBuilder().adjustSettings(ui->{ui.setName("Native third-person javelin binding2712");ui.setAllowCommands(true);}).create()){
            world.getConnection().waitForChunksRender();c.runOnClient(mc->unchangedMotion());FirstPersonPassChecks.enabled=true;ArmJointChecks.verify(c);
            world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.setGameMode(GameType.SURVIVAL);for(int x=-10;x<=10;x++)for(int z=-10;z<=10;z++)p.level().setBlock(new BlockPos(x,220,z),Blocks.STONE.defaultBlockState(),2);p.teleportTo(.5,221,.5);s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput(),"time set noon");});c.waitFor(mc->mc.player.getY()>220);c.getInput().lookAt(0,0);
            for(var hand:InteractionHand.values()){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);p.setItemInHand(hand,new ItemStack(Javelins.ITEMS.get("obsidian")));p.inventoryMenu.broadcastChanges();});c.waitTicks(18);c.runOnClient(mc->verifyCurrent(mc,hand));var idle=wrist();c.takeScreenshot("2712-"+hand+"-idle-native-binding");
                c.getInput().holdMouse(3);c.waitTicks(25);c.runOnClient(mc->{check(FirstPersonPassChecks.latest.motion().windup()>.99F,"Real use reaches full draw");verifyCurrent(mc,hand);});var drawn=wrist();check(angle(idle,drawn)>45,"Broad preparation motion retained");c.takeScreenshot("2712-"+hand+"-full-charge-native-binding");
                c.getInput().releaseMouse(3);c.waitFor(mc->FirstPersonPassChecks.latest.motion().throwing()&&FirstPersonPassChecks.latest.motion().stroke()>.8F);c.runOnClient(mc->verifyCurrent(mc,hand));check(angle(drawn,wrist())>55,"Broad forward throwing motion retained");c.takeScreenshot("2712-"+hand+"-forward-release");
                c.waitTicks(18);c.runOnClient(mc->{check(!mc.player.getItemInHand(hand).has(DataComponents.CHARGED_PROJECTILES),"Confirmed release leaves empty launcher");verifyCurrent(mc,hand);});c.takeScreenshot("2712-"+hand+"-empty-return");
            }
            int combinations=0;for(var entry:Javelins.ITEMS.entrySet())for(var hand:InteractionHand.values())for(boolean loaded:new boolean[]{true,false}){
                world.getServer().runOnServer(s->{var p=world.getConnection().getServerPlayer();p.getInventory().clearContent();p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);var stack=new ItemStack(entry.getValue());if(!loaded)stack.remove(DataComponents.CHARGED_PROJECTILES);p.setItemInHand(hand,stack);p.inventoryMenu.broadcastChanges();});c.waitTicks(16);c.runOnClient(mc->verifyCurrent(mc,hand));combinations++;
            }
            c.runOnClient(mc->{mc.reloadResourcePacks();});c.waitTicks(50);c.runOnClient(mc->verifyCurrent(mc,InteractionHand.OFF_HAND));
            if(FabricLoader.getInstance().isModLoaded("iris"))c.runOnClient(mc->{try{var api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");check((boolean)api.getMethod("isShaderPackInUse").invoke(api.getMethod("getInstance").invoke(null)),"Iris actually renders with shaders");}catch(ReflectiveOperationException e){throw new AssertionError(e);}});
            PrimitiveSurvival.LOGGER.info("GRIP2712_CLIENT_OK nativeThirdPersonRelativeAngle=true actualOpaqueHandle=true bothHands=true materialLoadedEmptyCombinations={} drawThrowReturnPreserved=true reload=true",combinations);
        }finally{Grip2711ClientTest.tracking=false;FirstPersonPassChecks.enabled=false;}
    }
}
